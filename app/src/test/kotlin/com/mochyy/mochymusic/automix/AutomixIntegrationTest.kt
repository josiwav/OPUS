package com.mochyy.mochymusic.automix

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.mochyy.mochymusic.crossmix.CrossmixRole
import com.mochyy.mochymusic.crossmix.CrossmixStyle
import com.mochyy.mochymusic.crossmix.FxParams
import com.mochyy.mochymusic.playback.CrossmixDirector
import com.mochyy.mochymusic.playback.audio.CrossmixTransitionAudioProcessor
import com.music.bitchord.playback.TransitionFilter
import com.music.bitchord.playback.smart.MixLane
import com.music.bitchord.playback.smart.MixPlanInput
import com.music.bitchord.playback.smart.MixPlanner
import com.music.bitchord.playback.smart.MixStyleId
import com.music.bitchord.playback.smart.MixStyles
import com.music.bitchord.playback.smart.TrackAnalysis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

class AutomixIntegrationTest {
    private val outgoing = TrackAnalysis(trackId = "outgoing")
    private val incoming = TrackAnalysis(trackId = "incoming")

    @Test fun usesOriginalFallbackAndKeepsContinuousAlbumsGapless() {
        val plan = checkNotNull(planAutomix(outgoing, incoming, 180_000, null, null, 0.0, true))
        assertEquals(MixStyleId.CROSSFADE, plan.automix?.style?.id)
        assertEquals(1f, plan.inSpeed, 0f)
        assertEquals(8_000.0, plan.effectiveLengthBeats * plan.outBeatMs, 0.01)
        assertEquals(0L, plan.inStartMs)
        assertNull(planAutomix(outgoing, incoming, 180_000, "album", "album", 0.0, true))
        assertNull(planAutomix(outgoing, incoming, 180_000, null, null, 179_990.0, true))
    }

    @Test fun preservesFractionalWindowsTempoAndDelayedEntryInTheOpusClock() {
        val original = MixPlanner.plan(
            MixPlanInput(outgoing, incoming, "outgoing", "incoming", 180.0, 180.0, 0.0),
        ).copy(
            style = MixStyles[MixStyleId.BEAT_ECHO_OUT],
            mixOutSec = 162.533,
            mixInSec = 17.254,
            inStartDelaySec = 0.0,
            durationSec = 8.58,
            rate = 1.06,
            beatSec = 0.53625,
            bassSwapAt = 0.5,
        )
        val plan = checkNotNull(original.toOpusPlan())
        assertEquals(17_254L, plan.inStartMs)
        assertEquals(8_580.0, plan.effectiveLengthBeats * plan.outBeatMs, 0.002)
        assertEquals(162_533.0, plan.outMediaAt(plan.inStartBeat), 0.002)
        assertEquals(2_145 * 1.06, plan.inMediaAt(plan.inStartBeat + 4) - plan.inStartMs, 0.002)
        assertEquals(162_533.0 - 150.0 / 1.06 - 225.0, CrossmixDirector.computePlayAtMs(plan, 150.0, 225.0, 1f, 0.0), 0.002)
        assertEquals(5, plan.effectiveTailBeats)

        val delayedStyle = MixStyles[MixStyleId.ECHO_OUT]
        val delayed = checkNotNull(original.copy(
            style = delayedStyle, inStartDelaySec = delayedStyle.inStartsAt * original.durationSec,
            rate = 1.0, bassSwapAt = null,
        ).toOpusPlan())
        assertEquals(17_254L, delayed.inStartMs)
        assertEquals(162_533.0 + 8_580 * delayedStyle.inStartsAt, delayed.outMediaAt(delayed.inStartBeat), 0.002)
    }

