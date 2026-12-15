// Queue.kt

package com.mochyy.mochymusic.playback.queues

import androidx.media3.common.MediaItem
import app.podium.player.api.CollectionPlaybackId
import com.mochyy.mochymusic.extensions.metadata
import com.mochyy.mochymusic.models.MediaMetadata

interface Queue {
    val preloadItem: MediaMetadata?
    val collectionId: CollectionPlaybackId? get() = null
    val finiteCollection: Boolean get() = collectionId != null
    /** Legacy lists without known provenance display their complete size. */
    val progressivePosition: Boolean get() = true

    /** Explicit collection play selection, independent of the keep-shuffle-between-queues preference. */
    val initialShuffle: Boolean? get() = null

    // the song this queue starts on, when that's known before it's read, so a pick can fetch it while the old song still plays
    val firstSongId: String? get() = preloadItem?.id

    // its next pages are youtube's picks after what you chose (an album's radio), so they only play with autoplay on
    val continuesAsRadio: Boolean get() = false

    // a song's own radio, picked on its own: it keeps finding more like it whatever the autoplay switch, which is for what follows a playlist or an album
    val isSongRadio: Boolean get() = false

    suspend fun getInitialStatus(): Status

    fun hasNextPage(): Boolean

    suspend fun nextPage(): List<MediaItem>

    data class Status(
        val title: String?,
        val items: List<MediaItem>,
        val mediaItemIndex: Int,
        val position: Long = 0L,
    ) {
        fun filterExplicit(enabled: Boolean = true) =
            if (enabled) {
                copy(
                    items = items.filterExplicit(),
                )
            } else {
                this
            }

        fun filterVideoSongs(disableVideos: Boolean = false) =
            if (disableVideos) {
                copy(
                    items = items.filterVideoSongs(true),
                )
            } else {
                this
            }
    }
}

fun List<MediaItem>.filterExplicit(enabled: Boolean = true) =
    if (enabled) {
        filterNot {
            it.metadata?.explicit == true
        }
    } else {
        this
    }

fun List<MediaItem>.filterVideoSongs(disableVideos: Boolean = false) =
    if (disableVideos) {
        filterNot { it.metadata?.isVideoSong == true }
    } else {
        this
    }
