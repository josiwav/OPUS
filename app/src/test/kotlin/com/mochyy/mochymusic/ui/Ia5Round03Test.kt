package com.mochyy.mochymusic.ui

import com.mochyy.mochymusic.ui.component.detail.sleeveInk
import com.mochyy.mochymusic.ui.component.detail.mixSleeve
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.mochyy.mochymusic.lyrics.LyricsEntry
import com.mochyy.mochymusic.ui.component.detail.detailCoverHeight
import com.mochyy.mochymusic.ui.component.detail.lightDetailMix
import com.mochyy.mochymusic.ui.player.*
import org.junit.Assert.*
import org.junit.Test

class Ia5Round03Test {
    @Test fun keepsThreeRowsAbovePlayerAndNavigation() {
        for (width in listOf(320, 360, 393, 412)) {
            for (height in listOf(640, 720, 800, 870, 920)) {
                for (body in listOf(128, 204, 245, 281)) {
                    val available = height - 134
                    val art = detailCoverHeight(width, available, body, 58, 80)
                    assertTrue(art in 80..(width * .75f).toInt())
                    if (available >= 80 + body + 3 * 58) assertTrue(art + body + 3 * 58 <= available)
                }
            }
        }
    }

    @Test fun tallDetailDoesNotStretchAndTinyViewportKeepsToolbar() {
        assertEquals(270, detailCoverHeight(360, 900, 160, 58, 77))
        assertEquals(77, detailCoverHeight(360, 420, 200, 58, 77))
    }

    @Test fun lightCoverFadeKeepsCreditsAndControlsLegibleAsTitlesWrap() {
        for (height in listOf(42f, 70f, 112f, 180f)) {
            for (remaining in listOf(64f, 130f, 216f)) {
                val end = height + remaining
                for (lit in listOf(false, true)) {
                    fun mix(y: Float) = lightDetailMix(y, height, end, 74f, lit)
                    // Check the pixels produced by both exposures, including clipped gamut extremes.
                    for (cover in listOf(Color(0xff515151), Color.Black, Color.White, Color.Yellow, Color.Blue, Color.Red)) {
                        val ink = sleeveInk(cover, lit)
                        val labels = mixSleeve(ink, Color.White, mix(height))
                        val credit = Color.White.copy(alpha = 0.88f).compositeOver(labels)
                        assertTrue((credit.luminance() + 0.05f) / (labels.luminance() + 0.05f) >= 4.5f)
                        val center = mixSleeve(ink, Color.White, mix(height + 40f))
                        val button = Color.Black.copy(alpha = 0.07f).compositeOver(center)
                        assertTrue((button.luminance() + 0.05f) / 0.05f >= 4.5f)
                    }
                    assertEquals(0f, mix(0f), 0f)
                    assertEquals(1f, mix(end), 0.00001f)
                    for (y in 1..end.toInt()) assertTrue(mix(y.toFloat()) >= mix(y - 1f))
                }
            }
        }
    }

    @Test fun positionSelectsEntryEvenForRepeatedText() {
        val entries = listOf(LyricsEntry(1200L, "01"), LyricsEntry(2800L, "01"))
        assertEquals(-1, immersiveLineIndex(entries, 100))
        assertEquals(0, immersiveLineIndex(entries, 1800))
        assertEquals(1, immersiveLineIndex(entries, 2850))
        assertEquals(0, immersiveLineIndex(entries, 2200))
        assertEquals(-1, immersiveLineIndex(emptyList(), 2200))
    }

    @Test fun sharesActiveLineWeightAndUntintedOpacity() {
        assertEquals(FontWeight.ExtraBold, restingLineStyle(TextStyle.Default, true, true).fontWeight)
        assertEquals(LyricsSungWeight, restingLineStyle(TextStyle.Default, true, false).fontWeight)
        assertEquals(.58f, activeUnsungAlpha(true, false), .0001f)
        assertEquals(.69f, activeUnsungAlpha(false, false), .0001f)
    }
}
