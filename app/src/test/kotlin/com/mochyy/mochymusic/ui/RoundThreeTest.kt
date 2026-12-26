package com.mochyy.mochymusic.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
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
            assertEquals(0.17f, visibleBase(height, height * 0.30f), 0.001f)
            assertEquals(0.3f, visibleBase(height, height * 0.43f), 0.001f)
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
            assertEquals(0.5f, collectionWashAlpha(height, height * 0.94f), 0.001f)
        }
    }

    @Test fun textHasContrastAboveInsideAndBelowTheTransitionInBothThemes() {
        for (base in listOf(Color.White, Color.Black)) {
            for (artwork in listOf(Color(0xFF941322), Color(0xFFF1EBDA), Color(0xFF132958), Color(0xFF838383))) {
                for (scroll in 0..1400 step 5) {
                    for (y in listOf(65, 300, 550, 850, 990)) {
                        val alpha = collectionWashAlpha(1000, (scroll + y).toFloat())
                        val surface = base.copy(alpha = alpha).compositeOver(artwork)
                        val text = collectionTextColor(artwork, base, visibleBase(1000, scroll.toFloat()), surface)
                        val a = text.luminance() + 0.05f
                        val b = surface.luminance() + 0.05f
                        assertTrue(maxOf(a, b) / minOf(a, b) >= 4.49f)
                    }
                }
            }
        }
    }
}
