package com.mochyy.mochymusic.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.player.VideoTrackMatcher
import com.mochyy.mochymusic.ui.player.headingInk
import com.mochyy.mochymusic.ui.player.immersiveInfoLift
import com.mochyy.mochymusic.ui.screens.playlist.headingsBeforeThirdTrack
import com.music.innertube.models.Artist
import com.music.innertube.models.SongItem
import com.music.innertube.pages.AlbumPage
import com.music.innertube.pages.pairedVideoId
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class Ia5Round04Test {
    @Test fun headingChoosesFourIndependentContrasts() {
        val pixels = IntArray(64 * 12) { i ->
            if (i % 64 < 10 || (i % 64 < 50 && i / 64 >= 6)) -1 else 0xff000000.toInt()
        }
        val ink = headingInk(pixels)
        assertEquals(Color.Black, ink.back)
        assertEquals(Color.White, ink.title)
        assertEquals(Color.Black, ink.origin)
        assertEquals(Color.White, ink.video)
        pixels.fill(0xff767676.toInt())
        assertEquals(ink, headingInk(pixels, ink))
        pixels.fill(-1)
        assertEquals(Color.Black, headingInk(pixels, ink).video)
    }

    @Test fun reservesOnlyTheVisibleLyricAndItsSpacing() {
        for (height in listOf(18.dp, 24.dp, 36.dp, 52.dp)) {
            assertEquals(0.dp, immersiveInfoLift(height, present = false, playing = true))
            assertEquals(0.dp, immersiveInfoLift(height, present = true, playing = false))
            assertEquals(height + 8.dp, immersiveInfoLift(height, present = true, playing = true))
        }
    }

    @Test fun reserveOnlySectionsBeforeThirdRow() {
        assertEquals(0, emptyList<Boolean>().headingsBeforeThirdTrack { it })
        assertEquals(3, listOf(true, false, true, false, true, false, true).headingsBeforeThirdTrack { it })
        assertEquals(1, listOf(true, false).headingsBeforeThirdTrack { it })
    }

    private fun song(id: String, title: String = "Test") =
        SongItem(id, title, listOf(Artist("Example", "UCedvOgsKFzcK3hA5taf3KoQ")), thumbnail = "art", duration = 180)

    @Test fun neverReplaceEditionWithTruncatedPlaylistOrBorrowFromAnotherTrack() {
        val original = listOf(song("a"), song("b"))
        assertSame(original, AlbumPage.selectSongs(original, null))
        assertSame(original, AlbumPage.selectSongs(original, listOf(song("c"))))
        val backing = listOf(song("c").copy(artists = emptyList()), song("b").copy(artists = emptyList()))
        val selected = AlbumPage.selectSongs(original, backing)
        assertEquals(listOf("c", "b"), selected.map { it.id })
        assertTrue(selected.first().artists.isEmpty())
        assertEquals(original.last().artists, selected.last().artists)
    }

    @Test fun explicitPairInEitherDirectionAndNoGuessedNeighbours() {
        fun row(id: String, type: String) = """{"playlistPanelVideoRenderer":{"videoId":"$id",
            "navigationEndpoint":{"watchEndpoint":{"watchEndpointMusicSupportedConfigs":{
            "watchEndpointMusicConfig":{"musicVideoType":"MUSIC_VIDEO_TYPE_$type"}}}}}}"""
        fun page(first: String, second: String) = Json.parseToJsonElement(
            """[{"playlistPanelVideoWrapperRenderer":{"primaryRenderer":$first,
                "counterpart":[{"counterpartRenderer":$second}]}},${row("other", "OMV")}]""",
        )
        val audio = row("audio", "ATV")
        val video = row("video", "OMV")
        assertEquals("video", pairedVideoId(page(audio, video), "audio"))
        assertEquals("video", pairedVideoId(page(video, audio), "audio"))
        assertNull(pairedVideoId(page(video, audio), "video"))
        assertNull(pairedVideoId(page(audio, video), "other"))
        assertNull(pairedVideoId(page(audio, row("other", "ATV")), "audio"))
    }

    @Test fun filterAlternateVersionsBeforeRanking() {
        val target = VideoTrackMatcher.Target("Test", "Example", 180)
        val live = song("b", "Test (Live)")
        val exact = song("a")
        assertNull(VideoTrackMatcher.best(listOf(live), target))
        assertEquals(exact, VideoTrackMatcher.best(listOf(live, exact), target))
        assertTrue(VideoTrackMatcher.queries(target).size >= 2)
    }

    @Test fun wrappedQueueWithoutArtworkKeepsTheRecording() {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        val page = """{"playlistPanelVideoWrapperRenderer":{"primaryRenderer":{
            "playlistPanelVideoRenderer":{"videoId":"track","title":{"runs":[{"text":"Title"}]},
            "navigationEndpoint":{"watchEndpoint":{"videoId":"track"}}}}}}"""
        val row = json.decodeFromString<com.music.innertube.models.PlaylistPanelRenderer.Content>(page)
        val track = com.music.innertube.pages.NextPage.fromPlaylistPanelVideoRenderer(requireNotNull(row.primaryVideo))
        assertEquals("track", track?.id)
        assertEquals("", track?.thumbnail)
    }

    @Test fun recordingWithoutPlaylistDataPreservesProfilesAndRejectsCounts() {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        val id = "UCedvOgsKFzcK3hA5taf3KoQ"
        val raw = """{"overlay":{"musicItemThumbnailOverlayRenderer":{"content":{
            "musicPlayButtonRenderer":{"playNavigationEndpoint":{"watchEndpoint":{"videoId":"track"}}}}}},
            "flexColumns":[
              {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Part "},{"text":"II"}]}}},
              {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"12M plays"}]}}},
              {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Artist",
                "navigationEndpoint":{"browseEndpoint":{"browseId":"$id"}}}]}}}
            ],"fixedColumns":[{"musicResponsiveListItemFixedColumnRenderer":{"text":{"runs":[{"text":"3:10"}]}}}]}"""
        val renderer = json.decodeFromString<com.music.innertube.models.MusicResponsiveListItemRenderer>(raw)
        val track = requireNotNull(AlbumPage.getSong(renderer))
        assertEquals("track", track.id)
        assertEquals("Part II", track.title)
        assertEquals(190, track.duration)
        assertEquals(listOf(Artist("Artist", id)), track.artists)
        assertNull(track.album)
        val missing = renderer.copy(flexColumns = renderer.flexColumns.take(2))
        assertTrue(requireNotNull(AlbumPage.getSong(missing)).artists.isEmpty())
        assertNull(AlbumPage.getSong(missing.copy(overlay = null)))
    }
}
