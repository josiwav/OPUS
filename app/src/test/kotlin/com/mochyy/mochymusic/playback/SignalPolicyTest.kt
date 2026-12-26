package com.mochyy.mochymusic.playback

import com.mochyy.mochymusic.eq.audio.limitedGain
import org.junit.Assert.*
import org.junit.Test

class SignalPolicyTest {
    @Test fun preserveContinuousOrUnknownAlbumBoundaries() {
        assertTrue(preserveBoundary("one", "one", 0, 0))
        assertTrue(preserveBoundary("one", "one", null, 500))
        assertTrue(preserveBoundary("one", "one", 400, 400))
        assertFalse(preserveBoundary("one", "one", 401, 0))
        assertFalse(preserveBoundary("one", "two", 0, 0))
        assertFalse(preserveBoundary(null, null, null, null))
    }

    @Test fun releaseCannotPushSamplesAboveCeiling() {
        var gain = 1f
        repeat(480000) {
            val peak = (it % 1000) * 0.01f
            gain = limitedGain(peak, gain, .001f)
            assertTrue(gain in 0f..1f && peak * gain <= .944001f)
        }
    }
}
