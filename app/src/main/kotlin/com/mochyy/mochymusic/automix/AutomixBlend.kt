package com.mochyy.mochymusic.automix

import android.os.SystemClock
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.mochyy.mochymusic.extensions.metadata
import com.mochyy.mochymusic.playback.CrossmixDirector
import com.music.bitchord.playback.TransitionFilterProcessor
import com.music.bitchord.playback.TransitionFilters
import com.music.bitchord.playback.smart.*
import kotlinx.coroutines.*
import kotlin.math.*

/**
 * BitChord CrossfadeController (7709344) smart playback path.
 * OPUS owns player creation, the session, volume/focus and queue order.
 * All transport and filter targets run on the player looper.
 */
@UnstableApi
internal class AutomixBlend(
    private val host: CrossmixDirector.Host,
    private val repository: AutomixAnalysisRepository,
    private val out: ExoPlayer,
    private val item: MediaItem,
    private val next: MediaItem,
    private val nextIndex: Int,
    private val seekSeconds: Double?,
) {
    private var base = host.baseParameters()
    private val duration = out.duration
    private val index = out.currentMediaItemIndex
    private val originalHold = out.pauseAtEndOfMediaItems
    private var held = false
    private var incoming: ExoPlayer? = null
    private var handedOff = false
    private var closed = false
    var fading = false
        private set
    val active get() = incoming != null
    private var outgoingAnalysis = TrackAnalysis(trackId = item.mediaId)
    private var incomingAnalysis = TrackAnalysis(trackId = next.mediaId)
    private lateinit var lanes: Lanes
    private var fadeEndMs = 0L
    private var fadeMs = 0L
    private var incomingCueTimeMs = 0L
    private var incomingPlaybackRate = 1.0
    private var outgoingPlaybackRate = 1.0
    private val mediaRatio get() = incomingPlaybackRate / outgoingPlaybackRate
    private var incomingStarted = false
    private var rampStep = 0
    private var rampSteps = 0
    private var rampStepMs = 0L
    private var rampStartMs = 0L
    private var nudgeUntil = 0L
    private var lockQuietUntil = 0L
    private var lockCount = 0
    private val lockErrors = DoubleArray(LOCK_SAMPLES)
    private val beatScratch = DoubleArray(2)
    private val outClock = PositionClock()
    private val inClock = PositionClock()
    private var sleepFading = false
    private var inGain = 0f
    private var outGain = 1f
    private var headroom = 1f

    private val tracks = object : TransitionFilters {
        private val leaving get() = host.processorFor(out)
        private val arriving get() = incoming?.let { host.processorFor(it) }
        override fun incomingLeadMs() = arriving?.leadMs(incoming?.currentPosition ?: 0) ?: 0L
        override fun outgoingLeadMs() = leaving?.leadMs(out.currentPosition) ?: 0L
        override fun incoming(lowPassHz: Float, highPassHz: Float) {
            arriving?.bitChord?.setCutoffs(lowPassHz, highPassHz)
        }
        override fun outgoing(lowPassHz: Float, highPassHz: Float) {
            leaving?.bitChord?.setCutoffs(lowPassHz, highPassHz)
        }
        override fun incomingEq(lowDb: Float, midDb: Float, highDb: Float) {
            arriving?.bitChord?.setEq(lowDb, midDb, highDb)
        }
        override fun outgoingEq(lowDb: Float, midDb: Float, highDb: Float) {
            leaving?.bitChord?.setEq(lowDb, midDb, highDb)
        }
        override fun outgoingEcho(delaySeconds: Float, send: Float, dry: Float) {
            leaving?.bitChord?.setEcho(delaySeconds, send, dry)
        }
    }

    fun volumeChanged() {
        if (!fading || closed) return
        val master = host.automixVolume()
        host.processorFor(out)?.automixMaster = master
        incoming?.let { host.processorFor(it)?.automixMaster = master }
        val level = master * headroom
        incoming?.volume = inGain * level
        out.volume = outGain * level
    }

    // Acquisition never stalls the playback clock. Re-evaluate when models arrive.
    private suspend fun analyse() {
        do {
            val state = repository.modelState
            repository.analyze(item, true)?.let { outgoingAnalysis = it }
            repository.analyze(next, false)?.let { incomingAnalysis = it }
            repository.analyze(next, true)?.let { incomingAnalysis = it }
            if (state.first && state.second) return
            while (!closed && incoming == null && state == repository.modelState) delay(IDLE_STEP_MS)
        } while (!closed && incoming == null)
    }

    suspend fun run(jump: Boolean, seek: (Long) -> Unit) = coroutineScope {
        if (closed || nextIndex == index || item.metadata?.isVideoSong == true || next.metadata?.isVideoSong == true) return@coroutineScope
        val worker = launch { analyse() }
        try {
            if (jump) withTimeoutOrNull(10_000) {
                while (!worker.isCompleted && (!outgoingAnalysis.isUsable || !incomingAnalysis.isUsable)) delay(100)
            }
            val timeline = out.currentTimeline
            val nextDuration = if (nextIndex in 0 until timeline.windowCount) {
                timeline.getWindow(nextIndex, Timeline.Window()).durationMs
            } else 0L
            val nextMs = nextDuration.takeIf { it > 0 } ?: ((next.metadata?.duration ?: 0) * 1000L).coerceAtLeast(0)
            val album = host.keepAlbumTogether() && sameAlbum(item, next)
            var preview = jump
            var sleepPlan: TransitionPlan? = null
            while (isActive && !closed && validPair()) {
                if (!out.isPlaying && !preview) {
                    delay(IDLE_STEP_MS)
                    continue
                }
                if (!host.sleepAfterTrack()) sleepPlan = null
                val plan = sleepPlan ?: planAutomix(outgoingAnalysis, incomingAnalysis, duration, nextMs,
                    if (preview) 0 else out.currentPosition, album, if (preview) null else seekSeconds)
                if (plan.fadeMs <= 0) return@coroutineScope
                val start = (plan.transitionStart * 1000).roundToLong()
                val beatMs = (plan.beatSeconds * 1000).roundToLong()
                val rampMs = if (beatMs > 0) rampStepsFor(plan.outgoingPlaybackRate) * beatMs else 0
                if (preview) {
                    preview = false
                    seek((start - ARM_LEAD_MS - rampMs - 2000).coerceAtLeast(0))
                    continue
                }
                if (host.sleepAfterTrack()) {
                    // Once within the arming window, keep the timer target fixed.
                    // Replanning with a 1 s lead up to the last tick would move it away.
                    if (start - out.currentPosition <= ARM_LEAD_MS) sleepPlan = plan
                    if (start > out.currentPosition) {
                        delay(IDLE_STEP_MS)
                        continue
                    }
                    sleepFade(plan.fadeMs)
                    if (out.playWhenReady) continue
                    return@coroutineScope
                }
                val left = duration - out.currentPosition
                val limit = maxReadAheadMs(out)
                val arm = start - out.currentPosition <= ARM_LEAD_MS + rampMs
                if (!held && left > limit && (arm || left <= limit + HOLD_AHEAD_MS)) {
                    held = true
                    out.pauseAtEndOfMediaItems = true
                }
                if (arm) {
                    play(plan, beatMs)
                    if (!handedOff && !closed && (!out.playWhenReady || host.sleepAfterTrack())) continue
                    return@coroutineScope
                }
                delay(IDLE_STEP_MS)
            }
        } finally {
            worker.cancel()
            close()
        }
    }

    private suspend fun sleepFade(span: Long) {
        val start = out.currentPosition
        sleepFading = true
        try {
            while (!closed && host.sleepAfterTrack() && validPair()) {
                val progress = ((out.currentPosition - start).coerceAtLeast(0L).toFloat() / span).coerceIn(0f, 1f)
                out.volume = host.automixVolume() * cos(progress * PI.toFloat() / 2f)
                if (progress >= 1f || out.playbackState == Player.STATE_ENDED || out.playbackState == Player.STATE_IDLE) {
                    host.finishSleep()
                    out.pause()
                    return
                }
                delay(FADE_STEP_MS)
            }
        } finally {
            if (!closed) out.volume = host.automixVolume()
            sleepFading = false
        }
    }

    // A held end must never strand playback if the incoming source is late.
    fun onHeldEnd(): Boolean {
        if (!held || handedOff || closed || host.currentPlayer !== out || host.sleepAfterTrack()) return false
        held = false
        out.pauseAtEndOfMediaItems = originalHold
        val into = incoming
        if (fading && into != null) {
            into.play()
            handOff(into)
        } else {
            close()
            out.play()
        }
        return true
    }

    private fun validPair() = host.currentPlayer === out && out.currentMediaItemIndex == index &&
        out.currentMediaItem?.mediaId == item.mediaId && host.nextIndex() == nextIndex &&
        nextIndex in 0 until out.mediaItemCount && out.getMediaItemAt(nextIndex).mediaId == next.mediaId &&
        host.crossmixBlocker() == null

    private suspend fun play(plan: TransitionPlan, beatMs: Long) {
        base = host.baseParameters()
        rampStep = 0
        val left = host.processorFor(out) ?: return
        if (!left.canRender) return
        lanes = lanesFor(plan)
        fadeMs = plan.fadeMs
        fadeEndMs = (plan.transitionEnd * 1000).roundToLong()
        incomingCueTimeMs = (plan.incomingCueTime * 1000).roundToLong().coerceAtLeast(0L)
        incomingPlaybackRate = plan.incomingPlaybackRate
        outgoingPlaybackRate = plan.outgoingPlaybackRate
        rampSteps = if (beatMs > 0L) rampStepsFor(outgoingPlaybackRate) else 0
        rampStepMs = beatMs
        rampStartMs = fadeEndMs - fadeMs - rampSteps * beatMs
        val deadline = SystemClock.elapsedRealtime() + ARM_TIMEOUT_MS + rampSteps * beatMs
        val into = host.createIncoming(nextIndex, incomingCueTimeMs, base.withSpeed(incomingBaseSpeed()))
        incoming = into
        val right = host.processorFor(into) ?: return
        left.beginAutomix()
        right.beginAutomix()
        into.volume = 0f
        into.skipSilenceEnabled = out.skipSilenceEnabled
        rideLanes(lanes.inStartAt, null)
        into.prepare()
        host.onStatus("AutoMix · ${lanes.style.name}")
        while (!closed) {
            if (!validPair() || into.playerError != null || right.unsupported) return
            if (!out.playWhenReady || host.sleepAfterTrack()) {
                finishBlend(into)
                if (held) out.pauseAtEndOfMediaItems = originalHold
                held = false
                return
            }
            val ready = into.playbackState == Player.STATE_READY
            if (!ready && SystemClock.elapsedRealtime() > deadline) return
            val outgoingAt = (out.currentPosition + tracks.outgoingLeadMs() - (fadeEndMs - fadeMs)).toFloat() / fadeMs
            rideLanes(lanes.inStartAt, outgoingAt.takeIf { it > 0f }?.coerceAtMost(1f))
            if (rampSteps > 0) rampOutgoing(out)
            if (ready && fadeEndMs - out.currentPosition <= fadeMs) break
            delay(ARM_STEP_MS)
        }
        if (closed) return
        fading = true
        host.onMixingChanged(true)
        incomingStarted = lanes.inStartAt <= 0f
        if (incomingStarted) into.playWhenReady = true
        lockQuietUntil = SystemClock.elapsedRealtime() + LOCK_START_MS
        if (rampSteps > rampStep) out.setPlaybackSpeed((base.speed * outgoingPlaybackRate).toFloat())
        while (!closed) {
            if (into.playerError != null || into.playbackState == Player.STATE_IDLE) return
            if (!handedOff) {
                if (!validPair()) return
                if (incomingStarted && into.playWhenReady != out.playWhenReady) into.playWhenReady = out.playWhenReady
            }
            if (driveFade(into)) break
            delay(FADE_STEP_MS)
        }
        if (!closed && handedOff) {
            finishBlend(into)
            ease(into)
        }
    }

    private fun driveFade(player: ExoPlayer): Boolean {
        val span = effectiveFadeSpan(player)
        val wallSpan = span * mediaRatio.toFloat()
        val outPos = outClock.read(out)
        val outRemaining = out.duration.takeIf { it > 0L }?.minus(outPos.toLong())
        val endDrivenProgress = outRemaining?.let { ((span - it).toFloat() / span).coerceIn(0f, 1f) } ?: 0f
        if (!incomingStarted && maxOf(outgoingProgress(outPos), endDrivenProgress) >= lanes.inStartAt) {
            incomingStarted = true
            inClock.reset()
            player.playWhenReady = out.playWhenReady
        }
        val elapsed = (inClock.read(player) - incomingCueTimeMs).coerceAtLeast(0.0).toFloat()
        val heard = maxOf(blendProgress(outPos, elapsed, wallSpan), endDrivenProgress)
        val progress = heard.coerceIn(0f, 1f)
        val incomingAt = if (incomingStarted) {
            (lanes.inStartAt + (elapsed + tracks.incomingLeadMs()) / wallSpan).coerceIn(0f, 1f)
        } else lanes.inStartAt
        val outgoingLead = tracks.outgoingLeadMs() / span.toFloat()
        val outgoingAt = (progress + outgoingLead).coerceIn(0f, 1f)
        inGain = lanes.gain(false, progress)
        outGain = when {
            handedOff && out.currentMediaItemIndex != index -> 0f
            lanes.echo -> 1f
            else -> lanes.gain(true, progress)
        }
        headroom = crossfadeHeadroom(lanes.gain(false, outgoingAt), outgoingLevel(heard + outgoingLead, wallSpan))
        volumeChanged()
        if (lanes.phaseLock) holdPhase(out, player, progress)
        if (!handedOff && (progress >= lanes.handoffAt || (outRemaining != null && outRemaining <= HANDOFF_GUARD_MS))) {
            if (!incomingStarted) {
                incomingStarted = true
                player.playWhenReady = out.playWhenReady
            }
            handOff(player)
        }
        rideLanes(incomingAt, outgoingAt)
        val tailDone = !lanes.echo || heard >= lanes.echoEndsAt + lanes.echoTailMs / wallSpan
        return progress >= 1f && tailDone
    }

    private fun handOff(player: ExoPlayer) {
        if (handedOff || closed) return
        // Keep an autoplay tail appended after the standby queue was copied.
        if (player.mediaItemCount < out.mediaItemCount) {
            player.addMediaItems((player.mediaItemCount until out.mediaItemCount).map(out::getMediaItemAt))
        }
        handedOff = true
        host.promote(player, out)
        volumeChanged()
    }

    private suspend fun ease(player: ExoPlayer) {
        val steps = rampStepsFor(incomingPlaybackRate)
        if (steps == 0) {
            if (player.playbackParameters.speed != base.speed) player.setPlaybackSpeed(base.speed)
            return
        }
        val beat = incomingAnalysis.beatInterval.takeIf { it > 0 }
            ?: incomingAnalysis.bpm.takeIf { it > 0 }?.let { 60.0 / it }
        val interval = beat?.let { (it * 1000).roundToLong() } ?: EASE_FALLBACK_STEP_MS
        var at = player.currentPosition + interval
        var rate = incomingPlaybackRate
        val step = (rate - 1.0) / steps
        player.setPlaybackSpeed((base.speed * rate).toFloat())
        while (!closed && host.currentPlayer === player && abs(rate - 1.0) >= EASE_DONE) {
            delay(FADE_STEP_MS)
            if (player.currentPosition >= at) {
                rate -= step
                player.setPlaybackSpeed((base.speed * rate).toFloat())
                at += interval
            }
        }
    }

    private fun finishBlend(into: ExoPlayer) {
        incoming = null
        host.processorFor(out)?.endAutomix()
        host.processorFor(into)?.endAutomix()
        val current = if (handedOff) into else out
        if (fading) host.onMixingChanged(false)
        fading = false
        current.volume = host.automixVolume()
        if (handedOff) {
            held = false
            host.release(out)
        } else {
            if (rampStep != 0) out.setPlaybackSpeed(base.speed)
            host.discard(into)
        }
    }

    fun close() {
        if (closed) return
        closed = true
        if (sleepFading && host.currentPlayer === out) out.volume = host.automixVolume()
        incoming?.let(::finishBlend)
        if (held && host.currentPlayer === out) out.pauseAtEndOfMediaItems = originalHold
        if (handedOff && host.currentPlayer.playbackParameters.speed != base.speed) host.currentPlayer.setPlaybackSpeed(base.speed)
    }

    // BitChord's Song.toMediaItem sets artist, not albumArtist. OPUS also
    // populates albumArtist with just the first credit, which can mask guests.
    private fun sameAlbum(a: MediaItem, b: MediaItem): Boolean = sameAutomixAlbum(
        a.mediaMetadata.albumTitle, a.mediaMetadata.artist,
        b.mediaMetadata.albumTitle, b.mediaMetadata.artist,
    )

    private fun maxReadAheadMs(player: ExoPlayer): Long {
        val speed = player.playbackParameters.speed.coerceAtLeast(1f)
        return (MEDIA3_READ_AHEAD_LIMIT_MS * speed).roundToLong() + HOLD_SAFETY_MS
    }

    private class Lanes(
        val style: MixStyle = MixStyles[MixStyleId.CROSSFADE],
        val advanced: Boolean = false,
        echoSeconds: Double = 0.0,
    ) {
        val echo = style.echoes && echoSeconds > 0.0
        val echoSecondsF = echoSeconds.toFloat()

        val echoTailMs = (echoTailSeconds(echoSeconds) * 1000).toFloat()

        val echoEndsAt = (style.echoEndsAt ?: 1.0).toFloat()

        val echoFrom = style.out[MixLane.ECHO]?.let { keys ->
            val rise = keys.indexOfFirst { it.value > 0.0 }
            if (rise > 0) keys[rise - 1].at else keys.firstOrNull()?.at ?: 0.0
        }?.toFloat() ?: 1f

        val phaseLock = advanced && style.beatMatched

        val inStartAt = style.inStartsAt.toFloat().coerceIn(0f, 0.9f)


        val handoffAt = maxOf(style.bassSwapAt?.toFloat() ?: HANDOFF_AT, inStartAt + HANDOFF_AFTER_START)

        fun value(outgoing: Boolean, lane: MixLane, x: Float): Float =
            MixStyles.value(style, outgoing, lane, x.toDouble()).toFloat()

        fun gain(outgoing: Boolean, x: Float): Float = value(outgoing, MixLane.GAIN, x.coerceIn(0f, 1f)).coerceIn(0f, 1f)
    }

    private fun lanesFor(plan: TransitionPlan) = Lanes(
        style = MixStyleId.of(plan.mixStyle)?.let { MixStyles[it] } ?: MixStyles[MixStyleId.CROSSFADE],
        advanced = true,
        echoSeconds = plan.echoSeconds,
    )
    private class PositionClock {
        private var player: ExoPlayer? = null
        private var reported = 0L
        private var seenAt = 0L

        fun reset() {
            player = null
        }

        fun read(p: ExoPlayer): Double {
            val now = System.nanoTime()
            val position = p.currentPosition
            if (p !== player || position != reported) {
                seenAt = if (p === player) now - HALF_TICK_NANOS else now
                player = p
                reported = position
            }
            if (!p.isPlaying) return position.toDouble()
            val since = (now - seenAt).coerceIn(0L, MAX_EXTRAPOLATION_NANOS)
            return position + since / 1e6 * p.playbackParameters.speed
        }
    }

    private fun positionMs(player: ExoPlayer): Double =
        if (player === incoming) inClock.read(player) else outClock.read(player)

    private fun effectiveFadeSpan(player: ExoPlayer): Long {
        val remainingIncoming = player.duration
            .takeIf { it > 0L }
            ?.minus(incomingCueTimeMs)
            ?.coerceAtLeast(0L)
        val incomingCap = remainingIncoming?.div(3) ?: Long.MAX_VALUE
        return minOf(fadeMs, incomingCap).coerceAtLeast(1L)
    }

    private fun outgoingProgress(outPositionMs: Double): Float =
        if (fadeMs > 0L && fadeEndMs > 0L) ((outPositionMs - (fadeEndMs - fadeMs)) / fadeMs).toFloat() else 1f

    private fun blendProgress(outPositionMs: Double, elapsedMs: Float, wallSpan: Float): Float =
        if (incomingStarted) {
            lanes.inStartAt + elapsedMs / wallSpan
        } else {
            outgoingProgress(outPositionMs).coerceIn(0f, lanes.inStartAt)
        }

    private fun rideLanes(incomingAt: Float, outgoingAt: Float?) {
        rideSide(outgoing = false, incomingAt)
        if (outgoingAt != null) rideSide(outgoing = true, outgoingAt)
    }

    private fun rideSide(outgoing: Boolean, x: Float) {
        val lowPass = lanes.value(outgoing, MixLane.LP, x)
            .coerceIn(TransitionFilterProcessor.OFF_HZ, TransitionFilterProcessor.OPEN_HZ)
        val highPass = lanes.value(outgoing, MixLane.HP, x)
            .coerceIn(TransitionFilterProcessor.OFF_HZ, TransitionFilterProcessor.OPEN_HZ)
        val low = lanes.value(outgoing, MixLane.LOW, x)
        val mid = lanes.value(outgoing, MixLane.MID, x)
        val high = lanes.value(outgoing, MixLane.HIGH, x)
        if (!outgoing) {
            tracks.incoming(lowPass, highPass)
            tracks.incomingEq(low, mid, high)
            return
        }
        tracks.outgoing(lowPass, highPass)
        tracks.outgoingEq(low, mid, high)
        if (lanes.echo && x >= lanes.echoFrom) {
            tracks.outgoingEcho(lanes.echoSecondsF, lanes.value(true, MixLane.ECHO, x).coerceIn(0f, 1f), lanes.gain(true, x))
        }
    }

    private fun outgoingLevel(progress: Float, wallSpan: Float, style: Lanes = lanes): Float {
        val dry = style.gain(true, progress)
        if (!style.echo) return dry
        val send = style.value(true, MixLane.ECHO, progress.coerceIn(0f, 1f)).coerceIn(0f, 1f)
        val sinceEcho = (progress - style.echoEndsAt) * wallSpan
        val tail = if (sinceEcho > 0f) ECHO_LEVEL * ECHO_DECAY.pow(sinceEcho / (style.echoSecondsF * 1000f)) else 0f
        return maxOf(dry, ECHO_LEVEL * send, tail)
    }

    private fun holdPhase(out: ExoPlayer, into: ExoPlayer, progress: Float) {
        val now = SystemClock.elapsedRealtime()
        if (nudgeUntil != 0L) {
            if (now < nudgeUntil && into.isPlaying) return
            nudgeUntil = 0L
            into.setPlaybackSpeed(incomingBaseSpeed())
            lockQuietUntil = now + LOCK_SETTLE_MS
            lockCount = 0
            return
        }
        if (progress >= LOCK_UNTIL || now < lockQuietUntil) return
        if (!out.isPlaying || !into.isPlaying) {
            lockCount = 0
            return
        }
        val error = phaseError(out, into)
        if (error.isNaN()) return
        lockErrors[lockCount++] = error
        if (lockCount < LOCK_SAMPLES) return
        lockCount = 0
        lockErrors.sort()
        val median = lockErrors[LOCK_SAMPLES / 2]
        if (abs(median) < LOCK_DEADBAND_SECONDS) {
            lockQuietUntil = now + LOCK_IN_PHASE_MS
            return
        }
        val base = incomingBaseSpeed()
        val factor = if (median > 0) {
            1f - NUDGE
        } else {
            minOf(1f + NUDGE, (MAX_TOTAL_SPEED_UP / incomingPlaybackRate).toFloat())
        }
        if (factor <= 1f && median < 0) return
        into.setPlaybackSpeed(base * factor)
        nudgeUntil = now + (abs(median) / (base * abs(factor - 1f)) * 1000).roundToLong().coerceIn(1L, MAX_NUDGE_MS)
    }

    private fun incomingBaseSpeed(): Float = (base.speed * incomingPlaybackRate).toFloat()

    private fun phaseError(out: ExoPlayer, into: ExoPlayer): Double {
        if (!beatAt(outgoingAnalysis, positionMs(out) / 1000.0)) return Double.NaN
        val outSince = beatScratch[0]
        val outBeat = beatScratch[1]
        if (!beatAt(incomingAnalysis, positionMs(into) / 1000.0)) return Double.NaN
        val rate = mediaRatio
        val period = minOf(outBeat, beatScratch[1] / rate)
        var diff = (beatScratch[0] / rate - outSince) % period
        if (diff > period / 2) diff -= period else if (diff < -period / 2) diff += period
        if (abs(diff) > period * LOCK_MAX_BEATS) return Double.NaN
        return diff * rate
    }

    private fun beatAt(analysis: TrackAnalysis, positionSec: Double): Boolean {
        val fromTempo = if (analysis.bpm > 0.0) 60.0 / analysis.bpm else 0.0
        val interval = analysis.beatInterval
        val nominal = when {
            interval > 0.0 && (fromTempo <= 0.0 || abs(interval / fromTempo - 1.0) < 0.25) -> interval
            fromTempo > 0.0 -> fromTempo
            else -> return false
        }
        val downbeats = analysis.downbeats
        val next = downbeats.binarySearch(positionSec).let { if (it >= 0) it + 1 else -it - 1 }
        val origin: Double
        var beat = nominal
        if (next in 1 until downbeats.size) {
            origin = downbeats[next - 1]
            val bar = downbeats[next] - origin
            val beatsInBar = (bar / nominal).roundToInt()
            if (beatsInBar in 1..8) beat = bar / beatsInBar
        } else {
            origin = if (next >= 1) downbeats[next - 1] else analysis.firstBeat
        }
        if (beat <= 0.0 || !beat.isFinite()) return false
        beatScratch[0] = ((positionSec - origin) % beat + beat) % beat
        beatScratch[1] = beat
        return true
    }

    private fun rampOutgoing(out: ExoPlayer) {
        val due = ((out.currentPosition - rampStartMs) / rampStepMs + 1).toInt().coerceIn(0, rampSteps)
        if (due <= rampStep) return
        rampStep = due
        val rate = 1.0 + (outgoingPlaybackRate - 1.0) * due / rampSteps
        out.setPlaybackSpeed((base.speed * rate).toFloat())
    }

    private fun rampStepsFor(rate: Double): Int {
        val stretch = abs(rate - 1.0)
        return if (stretch < EASE_DONE) 0 else ceil(stretch / TEMPO_STEP_PER_BEAT).toInt()
    }

    private companion object {
        const val HANDOFF_AFTER_START = 0.05f
        const val ARM_LEAD_MS = 4_000L
        const val MEDIA3_READ_AHEAD_LIMIT_MS = 10_000L
        const val HOLD_SAFETY_MS = 1_000L
        const val HOLD_AHEAD_MS = 3_000L
        const val ARM_TIMEOUT_MS = 12_000L
        const val ECHO_LEVEL = 0.5f
        const val ECHO_DECAY = 0.4f
        const val LOCK_START_MS = 300L
        const val LOCK_SAMPLES = 5
        const val LOCK_DEADBAND_SECONDS = 0.008
        const val LOCK_SETTLE_MS = 400L
        const val LOCK_IN_PHASE_MS = 500L
        const val NUDGE = 0.03f
        const val MAX_NUDGE_MS = 1_500L
        const val LOCK_UNTIL = 0.9f
        const val LOCK_MAX_BEATS = 0.3
        const val TEMPO_STEP_PER_BEAT = 0.0075
        const val MAX_TOTAL_SPEED_UP = 1.12
        const val EASE_DONE = 1e-4
        const val EASE_FALLBACK_STEP_MS = 500L
        const val HANDOFF_AT = 0.5f
        const val HANDOFF_GUARD_MS = 400L
        const val IDLE_STEP_MS = 250L
        const val ARM_STEP_MS = 40L
        const val FADE_STEP_MS = 30L
        const val HALF_TICK_NANOS = FADE_STEP_MS * 500_000L
        const val MAX_EXTRAPOLATION_NANOS = 600_000_000L
    }
}

/**
 * Shared trim for two tracks overlapping.
 *
 * Equal-power faders assume uncorrelated material. DJ bass-swap curves can
 * hold both faders at 1.0, and correlated bass then sums coherently, so
 * `1/sqrt(sum)` still permits ~1.19 full scale and hard clipping. Dividing by
 * the gain sum guarantees the pair cannot exceed full scale for any
 * correlation; it costs at most the extra trim at the overlap.
 */
internal fun crossfadeHeadroom(incomingGain: Float, outgoingGain: Float): Float {
    val sum = incomingGain.coerceAtLeast(0f) + outgoingGain.coerceAtLeast(0f)
    return if (sum <= 1f) 1f else 1f / sum
}
