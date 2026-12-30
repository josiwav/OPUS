package com.music.innertube.pages

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// Adapted from TeamBitChord/BitChord 7709344 InnertubeParser.parseVersionPair (GPL-3.0).
// A neighbouring queue entry is not evidence. Require both IDs in the same explicit pair.
fun pairedVideoId(root: JsonElement, recordingId: String): String? {
    fun JsonElement?.child(key: String) = (this as? JsonObject)?.get(key)
    fun JsonElement.id() = (child("videoId") as? JsonPrimitive)?.content
    fun JsonElement.video(): String? {
        val type = child("navigationEndpoint").child("watchEndpoint").child("watchEndpointMusicSupportedConfigs")
            .child("watchEndpointMusicConfig").child("musicVideoType") as? JsonPrimitive
        return id()?.takeIf { it.isNotBlank() && it != recordingId && type?.content != "MUSIC_VIDEO_TYPE_ATV" }
    }
    fun visit(node: JsonElement): String? {
        val wrapped = node.child("playlistPanelVideoWrapperRenderer")
        val primary = wrapped.child("primaryRenderer").child("playlistPanelVideoRenderer")
        if (primary != null) {
            val others = (wrapped.child("counterpart") as? JsonArray).orEmpty()
                .mapNotNull { it.child("counterpartRenderer").child("playlistPanelVideoRenderer") }
            if (primary.id() == recordingId) return others.firstNotNullOfOrNull { it.video() }
            if (others.any { it.id() == recordingId }) return primary.video()
        }
        return when (node) {
            is JsonObject -> node.values.firstNotNullOfOrNull(::visit)
            is JsonArray -> node.firstNotNullOfOrNull(::visit)
            else -> null
        }
    }
    return visit(root)
}
