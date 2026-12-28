package com.mochyy.mochymusic.playback

import com.mochyy.mochymusic.crossmix.CrossmixPlan
import com.mochyy.mochymusic.crossmix.CrossmixStyle

/** All fade lengths are listening time. ExoPlayer reports positions in media time. */
internal fun remainingListeningMs(duration: Long, position: Long, speed: Float): Long {
    if (duration <= 0 || position >= duration) return 0
    return ((duration - position.coerceAtLeast(0)) / speed.coerceIn(0.25f, 4f).toDouble()).toLong()
}

internal object TransitionTiming {
    const val PrepareMs = 9_000L
    const val MinFadeMs = 250L

    // Re-read the playhead after sleeping. A seek, stall or changed speed invalidates wall time.
    fun wakeAfterMs(remaining: Long, window: Long): Long =
        ((remaining - window).coerceAtLeast(0L) / 2).coerceIn(10L, 5_000L)

    // Keep time for a real blend and opening the second decoder even on a slow network.
    fun analysisBudget(remaining: Long): Long =
        (remaining - PrepareMs - 10_000L).coerceIn(0, 60_000L)

    /** A seek may have passed the chosen beat. Never move a beat match or a user cue off its grid.
     * Use the planner's untimed filter blend (or smooth fade) in the time actually left. */
    fun fitAutomatic(
        plan: CrossmixPlan, endMs: Long, positionMs: Long, speed: Float, alwaysMix: Boolean,
    ): CrossmixPlan? {
        if (plan.mixIt != null) return plan
        val first = plan.outMediaAt(minOf(plan.inStartBeat, 0f))
        if (first - positionMs >= CrossmixDirector.MinArmLeadMs) return plan
        val left = endMs - positionMs
        val arm = maxOf(CrossmixDirector.MinArmLeadMs.toLong() + 250L, (3_000L * speed).toLong())
        val length = minOf(10_000L, left - arm)
        if (length < 1_500L * speed) return null
        val style = if (alwaysMix) CrossmixStyle.FilterSweep else CrossmixStyle.Dampen
        val beats = 16
        val swap = style.swapAt(beats)
        val beatMs = length.toDouble() / beats
        return CrossmixPlan(
            style = style, variation = 0, lengthBeats = beats, swapBeat = swap,
            outStartMs = endMs - length, outBeatMs = beatMs, inCueMs = (swap * beatMs).toLong(),
            inMediaPerBeat = beatMs, inSpeed = 1f, beatMatched = false, inStartBeat = 0f,
        )
    }
}
