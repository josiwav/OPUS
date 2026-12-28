package com.mochyy.mochymusic.ui

import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.mochyy.mochymusic.constants.*
import com.mochyy.mochymusic.homepicks.portraitUrls
import com.mochyy.mochymusic.ui.component.MiniLens
import com.mochyy.mochymusic.ui.component.edgeOpacity
import com.mochyy.mochymusic.ui.screens.library.CollectionEntry
import com.mochyy.mochymusic.ui.screens.library.CollectionRow
import com.mochyy.mochymusic.ui.screens.library.layoutOf
import com.mochyy.mochymusic.ui.screens.settings.modules.moduleTone
import org.junit.Assert.*
import org.junit.Test
import java.util.Locale

class Ia6Test {
    @Test fun swipeRetainsStraightSidesBeforeItExpands() {
        for (height in listOf(32f, 36f, 38f, 56f, 64f)) {
            val radius = com.mochyy.mochymusic.ui.component.swipeRadiusPx(height, 17f)
            assertTrue(2 * radius < height)
            assertTrue(radius <= 17f)
        }
        assertEquals(17f, com.mochyy.mochymusic.ui.component.swipeRadiusPx(64f, 17f), 0f)
    }

    @Test fun coverDefaultOnlyAppliesToMissingPreferences() {
        val prefs = mutablePreferencesOf()
        assertEquals(10f, prefs[ThumbnailCornerRadiusKey] ?: DefaultCoverRadius, 0f)
        for (stored in listOf(0f, 10f, 19f, 45f)) {
            prefs[ThumbnailCornerRadiusKey] = stored
            prefs.setTransition(CrossmixMode.OFF)
            assertEquals(stored, prefs.toPreferences()[ThumbnailCornerRadiusKey] ?: DefaultCoverRadius, 0f)
        }
    }

    @Test fun edgeDoesNotStepAtEitherEnd() {
        val opacity = (0..100).map { edgeOpacity(it / 100f) }
        assertEquals(1f, opacity.first(), 0f)
        assertEquals(0f, opacity.last(), 0f)
        assertTrue(opacity.zipWithNext().all { (a,b) -> a >= b && a-b < .016f })
        assertTrue(opacity[99] < .0004f)
        assertTrue(opacity[1] > .9996f)
    }

    @Test fun glassRespectsDeviceAndChoice() {
        for (lens in MiniLens.entries) {
            assertEquals(lens, lens.effective(34, true, true, false))
            assertEquals(MiniLens.Frost, lens.effective(30, true, true, false))
            assertEquals(MiniLens.Frost, lens.effective(34, true, false, false))
        }
        assertEquals(MiniLens.Soft, MiniLens.Deep.effective(31, true, true, false))
    }

    @Test fun historyLeaderIsIndependentOfSavedArtists() {
        val saved = listOf("A", "B", "C")
        for (top in listOf(null,"A","Z")) {
            val grid = layoutOf(saved, { CollectionEntry(it, it, null, null) }, "", 3, { null },
                Locale.ROOT, featured = false, topArtist = top, secondsOf = null)
            assertEquals(3, grid.count)
            val leaders = grid.rows.filterIsInstance<CollectionRow.Featured<String>>()
            val tiles = grid.rows.filterIsInstance<CollectionRow.Tiles<String>>().flatMap { it.tiles }.map { it.first }
            assertEquals(listOfNotNull(top), leaders.map { it.item })
            assertEquals(saved.filterNot { it == top }, tiles)
        }
    }

    @Test fun featuringNeverFillsMissingFacesWithDuplicates() {
        val faces = listOf("a", "b", "a", "", "c", "d")
        assertEquals(listOf("a"), portraitUrls(faces, false))
        assertEquals(listOf("a","b","c"), portraitUrls(faces, true))
        assertEquals(listOf("a","b"), portraitUrls(faces.take(4), true))
        assertTrue(portraitUrls(emptyList(), true).isEmpty())
    }

    @Test fun iconToneUsesOriginalPixelsForBothThemes() {
        val neutral = listOf(Color.Black, Color.White)
        for (page in neutral) {
            assertNull(moduleTone(emptyList(), page))
            assertEquals(neutral.single { it != page }, moduleTone(neutral, page))
            assertEquals(Color.Red, moduleTone(neutral + Color.Red, page))
        }
    }

    @Test fun transitionRoundTripKeepsModeAndDuration() {
        for (mode in CrossmixMode.entries) {
            val old = mutablePreferencesOf(CrossmixModeKey to mode.name, CrossfadeDurationKey to 7f)
            assertEquals(mode, transitionModeOf(old))
            old.setTransition(CrossmixMode.OFF)
            assertFalse(old[CrossfadeEnabledKey]!!)
            val restored = old.toPreferences().toMutablePreferences()
            restored.setTransition(null)
            assertTrue(restored[CrossfadeEnabledKey]!!)
            assertEquals(if (mode == CrossmixMode.OFF) DefaultTransitionMode else mode, transitionModeOf(restored))
            assertEquals(7f, restored[CrossfadeDurationKey]!!, 0f)
        }
    }
}
