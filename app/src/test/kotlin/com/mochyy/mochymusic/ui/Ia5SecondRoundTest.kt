package com.mochyy.mochymusic.ui

import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.lyrics.LyricsEntry
import com.mochyy.mochymusic.ui.player.*
import com.mochyy.mochymusic.ui.component.detail.sleeveMix
import org.junit.Assert.*
import org.junit.Test

class Ia5SecondRoundTest {
    @Test fun coverAlwaysReachesTitleBandRegardlessOfSource() {
        for (height in listOf(640, 800, 960)) {
            for (title in listOf(280, 356, 510)) {
                for (ratio in listOf(1f, 16f / 9f, 9f / 16f, 2.35f)) {
                    val box = immersiveArtBox(360.dp, height.dp, ratio, title.dp)
                    assertEquals(360.dp, box.width)
                    assertTrue(box.height >= title.dp + ImmersiveFadeTail)
                    assertTrue(box.height <= height.dp)
                    assertEquals(maxOf(360.dp / ratio, title.dp + ImmersiveFadeTail).coerceAtMost(height.dp), box.height)
                }
            }
        }
    }

    @Test fun tickerFollowsPositionAndClearsAtTrackBoundaries() {
        fun immersiveLine(lines: List<LyricsEntry>, position: Long) =
            lines.getOrNull(immersiveLineIndex(lines, position))?.text.orEmpty()
        val cues = listOf(LyricsEntry(2000L, "A"), LyricsEntry(6000L, "B"))
        assertEquals("", immersiveLine(cues, 0))
        assertEquals("A", immersiveLine(cues, 2800))
        assertEquals("B", immersiveLine(cues, 6010))
        assertEquals("A", immersiveLine(cues, 2500))
        assertEquals("", immersiveLine(cues, 11500))
        assertEquals("", immersiveLine(emptyList(), 3300))
    }

    @Test fun movingVolumeDoesNotChangeTransportLayout() {
        for (height in 480..1120) {
            val gap = immersiveControlGap(height.dp)
            assertTrue(gap in 10.dp..32.dp)
            assertEquals(gap, immersiveLowerGap(gap, false))
            assertTrue(immersiveLowerGap(gap, true) >= 34.dp)
        }
    }

    @Test fun secondFadeUsesSpaceBeyondButtons() {
        for (info in listOf(40f, 80f, 140f)) {
            val end = info + 178f
            val before = sleeveMix(info, info, end)
            val after = sleeveMix(info + 42f, info, end)
            assertTrue(after - before < 0.27f)
            assertTrue(sleeveMix(info + 122f, info, end) < 0.90f)
            assertEquals(1f, sleeveMix(end, info, end), 0.0001f)
        }
    }
}
