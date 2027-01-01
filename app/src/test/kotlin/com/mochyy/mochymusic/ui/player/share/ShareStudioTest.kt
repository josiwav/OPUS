package com.mochyy.mochymusic.ui.player.share

import androidx.compose.ui.graphics.Color
import com.mochyy.mochymusic.models.MediaMetadata
import com.mochyy.mochymusic.ui.player.share.album.*
import com.mochyy.mochymusic.ui.player.share.song.SongShareSession
import com.mochyy.mochymusic.ui.player.share.verse.*
import org.junit.Assert.*
import org.junit.Test

class ShareStudioTest {
    @Test fun musicLooksSurviveCardOnlyWithoutChangingOutputMode() {
        val session = SongShareSession(MediaMetadata("LOCAL_1", "Song", emptyList(), 180))
        assertNull(session.link)
        assertFalse(session.glass || session.ambient)
        session.cardColor = Color.White
        session.glass = true
        session.ambient = true
        session.toggleCardOnly(true)
        assertEquals(Color.White, session.cardInk)
        assertTrue(session.isCardOnly)
        session.toggleCardOnly(false)
        assertTrue(session.glass && session.ambient)
        assertFalse(session.isVideo)
        session.glass = false
        assertEquals(Color(0xFF111111), session.cardInk)
    }

    @Test fun selectionUsesSourceOrderAndNeverCreatesTiming() {
        val lines = listOf(LyricLine(0, "A"), LyricLine(1000, "B"), LyricLine(2000, "C"))
        val result = selectedVerses(lines, mapOf(2 to "Translation"), linkedSetOf(2, 0, 99), false)
        assertEquals(listOf("A", "C"), result.filterNot { it.isGap }.map { it.text })
        assertEquals("Translation", result.last().subText)
        assertNull(shareTimeline(result))
        assertNotNull(shareTimeline(selectedVerses(lines, emptyMap(), setOf(0, 1), true)))
        assertTrue(selectedVerses(lines, emptyMap(), emptySet(), true).isEmpty())
    }

    @Test fun allLooksInApprovedOrder() {
        assertEquals(listOf("Cover", "Currents", "Blonde", "Vinyl"), AlbumStyle.entries.map { it.name })
        assertEquals(listOf("Original", "Wide", "Bold"), VerseStyle.entries.map { it.name })
        assertEquals(listOf("Blur", "Ambient", "Solid"), ShareFill.entries.map { it.name })
    }

    @Test fun durationRequiresCompleteData() {
        assertNull(trackDuration(emptyList()))
        assertNull(trackDuration(listOf(10, null)))
        assertNull(trackDuration(listOf(10, -1)))
        val data = AlbumPrint("Record", "Artist", emptyList())
        assertNull(data.duration)
        assertEquals("1:02:03", data.copy(seconds = trackDuration(listOf(3600, 123))).duration)
        assertEquals("2:03", data.copy(seconds = 123).duration)
    }

    @Test fun onlyExplicitFieldsAreCredited() {
        val names = setOf("label", "sello")
        assertNull(creditedField(null, names))
        assertNull(creditedField("An album about a label\nLabel:   ", names))
        assertEquals("A: B", creditedField("Otro texto\n SELLO: A: B ", names))
    }
}
