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
    private val tracker = BeatTracker({ models.beatPath }) { 1 }
    private val vocals = VocalTracker({ models.vocalPath }) { 1 }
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

    suspend fun prepareModels() = models.prepare()

    suspend fun analyze(item: MediaItem, wholeTrack: Boolean): TrackAnalysis? = withTimeoutOrNull(55_000) {
        val task = analysisScope.async {
            if (!NativeAnalysisLibrary.available) return@async null
            val source = item.localConfiguration ?: return@async null
            val mediaId = item.mediaId
            models.verifyInstalled()
            val modelBeat = models.hasBeat
            val modelVocal = models.hasVocal
            val identity = listOf(mediaId, source.uri, source.customCacheKey, modelBeat, modelVocal).joinToString("\n")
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
        val window = if (VocalSpectrogram.available) {
            (VocalTracker.FIXED_FRAMES - 2) * VocalSpectrogram.hop / VocalSpectrogram.sampleRate
        } else BeatTracker.WINDOW_SECONDS
        val headEnd = minOf(duration, 2 * window - 1.0)
        val tailStart = if (wholeTrack) max(0.0, duration - (3 * window - 2.0)) else duration
        val analysisEnd = if (wholeTrack) duration else headEnd
        if (analysisEnd !in 1.0..720.0) return null
        val features = structure(open, analysisEnd, stopped) ?: return null
        val regions = if (modelBeat || modelVocal) {
            modelWindows(headEnd, tailStart, duration, window).mapNotNull { (start, end) ->
                if (stopped()) return null
                region(open, start, end, modelBeat, modelVocal, stopped)
            }
        } else emptyList()
        if (stopped()) return null
        val beats = seamBeats(regions)
        val head = beatSide(beats, 0.0, headEnd)
        val tail = if (wholeTrack) beatSide(beats, tailStart, duration) else null
        val grid = tail ?: head
        val vocalWindows = regions.mapNotNull { it.vocal }
        val vocalMask = features.energyCurve.mapIndexed { index, sample ->
            vocalWindows.firstNotNullOfOrNull { curve ->
                val position = (sample.time - curve.startTime) * curve.frameRate
                if (position >= 0) curve.values.getOrNull(position.toInt())?.toDouble() else null
            } ?: heuristicVocalOnModelScale(features.vocalActivityMask.getOrElse(index) { 0.0 })
        }
        return TrackAnalysis(
            status = TrackAnalysis.STATUS_READY,
            trackId = trackId,
            duration = duration,
            contentEndTime = if (wholeTrack) features.contentEndTime.takeIf { it > 0 } ?: duration else duration,
            bpm = grid?.bpm ?: features.bpm,
            beatInterval = grid?.let { 60 / it.bpm } ?: features.beatInterval,
            beatConfidence = grid?.confidence ?: features.beatConfidence,
            downbeats = (head?.downbeats.orEmpty() + tail?.downbeats.orEmpty()).distinct().sorted()
                .ifEmpty { features.downbeats },
            firstBeat = head?.beats?.firstOrNull() ?: features.firstBeat,
            phraseBoundaries = features.phraseBoundaries,
            key = features.key,
            keyConfidence = features.keyConfidence,
            audibleStartTime = features.audibleStartTime,
            pickupTime = features.pickupTime,
            introEndTime = features.introEndTime,
            outroStartTime = if (wholeTrack) features.outroStartTime else 0.0,
            mixInTime = features.mixInTime,
            mixOutTime = if (wholeTrack) features.mixOutTime else 0.0,
            mixInCandidates = features.mixInCandidates,
            mixOutCandidates = if (wholeTrack) features.mixOutCandidates else emptyList(),
            energyCurve = features.energyCurve,
            lowEnergyCurve = features.lowEnergyCurve,
            vocalActivityMask = vocalMask,
            vocalProbability = features.vocalProbability,
            headBeats = head,
            tailBeats = tail,
            vocalWindows = vocalWindows,
            levelWindows = regions.mapNotNull { it.level },
        )
    }

    /** Keep only the native analyser's low-rate samples, not a full-rate copy of the track. */
    private fun structure(
        open: () -> MediaDataSource,
        duration: Double,
        stopped: () -> Boolean,
    ): TrackFeatures.Features? {
        val targetRate = TrackFeatures.sampleRate
        val mono = FloatArray(ceil(duration * targetRate).toInt())
        val batch = FloatArray(32_768)
        var buffered = 0
        var written = 0
        var sourceRate = 0
        fun flush() {
            if (buffered == 0) return
            val source = if (buffered == batch.size) batch else batch.copyOf(buffered)
            val reduced = if (abs(sourceRate - targetRate) <= 1.0) source
            else TrackFeatures.resample(source, sourceRate.toDouble(), targetRate)
            if (reduced != null) {
                val count = minOf(reduced.size, mono.size - written)
                reduced.copyInto(mono, destinationOffset = written, endIndex = count)
                written += count
            }
            buffered = 0
        }
        open().use { source ->
            AudioDecoder.streamRegion(source, 0.0, duration, stopped) { samples, _, sampleRate ->
                if (sourceRate != sampleRate) flush()
                sourceRate = sampleRate
                var offset = 0
                while (offset < samples.size) {
                    val count = minOf(samples.size - offset, batch.size - buffered)
                    samples.copyInto(batch, buffered, offset, offset + count)
                    offset += count
                    buffered += count
                    if (buffered == batch.size) flush()
                }
            }
        } ?: return null
        flush()
        if (stopped() || written < mono.size * 0.95) return null
        return TrackFeatures.analyze(mono, duration)
    }

    private data class Region(
        val grid: BeatTracker.Grid?,
        val seconds: Double,
        val start: Double,
        val vocal: CurveWindow?,
        val level: CurveWindow?,
    )

    private fun region(
        open: () -> MediaDataSource,
        start: Double,
        end: Double,
        modelBeat: Boolean,
        modelVocal: Boolean,
        stopped: () -> Boolean,
    ): Region? {
        val (pcm, actualStart) = open().use { AudioDecoder.decodeRegionStereo(it, start, end, stopped) } ?: return null
        val count = ((end - actualStart) * pcm.sampleRate).toInt().coerceIn(0, pcm.left.size)
        if (count < pcm.sampleRate || stopped()) return null
        val left = pcm.left.copyOf(count)
        val right = pcm.right.copyOf(count)
        val mono = FloatArray(count) { i -> (left[i] + right[i]) * 0.5f }
        val grid = if (modelBeat && MelSpectrogram.available && !stopped()) {
            val input = if (abs(pcm.sampleRate - MelSpectrogram.sampleRate) <= 1.0) mono
            else MelSpectrogram.resample(mono, pcm.sampleRate, MelSpectrogram.sampleRate)
            input?.let { tracker.track(it, actualStart) }
        } else null
        val vocal = if (modelVocal && VocalSpectrogram.available && !stopped()) {
            val max = ((VocalTracker.FIXED_FRAMES - 2) * VocalSpectrogram.hop /
                VocalSpectrogram.sampleRate * pcm.sampleRate).toInt().coerceIn(0, count)
            vocals.track(left.copyOf(max), right.copyOf(max), pcm.sampleRate)
                ?.let { CurveWindow(actualStart, VocalSpectrogram.frameRate, it) }
        } else null
        val stride = (pcm.sampleRate / LEVEL_FRAME_RATE).toInt().coerceAtLeast(1)
        val level = FloatArray(count / stride) { frame ->
            var sum = 0.0
            var n = 0
            for (i in frame * stride until (frame + 1) * stride step 4) {
                sum += mono[i] * mono[i]
                n++
            }
            levelFromRms(kotlin.math.sqrt(sum / n)).toFloat()
        }
        return Region(grid, count / pcm.sampleRate, actualStart, vocal, CurveWindow(actualStart, LEVEL_FRAME_RATE, level))
    }

    /**
     * The windows the models run over: [HEAD_MODEL_WINDOWS] from the start and
     * [TAIL_MODEL_WINDOWS] up to the end, each [span] long and overlapping its
     * neighbour by [WindowOverlapSeconds] so the beat at a seam is seen from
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
            val count = ceil((length - WindowOverlapSeconds) / (span - WindowOverlapSeconds) - 1e-6).toInt()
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

    private companion object {
        const val WindowOverlapSeconds = 1.0
    }
}
