package com.mochyy.mochymusic.playback

import com.mochyy.mochymusic.db.entities.AlbumEntity
import com.mochyy.mochymusic.models.confirmedAlbumRecordingAliases
import com.mochyy.mochymusic.models.preferredRecordingRelease
import com.music.innertube.models.Album
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.Artist
import com.music.innertube.models.ReleaseKind
import com.music.innertube.models.SongItem
import com.music.innertube.pages.AlbumPage
import com.music.innertube.pages.preferredRecordingCredits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Opus141RevisionTest {
    private val lead = Artist("Álvaro Díaz", "UCoHRmfxqEHTHoNTddLS3ErQ")
    private val guest = Artist("Tainy", "UCeN6GRz4bN054slorYxms0w")

    @Test
    fun performerDialogKeepsOrderAndRecoversKnownLinks() {
        assertEquals(listOf(guest, lead), preferredRecordingCredits(
            "Current0001", listOf(lead), listOf(lead, guest),
            listOf(guest.copy(id = null), lead.copy(id = null)),
        ))
    }

    @Test
    fun nameAloneDoesNotLinkAnAmbiguousPerformer() {
        val unlinked = Artist(lead.name, null)
        val other = guest.copy(name = lead.name)
        assertEquals(listOf(unlinked), preferredRecordingCredits(
            "Current0001", listOf(lead, other), emptyList(), listOf(unlinked),
        ))
    }

    @Test
    fun releaseSelectionPreservesActualContextAndRefusesAmbiguousAlbumArt() {
        val single = release("single", ReleaseKind.SINGLE)
        val album = release("album", ReleaseKind.ALBUM)
        val ep = release("ep", ReleaseKind.EP)
        assertEquals(album, preferredRecordingRelease(single.id, listOf(single, album)))
        assertEquals(ep, preferredRecordingRelease(ep.id, listOf(single, album, ep)))
        assertNull(preferredRecordingRelease(null, listOf(album, ep)))
        assertEquals(single, preferredRecordingRelease(single.id, listOf(single, album, ep)))
    }

    @Test
    fun cataloguePlayEndpointProvesAnAliasWithoutDependingOnOtherAlbumSlots() {
        val release = AlbumItem("MPRE-example", "OLAK-example", title = "Example", artists = listOf(lead), thumbnail = "")
        val row = SongItem("Release0001", "Recording", listOf(lead), Album("Example", release.browseId),
            duration = 180, explicit = true, thumbnail = "", catalogueAudioId = "Audio000001")
        val audio = row.copy(id = "Audio000001", musicVideoType = "MUSIC_VIDEO_TYPE_ATV", catalogueAudioId = null)
        val page = AlbumPage(release, listOf(row), emptyList())
        val unrelated = audio.copy(id = "Another0001")
        assertEquals(mapOf(row.id to audio.id), confirmedAlbumRecordingAliases(page, listOf(unrelated, audio)))
        assertEquals(emptyMap<String, String>(), confirmedAlbumRecordingAliases(page, listOf(unrelated, audio.copy(explicit = false))))
    }

    private fun release(id: String, kind: ReleaseKind) =
        AlbumEntity(id = id, title = id, songCount = 1, duration = 180, releaseKind = kind.name)
}
