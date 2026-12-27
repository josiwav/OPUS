package com.mochyy.mochymusic.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.mochyy.mochymusic.ui.screens.DarkMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpusAppearanceTest {
    @Test
    fun systemAndExplicitModesResolveIndependently() {
        assertTrue(DarkMode.AUTO.usesDarkColors(systemDark = true))
        assertFalse(DarkMode.AUTO.usesDarkColors(systemDark = false))
        assertTrue(DarkMode.ON.usesDarkColors(systemDark = false))
        assertFalse(DarkMode.OFF.usesDarkColors(systemDark = true))
    }

    @Test
    fun dayAndNightUseReferenceRoles() {
        for ((dark, scheme) in listOf(true to DarkOpusScheme, false to LightOpusScheme)) {
            val ink = if (dark) Color.White else Color.Black
            val base = if (dark) Color.Black else Color.White
            assertTrue(scheme.primary == Color(0xFF65B9F2) && scheme.onPrimary == Color.Black)
            val library = scheme.libraryPalette()
            assertTrue(library.primary == ink && library.onPrimary == base)
            assertTrue(library.surfaceVariant == scheme.surfaceVariant && library.background == base)
            assertTrue(scheme.background == base && scheme.onSurface == ink && scheme.onBackground == ink)
            assertTrue(scheme.surface == if (dark) Color(0xFF0D0D0F) else Color(0xFFF7F7F9))
            assertTrue(scheme.surfaceVariant == if (dark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7))
            assertTrue(scheme.onSurfaceVariant == if (dark) Color(0xFF8E8E93) else Color(0xFF6E6E73))
            assertTrue(scheme.outline == if (dark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA))
        }
    }

    @Test
    fun contentAndActionColorsHaveReadableContrast() {
        for (scheme in listOf(LightOpusScheme, DarkOpusScheme)) {
            assertContrast(scheme.onBackground, scheme.background)
            assertContrast(scheme.onSurface, scheme.surface)
            assertContrast(scheme.onSurfaceVariant, scheme.surfaceVariant)
            assertContrast(scheme.onPrimary, scheme.primary)
            assertContrast(scheme.onError, scheme.error)
        }
    }

    @Test
    fun lightArtworkTintLeavesDarkLabelsLegibleAcrossCoverColors() {
        val covers = listOf(Color.Black, Color.White, Color.Red, Color.Yellow, Color.Blue, Color.Cyan)
        val surfaces = listOf(LightOpusScheme.surface, Color(0xFFF8FAFE))
        for (surface in surfaces) {
            for (cover in covers) {
                val background = lightArtworkTint(cover, surface)
                assertContrast(LightOpusScheme.onSurface, background)
                assertContrast(LightOpusScheme.onSurfaceVariant, background)
            }
        }
    }

    private fun assertContrast(ink: Color, background: Color) {
        val inkLuminance = ink.luminance()
        val backgroundLuminance = background.luminance()
        val contrast = (maxOf(inkLuminance, backgroundLuminance) + 0.05f) /
            (minOf(inkLuminance, backgroundLuminance) + 0.05f)
        assertTrue("Expected 4.5:1 for $ink on $background, got $contrast", contrast >= 4.5f)
    }
}
