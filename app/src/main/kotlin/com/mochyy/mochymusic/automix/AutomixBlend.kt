package com.mochyy.mochymusic.automix

import com.mochyy.mochymusic.crossmix.CrossmixPlan
import com.mochyy.mochymusic.crossmix.CrossmixRole
import com.mochyy.mochymusic.crossmix.CrossmixStyle
import com.mochyy.mochymusic.crossmix.FxParams
import com.music.bitchord.playback.smart.MixLane
import com.music.bitchord.playback.smart.MixPlan
import com.music.bitchord.playback.smart.MixPlanner
import com.music.bitchord.playback.smart.MixStyle
import com.music.bitchord.playback.smart.MixStyleId
import com.music.bitchord.playback.smart.MixStyles
import com.music.bitchord.playback.smart.echoTailSeconds
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** The original BitChord style, driven by the same media clock as the two OPUS players. */
data class AutomixBlend internal constructor(
    val style: MixStyle,
    val cueMs: Double,
    val echoSeconds: Double,
    val tailBeats: Int,
) {
    fun evaluate(role: CrossmixRole, beat: Float, lengthBeats: Float, musicalBeatMs: Double, params: FxParams) {
        params.reset()
        val outgoing = role == CrossmixRole.Outgoing
        if (beat < 0f || !outgoing && beat / lengthBeats < style.inStartsAt - 0.001) {
            params.gain = if (outgoing) 1f else 0f
            return
        }
        val progress = (beat / lengthBeats).toDouble().coerceIn(0.0, 1.0)
        fun value(lane: MixLane) = MixStyles.value(style, outgoing, lane, progress)
        params.gain = value(MixLane.GAIN).toFloat().coerceIn(0f, 1f)
        params.lowBand = dbToGain(value(MixLane.LOW))
        params.midBand = dbToGain(value(MixLane.MID))
        params.highBand = dbToGain(value(MixLane.HIGH))
        params.lowCutHz = value(MixLane.HP).toFloat()
        params.highCutHz = value(MixLane.LP).toFloat()
        if (outgoing && echoSeconds > 0) {
            params.echoSend = value(MixLane.ECHO).toFloat().coerceIn(0f, 1f)
            params.echoBeats = (echoSeconds * 1_000 / musicalBeatMs).toFloat()
            params.echoFeedback = 0.4f
            params.echoTone = 1f
        }
    }

    private fun dbToGain(db: Double) = 10.0.pow(db / 20.0).toFloat()
}

/** Off-grid blends use a synthetic clock; it never changes playback tempo. */
internal fun MixPlan.toOpusPlan(): CrossmixPlan? {
    val plan = MixPlanner.toTransitionPlan(this)
    if (style.id == MixStyleId.SEAM || plan.fadeSeconds <= 0) return null
    val beatMs = plan.beatSeconds.takeIf { it > 0 }?.times(1_000) ?: 500.0
    val length = (plan.fadeSeconds * 1_000 / beatMs).toFloat()
    val inStart = (inStartDelaySec * 1_000 / beatMs).toFloat()
    val swap = bassSwapAt?.let { (it * length).toFloat() } ?: inStart
    val incomingBeatMs = beatMs * plan.incomingPlaybackRate
    val cueMs = plan.incomingCueTime * 1_000
    return CrossmixPlan(
        style = CrossmixStyle.SilkBlend,
        variation = 0,
        lengthBeats = length.roundToInt(),
        swapBeat = swap.roundToInt(),
        outStartMs = (plan.transitionStart * 1_000).roundToLong(),
        outBeatMs = beatMs,
        inCueMs = (cueMs + (swap - inStart) * incomingBeatMs).roundToLong(),
        inMediaPerBeat = incomingBeatMs,
        inSpeed = plan.incomingPlaybackRate.toFloat(),
        beatMatched = style.beatMatched,
        inStartBeat = inStart,
        exactLengthBeats = length,
        exactSwapBeat = swap,
        automix = AutomixBlend(
            style, cueMs, plan.echoSeconds, ceil(echoTailSeconds(plan.echoSeconds) * 1_000 / beatMs - 1e-9).toInt(),
        ),
    )
}
