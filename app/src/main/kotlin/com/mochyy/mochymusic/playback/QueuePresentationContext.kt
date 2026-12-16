package com.mochyy.mochymusic.playback

import android.os.Bundle
import androidx.media3.common.MediaItem
import app.podium.player.api.CollectionPlaybackId

private const val QueueGenerationExtra = "opus.queuePresentationGeneration"

/** Marks the Media3 timeline actually installed by OPUS, including entries added later. */
internal data class QueuePresentationContext(
    val generation: Long,
    val collectionId: CollectionPlaybackId?,
    val finiteCollection: Boolean = collectionId != null,
) {
    fun mark(items: List<MediaItem>): List<MediaItem> = items.map { item ->
        val extras = Bundle(item.mediaMetadata.extras ?: Bundle()).apply {
            putLong(QueueGenerationExtra, generation)
        }
        item.buildUpon().setMediaMetadata(item.mediaMetadata.buildUpon().setExtras(extras).build()).build()
    }

    fun contains(item: MediaItem): Boolean =
        item.queuePresentationGeneration == generation
}

internal val MediaItem.queuePresentationGeneration: Long?
    get() = mediaMetadata.extras?.getLong(QueueGenerationExtra)?.takeIf { it > 0 }
