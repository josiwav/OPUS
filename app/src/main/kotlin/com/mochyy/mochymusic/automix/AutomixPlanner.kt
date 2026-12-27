package com.mochyy.mochymusic.automix

import com.mochyy.mochymusic.crossmix.CrossmixPlan
import com.mochyy.mochymusic.playback.preserveBoundary
import com.music.bitchord.playback.smart.MixPlanInput
import com.music.bitchord.playback.smart.MixPlanner
import com.music.bitchord.playback.smart.TrackAnalysis
import kotlin.math.roundToLong

internal fun planAutomix(
    outgoing: TrackAnalysis,
    incoming: TrackAnalysis,
    durationMs: Long,
    outAlbum: String?,
    inAlbum: String?,
    minStartMs: Double,
    tempoMatch: Boolean,
): CrossmixPlan? {
    val tailMs = MixPlanner.soundEnd(outgoing, durationMs / 1_000.0)?.let { durationMs - (it * 1_000).roundToLong() }
        ?: outgoing.contentEndTime.takeIf { outgoing.isUsable && it > 0 }?.let { durationMs - (it * 1_000).roundToLong() }
    val leadMs = (MixPlanner.soundStart(incoming) ?: incoming.audibleStartTime)?.let { (it * 1_000).roundToLong() }
    return MixPlanner.plan(
        MixPlanInput(
            out = outgoing,
            into = if (tempoMatch) incoming else incoming.copy(beatConfidence = 0.0, headBeats = null, tailBeats = null),
            outId = outgoing.trackId,
            inId = incoming.trackId,
            outDurationSec = durationMs / 1_000.0,
            inDurationSec = incoming.duration,
            earliestOutSec = minStartMs / 1_000,
            seamReason = "Continuous album".takeIf { preserveBoundary(outAlbum, inAlbum, tailMs, leadMs) },
        ),
    ).toOpusPlan()
}
