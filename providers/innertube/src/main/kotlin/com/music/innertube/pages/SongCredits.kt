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
    (isArtistEndpoint && it.isYouTubeArtistProfileId()) ||
        (browseEndpointContextSupportedConfigs?.browseEndpointContextMusicConfig?.pageType == MUSIC_PAGE_TYPE_LIBRARY_ARTIST &&
            it.isPrivateLibraryArtistId())
}

// Prefer the primary source's order. An unlinked spelling can acquire an ID, but two explicit
// and different IDs are distinct credits even if the names match.
fun mergeSongCredits(primary: List<Artist>, additional: List<Artist>): List<Artist> {
    val result = mutableListOf<Artist>()
    val credits = (primary + additional).mapNotNull { credit ->
        val id = credit.id?.takeIf { it.isYouTubeArtistProfileId() || it.isPrivateLibraryArtistId() }
        val name = credit.name.cleanCreditName()
        if (name.isBlank() || name.looksLikeTimestamp() || (id == null && name.artistCreditKey() in artistSeparators)) null
        else Artist(name, id)
    }
    val idsByName = credits.groupBy { it.name.artistCreditKey() }
        .mapValues { (_, entries) -> entries.mapNotNull { it.id }.distinct() }
    val added = HashSet<String>()
    for (credit in credits) {
        val nameKey = credit.name.artistCreditKey()
        val ids = idsByName.getValue(nameKey)
        if (credit.id == null && ids.size > 1) continue
        val id = credit.id ?: ids.singleOrNull()
        if (added.add(id?.let { "id:$it" } ?: "name:$nameKey")) result += credit.copy(id = id)
    }
    return result
}

private val artistProfileId = Regex("UC[A-Za-z0-9_-]{22}")
private val artistSeparators = setOf(",", "&", "+", "and", "y", "e", "•", "·", "feat", "feat.", "ft", "ft.", "/", "、", "，", "x")
private val creditSpaces = Regex("[\\s\\p{Z}]+")
private val creditFormatting = Regex("[\\u200B\\u200E\\u200F\\u202A-\\u202E\\u2060\\u2066-\\u2069\\uFEFF]")

fun String.isYouTubeArtistProfileId(): Boolean = artistProfileId.matches(this)

private fun String.isPrivateLibraryArtistId() = startsWith("FEmusic_library_privately_owned_artist")

fun String.artistCreditKey(): String = cleanCreditName().lowercase(Locale.ROOT)

private fun String.cleanCreditName(): String =
    Normalizer.normalize(this, Normalizer.Form.NFC).replace(creditFormatting, "").replace(creditSpaces, " ").trim()

/** A separate provider dialog lists performers even when the row's byline is abbreviated. */
internal fun performerCreditsFromDialog(response: JsonObject): List<Artist> {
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
                .any { it.textAt("text")?.trim()?.equals("Performed by", ignoreCase = true) == true }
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
