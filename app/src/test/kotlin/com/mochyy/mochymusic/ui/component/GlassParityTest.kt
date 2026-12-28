package com.mochyy.mochymusic.ui.component

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.*
import org.junit.Test

class GlassParityTest {
    @Test fun lightGlassKeepsMoreOfTheSampledColorWithoutChangingDarkGlass() {
        val light = liquidSurfaceTint(Color(0xFFF7F7F9))
        assertEquals(Color(0xFFFAFAFA).copy(alpha = 0.30f), light)
        assertEquals(Color(0xFF121212).copy(alpha = 0.40f), liquidSurfaceTint(Color(0xFF0D0D0F)))
        val page = Color(0xFF285AA0)
        val before = Color(0xFFFAFAFA).copy(alpha = 0.40f).compositeOver(page)
        val after = light.compositeOver(page)
        assertTrue(after.red < before.red && after.green < before.green && after.blue < before.blue)
        assertTrue(after.blue - after.red > before.blue - before.red)
    }

    private class Clock : MonotonicFrameClock {
        var frames = 0
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            yield()
            check(++frames < 300)
            return onFrame(frames * 16_666_667L)
        }
    }

    @Test fun selectionLiftsRefractsAndSettlesOnTheTarget() {
        val clock = Clock()
        runBlocking(clock) {
            val pill = GlassPillMotion(this, 0)
            pill.stepDp = 60f
            pill.animateTo(2)
            repeat(8) { yield() }
            assertFalse(pill.isFlat)
            assertTrue(pill.material > 0 && pill.glassPresence > 0)
            assertTrue(pill.liveSize(Size(60f, 40f), Size(90f, 60f)).height > 40f)
            while (!pill.isFlat && clock.frames < 299) yield()
            assertEquals(2f, pill.position, 0.001f)
            assertTrue(pill.isFlat)
        }
    }

    @Test fun reducedMotionMovesDirectly() = runBlocking(Clock()) {
        val pill = GlassPillMotion(this, 2)
        pill.reduceMotion = true
        pill.animateTo(0)
        assertTrue(pill.isFlat)
        assertEquals(0f, pill.position, 0f)
    }
}
