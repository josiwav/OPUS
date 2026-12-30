package com.music.innertube.pages

import com.music.innertube.models.Artist
import com.music.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_ARTIST
import com.music.innertube.models.BrowseEndpoint
import com.music.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_LIBRARY_ARTIST
import com.music.innertube.models.Run
import com.music.innertube.models.looksLikeTimestamp
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.text.Normalizer
import java.util.Locale

/** Only split at the provider's run boundaries; an artist name may itself contain punctuation. */
internal fun songCredits(segments: List<List<Run>>, defaultSegment: Int? = 0): List<Artist> {
    val linked = segments.filter { segment -> segment.any { it.navigationEndpoint?.browseEndpoint?.isCreditEndpoint() == true } }
    val creditRuns = linked.ifEmpty { listOf(segments.getOrNull(defaultSegment ?: -1).orEmpty()) }.flatten()
    return mergeSongCredits(creditRuns.mapNotNull { run ->
        val endpoint = run.navigationEndpoint?.browseEndpoint
        if (run.navigationEndpoint != null && endpoint?.isCreditEndpoint() != true) return@mapNotNull null
        Artist(run.text, endpoint?.creditedProfileId())
    }, emptyList())
}

private fun BrowseEndpoint.isCreditEndpoint(): Boolean =
    creditedProfileId() != null || (browseEndpointContextSupportedConfigs == null && browseId.isYouTubeArtistProfileId())

private fun BrowseEndpoint.creditedProfileId(): String? = browseId.takeIf {
    ((isArtistEndpoint || browseEndpointContextSupportedConfigs == null) && it.isYouTubeArtistProfileId()) ||
        (browseEndpointContextSupportedConfigs?.browseEndpointContextMusicConfig?.pageType == MUSIC_PAGE_TYPE_LIBRARY_ARTIST &&
            it.isPrivateLibraryArtistId())
}

/** Both lists must describe the same recording. Two distinct provider IDs never become aliases. */
fun mergeSongCredits(primary: List<Artist>, additional: List<Artist>): List<Artist> {
    val credits = (primary + additional).mapNotNull { credit ->
        val id = credit.id?.takeIf { it.isYouTubeArtistProfileId() || it.isPrivateLibraryArtistId() }
        val name = credit.name.cleanCreditName()
        if (name.isBlank() || name.looksLikeTimestamp() || (id == null && name.artistCreditKey() in artistSeparators)) null
        else Artist(name, id)
    }
    val linked = credits.filter { it.id != null }.groupBy { it.name.artistAliasKey() }
    val result = LinkedHashMap<String, Artist>()
    for (credit in credits) {
        val aliases = linked[credit.name.artistAliasKey()].orEmpty()
        val matches = aliases.mapNotNull { it.id }.distinct()
        val exact = aliases.filter { it.name.artistCreditKey() == credit.name.artistCreditKey() }.mapNotNull { it.id }.distinct()
        val id = credit.id ?: exact.singleOrNull() ?: matches.singleOrNull()
        // An ambiguous duplicate has no authority to introduce a third performer with the same name.
        if (id == null && matches.isNotEmpty()) continue
        val key = id?.let { "id:$it" } ?: "name:${credit.name.artistCreditKey()}"
        val previous = result[key]
        if (previous == null ||
            previous.name.artistAliasKey() == credit.name.artistAliasKey() &&
            previous.name.accentCount() < credit.name.accentCount()
        ) {
            result[key] = credit.copy(id = id)
        }
    }
    return result.values.toList()
}

/**
 * The provider's recording byline supplies the order by default. Only independently verified
 * recording IDs may override it. An album artist cannot introduce or reorder a track credit.
 */
fun orderRecordingCredits(recordingId: String, primary: List<Artist>, additional: List<Artist> = emptyList()): List<Artist> {
    val credits = mergeSongCredits(primary, additional)
    // Apple Music, OMAKASE 6771082594, recordings 6771082725 and 6771082804.
    val verifiedLead = when (recordingId) {
        "5GAjsDoTkZs", "euurUq0YNbk" -> "UCoHRmfxqEHTHoNTddLS3ErQ"
        else -> return credits
    }
    val index = credits.indexOfFirst { it.id == verifiedLead }
    if (index <= 0) return credits
    return listOf(credits[index]) + credits.filterIndexed { i, _ -> i != index }
}

