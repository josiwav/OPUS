package com.mochyy.mochymusic.ui

import androidx.compose.runtime.mutableStateOf
import app.podium.opusAlbumPlaybackId
import app.podium.player.api.CollectionPlaybackId
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.SongPlayback
import com.mochyy.mochymusic.ui.component.scrollFraction
import com.mochyy.mochymusic.ui.player.models.QueueItemData
import com.mochyy.mochymusic.ui.player.models.QueueState
import com.mochyy.mochymusic.ui.screens.search.resultSectionLabel
import com.mochyy.mochymusic.ui.screens.search.topResultActive
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.ReleaseKind
import com.music.innertube.models.SongItem
import org.junit.Assert.*
import org.junit.Test

class RoundFourTest {
    private val track = QueueItemData(1, "recording", "Title", "Artist", null)
    private val queue = QueueState(items = listOf(track), currentIndex = 0)
    private val song = SongItem("recording", "Songs", emptyList(), thumbnail = "")

    @Test fun indicatorMovesWithinRowsAndOnlyReachesTheEndWhenTheListDoes() {
        assertEquals(0f, scrollFraction(0, 0, false, false), 0f)
        for (travel in listOf(80, 4096, 500000)) {
            assertEquals(0f, scrollFraction(0, travel, false, true), 0f)
            assertEquals(0.5f, scrollFraction(travel / 2, travel, true, true), 0f)
            assertTrue(scrollFraction(travel + 10, travel, true, true) < 1f)
            assertEquals(1f, scrollFraction(travel, travel, true, false), 0f)
        }
        assertTrue(scrollFraction(50, 500, true, true) < scrollFraction(50, 100, true, true))
    }

    @Test fun localizesHeadingsOnly() {
        assertEquals(R.string.filter_songs, resultSectionLabel("Songs", listOf(song)))
        assertEquals(R.string.filter_songs, resultSectionLabel("Canciones", listOf(song)))
        assertEquals(R.string.filter_artists, resultSectionLabel("Artists", emptyList()))
        assertEquals(R.string.filter_featured_playlists, resultSectionLabel("Featured playlists", emptyList()))
        assertEquals("Songs", song.title)
    }

    @Test fun recordingRemainsActiveWhilePausedButNotOnAnotherEditionWithTheSameTitle() {
        val ids = mutableStateOf(setOf("recording", "verified-copy"))
        val playing = mutableStateOf(true)
        val playback = SongPlayback(ids, playing)
        assertTrue(playback.active(song.id) && playback.active("verified-copy"))
        assertFalse(playback.active("live"))
        assertTrue(topResultActive(song, ids.value, queue, false))
        playing.value = false
        assertTrue(playback.active(song.id) && !playback.isPlaying)
        playing.value = true
        assertTrue(playback.isPlaying)
        ids.value = setOf("live")
        assertFalse(playback.active(song.id))
        assertFalse(topResultActive(song, ids.value, queue, false))
        assertTrue(topResultActive(song.copy(id = "live"), ids.value, queue, false))
        assertFalse(topResultActive(song.copy(id = "live"), ids.value, queue, true))
    }

    @Test fun releaseTransportRequiresMatchingContextNotJustTheCurrentRecording() {
        for (kind in listOf(ReleaseKind.ALBUM, ReleaseKind.EP)) {
            val album = AlbumItem(browseId = "edition", playlistId = "tracks", id = "result",
                title = "Release", artists = emptyList(), thumbnail = "", releaseKind = kind)
            val current = queue.copy(collectionId = opusAlbumPlaybackId("edition"))
            fun active(q: QueueState) = topResultActive(album, setOf("recording"), q, false)
            assertTrue(active(current))
            assertFalse(active(queue))
            assertFalse(active(current.copy(collectionId = opusAlbumPlaybackId("other"))))
            assertFalse(active(current.copy(items = listOf(track.copy(isManual = true)))))
            assertFalse(active(current.copy(items = listOf(track.copy(isAutoplay = true)))))
            assertFalse(active(current.copy(currentIndex = -1)))
            assertFalse(topResultActive(album, emptySet(), current, true))
        }
    }

    @Test fun playlistTransportRecognizesItsQueueAcrossTrackChanges() {
        val playlist = PlaylistItem(id = "list", title = "Mix", author = null, songCountText = null,
            thumbnail = null, playEndpoint = null, shuffleEndpoint = null, radioEndpoint = null)
        val current = queue.copy(collectionId = CollectionPlaybackId.of("online-playlist", "list"),
            items = listOf(track, track.copy(uid = 2, mediaId = "another")))
        assertTrue(topResultActive(playlist, emptySet(), current, false))
        assertTrue(topResultActive(playlist, emptySet(), current.copy(currentIndex = 1), false))
        assertFalse(topResultActive(playlist, emptySet(), current.copy(collectionId = opusAlbumPlaybackId("list")), false))
    }
}
