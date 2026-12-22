package com.mochyy.mochymusic.playback

import com.mochyy.mochymusic.models.confirmedAlbumRecordingAliases
import com.music.innertube.models.Album
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.Artist
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_ATV
import com.music.innertube.pages.AlbumPage
import com.music.innertube.pages.preferredRecordingCredits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Opus141RecordingTest {
    private val release = AlbumItem("MPRE-fixture", "OLAK5uy_fixture", title = "DATA", artists = null, thumbnail = "")
    private val lead = Artist("Tainy", "UCeN6GRz4bN054slorYxms0w")
    private val collaborator = Artist("Álvaro Díaz", "UCoHRmfxqEHTHoNTddLS3ErQ")
    private val row = SongItem(
        id = "RawAlbum001",
        title = "Prueba",
        artists = listOf(lead, collaborator),
        album = Album(release.title, release.browseId),
        duration = 143,
        musicVideoType = MUSIC_VIDEO_TYPE_ATV,
        thumbnail = "",
        explicit = true,
    )
    private val canonical = row.copy(id = "AudioRow001")
    private val page = AlbumPage(release, listOf(row), emptyList())

    @Test
    fun twoReferencesForTheDeclaredAlbumSlotShareLibraryIdentity() {
        assertEquals(mapOf(row.id to canonical.id), confirmedAlbumRecordingAliases(page, listOf(canonical)))
    }

    @Test
    fun matchingTitleDoesNotUnifyDifferentAudioOrAnUnverifiedEdition() {
        assertTrue(confirmedAlbumRecordingAliases(page, listOf(canonical.copy(duration = 144))).isEmpty())
        assertTrue(confirmedAlbumRecordingAliases(page, listOf(canonical.copy(explicit = false))).isEmpty())
        assertTrue(
            confirmedAlbumRecordingAliases(page, listOf(canonical.copy(album = Album("Another edition", "MPRE-other"))))
                .isEmpty(),
        )
        val fanUpload = page.copy(songs = listOf(row.copy(musicVideoType = "MUSIC_VIDEO_TYPE_UGC")))
        assertTrue(confirmedAlbumRecordingAliases(fanUpload, listOf(canonical)).isEmpty())
    }

    @Test
    fun officialPerformerOrderWinsOverAbbreviatedOrDuplicatedBylines() {
        val credits = preferredRecordingCredits(
            row.id,
            listOf(lead, lead),
            listOf(lead),
            listOf(collaborator, lead, collaborator),
        )
        assertEquals(listOf(collaborator, lead), credits)
    }
}
