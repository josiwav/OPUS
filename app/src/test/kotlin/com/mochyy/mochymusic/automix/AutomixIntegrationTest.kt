package com.mochyy.mochymusic.automix

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.mochyy.mochymusic.eq.audio.VolumeCurve
import com.mochyy.mochymusic.playback.audio.CrossmixTransitionAudioProcessor
import com.mochyy.mochymusic.playback.audio.automixGain
import com.music.bitchord.playback.TransitionFilterProcessor
import com.music.bitchord.playback.audio.AudioBlock
import com.music.bitchord.playback.audio.PcmBoundary
import com.music.bitchord.playback.smart.*
import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

class AutomixIntegrationTest {
    private fun song(id: String, tempo: Double, seconds: Double) = TrackAnalysis(
        trackId = id, status = TrackAnalysis.STATUS_READY, duration = seconds,
        bpm = tempo, beatInterval = 60.0 / tempo, beatConfidence = 0.95,
        firstBeat = 0.5, downbeats = listOf(0.5), introEndTime = 16.0,
        key = "A minor", keyConfidence = 0.9, outroStartTime = seconds * 0.9,
        energyCurve = List(240) { EnergySample(it * seconds / 240, 0.5) },
    )

    @Test fun followsBitChordPlanOverTheEntirePlaybackWindow() {
        for (duration in listOf(32L, 45L, 180L, 240L)) {
            for (tempo in listOf(85.0, 120.0, 125.0, 155.0, null)) {
                val a = song("a", 120.0, duration.toDouble())
                val b = if (tempo == null) TrackAnalysis(trackId = "b") else song("b", tempo, 180.0)
                for (position in listOf(0L, duration / 2, duration - 15, duration - 4)) {
                    val reference = MixPlanner.plan(MixPlanInput(
                        a, b, "a", "b", a.duration, 180.0, position + 1.0, maxBars = 16,
                    ))
                    val actual = planAutomix(a, b, duration * 1000, 180000, position * 1000, false, null)
                    assertEquals(MixPlanner.toTransitionPlan(reference), actual)
                }
            }
        }
    }

    @Test fun comparesTheWholeBitChordBylineWhenDecidingAnAlbumJoin() {
        assertTrue(sameAutomixAlbum(" Set ", "A, B", "set", " a, b "))
        assertFalse(sameAutomixAlbum("Set", "A, B", "Set", "A, C"))
        assertFalse(sameAutomixAlbum("Set", "A", "Set", "A, B"))
        assertFalse(sameAutomixAlbum(null, "A", null, "A"))
    }

    @Test fun keepsSeamForAnAlbumEvenWhenThereIsSilence() {
        val a = song("a", 120.0, 180.0).copy(contentEndTime = 175.0)
        val b = song("b", 120.0, 180.0).copy(audibleStartTime = 2.0)
        val actual = planAutomix(a, b, 180000, 180000, 0, true, null)
        assertEquals(TransitionStyle.GAPLESS, actual.transitionStyle)
        assertEquals(80L, actual.fadeMs)
        assertTrue(actual.incomingCueTime > 0)
    }

    @Test fun protectsLateSeeksButDoesNotSuppressNaturalPlay() {
        val a = song("a", 120.0, 180.0)
        val b = song("b", 120.0, 180.0)
        val normal = planAutomix(a, b, 180000, 180000, 0, false, null)
        assertNotEquals(TransitionStyle.GAPLESS, normal.transitionStyle)
        for (seek in listOf(175.0, normal.transitionStart - 3)) {
            val actual = planAutomix(a, b, 180000, 180000, (seek * 1000).toLong(), false, seek)
            assertEquals(TransitionStyle.GAPLESS, actual.transitionStyle)
        }
    }

    @Test fun comparesPcm16AgainstTheOriginalFloatPathForEveryStyleAndBothDecks() {
        val rate = 48000
        val frames = 512
        val input = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.nativeOrder())
        val block = AudioBlock(2, frames)
        for (style in MixStyles.ALL.values) for (leaving in listOf(true, false)) {
            val opus = CrossmixTransitionAudioProcessor()
            opus.configure(AudioProcessor.AudioFormat(rate, 2, C.ENCODING_PCM_16BIT))
            opus.flush()
            opus.beginAutomix()
            assertFalse(opus.canBypass())
            val original = TransitionFilterProcessor().apply { configure(rate, 2) }
            repeat(64) { step ->
                val t = step / 63.0
                fun lane(key: MixLane) = MixStyles.value(style, leaving, key, t).toFloat()
                for (filter in listOf(original, opus.bitChord)) {
                    filter.setCutoffs(lane(MixLane.LP), lane(MixLane.HP))
                    filter.setEq(lane(MixLane.LOW), lane(MixLane.MID), lane(MixLane.HIGH))
                    if (leaving && style.echoes) filter.setEcho(0.05f, lane(MixLane.ECHO), lane(MixLane.GAIN))
                }
                input.clear()
                block.reset(frames)
                for (i in 0 until frames * 2) {
                    val freq = if (i % 2 == 0) 150 else 4000
                    val sample = (12000 * sin(2 * PI * freq * (step * frames + i / 2) / rate)).toInt().toShort()
                    input.putShort(sample)
                    block.samples[i] = sample / 32768f
                }
                original.process(block)
                input.flip()
                opus.queueInput(input)
                val actual = opus.getOutput().order(ByteOrder.nativeOrder())
                assertEquals(frames * 4, actual.remaining())
                for (i in 0 until frames * 2) {
                    assertEquals(PcmBoundary.clamp16FromFloat(block.samples[i]).toInt(), actual.short.toInt())
                }
            }
            opus.endAutomix()
            assertTrue(opus.canBypass())
            opus.reset()
        }
    }

    @Test fun preservesBitChordFaderRatioWhenTheUserEnablesAVolumeCurve() {
        val curve = VolumeCurve(enabled = true, exponent = 2f)
        assertEquals(0.125f, automixGain(curve, 0.5f, 0.25f), 0f)
        assertEquals(0f, automixGain(curve, 0f, 0.25f), 0f)
        assertEquals(curve.gain(0.25f), automixGain(curve, -1f, 0.25f), 0f)
        assertEquals(0.25f, automixGain(null, 0.5f, 0.25f), 0f)
    }

    @Test fun compensatesForAudioQueuedAheadAndResetsOnSeek() {
        val opus = CrossmixTransitionAudioProcessor()
        opus.configure(AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_16BIT))
        opus.flush()
        opus.onInputTimestamp(5_000_000)
        opus.advanceIdleClock(4800 * 4)
        assertEquals(600L, opus.leadMs(4500))
        opus.flush()
        assertEquals(0L, opus.leadMs(0))
    }
}
