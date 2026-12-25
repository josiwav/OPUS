package com.mochyy.mochymusic.ui.screens.search

import app.podium.opusAlbumPlaybackId
import app.podium.player.api.CollectionPlaybackId
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.ReleaseKind
import com.music.innertube.models.SongItem
import org.junit.Assert.assertEquals
import org.junit.Test

class TopResultQueueTest {
    @Test fun songPreloadsTheSelectedRecording() {
        val song = SongItem("recording", "Track", emptyList(), thumbnail = "")
        assertEquals(song.id, topResultQueue(song)?.preloadItem?.id)
    }

    @Test fun albumUsesItsBrowseId() = checkRelease(ReleaseKind.ALBUM)

    @Test fun epUsesItsBrowseId() = checkRelease(ReleaseKind.EP)

    private fun checkRelease(kind: ReleaseKind) {
        val release = AlbumItem(
            browseId = "edition", playlistId = "tracks", id = "search-result",
            title = "Release", artists = emptyList(), thumbnail = "", releaseKind = kind,
        )
        assertEquals(opusAlbumPlaybackId(release.browseId), topResultQueue(release)?.collectionId)
    }

    @Test fun playlistNeedsNoWatchEndpoint() {
        val playlist = PlaylistItem(
            id = "list", title = "Mix", author = null, songCountText = null, thumbnail = null,
            playEndpoint = null, shuffleEndpoint = null, radioEndpoint = null,
        )
        assertEquals(CollectionPlaybackId.of("online-playlist", playlist.id), topResultQueue(playlist)?.collectionId)
    }
}
