package com.mochyy.mochymusic.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.mochyy.mochymusic.ui.component.ArtistArtworkScroll
import com.mochyy.mochymusic.ui.component.artistArtworkFade
import com.mochyy.mochymusic.ui.component.detail.CollectionPresentation
import com.mochyy.mochymusic.ui.component.detail.collectionActionArrangement
import com.mochyy.mochymusic.ui.component.smoothstep
import com.mochyy.mochymusic.ui.screens.library.LibraryCollectionDesign
import com.mochyy.mochymusic.ui.screens.library.libraryIndexColors
import com.mochyy.mochymusic.ui.theme.transitioningArtworkForeground
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoundFiveTest {
    @Test fun onlyAllSongsStartsAtTheTitleInset() {
        for (type in CollectionPresentation.entries) {
            val arrangement = collectionActionArrangement(type)
            for (playWidth in listOf(99, 129)) {
                val widths = intArrayOf(playWidth, 40, 40)
                val positions = IntArray(3)
                with(arrangement) {
                    with(Density(1f)) { arrange(321, widths, LayoutDirection.Ltr, positions) }
                }
                val start = if (type == CollectionPresentation.Songs) 0 else (321 - playWidth - 96) / 2
                assertArrayEquals(intArrayOf(start, start + playWidth + 8, start + playWidth + 56), positions)
            }
        }
    }

    @Test fun libraryUsesItsOwnFullViewportPaletteInBothThemes() {
        val viewport = IntSize(1080, 2400)
        for (dark in listOf(true, false)) {
            for (design in LibraryCollectionDesign.entries) {
                val field = libraryIndexColors(design, Color.Red, dark)
                val base = if (dark) Color.Black else Color(0xFFF5F6F7)
                assertEquals(base, field.base)
                assertEquals(lerp(base, Color.Red, if (dark) 0.21f else 0.12f), field.top)
                if (dark || design != LibraryCollectionDesign.Songs) assertEquals(base, field.lower)
                assertNotEquals(field.brush(viewport), field.brush(IntSize(1080, 220)))
                assertNotEquals(field.brush(viewport), libraryIndexColors(design, Color.Blue, dark).brush(viewport))
            }
        }
    }

    @Test fun artistBannerWithAndWithoutReleaseKeepsOriginalTiming() {
        assertEquals(0f, artistArtworkFade(0, 0, 0, false), 0f)
        for (hasRelease in listOf(true, false)) {
            val end = if (hasRelease) 0.78f else 1f
            for (offset in 0..1000) {
                val fraction = offset / 1000f
                assertEquals(smoothstep(0.18f, 1f, end * fraction), artistArtworkFade(0, offset, 1000, hasRelease), 0f)
                assertEquals(smoothstep(0.18f, 1f, end + (1f - end) * fraction), artistArtworkFade(1, offset, 1000, hasRelease), 0f)
            }
            assertEquals(1f, artistArtworkFade(2, 0, 0, hasRelease), 0f)
        }
    }

    @Test fun backdropHeaderAndInkFollowScrollAndReverseTogether() {
        for (height in listOf(92, 316, 1140)) {
            for (surface in listOf(Color.White, Color.Black)) {
                for (top in listOf(Color(0xFF760812), Color(0xFFEFD499), Color(0xFF777777))) {
                    val fade = mutableStateOf(0f)
                    val scroll = ArtistArtworkScroll(fade, top, surface)
                    val forward = (0..height).map { offset ->
                        fade.value = artistArtworkFade(0, offset, height, false)
                        val expected = lerp(top, surface, fade.value)
                        assertEquals(expected, scroll.background.value)
                        assertEquals(transitioningArtworkForeground(expected), scroll.foreground.value)
                        scroll.background.value to scroll.foreground.value
                    }
                    assertEquals(top, forward.first().first)
                    assertEquals(surface, forward.last().first)
                    assertTrue(forward.distinct().size > 10)
                    for (first in listOf(1, 6, 10000)) {
                        fade.value = artistArtworkFade(first, 0, 70, false)
                        assertEquals(surface, scroll.background.value)
                    }
                    for (offset in height downTo 0) {
                        fade.value = artistArtworkFade(0, offset, height, false)
                        assertEquals(forward[offset], scroll.background.value to scroll.foreground.value)
                    }
                }
            }
        }
    }
}