    @Test fun rendersOriginalGainEqCutoffAndEchoLanes() {
        val style = MixStyles[MixStyleId.BEAT_ECHO_OUT]
        val plan = AutomixBlend(style, 0.0, 0.5, 5)
        val params = FxParams()
        plan.evaluate(CrossmixRole.Incoming, -1f, 16f, 500.0, params)
        assertEquals(0f, params.gain, 0f)
        plan.evaluate(CrossmixRole.Outgoing, 12f, 16f, 500.0, params)
        assertEquals(MixStyles.value(style, true, MixLane.GAIN, 0.75), params.gain.toDouble(), 1e-6)
        assertEquals(MixStyles.value(style, true, MixLane.ECHO, 0.75), params.echoSend.toDouble(), 1e-6)
        assertEquals(0.4f, params.echoFeedback, 0f)
        assertEquals(1f, params.echoBeats, 0f)
        val sweep = MixStyles[MixStyleId.FILTER_SWEEP]
        AutomixBlend(sweep, 0.0, 0.0, 0).evaluate(CrossmixRole.Incoming, 4f, 16f, 500.0, params)
        assertEquals(MixStyles.value(sweep, false, MixLane.HP, 0.25), params.lowCutHz.toDouble(), 0.001)
        assertEquals(10.0.pow(MixStyles.value(sweep, false, MixLane.LOW, 0.25) / 20), params.lowBand.toDouble(), 1e-6)
        assertEquals(0f, params.echoSend, 0f)
    }

    @Test fun originalFilterAttenuatesTheLowToneAndPreservesTheHighTone() {
        val filter = TransitionFilter()
        val sampleRate = 48_000
        filter.configure(2, sampleRate)
        filter.setCutoffs(TransitionFilter.OPEN_HZ, 900f)
        var lowEnergy = 0.0
        var highEnergy = 0.0
        repeat(sampleRate) { frame ->
            if (frame % TransitionFilter.GLIDE_FRAMES == 0) filter.advance()
            val low = filter.filter(0, sin(2 * PI * 150 * frame / sampleRate).toFloat()).toDouble()
            val high = filter.filter(1, sin(2 * PI * 4_000 * frame / sampleRate).toFloat()).toDouble()
            if (frame >= sampleRate / 2) {
                lowEnergy += low * low
                highEnergy += high * high
            }
        }
        assertTrue(highEnergy > 10_000)
        assertTrue(lowEnergy < highEnergy / 1_000)
    }

    @Test fun theOpusRendererMutesTheDelayedDeckUntilItsEntry() {
        val processor = CrossmixTransitionAudioProcessor()
        val style = MixStyles[MixStyleId.ECHO_OUT]
        val anchorMs = 1_000.0
        val sampleRate = 8_000
        processor.configure(AudioProcessor.AudioFormat(sampleRate, 1, C.ENCODING_PCM_16BIT))
        processor.flush()
        processor.arm(
            CrossmixTransitionAudioProcessor.Script(
                role = CrossmixRole.Incoming,
                style = CrossmixStyle.SilkBlend,
                variation = 0,
                lengthBeats = 8f,
                anchorMs = anchorMs,
                mediaPerBeatMs = 500.0,
                musicalBeatMs = 500.0,
                endBeat = 16f,
                calibrationMs = anchorMs,
                calibrationNanos = 0L,
                automix = AutomixBlend(style, 0.0, 0.5, 5),
            ),
        )
        fun peakAt(positionMs: Long): Int {
            processor.onInputTimestamp(positionMs * 1_000)
            val input = ByteBuffer.allocateDirect(1_600).order(ByteOrder.nativeOrder())
            repeat(800) { frame ->
                input.putShort((10_000 * sin(2 * PI * 1_000 * frame / sampleRate)).toInt().toShort())
            }
            input.flip()
            processor.queueInput(input)
            val output = processor.getOutput()
            var peak = 0
            while (output.remaining() >= 2) peak = maxOf(peak, abs(output.short.toInt()))
            return peak
        }
        try {
            assertTrue(peakAt(1_000) <= 1)
            assertTrue(peakAt(4_600) >= 8_000)
        } finally {
            processor.clear()
        }
    }

    @Test fun unknownTempoStillProducesATransition() {
        val tracks = listOf(outgoing, incoming).map {
            it.copy(status = TrackAnalysis.STATUS_READY, bpm = 120.0, beatInterval = 0.5, beatConfidence = 0.99)
        }
        val plan = planAutomix(tracks[0], tracks[1], 180_000, null, null, 0.0, tempoMatch = false)
        assertNotNull(plan)
        assertEquals(1f, checkNotNull(plan).inSpeed, 0f)
    }
}