/** The exact recording's performer section is ordered and excludes other credit roles. */
fun preferredRecordingCredits(
    recordingId: String,
    byline: List<Artist>,
    exactQueueByline: List<Artist>,
    performers: List<Artist>,
): List<Artist> {
    val official = mergeSongCredits(performers, emptyList())
    if (official.isNotEmpty()) return linkPerformerProfiles(official, exactQueueByline + byline)
    return orderRecordingCredits(recordingId, exactQueueByline, byline)
}

/** A performer credit may omit its link. Only recover an unambiguous ID from the same recording. */
fun linkPerformerProfiles(performers: List<Artist>, sameRecordingCredits: List<Artist>): List<Artist> {
    val profileIds = sameRecordingCredits.filter { it.id?.isYouTubeArtistProfileId() == true ||
        it.id?.isPrivateLibraryArtistId() == true
    }.groupBy { it.name.artistAliasKey() }
    return mergeSongCredits(performers.map { performer ->
        if (performer.id != null) performer else performer.copy(
            id = profileIds[performer.name.artistAliasKey()].orEmpty().mapNotNull { it.id }.distinct().singleOrNull(),
        )
    }, emptyList())
}

private val artistProfileId = Regex("UC[A-Za-z0-9_-]{22}")
private val artistSeparators = setOf(",", "&", "+", "and", "y", "e", "•", "·", "feat", "feat.", "ft", "ft.", "/", "、", "，", "x")
private val creditSpaces = Regex("[\\s\\p{Z}]+")
private val accentMarks = Regex("\\p{M}+")
private val creditFormatting = Regex("[\\u200B\\u200E\\u200F\\u202A-\\u202E\\u2060\\u2066-\\u2069\\uFEFF]")

fun String.isYouTubeArtistProfileId(): Boolean = artistProfileId.matches(this)

private fun String.isPrivateLibraryArtistId() = startsWith("FEmusic_library_privately_owned_artist")

fun String.artistCreditKey(): String = cleanCreditName().lowercase(Locale.ROOT)

fun String.artistAliasKey(): String =
    Normalizer.normalize(artistCreditKey(), Normalizer.Form.NFD).replace(accentMarks, "")

private fun String.accentCount(): Int = accentMarks.findAll(Normalizer.normalize(this, Normalizer.Form.NFD)).count()

private fun String.cleanCreditName(): String =
    Normalizer.normalize(this, Normalizer.Form.NFC).replace(creditFormatting, "").replace(creditSpaces, " ").trim()

/** A separate provider dialog lists performers even when the row's byline is abbreviated. */
internal fun performerCreditsFromDialog(response: JsonObject): List<Artist> {
    val performerHeadings = setOf("performed by", "interpretado por", "interpretada por", "intérpretes")
    val performers = response.arrayAt("onResponseReceivedActions").asSequence()
        .filterIsInstance<JsonObject>()
        .flatMap { action ->
            action.objectAt("openPopupAction")?.objectAt("popup")?.objectAt("dismissableDialogRenderer")
                ?.arrayAt("sections").orEmpty().asSequence()
        }
        .filterIsInstance<JsonObject>()
        .mapNotNull { it.objectAt("dismissableDialogContentSectionRenderer") }
        .firstOrNull { section ->
            section.objectAt("title")?.arrayAt("runs").orEmpty().filterIsInstance<JsonObject>()
                .any { it.textAt("text")?.artistCreditKey() in performerHeadings }
        } ?: return emptyList()
    return mergeSongCredits(performers.objectAt("subtitle")?.arrayAt("runs").orEmpty()
        .filterIsInstance<JsonObject>()
        .mapNotNull { run ->
            val name = run.textAt("text") ?: return@mapNotNull null
            val endpoint = run.objectAt("navigationEndpoint")?.objectAt("browseEndpoint")
            val pageType = endpoint?.objectAt("browseEndpointContextSupportedConfigs")
                ?.objectAt("browseEndpointContextMusicConfig")?.textAt("pageType")
            val id = endpoint?.textAt("browseId")
                ?.takeIf { pageType == MUSIC_PAGE_TYPE_ARTIST && it.isYouTubeArtistProfileId() }
            Artist(name, id)
        }, emptyList())
}

private fun JsonObject.objectAt(key: String): JsonObject? = this[key] as? JsonObject
private fun JsonObject.arrayAt(key: String): List<kotlinx.serialization.json.JsonElement> = (this[key] as? JsonArray).orEmpty()
private fun JsonObject.textAt(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
