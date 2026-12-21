package com.mochyy.mochymusic.playback

import com.music.innertube.models.Artist
import org.junit.Assert.assertEquals
import org.junit.Test

class SavedQueueCreditsTest {
    @Test
    fun restoredQueueUsesRecordingCreditsWithoutChangingPlaybackOrEdits() {
        val leadId = "UCoHRmfxqEHTHoNTddLS3ErQ"
        val collaborator = SavedQueueTrack.SavedArtist("UCeN6GRz4bN054slorYxms0w", "Tainy")
        val album = SavedQueueTrack.SavedAlbum("MPREb_MGCxsmXaPds", "OMAKASE")
        val duplicate = listOf(
            collaborator,
            SavedQueueTrack.SavedArtist(leadId, "Alvaro Diaz"),
            SavedQueueTrack.SavedArtist("LAqaAccent", "Álvaro Díaz"),
            SavedQueueTrack.SavedArtist("LAqaSeparator", "y"),
        )
        val restored = SavedQueueTrack("5GAjsDoTkZs", "PERDISTE EL EMMY.", duplicate, 240, album = album)
        val edited = restored.copy(id = "OPUS13qa000")
        val unrelated = restored.copy(id = "OPUS13qa111", artists = listOf(collaborator))
        val before = SavedPlaybackQueue(
            title = "Test", entries = listOf(restored, edited, unrelated), index = 1,
            position = 12_345L, shuffle = true, shuffleOrder = listOf(1, 0, 2), automix = listOf(restored),
        )
        val recordings = mapOf(restored.id to listOf(Artist("Álvaro Díaz", leadId)))

        val after = before.withCreditOrder(recordings, setOf(edited.id))
        val corrected = restored.copy(artists = listOf(SavedQueueTrack.SavedArtist(leadId, "Álvaro Díaz"), collaborator))
        assertEquals(before.copy(entries = listOf(corrected, edited, unrelated), automix = listOf(corrected)), after)
        assertEquals(after, after.withCreditOrder(recordings, setOf(edited.id)))
    }
}
