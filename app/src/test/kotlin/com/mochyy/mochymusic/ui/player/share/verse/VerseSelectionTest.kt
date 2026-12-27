package com.mochyy.mochymusic.ui.player.share.verse

import com.mochyy.mochymusic.lyrics.LyricsEntry
import com.mochyy.mochymusic.lyrics.WordTimestamp
import org.junit.Assert.*
import org.junit.Test

class VerseSelectionTest {
    @Test fun limitAndBlankLines() {
        assertTrue(fitsOnCard(249, "x"))
        assertFalse(fitsOnCard(249, "xy"))
        assertFalse(fitsOnCard(0, " "))
        assertTrue(selectedVerses(listOf(LyricLine(0, "x".repeat(251))), emptyMap(), setOf(0), false).isEmpty())
    }

    @Test fun outOfOrderAndSkippedLinesKeepSubtitlesAndBoundLongGaps() {
        val source = listOf(LyricLine(0, "A"), LyricLine(2000, "B"), LyricLine(45000, "C"))
        val picked = selectedVerses(source, mapOf(2 to "sub"), setOf(2, 0), true)
        assertEquals(listOf("A", "", "C"), picked.map { it.text })
        assertTrue(picked[1].isGap)
        assertEquals("sub", picked.last().subText)
        val clock = checkNotNull(shareTimeline(picked))
        assertEquals(27000L, clock.durationMs)
        assertEquals(25000L, clock.trackMsAt(2000000))
        assertEquals(45000L, clock.trackMsAt(22000000))
    }

    @Test fun noTimingMeansNoFabricatedSync() {
        val rows = selectedVerses(listOf(LyricLine(0, "a")), emptyMap(), setOf(0), false)
        assertNull(shareTimeline(rows))
        assertNull(rows.single().timing)
    }

    @Test fun adjacentLinesKeepSingleContinuousSegment() {
        val lines = listOf(LyricLine(1000, "A"), LyricLine(2600, "B"), LyricLine(4800, "C"))
        val rows = selectedVerses(lines, emptyMap(), setOf(0,1), true)
        assertEquals(listOf(1000L to 4800L), shareTimeline(rows)?.segments)
    }

    @Test fun offsetsApplyToWordsAndSyllablesOnce() {
        val word = WordTimestamp("ab", 1.0, 2.0)
        val entry = LyricsEntry(1000, "ab", listOf(word), syllables = listOf(
            WordTimestamp("a", 1.0, 1.25), WordTimestamp("b", 1.25, 2.0)))
        val timed = entry.forShare(100)
        assertEquals(900L, timed.timeMs)
        assertEquals(1900L, timed.sungUntilMs)
        assertEquals(1f, timed.revealedChars(1150L), 0.01f)
    }
}
