package com.mochyy.mochymusic.ui

import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.component.HomeHeaderHeight
import com.mochyy.mochymusic.ui.component.headerTop
import com.mochyy.mochymusic.ui.screens.search.filterBounds
import org.junit.Assert.assertEquals
import org.junit.Test

class Ia5HeaderTest {
    @Test fun headerCentersMatchHomeWithoutNegativeInsets() {
        for (size in listOf(32, 36, 37, 44, 47, 48, 56, 62, 66)) {
            assertEquals((HomeHeaderHeight / 2).value, (headerTop(size.dp) + size.dp / 2).value, .001f)
        }
        assertEquals(0.dp, headerTop(90.dp))
    }

    @Test fun filterIndicatorFitsDifferentLabelWidthsInBothDirections() {
        val widths = listOf(70, 90, 130, 83)
        assertEquals(0f to 70f, filterBounds(widths, 0f))
        assertEquals(115f to 110f, filterBounds(widths, 1.5f))
        assertEquals(290f to 83f, filterBounds(widths, 3f))
        val trajectory = (0..300).map { filterBounds(widths, it / 100f) }
        assertEquals(true, trajectory.zipWithNext().all { (a,b) -> b.first - a.first in 0f..1.31f })
        assertEquals(trajectory.reversed(), (300 downTo 0).map { filterBounds(widths, it / 100f) })
    }
}
