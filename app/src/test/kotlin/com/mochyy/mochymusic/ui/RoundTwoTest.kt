package com.mochyy.mochymusic.ui

import com.mochyy.mochymusic.db.entities.ImportedPlaylist
import com.mochyy.mochymusic.importer.ImportSource
import com.mochyy.mochymusic.importer.wasImportedByUser
import com.mochyy.mochymusic.ui.component.detail.collectionFadeStart
import com.mochyy.mochymusic.ui.screens.library.LibraryTab
import com.mochyy.mochymusic.ui.screens.library.libraryFilters
import com.mochyy.mochymusic.ui.screens.library.providerPeriod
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
            val period = providerPeriod(width, tile)
            assertTrue(period < maxOf(width + tile, 4 * (tile + 14f)))
            assertTrue(period > width)
            val cycle = (0..1040).map { step ->
                List(4) { index -> providerPosition(index, step / 1040f, period, tile) }
            }
            assertEquals(cycle.first(), cycle.last())
            for (frame in cycle) {
                frame.sorted().zipWithNext { left, right -> assertTrue(right - left >= tile) }
            }
            for (i in 0..3) {
                assertTrue(cycle.minOf { it[i] } <= -tile + 1f)
                assertTrue(cycle.flatMap { listOf(it[i], it[i] + period) }.any { it in width - 1f..width })
                assertTrue(cycle.none { it[i] >= 0 && it[i] + period + tile <= width })
            }
        }
    }

    @Test fun gradientStartsAtTheSameRelativeHeightRegardlessOfContentAndInsets() {
        assertEquals(750f, collectionFadeStart(1000))
        assertEquals(375f, collectionFadeStart(500))
        assertEquals(1800f, collectionFadeStart(2400))
    }
}
