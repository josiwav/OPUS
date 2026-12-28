/*
 * Modeled on Orchard's own TrackAnalyzer (https://github.com/SFG5453/Orchard).
 * Phase 1 was the DSP-only pass (native/analyzer/audio_analysis.cpp); Phase 2
 * adds the Beat This! ONNX model (see [BeatTracker]) and Phase 3 the
 * open-unmix vocal mask (see [VocalTracker]), both over the head and tail of
 * the track, which is the only part a transition ever reads.
 *
 * Copyright (C) 2026 Kushagra Singh
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your
 * option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along
 * with this program. If not, see <https://www.gnu.org/licenses/>.
 */

// Adapted for OPUS media sources and analysis cache.
package com.mochyy.mochymusic.automix

import android.content.Context
import android.media.MediaDataSource
import android.os.Process
import android.util.Log
import android.util.LruCache
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import com.mochyy.mochymusic.playback.audio.Media3MediaDataSource
import com.music.bitchord.playback.smart.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.Executors
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max

/** BitChord's feature extractor and inference, using OPUS's current audio source and cache. */
@UnstableApi
internal class AutomixAnalysisRepository(
    context: Context,
    private val dataSourceFactory: () -> DataSource.Factory,
) {
    private val models = AutomixModels(context)
    // BitChord's default BALANCED profile uses two inference threads.
    private val tracker = BeatTracker({ models.beatPath }) { 2 }
    private val vocals = VocalTracker({ models.vocalPath }) { 2 }
    private val cache = AnalysisStore { File(context.cacheDir, "bit-chord-automix") }
    private val worker = Executors.newSingleThreadExecutor { task ->
        Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            task.run()
        }, "opus-automix-analysis")
    }
    private val dispatcher = worker.asCoroutineDispatcher()
    private val analysisScope = CoroutineScope(SupervisorJob() + dispatcher)
    private val memory = LruCache<String, TrackAnalysis>(12)

    init {
        AnalysisLog.install { message, error -> Log.w("OpusAutoMix", message, error) }
    }

    val modelState get() = models.hasBeat to models.hasVocal

    suspend fun prepareModels() = models.prepare()

    suspend fun analyze(item: MediaItem, wholeTrack: Boolean): TrackAnalysis? = withTimeoutOrNull(55_000) {
        val task = analysisScope.async {
            if (!NativeAnalysisLibrary.available) return@async null
            val source = item.localConfiguration ?: return@async null
            val mediaId = item.mediaId
            models.verifyInstalled()
            val modelBeat = models.hasBeat
            val modelVocal = models.hasVocal
            val identity = listOf("7709344-v2", mediaId, source.uri, source.customCacheKey, modelBeat, modelVocal).joinToString("\n")
            val key = MessageDigest.getInstance("SHA-256").digest(identity.toByteArray()).joinToString("") { "%02x".format(it) }
            val full = "$key-full"
            val head = "$key-head"
            fun lookup(id: String) = memory.get(id) ?: cache.load(id)?.also { memory.put(id, it) }
            (lookup(full) ?: if (wholeTrack) null else lookup(head))?.let {
                return@async it.copy(trackId = mediaId)
            }
            val factory = dataSourceFactory()
            val open = { Media3MediaDataSource(factory, source.uri, source.customCacheKey ?: mediaId) }
            val jobContext = coroutineContext
            try {
                analyze(mediaId, open, wholeTrack, modelBeat, modelVocal) { !jobContext.isActive }?.also {
                    jobContext.ensureActive()
                    val destination = if (wholeTrack) full else head
                    memory.put(destination, it)
                    cache.save(destination, it)
                }
            } catch (error: Exception) {
                jobContext.ensureActive()
                Log.w("OpusAutoMix", "Analysis unavailable for $mediaId", error)
                null
            }
        }
        try {
            task.await()
        } finally {
            // A MediaExtractor read or one inference may finish after this caller's time budget.
            // Don't wait for it here. It observes cancellation before processing another region.
            task.cancel()
        }
    }

    fun releaseModelSessions() {
        // A native inference must finish before its session can be closed.
        worker.execute {
            tracker.release()
            vocals.release()
        }
    }

    fun release() {
        analysisScope.cancel()
        releaseModelSessions()
        worker.execute { memory.evictAll() }
        dispatcher.close()
    }

    private fun analyze(
        trackId: String,
        open: () -> MediaDataSource,
        wholeTrack: Boolean,
        modelBeat: Boolean,
        modelVocal: Boolean,
        stopped: () -> Boolean,
    ): TrackAnalysis? {
        val duration = open().use(AudioDecoder::containerDurationSeconds) ?: return null
        if (!duration.isFinite() || duration <= 0.0) return null
        val analyzer = Pass(open, stopped, modelBeat, modelVocal)
        return if (wholeTrack) analyzer.full(trackId, duration) else analyzer.head(trackId, duration)
    }

    // BitChord TrackAnalyzer 7709344. The source and cancellation token belong to
    // this decode, not the shared worker. Only analyse the recording OPUS plays.
    private inner class Pass(
        val openSource: () -> MediaDataSource,
        val cancelled: () -> Boolean,
        val modelBeat: Boolean,
        val modelVocal: Boolean,
    ) {
        private val stopped get() = cancelled()

        fun head(trackId: String, durationSeconds: Double): TrackAnalysis? {
            val head = region(openSource, 0.0, BeatTracker.WINDOW_SECONDS, null, deriveFeatures = true) ?: return null
            if (head.seconds < 12.0 || stopped) return null
            val grid = head.grid
            val entry = head.features
            if (grid == null && entry == null) return null
            return TrackAnalysis(
                status = TrackAnalysis.STATUS_READY,
                trackId = trackId,
                duration = durationSeconds,
                bpm = grid?.bpm ?: entry?.bpm ?: 0.0,
                beatInterval = grid?.beatInterval ?: entry?.beatInterval ?: 0.0,
                beatConfidence = grid?.beatConfidence ?: entry?.beatConfidence ?: 0.0,
                downbeats = grid?.downbeats ?: entry?.downbeats.orEmpty(),
                firstBeat = grid?.firstBeat ?: entry?.firstBeat ?: 0.0,
                key = entry?.key.orEmpty(),
                keyConfidence = entry?.keyConfidence ?: 0.0,
                audibleStartTime = entry?.audibleStartTime,
                pickupTime = entry?.pickupTime,
                introEndTime = entry?.introEndTime ?: 0.0,
                mixInTime = entry?.mixInTime ?: 0.0,
                mixInCandidates = entry?.mixInCandidates.orEmpty(),
                headBeats = grid?.let { BeatSide(it.beats, it.downbeats, it.bpm, it.beatConfidence) },
                levelWindows = listOfNotNull(head.levelWindow),
            )
        }

        fun full(trackId: String, effectiveDuration: Double): TrackAnalysis? {
            // Do not exhaust the playback process on long recordings.
            val bytes = effectiveDuration * 48_000 * 4
            if (bytes * 4 > Runtime.getRuntime().maxMemory()) return null
            val (pcm, _) = openSource().use {
                AudioDecoder.decodeRegion(it, 0.0, effectiveDuration) { stopped }
            } ?: return null
            if (stopped || pcm.sampleRate <= 0 || pcm.samples.size / pcm.sampleRate < effectiveDuration * 0.95) return null
            val structRate = TrackFeatures.sampleRate
            val samples = if (abs(pcm.sampleRate - structRate) > 1.0) {
                TrackFeatures.resample(pcm.samples, pcm.sampleRate, structRate) ?: return null
            } else pcm.samples
            val features = TrackFeatures.analyze(samples, effectiveDuration) ?: return null
            val span = modelWindowSeconds()
            // Spans that the windows tile exactly, overlaps included: one window more
            // here is a whole extra pass of both models.
            val headEnd = minOf(effectiveDuration, HEAD_MODEL_WINDOWS * span - (HEAD_MODEL_WINDOWS - 1) * WINDOW_OVERLAP_SECONDS)
            val tailStart = max(0.0, effectiveDuration - (TAIL_MODEL_WINDOWS * span - (TAIL_MODEL_WINDOWS - 1) * WINDOW_OVERLAP_SECONDS))
            val regions = ArrayList<Region>()
            for ((from, to) in modelWindows(headEnd, tailStart, effectiveDuration, span)) {
                // Checked between windows: an abort leaves a window missing, which
                // is indistinguishable from one the models found nothing in — and
                // that would be published, and persisted, with the DSP estimate
                // standing in. A result assembled out of a half-finished analysis
                // is worse than none.
                if (stopped) return null
                region(openSource, from, to, features)?.let(regions::add)
            }
            if (stopped) return null

            val beats = seamBeats(regions)
            val headSide = beatSide(beats, 0.0, headEnd)
            val tailSide = beatSide(beats, tailStart, effectiveDuration)
            val headGrid = headSide?.toGrid()
            val tailGrid = tailSide?.toGrid()

            // The tail governs where the outgoing track is mixed out, so it takes precedence; the
            // head is what a track uses when it is the *incoming* side of a different transition.
            val leading = tailGrid ?: headGrid
            return TrackAnalysis(
                status = TrackAnalysis.STATUS_READY,
                trackId = trackId,
                duration = effectiveDuration,
                contentEndTime = features.contentEndTime.takeIf { it > 0 } ?: effectiveDuration,
                bpm = leading?.bpm ?: features.bpm,
                beatInterval = leading?.beatInterval ?: features.beatInterval,
                beatConfidence = leading?.beatConfidence ?: features.beatConfidence,
                downbeats = (headGrid?.downbeats.orEmpty() + tailGrid?.downbeats.orEmpty())
                .ifEmpty { features.downbeats }
                .sorted(),
                firstBeat = headGrid?.firstBeat ?: features.firstBeat,
                phraseBoundaries = features.phraseBoundaries,
                key = features.key,
                keyConfidence = features.keyConfidence,
                audibleStartTime = features.audibleStartTime,
                pickupTime = features.pickupTime,
                introEndTime = features.introEndTime,
                outroStartTime = features.outroStartTime,
                mixInTime = features.mixInTime,
                mixOutTime = features.mixOutTime,
                mixInCandidates = features.mixInCandidates,
                mixOutCandidates = features.mixOutCandidates,
                energyCurve = features.energyCurve,
                lowEnergyCurve = features.lowEnergyCurve,
                // The model's mask where it ran, the DSP heuristic's where it didn't. Falling back to
                // the heuristic rather than to nothing matters because the policy reads an
                // absent mask and a neutral one identically — as "no evidence" — so a failed model
                // pass would otherwise silently discard the estimate Phase 1 already had.
                vocalActivityMask = mergeMasks(features.energyCurve.size, regions.mapNotNull { it.vocalMask })
                    ?: features.vocalActivityMask.map(::heuristicVocalOnModelScale),
                vocalProbability = features.vocalProbability,
                headBeats = headSide,
                tailBeats = tailSide,
                vocalWindows = regions.mapNotNull { it.vocalWindow },
                levelWindows = regions.mapNotNull { it.levelWindow },
            )
        }

        private fun region(
            openSource: () -> MediaDataSource?,
            startSeconds: Double,
            endSeconds: Double,
            features: TrackFeatures.Features?,
            deriveFeatures: Boolean = false,
        ): Region? {
            val decoded = openSource()?.use { AudioDecoder.decodeRegionStereo(it, startSeconds, endSeconds) { stopped } }
                ?: run {
                    // The two ways this comes back empty mean opposite things and
                    // were reported identically, which cost a round of guessing:
                    // this one is the extractor refusing the container outright, so
                    // the bytes are wrong or not enough of them are there to parse.
                    Log.d(TAG, "Region [$startSeconds, $endSeconds) would not open")
                    return null
                }
            val (stereo, actualStart) = decoded
            if (stereo.left.size < stereo.sampleRate) {
                // And this one is a container that parsed fine and yielded under a
                // second of audio — a decode that started and ran out, not one that
                // never started.
                Log.d(TAG, "Region [$startSeconds, $endSeconds) decoded ${stereo.left.size} frames; too few")
                return null
            }

            val seconds = stereo.left.size / stereo.sampleRate
            // In a frame of its own so the full-rate mono downmix is released before either model runs.
            // It is 23 MB for this window at 48 kHz — the same size as each of the two channels it
            // averages — and it is read exactly twice, to make the resampled model input and the DSP
            // one. As a local it would nonetheless stay reachable through `tracker.track` and
            // `vocalMask` below, which is where the analysis allocates most heavily and where the
            // process was dying. Same reasoning [derived] already had, one level further out.
            val inputs = regionInputs(stereo, seconds, deriveFeatures)

            val vocalValues = if (modelVocal && features != null) vocalValues(stereo) else null
            return Region(
                grid = if (modelBeat) inputs.forModel?.let { tracker.track(it, offsetSeconds = actualStart) } else null,
                vocalMask = if (features != null && vocalValues != null) vocalMask(vocalValues, features, actualStart) else null,
                seconds = seconds,
                features = inputs.derived,
                start = actualStart,
                vocalWindow = vocalValues?.let { CurveWindow(actualStart, VocalSpectrogram.frameRate, it) },
                // Every region, the head pass's included: it is what says where a song's sound
                // really starts (see MixPlanner.soundStart), and it costs one pass over the samples.
                levelWindow = levelCurve(stereo, actualStart),
            )
        }
    }

    /**
     * Everything a decoded region contributes, once its audio has been let go
     * of. [seconds] is what was actually decoded, which for a partially cached
     * file is not what was asked for.
     */
    private class Region(
        val grid: BeatTracker.Grid?,
        val vocalMask: DoubleArray?,
        val seconds: Double,
        /** Only populated when the caller asked for it; see [region]'s `deriveFeatures`. */
        val features: TrackFeatures.Features? = null,
        /** Where the decode really began (the extractor seeks to a sync sample at or before the ask). */
        val start: Double = 0.0,
        /** The vocal model's raw output over this window, for Automix's vocal check. */
        val vocalWindow: CurveWindow? = null,
        /** RMS level over this window, for the energy and loudness checks. */
        val levelWindow: CurveWindow? = null,
    )

    /**
     * Seconds of audio one model window covers: the vocal model's fixed input,
     * which is the shorter of the two models' (the beat model's 1500 frames run
     * to ~30 s). One window is then exactly one inference of each.
     */
    private fun modelWindowSeconds(): Double =
        if (VocalSpectrogram.available) {
            (VocalTracker.FIXED_FRAMES - 2) * VocalSpectrogram.hop / VocalSpectrogram.sampleRate
        } else {
            BeatTracker.WINDOW_SECONDS
        }

    /**
     * The windows the models run over: [HEAD_MODEL_WINDOWS] from the start and
     * [TAIL_MODEL_WINDOWS] up to the end, each [span] long and overlapping its
     * neighbour by [WINDOW_OVERLAP_SECONDS] so the beat at a seam is seen from
     * both sides. A short track, where the two spans meet, is covered once.
     */
    private fun modelWindows(headEnd: Double, tailStart: Double, duration: Double, span: Double): List<Pair<Double, Double>> {
        val spans = if (tailStart <= headEnd) {
            listOf(0.0 to duration)
        } else {
            listOf(0.0 to headEnd, tailStart to duration)
        }
        val windows = ArrayList<Pair<Double, Double>>()
        for ((from, to) in spans) {
            val length = to - from
            if (length < 1.0) continue
            if (length <= span) {
                windows += from to to
                continue
            }
            // As few windows as cover the span with at least the overlap between
            // neighbours, spread evenly from its start to its end.
            val count = ceil((length - WINDOW_OVERLAP_SECONDS) / (span - WINDOW_OVERLAP_SECONDS) - 1e-6).toInt()
            val stride = (length - span) / (count - 1)
            for (index in 0 until count) {
                val start = from + index * stride
                windows += start to minOf(to, start + span)
            }
        }
        return windows
    }

    /** One beat list across the windows: at each overlap, the earlier window's beats before its midpoint, the later's after. */
    private class Beats(val beats: List<Double>, val downbeats: List<Double>, val confidence: Double)

    private fun seamBeats(regions: List<Region>): Beats {
        val graded = regions.filter { it.grid != null }.sortedBy { it.start }
        if (graded.isEmpty()) return Beats(emptyList(), emptyList(), 0.0)
        val beats = ArrayList<Double>()
        val downbeats = ArrayList<Double>()
        var weighted = 0.0
        var count = 0
        for ((index, region) in graded.withIndex()) {
            val grid = region.grid!!
            val previous = graded.getOrNull(index - 1)
            val next = graded.getOrNull(index + 1)
            val from = previous?.let { (it.start + it.seconds + region.start) / 2 }
                ?.takeIf { it > region.start } ?: Double.NEGATIVE_INFINITY
            val until = next?.let { (region.start + region.seconds + it.start) / 2 }
                ?.takeIf { it < region.start + region.seconds } ?: Double.POSITIVE_INFINITY
            val kept = grid.beats.filter { it >= from && it < until }
            beats += kept
            downbeats += grid.downbeats.filter { it >= from && it < until }
            weighted += grid.beatConfidence * kept.size
            count += kept.size
        }
        return Beats(beats.sorted(), downbeats.sorted(), if (count > 0) weighted / count else 0.0)
    }

    /** The model's grid over [from]..[to], or null where it found too few beats there. */
    private fun beatSide(all: Beats, from: Double, to: Double): BeatSide? {
        val beats = all.beats.filter { it >= from && it <= to }
        val bpm = BeatTracker.tempoFromBeats(beats)
        if (bpm <= 0) return null
        return BeatSide(
            beats = beats,
            downbeats = all.downbeats.filter { it >= from && it <= to },
            bpm = bpm,
            confidence = all.confidence,
        )
    }

    private fun BeatSide.toGrid() = BeatTracker.Grid(
        beats = beats,
        downbeats = downbeats,
        bpm = bpm,
        beatInterval = 60 / bpm,
        firstBeat = beats.first(),
        beatConfidence = confidence,
    )

    /**
     * RMS of the stereo mix in frames of 1 / [LEVEL_FRAME_RATE] s, on the
     * [levelFromRms] scale (stored in hundredths, so it has to fit 0..1). Every
     * fourth sample: plenty for a level, and a quarter of the reads.
     */
    private fun levelCurve(stereo: AudioDecoder.StereoPcm, actualStart: Double): CurveWindow? {
        val frame = (stereo.sampleRate / LEVEL_FRAME_RATE).toInt()
        if (frame <= 0) return null
        val count = stereo.left.size / frame
        if (count <= 0) return null
        val values = FloatArray(count)
        for (index in 0 until count) {
            var sum = 0.0
            var n = 0
            var sample = index * frame
            val end = sample + frame
            while (sample < end) {
                val mixed = (stereo.left[sample] + stereo.right[sample]) * 0.5f
                sum += mixed * mixed
                n++
                sample += 4
            }
            values[index] = levelFromRms(kotlin.math.sqrt(sum / n)).toFloat()
        }
        return CurveWindow(actualStart, LEVEL_FRAME_RATE, values)
    }

    /** A region's model input, and its DSP features when the caller asked for them. */
    private class RegionInputs(val forModel: FloatArray?, val derived: TrackFeatures.Features?)

    /**
     * Reduces a decoded region to the buffers the models and the DSP actually read.
     *
     * Both come off one full-rate mono downmix, which is why they are made together rather than on
     * demand: that downmix is the largest single allocation in the analysis, and returning is the
     * only way to be rid of it before the models run.
     */
    private fun regionInputs(
        stereo: AudioDecoder.StereoPcm,
        seconds: Double,
        deriveFeatures: Boolean,
    ): RegionInputs {
        val mono = FloatArray(stereo.left.size) { index -> (stereo.left[index] + stereo.right[index]) * 0.5f }
        val forModel = if (abs(stereo.sampleRate - MelSpectrogram.sampleRate) > 1.0) {
            MelSpectrogram.resample(mono, stereo.sampleRate, MelSpectrogram.sampleRate)
        } else {
            mono
        }

        // Derived here rather than by the caller so the mono buffer is still
        // live: handing it back would keep several megabytes reachable for the
        // rest of the analysis, which is the one thing this function exists to
        // avoid.
        val derived = if (deriveFeatures) {
            val forFeatures = if (abs(stereo.sampleRate - TrackFeatures.sampleRate) > 1.0) {
                TrackFeatures.resample(mono, stereo.sampleRate, TrackFeatures.sampleRate)
            } else {
                mono
            }
            forFeatures?.let { TrackFeatures.analyze(it, seconds) }
        } else {
            null
        }

        return RegionInputs(forModel, derived)
    }

    /**
     * A vocal-presence value for every point on the energy curve, filled only where the model
     * actually ran.
     *
     * The policy indexes the mask against energy-curve sample times and requires the two to be the
     * same length, but the model's window is fixed at about 22 seconds, far less than a track. So
     * the mask is built at full length and filled only over this region.
     *
     * Everywhere else stays at [NEUTRAL_VOCAL]. That is not a guess dressed up as data: it sits
     * below the policy's own VOCAL_ACTIVE_THRESHOLD, so unmeasured material can never trip vocal
     * logic in either direction.
     */
    private fun vocalValues(stereo: AudioDecoder.StereoPcm): FloatArray? {
        if (!VocalSpectrogram.available) return null
        // [VocalTracker.track] refuses anything wider than its graph, so a window that came back a
        // little long is trimmed. Two frames of margin absorb the ±1 sample a rate conversion can
        // land on.
        val maxSeconds = (VocalTracker.FIXED_FRAMES - 2) * VocalSpectrogram.hop / VocalSpectrogram.sampleRate
        val maxSamples = (maxSeconds * stereo.sampleRate).toInt().coerceAtMost(stereo.left.size)
        if (maxSamples <= 0) return null
        val left = if (maxSamples < stereo.left.size) stereo.left.copyOf(maxSamples) else stereo.left
        val right = if (maxSamples < stereo.right.size) stereo.right.copyOf(maxSamples) else stereo.right
        return vocals.track(left, right, stereo.sampleRate)
    }

    private fun vocalMask(
        values: FloatArray,
        features: TrackFeatures.Features,
        actualStart: Double,
    ): DoubleArray? {
        val curve = features.energyCurve
        if (curve.isEmpty()) return null

        val mask = DoubleArray(curve.size) { NEUTRAL_VOCAL }
        for (index in curve.indices) {
            val frame = ((curve[index].time - actualStart) * VocalSpectrogram.frameRate).toInt()
            if (frame in values.indices) mask[index] = values[frame].toDouble()
        }
        return mask
    }

    /**
     * Overlays the head and tail masks onto one full-length curve, or null when neither ran —
     * which the caller answers by keeping the DSP heuristic rather than reporting a mask of
     * nothing but [NEUTRAL_VOCAL].
     */
    private fun mergeMasks(size: Int, masks: List<DoubleArray>): List<Double>? {
        if (size <= 0 || masks.isEmpty()) return null
        val merged = DoubleArray(size) { NEUTRAL_VOCAL }
        for (source in masks) {
            for (index in merged.indices) {
                if (index < source.size && source[index] != NEUTRAL_VOCAL) merged[index] = source[index]
            }
        }
        return merged.toList()
    }


    private companion object {
        const val TAG = "OpusAutoMix"
        const val NEUTRAL_VOCAL = 0.2
        const val HEAD_MODEL_WINDOWS = 2
        const val TAIL_MODEL_WINDOWS = 3
        const val WINDOW_OVERLAP_SECONDS = 1.0
    }
}
