package com.mochyy.mochymusic.ui

import androidx.compose.ui.graphics.Color
import com.mochyy.mochymusic.ui.component.detail.collectionTextColor
import com.mochyy.mochymusic.ui.component.detail.collectionWashAlpha
import com.mochyy.mochymusic.ui.component.detail.visibleBase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoundThreeTest {
    @Test fun visibleBaseExcludesTheFadeAndIsIndependentOfListLength() {
        assertEquals(0f, visibleBase(0, 0f), 0f)
        for (height in listOf(500, 932, 1200, 2400)) {
            assertEquals(0f, visibleBase(height, 0f), 0f)
            assertEquals(0.08276f, visibleBase(height, height * 0.30f), 0.001f)
            assertEquals(0.3f, visibleBase(height, height * 0.51724f), 0.001f)
            assertEquals(1f, visibleBase(height, height * 4f), 0f)
        }
    }

    @Test fun headerAndRowsPassThroughTheSameStopsInBothDirections() {
        for (height in listOf(500, 1200, 2400)) {
            val header = height * 0.06f
            val samples = (0..height * 2).map { scroll -> collectionWashAlpha(height, scroll + header) }
            assertEquals(0f, samples.first(), 0f)
            assertEquals(1f, samples.last(), 0f)
            assertTrue(samples.zipWithNext().all { (a, b) -> b - a in 0f..0.008f })
            for (scroll in height * 2 downTo 0) {
                val y = scroll + header
                assertEquals(samples[scroll], collectionWashAlpha(height, y), 0.0001f)
            }
            assertEquals(0.5f, collectionWashAlpha(height, height * 1.02724f), 0.001f)
        }
    }

    @Test fun allTextStartsTogetherAtThirtyPercentAndReversesWithTheScroll() {
        for (base in listOf(Color.White, Color.Black)) {
            val initial = base
            val target = if (base == Color.White) Color.Black else Color.White
            val forward = (0..100).map { collectionTextColor(initial, base, it / 100f) }
            assertTrue(forward.take(31).all { it == initial })
            assertTrue(forward.subList(30, 46).distinct().size > 12)
            assertTrue(forward.drop(45).all { it == target })
            for (percent in 100 downTo 0) {
                assertEquals(forward[percent], collectionTextColor(initial, base, percent / 100f))
            }
        }
    }
}
