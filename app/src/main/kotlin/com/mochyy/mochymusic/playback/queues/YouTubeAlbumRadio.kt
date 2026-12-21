// YouTubeAlbumRadio.kt

package com.mochyy.mochymusic.playback.queues

import androidx.media3.common.MediaItem
import app.podium.player.api.CollectionPlaybackId
import app.podium.opusAlbumPlaybackId
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.WatchEndpoint
import com.mochyy.mochymusic.extensions.toMediaItem
import com.mochyy.mochymusic.extensions.toEditionMediaItem
import com.mochyy.mochymusic.models.MediaMetadata
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.withContext

class YouTubeAlbumRadio(
    private val edition: AlbumItem,
) : Queue {
    override val collectionId: CollectionPlaybackId = opusAlbumPlaybackId(edition.browseId)
    override val preloadItem: MediaMetadata? = null
    override val continuesAsRadio = true

    private var playlistId = edition.playlistId
    private val endpoint: WatchEndpoint
        get() = WatchEndpoint(
            playlistId = playlistId
        )

    private var albumSongIds = emptySet<String>()
    private var continuation: String? = null
    private var firstTimeLoaded: Boolean = false

    override suspend fun getInitialStatus(): Queue.Status = withContext(IO) {
        val album = YouTube.album(edition.browseId).getOrThrow()
        check(album.songs.isNotEmpty()) { "Album tracks are unavailable" }
        playlistId = album.album.playlistId
        albumSongIds = album.songs.mapTo(HashSet()) { it.id }
        Queue.Status(
            title = album.album.title,
            items = album.songs.map { it.toEditionMediaItem(album.album) },
            mediaItemIndex = 0
        )
    }

    override fun hasNextPage(): Boolean = !firstTimeLoaded || continuation != null

    override suspend fun nextPage(): List<MediaItem> = withContext(IO) {
        val nextResult = YouTube.next(endpoint, continuation).getOrThrow()
        continuation = nextResult.continuation
        if (!firstTimeLoaded) {
            firstTimeLoaded = true
            nextResult.items.filterNot { it.id in albumSongIds }.map { it.toMediaItem() }
        } else {
            nextResult.items.map { it.toMediaItem() }
        }
    }
}
