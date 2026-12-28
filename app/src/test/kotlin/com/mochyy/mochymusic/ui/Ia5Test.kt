package com.mochyy.mochymusic.ui

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.playback.SleepTimer
import com.mochyy.mochymusic.ui.component.NavPillState
import com.mochyy.mochymusic.ui.component.detail.backPillCorner
import com.mochyy.mochymusic.ui.screens.library.CollectionEntry
import com.mochyy.mochymusic.ui.screens.library.CollectionRow
import com.mochyy.mochymusic.ui.screens.library.layoutOf
import com.mochyy.mochymusic.ui.screens.search.repeatsTopHeading
import com.mochyy.mochymusic.ui.screens.search.resultSectionLabel
import java.lang.reflect.Proxy
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class Ia5Test {
    @Test fun timerCanPauseResumeCancelAndStopThePlayer() = runBlocking {
        var pauses = 0
        val player = Proxy.newProxyInstance(Player::class.java.classLoader, arrayOf(Player::class.java)) { _, method, _ ->
            check(method.name == "pause")
            pauses++
            null
        } as Player
        val timer = SleepTimer(this, player)
        timer.start(5)
        timer.pause()
        assertTrue(timer.isPaused)
        val remaining = timer.remainingMillisWhenPaused
        timer.adjust(60)
        assertEquals(remaining + 60000, timer.remainingMillisWhenPaused)
        timer.resume()
        assertTrue(timer.isRunning)
        timer.clear()
        assertFalse(timer.isActive)
        timer.notifySongTransition()
        assertEquals(0, pauses)
        timer.start(-1)
        timer.notifySongTransition()
        timer.notifySongTransition()
        assertEquals(1, pauses)
        timer.startSeconds(10)
        timer.adjust(-60)
        assertEquals(2, pauses)
        assertFalse(timer.isActive)
    }

    @Test fun headerUsesTheRenderedThumbnailAndItsInset() {
        for (scale in listOf(1f, 1.5f, 3f)) {
            val density = Density(scale)
            for (corner in listOf(0, 3, 10, 19, 40)) {
                val result = backPillCorner(RoundedCornerShape(corner.dp), density, 37.dp, 47.dp)
                assertEquals(5f + corner.toFloat().coerceAtMost(18.5f), result.value, 0.001f)
            }
            assertEquals(23.5.dp, backPillCorner(CircleShape, density, 37.dp, 47.dp))
        }
    }

    @Test fun allNavigationTabsHaveDistinctVisibleBounds() {
        val density = Density(2f)
        val size = Size(720f, 120f)
        val rects = (0..3).map { requireNotNull(NavPillState(it).rect(size, 4, density)) }
        assertTrue(rects.all { it.height > 0 && it.width > 0 && it.top > 0 && it.bottom < size.height })
        assertTrue(rects.zipWithNext().all { (a, b) -> a.right < b.left })
        assertNull(NavPillState(-1).rect(size, 4, density))
    }

    @Test fun playlistGridKeepsAllItemsWithoutPromotingOne() {
        for (count in 0..11) {
            val ids = (1..count).map { "list-$it" }
            for (query in listOf("", "list-1", "absent")) {
                val grid = layoutOf(ids, { CollectionEntry(it, it, null, null) }, query, 3, { null },
                    Locale.ROOT, topArtist = null, secondsOf = null)
                val rows = grid.rows.filterIsInstance<CollectionRow.Tiles<String>>()
                assertEquals(rows.size, grid.rows.size)
                assertTrue(rows.dropLast(1).all { it.tiles.size == 3 })
                assertEquals(ids.filter { it.contains(query) }.sorted(), rows.flatMap { it.tiles }.map { it.first })
            }
        }
    }

    @Test fun onlyConsecutiveTopHeadingIsOmitted() {
        for (title in listOf("Top result", "Top results", "Resultados principales")) {
            val label = resultSectionLabel(title, emptyList())
            assertTrue(repeatsTopHeading(true, false, label))
            assertFalse(repeatsTopHeading(false, false, label))
            assertFalse(repeatsTopHeading(true, true, label))
        }
        assertFalse(repeatsTopHeading(true, false, R.string.filter_songs))
        assertFalse(repeatsTopHeading(true, false, R.string.filter_artists))
    }
}
