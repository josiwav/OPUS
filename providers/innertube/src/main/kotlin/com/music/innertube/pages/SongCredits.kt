package com.music.innertube.pages

import com.music.innertube.models.Artist
import com.music.innertube.models.Run
import com.music.innertube.models.looksLikeTimestamp
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Only split at the provider's run boundaries; an artist name may itself contain punctuation. */
internal fun songCredits(segments: List<List<Run>>, defaultSegment: Int? = 0): List<Artist> {
    val linked = segments.filter { segment -> segment.any { it.artistId() != null } }
    val creditRuns = if (linked.isEmpty()) segments.getOrNull(defaultSegment ?: -1).orEmpty() else linked.flatten()
    return mergeSongCredits(creditRuns.mapNotNull { run ->
        val name = run.text.trim()
        val artistId = run.artistId()
        when {
            name.isEmpty() || name.looksLikeTimestamp() -> null
            artistId != null -> Artist(name = name, id = artistId)
            run.navigationEndpoint != null || name in ArtistSeparators -> null
            else -> Artist(name = name, id = null)
        }
    }, emptyList())
}

// Prefer the primary source's order. An unlinked spelling can acquire an ID, but two explicit
// and different IDs are distinct credits even if the names match.
fun mergeSongCredits(primary: List<Artist>, additional: List<Artist>): List<Artist> {
    val result = mutableListOf<Artist>()
    val credits = primary + additional
    val idsByName = credits.groupBy { it.name.trim().lowercase() }
        .mapValues { (_, entries) -> entries.mapNotNull { it.id?.takeIf(String::isNotBlank) }.distinct() }
    for (credit in credits) {
        val name = credit.name.trim()
        if (name.isEmpty()) continue
        val id = credit.id?.takeIf(String::isNotBlank) ?: idsByName[name.lowercase()]?.singleOrNull()
        if (id == null && (idsByName[name.lowercase()]?.size ?: 0) > 1) continue
        if (result.none { existing -> if (id != null) id == existing.id else existing.id == null && name.equals(existing.name, true) }) {
            result += Artist(name = name, id = id)
        }
    }
    return result
}

private fun Run.artistId(): String? = navigationEndpoint?.browseEndpoint?.let { endpoint ->
    endpoint.browseId.takeIf { id -> endpoint.isArtistEndpoint || (id.startsWith("UC") && !endpoint.isAlbumEndpoint && !endpoint.isPlaylistEndpoint) }
}

private val ArtistSeparators = setOf(",", "&", "and", "•", "·", "feat.", "ft.", "/", "、", "，", "x")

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
            val name = run.textAt("text")?.trim()?.takeIf { it.isNotEmpty() && it !in ArtistSeparators }
                ?: return@mapNotNull null
            val id = run.objectAt("navigationEndpoint")?.objectAt("browseEndpoint")?.textAt("browseId")
                ?.takeIf { it.startsWith("UC") }
            Artist(name, id)
        }, emptyList())
}

private fun JsonObject.objectAt(key: String): JsonObject? = this[key] as? JsonObject
private fun JsonObject.arrayAt(key: String): List<kotlinx.serialization.json.JsonElement> = (this[key] as? JsonArray).orEmpty()
private fun JsonObject.textAt(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
