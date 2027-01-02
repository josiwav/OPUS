package com.mochyy.mochymusic.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import com.mochyy.mochymusic.ui.component.ArtistArtworkScroll
import com.mochyy.mochymusic.ui.component.artistArtworkFade
import com.mochyy.mochymusic.ui.screens.artist.artistTopSongsDividerAlpha
import com.mochyy.mochymusic.ui.screens.setup.Step
import org.junit.Assert.*
import org.junit.Test

class PremiumTest {
    @Test fun noTermsRouteAndNoChangeToAuthChoices() {
        assertFalse(Step.entries.any { it.name == "Language" })
        assertFalse(Step.entries.any { it.name.contains("Terms") })
        assertTrue(Step.entries.containsAll(listOf(Step.ArtistIntro, Step.Artists, Step.BeforeThat, Step.Google, Step.WelcomeBack, Step.CreateProfile)))
    }

    @Test fun dividerAlphaNeverReversesAtTheEndsOfTheFade() {
        assertEquals(0f, artistTopSongsDividerAlpha(.62f), 0f)
        assertEquals(1f, artistTopSongsDividerAlpha(1f), 0f)
        var previous = 0f
        for (position in 0..100_000) {
            val alpha = artistTopSongsDividerAlpha(position / 100_000f)
            assertTrue(alpha in previous..1f)
            previous = alpha
        }
    }

    @Test fun trackRulesFollowArtworkInBothDirections() {
        assertEquals(1f, artistTopSongsDividerAlpha(null), 0f)
        for (theme in listOf(Color.White, Color.Black)) for (extra in listOf(false,true)) {
            val progress = mutableStateOf(0f)
            val backdrop = ArtistArtworkScroll(progress, Color(0xFF432718), theme)
            fun at(offset: Int): Float {
                progress.value = artistArtworkFade(offset / 1000, offset % 1000, 1000, extra)
                val opacity = artistTopSongsDividerAlpha(backdrop.fade.value)
                if (progress.value <= .62f) assertEquals(0f, opacity, 0f)
                if (progress.value == 1f) {
                    assertEquals(theme, backdrop.background.value)
                    assertEquals(1f, opacity, .0001f)
                }
                return opacity
            }
            val all = (0..2000).map(::at)
            all.zipWithNext().forEachIndexed { index, (a, b) ->
                assertTrue("offset $index: $a -> $b", b >= a && b - a < .01f)
            }
            assertEquals(all.reversed(), (2000 downTo 0).map(::at))
            for (position in listOf(0, 1850, 345, 1200, 50, 2000)) assertEquals(all[position], at(position), 0f)
        }
    }
}
