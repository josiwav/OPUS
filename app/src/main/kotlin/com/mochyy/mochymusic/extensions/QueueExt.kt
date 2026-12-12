// QueueExt.kt

package com.mochyy.mochymusic.extensions

import app.podium.player.api.CollectionPlaybackId
import com.mochyy.mochymusic.models.MediaMetadata
import com.mochyy.mochymusic.models.PersistQueue
import com.mochyy.mochymusic.models.QueueData
import com.mochyy.mochymusic.models.QueueType
import com.mochyy.mochymusic.playback.queues.ListQueue
import com.mochyy.mochymusic.playback.queues.LocalAlbumRadio
import com.mochyy.mochymusic.playback.queues.Queue
import com.mochyy.mochymusic.playback.queues.YouTubeAlbumRadio
import com.mochyy.mochymusic.playback.queues.YouTubeQueue

fun Queue.toPersistQueue(
    title: String?,
    items: List<MediaMetadata>,
    mediaItemIndex: Int,
    position: Long,
    activeCollectionId: CollectionPlaybackId? = collectionId,
): PersistQueue {
    // Reuse the serialized album slot. Older readers already restore this type as a plain list.
    if (activeCollectionId?.isKind("local-album") == true) {
        return PersistQueue(title, items, mediaItemIndex, position, QueueType.LOCAL_ALBUM_RADIO,
            QueueData.LocalAlbumRadioData(albumId = activeCollectionId.value))
    }

    return when (this) {
        is ListQueue -> PersistQueue(
            title = title,
            items = items,
            mediaItemIndex = mediaItemIndex,
            position = position,
            queueType = QueueType.LIST,
            queueData = QueueData.LikedCollection.takeIf { likedCollection },
        )
        is YouTubeQueue -> {

            val endpoint = "youtube_queue"
            PersistQueue(
                title = title,
                items = items,
                mediaItemIndex = mediaItemIndex,
                position = position,
                queueType = QueueType.YOUTUBE,
                queueData = QueueData.YouTubeData(endpoint = endpoint)
            )
        }
        is YouTubeAlbumRadio -> {

            PersistQueue(
                title = title,
                items = items,
                mediaItemIndex = mediaItemIndex,
                position = position,
                queueType = QueueType.YOUTUBE_ALBUM_RADIO,
                queueData = QueueData.YouTubeAlbumRadioData(
                    playlistId = "youtube_album_radio"
                )
            )
        }
        is LocalAlbumRadio -> {

            PersistQueue(
                title = title,
                items = items,
                mediaItemIndex = mediaItemIndex,
                position = position,
                queueType = QueueType.LOCAL_ALBUM_RADIO,
                queueData = QueueData.LocalAlbumRadioData(
                    albumId = "local_album_radio",
                    startIndex = 0
                )
            )
        }
        else -> PersistQueue(
            title = title,
            items = items,
            mediaItemIndex = mediaItemIndex,
            position = position,
            queueType = QueueType.LIST
        )
    }
}

internal fun QueueData?.savedAlbumId(): CollectionPlaybackId? =
    (this as? QueueData.LocalAlbumRadioData)?.albumId?.let(::CollectionPlaybackId)
        ?.takeIf { it.isKind("local-album") }

fun PersistQueue.toQueue(): Queue {
    val albumId = queueData.savedAlbumId()
    val liked = queueType is QueueType.LIST && queueData is QueueData.LikedCollection
    return ListQueue(
        title = title,
        items = items.map { it.toMediaItem() },
        startIndex = mediaItemIndex,
        position = position,
        likedCollection = liked,
        collectionId = albumId,
        progressivePosition = liked || queueType !is QueueType.LIST || albumId != null,
    )
}
