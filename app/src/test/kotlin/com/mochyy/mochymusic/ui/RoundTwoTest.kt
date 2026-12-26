package com.mochyy.mochymusic.ui

import com.mochyy.mochymusic.db.entities.ImportedPlaylist
import com.mochyy.mochymusic.importer.ImportSource
import com.mochyy.mochymusic.importer.wasImportedByUser
import com.mochyy.mochymusic.ui.component.detail.collectionFadeStart
import com.mochyy.mochymusic.ui.screens.library.LibraryTab
import com.mochyy.mochymusic.ui.screens.library.libraryFilters
import com.mochyy.mochymusic.ui.screens.library.providerPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class RoundTwoTest {
    @Test fun recognizesPreviousFileAndServiceImportsButNotAutomaticSyncOrUnfinishedImports() {
        val time = LocalDateTime.of(2026, 1, 1, 12, 0)
        val file = ImportedPlaylist("list", ImportSource.OTHER.key, 1L, time)
        val remote = file.copy(source = ImportSource.SPOTIFY.key)
        assertTrue(file.wasImportedByUser())
        assertTrue(remote.copy(lastSyncedAt = time).wasImportedByUser())
        assertFalse(remote.wasImportedByUser())
        assertFalse(remote.copy(source = ImportSource.YOUTUBE_MUSIC.key, sessionId = null).wasImportedByUser())
    }

    @Test fun libraryShowsFourFiltersInOrder() {
        assertEquals(listOf(LibraryTab.All, LibraryTab.Local, LibraryTab.History, LibraryTab.Genres), libraryFilters)
    }

    @Test fun eachLogoCrossesTheWholeStripAndWrapsOutsideItsBounds() {
        val tile = 56f
        for (width in listOf(195f, 275f, 340f, 680f)) {
            val period = maxOf(width + tile, 4 * (tile + 14f))
            val cycle = (0..1040).map { step ->
                List(4) { index -> providerPosition(index, step / 1040f, period, tile) }
            }
            assertEquals(cycle.first(), cycle.last())
            for (frame in cycle) {
                frame.sorted().zipWithNext { left, right -> assertTrue(right - left >= tile) }
            }
            for (i in 0..3) {
                assertTrue(cycle.minOf { it[i] } <= -tile + 1f)
                assertTrue(cycle.maxOf { it[i] } >= width - 1f)
            }
        }
    }

    @Test fun gradientStartsAboveThePlayerAndScalesWithTheViewport() {
        assertEquals(840f, collectionFadeStart(1000, 160f))
        assertEquals(420f, collectionFadeStart(500, 80f))
        assertEquals(780f, collectionFadeStart(1000, 220f))
        assertEquals(840f, collectionFadeStart(1000, 0f))
        assertEquals(600f, collectionFadeStart(1000, 620f))
    }
}
