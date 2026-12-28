package com.mochyy.mochymusic.automix

import com.music.bitchord.playback.smart.*

// TeamBitChord/BitChord 7709344, CrossfadeController.considerSmartTransition.
// Keep the natural plan for seek decisions and keep SEAM as an audible transition.
internal fun planAutomix(
    outgoing: TrackAnalysis,
    incoming: TrackAnalysis,
    durationMs: Long,
    nextDurationMs: Long,
    positionMs: Long,
    sameAlbum: Boolean,
    seekSeconds: Double?,
): TransitionPlan {
    val durationSec = durationMs / 1000.0
    val input = MixPlanInput(
        out = outgoing,
        into = incoming,
        outId = outgoing.trackId,
        inId = incoming.trackId,
        outDurationSec = durationSec,
        inDurationSec = nextDurationMs / 1000.0,
        earliestOutSec = positionMs / 1000.0 + 1.0,
        maxBars = 16,
    )
    val natural = MixPlanner.plan(input)
    val seam = when {
        sameAlbum -> "same album: gapless, as the album runs"
        seekSeconds == null -> null
        durationSec > 0 && durationSec - seekSeconds < 10.0 -> "seeked too near the end: gapless"
        seekSeconds < natural.mixOutSec && natural.mixOutSec < seekSeconds + 10.5 - 1e-6 ->
            "seeked just before the mix: gapless"
        else -> null
    }
    val mix = if (seam != null) MixPlanner.plan(input.copy(seamReason = seam)) else natural
    return MixPlanner.toTransitionPlan(mix)
}

internal fun sameAutomixAlbum(
    titleA: CharSequence?, artistA: CharSequence?,
    titleB: CharSequence?, artistB: CharSequence?,
): Boolean {
    val title = titleA?.toString()?.trim().orEmpty()
    return title.isNotEmpty() && title.equals(titleB?.toString()?.trim(), ignoreCase = true) &&
        artistA?.toString()?.trim().orEmpty().equals(artistB?.toString()?.trim().orEmpty(), ignoreCase = true)
}
