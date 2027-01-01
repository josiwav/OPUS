package com.mochyy.mochymusic.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import app.podium.core.designsystem.theme.DisplayBackground
import app.podium.core.designsystem.theme.DisplayColors
import app.podium.core.designsystem.theme.DisplayTheme
import app.podium.core.designsystem.theme.TextContrast
import app.podium.core.designsystem.theme.VirtualDisplay

class InkContrastTest {
    private fun ratio(ink: Color, bg: Color): Float {
        val a = ink.compositeOver(bg).luminance() + 0.05f
        val b = bg.luminance() + 0.05f
        return maxOf(a, b) / minOf(a, b)
    }

    @Test fun everyGreyLevelSupportsArtworkTextAndCustomAccents() {
        var previous = 1f
        for (level in 0..255) {
            val bg = Color(level, level, level)
            val ink = transitioningArtworkForeground(bg)
            assertTrue("reversed ink at $level", ink.luminance() <= previous)
            previous = ink.luminance()
            assertTrue("scroll level $level", ratio(ink, bg) >= 4.5f)
            for (color in listOf(Color.Black, Color.White, OpusAccentForeground, Color.Red, Color.Green,
                Color.Blue, Color.Transparent, ink.copy(alpha = .78f), ink.copy(alpha = .82f))) {
                val result = readableInk(color, bg)
                assertTrue("$color on $level", ratio(result, bg) >= 4.5f)
                if (ratio(color, bg) >= 4.56f) assertEquals(color, result)
            }
        }
    }

    @Test fun vintageTextOnBothSolidSurfaces() {
        for (theme in DisplayTheme.entries) for (level in TextContrast.entries) {
            for (dark in listOf(true, false)) for (bg in listOf(DisplayBackground.NONE, DisplayBackground.SOLID)) {
                for (argb in listOf(0xff000000, 0xff777777, 0xff08749c, 0xffffffff)) {
                    val display = VirtualDisplay(background = bg, solidArgb = argb.toInt(), contrast = level)
                    val colors = DisplayColors.colors(theme, dark, display, null)
                    for (paper in listOf(colors.canvas, colors.canvasRaised)) {
                        for (ink in listOf(colors.labelPrimary, colors.labelSecondary, colors.labelTertiary, colors.highlightText)) {
                            assertTrue("$theme $level $ink on $paper", ratio(ink, paper) >= 4.5f)
                        }
                    }
                    assertTrue(ratio(colors.onHighlight, colors.highlight) >= 4.5f)
                }
            }
        }
    }

    @Test fun foregroundAndSwitchContrastAcrossBothSchemes() {
        for (scheme in listOf(LightOpusScheme, DarkOpusScheme)) {
            val panel = scheme.surfaceVariant
            val accent = readableInk(scheme.primary, panel)
            for (bg in listOf(panel, scheme.background, scheme.surface)) {
                assertTrue(ratio(accent, bg) >= 4.5f)
                assertTrue(ratio(scheme.onSurface, bg) >= 4.5f)
            }
            assertEquals(OpusAccentForeground, scheme.primary)
            for (track in listOf(scheme.primary, Color.White, Color.Black, Color.Yellow, Color.Blue)) {
                assertTrue(ratio(artworkForeground(track), track) >= 4.5f)
                assertTrue(ratio(readableInk(track, panel, 3.05f), panel) >= 3f)
            }
        }
    }
}
