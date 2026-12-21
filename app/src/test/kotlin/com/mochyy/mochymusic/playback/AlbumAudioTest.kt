package com.mochyy.mochymusic.playback

import com.music.innertube.models.Album
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.Artist
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_ATV
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumAudioTest {
    private val release = AlbumItem("MPRE-album", "OLAK-release", title = "DATA", artists = null, thumbnail = "")
    private val listedVideo = SongItem(
        id = "catalogue-video",
        title = "obstáculo",
        artists = listOf(Artist("Tainy", "artist-Tainy"), Artist("Myke Towers", "artist-Myke")),
        album = Album(release.title, release.browseId),
        duration = 136,
        musicVideoType = "MUSIC_VIDEO_TYPE_OMV",
        thumbnail = "",
    )
    private val secondTrack = listedVideo.copy(id = "other-track", title = "PASIEMPRE", duration = 357, musicVideoType = MUSIC_VIDEO_TYPE_ATV)
    private val canonicalAudio = listedVideo.copy(id = "album-audio", musicVideoType = MUSIC_VIDEO_TYPE_ATV)

    @Test
    fun canonicalListCanIdentifyAnotherAudioIdForTheSameAlbumSlot() {
        assertEquals(
            mapOf(listedVideo.id to canonicalAudio.id, secondTrack.id to secondTrack.id),
            canonicalAlbumAudio(release, listOf(listedVideo, secondTrack), listOf(canonicalAudio, secondTrack)),
        )
    }

    @Test
    fun differentEditionOrUnverifiedVideoCannotSubstituteForAlbumAudio() {
        val single = canonicalAudio.copy(album = Album("obstáculo", "MPRE-single"))
        assertTrue(canonicalAlbumAudio(release, listOf(listedVideo), listOf(single)).isEmpty())
        assertTrue(canonicalAlbumAudio(release, listOf(listedVideo), listOf(listedVideo)).isEmpty())
        assertTrue(canonicalAlbumAudio(release, listOf(listedVideo), listOf(canonicalAudio.copy(musicVideoType = null))).isEmpty())
    }

    @Test
    fun missingReorderedOrMismatchedSlotsDoNotProvideRecordingIdentity() {
        val edition = listOf(listedVideo, secondTrack)
        assertTrue(canonicalAlbumAudio(release, edition, listOf(canonicalAudio)).isEmpty())
        assertTrue(canonicalAlbumAudio(release, edition, listOf(secondTrack, canonicalAudio)).isEmpty())
        val liveRecording = canonicalAudio.copy(duration = 163)
        assertTrue(canonicalAlbumAudio(release, edition, listOf(liveRecording, secondTrack)).isEmpty())
        val cover = canonicalAudio.copy(artists = listOf(Artist("Tainy", "other-artist-id")))
        assertTrue(canonicalAlbumAudio(release, edition, listOf(cover, secondTrack)).isEmpty())
    }

    @Test
    fun albumCacheSeparatesEditionsAndRetainsLegacyRequests() {
        val albumKey = albumAudioCacheKey(listedVideo.id, release.browseId)
        assertNotEquals(albumKey, albumAudioCacheKey(listedVideo.id, "MPRE-single"))
        assertEquals(AlbumAudioRequest(listedVideo.id, release.browseId), AlbumAudioRequest.fromCacheKey(albumKey))
        assertEquals(AlbumAudioRequest(listedVideo.id, null), AlbumAudioRequest.fromCacheKey(albumAudioCacheKey(listedVideo.id)))
        assertEquals(null, AlbumAudioRequest.fromCacheKey(listedVideo.id))
    }
}
