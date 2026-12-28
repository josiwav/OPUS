package com.mochyy.mochymusic.playback

import com.mochyy.mochymusic.crossmix.CrossmixPlan
import com.mochyy.mochymusic.crossmix.CrossmixStyle
import org.junit.Assert.*
import org.junit.Test

class TransitionTimingTest {
    @Test fun autoAndManualUseListeningTimeAndCatchUpAfterSeek() {
        for (length in listOf(1_000L, 5_000L, 12_000L, 20_000L)) {
            for (speed in listOf(0.5f, 1f, 1.5f, 2f)) {
                val atTrigger = 180_000L - (length * speed).toLong()
                assertEquals(length, remainingListeningMs(180_000L, atTrigger, speed))
                assertEquals(length / 2, remainingListeningMs(180_000L, (atTrigger + 180_000L) / 2, speed))
                assertTrue(remainingListeningMs(180_000L, atTrigger - 1000, speed) > length)
            }
        }
        assertEquals(0L, remainingListeningMs(Long.MIN_VALUE + 1, 0, 1f))
        assertEquals(0L, remainingListeningMs(50_000, 50_001, 1f))
    }

    @Test fun slowNetworkCannotSpendTheWholeOverlapOnAnalysis() {
        assertEquals(0L, TransitionTiming.analysisBudget(8_000))
        assertEquals(11_000L, TransitionTiming.analysisBudget(30_000))
        assertEquals(60_000L, TransitionTiming.analysisBudget(200_000))
        assertTrue(TransitionTiming.wakeAfterMs(9_300, 9_000) < 300)
    }

    private val original = CrossmixPlan(
        style = CrossmixStyle.FilterSweep, variation = 0, lengthBeats = 16,
        swapBeat = 8, outStartMs = 160_000, outBeatMs = 500.0,
        inCueMs = 5000, inMediaPerBeat = 500.0, inSpeed = 1f,
        beatMatched = true, inStartBeat = -2f,
    )

    @Test fun keepsOnTimePlanAndProtectsTooShortEndings() {
        assertSame(original, TransitionTiming.fitAutomatic(original, 180_000, 150_000, 1f, true))
        assertNull(TransitionTiming.fitAutomatic(original, 180_000, 179_700, 1f, true))
    }

    @Test fun latePlanFitsActualTailWithTimeToPrepareAndNoPhantomBeatMatch() {
        for (alwaysMix in listOf(false, true)) {
            val compact = requireNotNull(TransitionTiming.fitAutomatic(original, 180_000, 172_000, 1f, alwaysMix))
            assertEquals(if (alwaysMix) CrossmixStyle.FilterSweep else CrossmixStyle.Dampen, compact.style)
            assertFalse(compact.beatMatched)
            assertEquals(0L, compact.inStartMs)
            assertTrue(compact.outStartMs > 172_000 + CrossmixDirector.MinArmLeadMs)
            assertEquals(180_000.0, compact.outMediaAt(compact.effectiveLengthBeats), 0.01)
        }
    }
}
