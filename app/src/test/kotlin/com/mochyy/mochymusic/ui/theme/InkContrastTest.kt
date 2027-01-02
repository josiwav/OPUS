package com.mochyy.mochymusic.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.mochyy.mochymusic.ui.component.controlColors
import com.mochyy.mochymusic.ui.component.detail.CollectionSearchDarkFill
import com.mochyy.mochymusic.ui.component.detail.CollectionSearchDarkHint
import com.mochyy.mochymusic.ui.component.detail.CollectionSearchDarkOutline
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

    @Test fun artworkKeepsTheOriginalContinuousFade() {
        for (level in 0..255) {
            val bg = Color(level, level, level)
            val t = ((bg.luminance() - 0.145f) / 0.068f).coerceIn(0f, 1f)
            for (end in listOf(Color.Black, Color(0xFF242632))) {
                val expected = lerp(Color.White, end, t * t * (3f - 2f * t))
                assertEquals("scroll level $level", expected, transitioningArtworkForeground(bg, end))
            }
        }
    }

    @Test fun lightControlsSeparateFromTheirSurroundings() {
        val page = LightOpusScheme.background
        val panel = LightControls.card
        assertTrue(ratio(panel, page) > ratio(LightOpusScheme.surfaceVariant, page))
        assertTrue(ratio(panel, page) >= 1.25f)
        assertTrue(ratio(LightControls.inset, panel) >= 1.25f)
        assertTrue(ratio(LightControls.button, page) >= 1.4f)
        assertTrue(ratio(LightControls.rule, panel) >= 1.5f)
        for (bg in listOf(page, panel, LightControls.inset, LightControls.button)) {
            assertTrue(ratio(LightControls.outline, bg) >= 3f)
            assertTrue(ratio(LightOpusScheme.onSurface, bg) >= 4.5f)
        }
        val secondary = readableArtworkColor(LightOpusScheme.onSurfaceVariant, Color.Black, panel, 4.56f)
        assertTrue(ratio(secondary, panel) >= 4.5f)
    }

    @Test fun internalSearchAndMenuControlsRemainVisibleInBothThemes() {
        for (dark in listOf(false, true)) {
            val scheme = if (dark) DarkOpusScheme else LightOpusScheme
            val controls = controlColors(dark)
            val card = if (dark) scheme.surfaceVariant else LightControls.card
            val menu = if (dark) Color(0xFF161619) else LightControls.card
            val sheet = if (dark) Color(0xFF0B0B0C) else Color(0xFFFBFCFE)
            val pickedVideo = lerp(menu, scheme.onSurface, 0.12f)
            for (surface in listOf(scheme.background, card, sheet, menu, controls.button, pickedVideo)) {
                assertTrue("text on $surface", ratio(scheme.onSurface, surface) >= 4.5f)
                assertTrue("hint on $surface", ratio(controls.hint, surface) >= 4.5f)
            }
            for (surface in listOf(scheme.background, card, sheet, menu, controls.button)) {
                assertTrue("outline on $surface", ratio(controls.outline, surface) >= 3f)
            }
            assertTrue(ratio(controls.separator, card) > ratio(scheme.outline, card))
            assertTrue(ratio(artworkForeground(scheme.onSurface), scheme.onSurface) >= 4.5f)
            assertTrue(ratio(scheme.onSurface.copy(alpha = .7f), card) >= 3f)
        }
    }

    @Test fun studioChoicesKeepDescriptionsAndPreviewTracksVisible() {
        for (dark in listOf(false, true)) {
            val scheme = if (dark) DarkOpusScheme else LightOpusScheme
            val card = if (dark) scheme.surfaceVariant else LightControls.card
            val row = if (dark) Color(0xFF161619) else LightControls.card
            val track = readableArtworkColor(scheme.onSurfaceVariant, scheme.onSurface, card, 4.56f)
            for (surface in listOf(row, lerp(row, scheme.onSurface, 0.09f))) {
                assertTrue(ratio(controlColors(dark).hint, surface) >= 4.5f)
                assertTrue(ratio(scheme.onSurface, surface) >= 4.5f)
                assertTrue(ratio(track, surface) >= 3f)
            }
        }
    }

    @Test fun darkCollectionSearchRemainsLegibleOverArtwork() {
        for (level in 0..255) {
            val fill = CollectionSearchDarkFill.compositeOver(Color(level, level, level))
            assertTrue(ratio(CollectionSearchDarkHint, fill) >= 4.5f)
            assertTrue(ratio(CollectionSearchDarkOutline, fill) >= 3f)
            assertTrue(ratio(Color.White, fill) >= 4.5f)
        }
    }

    @Test fun vintageTextOnBothSolidSurfaces() {
        for (theme in DisplayTheme.entries) for (level in TextContrast.entries) {
            for (dark in listOf(true, false)) for (bg in listOf(DisplayBackground.NONE, DisplayBackground.SOLID)) {
                for (argb in listOf(0xff000000, 0xff777777, 0xff08749c, 0xffffffff)) {
                    val display = VirtualDisplay(background = bg, solidArgb = argb.toInt(), contrast = level)
                    val colors = DisplayColors.colors(theme, dark, display, null)
                    for (paper in listOf(colors.canvas, colors.canvasRaised)) {
                        for (ink in listOf(colors.labelPrimary, colors.labelSecondary, colors.labelTertiary)) {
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
            assertEquals(Color(0xFF65B9F2), scheme.primary)
            for (bg in listOf(panel, scheme.background, scheme.surface)) {
                assertTrue(ratio(scheme.onSurface, bg) >= 4.5f)
            }
            assertEquals(OpusAccentForeground, scheme.primary)
            for (track in listOf(scheme.primary, Color.White, Color.Black, Color.Yellow, Color.Blue)) {
                assertTrue(ratio(artworkForeground(track), track) >= 4.5f)
            }
        }
    }
}
