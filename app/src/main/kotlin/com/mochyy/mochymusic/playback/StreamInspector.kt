// StreamInspector.kt

package com.mochyy.mochymusic.playback

import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.source.LoadEventInfo
import androidx.media3.exoplayer.source.MediaLoadData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** what one player's song really is on its way to the speaker, for stream info's stats for nerds */
data class StreamDetails(
    val mediaId: String? = null,
    val containerMime: String? = null,
    val sampleMime: String? = null,
    val codecs: String? = null,
    /** bits per second, as the stream says */
    val bitrate: Int? = null,
    val sampleRate: Int? = null,
    val channels: Int? = null,
    /** what a lossless file was mastered at (16, 24); lossy streams have none */
    val sourceBitDepth: Int? = null,
    val decoderName: String? = null,
    val decoderInitMs: Long? = null,
    /** the pcm the decoder hands over, a C.ENCODING_PCM_* */
    val decodedEncoding: Int? = null,
    val decodedSampleRate: Int? = null,
    val decodedChannels: Int? = null,
    /** what the effects and the audio track were given: float when hi-res is passing through untouched */
    val outputEncoding: Int? = null,
    val outputSampleRate: Int? = null,
    val outputChannelConfig: Int? = null,
    val outputBufferBytes: Int? = null,
    val offload: Boolean = false,
    val tunneling: Boolean = false,
    val underruns: Int = 0,
    val fileSizeBytes: Long? = null,
    /** mochy's own resampler, when it's converting this song */
    val resampledFrom: Int? = null,
    val resampledTo: Int? = null,
    val resamplerTaps: Int? = null,
    val resamplerPassbandHz: Double? = null,
    /** brought down to 16-bit with tpdf dither, rather than cut */
    val dithered: Boolean = false,
)

/** one player's stats for nerds, each event filed under its own song since gapless reads the next one early */
@OptIn(UnstableApi::class)
class StreamInspector(
    private val onInput: (String, Format) -> Unit = { _, _ -> },
) : AnalyticsListener {
    private val _details = MutableStateFlow(StreamDetails())
    val details: StateFlow<StreamDetails> = _details.asStateFlow()

    private var output = java.lang.ref.WeakReference<android.media.AudioTrack>(null)
    private var playing = false
    private val route = MutableStateFlow<Int?>(null)
    val observedDevice = route.asStateFlow()
    private val routing = android.media.AudioRouting.OnRoutingChangedListener { refreshRoute() }

    // Only the player thread creates tracks. Serialize observation and analytics on the main handler.
    internal fun observe(track: android.media.AudioTrack) {
        main.post {
            detach()
            output = java.lang.ref.WeakReference(track)
            runCatching { track.addOnRoutingChangedListener(routing, main) }
            refreshRoute()
        }
    }

    private fun detach() {
        runCatching { output.get()?.removeOnRoutingChangedListener(routing) }
        output.clear()
        route.value = null
    }

    private fun refreshRoute() {
        route.value = runCatching {
            output.get()?.takeIf { playing && it.playState == android.media.AudioTrack.PLAYSTATE_PLAYING }
                ?.routedDevice?.id
        }.getOrNull()
    }

    override fun onIsPlayingChanged(eventTime: AnalyticsListener.EventTime, isPlaying: Boolean) {
        playing = isPlaying
        refreshRoute()
    }

    override fun onAudioTrackReleased(eventTime: AnalyticsListener.EventTime, audioTrackConfig: AudioSink.AudioTrackConfig) {
        // Media3 can release a previous track asynchronously after its replacement has opened.
        refreshRoute()
        if (route.value == null) edit(mediaIdOf(eventTime)) {
            it.copy(outputEncoding = null, outputSampleRate = null, outputChannelConfig = null,
                outputBufferBytes = null, offload = false, tunneling = false)
        }
    }

    override fun onPlayerReleased(eventTime: AnalyticsListener.EventTime) = detach()

    private val songs = LinkedHashMap<String, StreamDetails>()
    private var playingId: String? = null
    // the song the decoder is working on, which the sink's half gets filed under
    private var readingId: String? = null
    private val window = Timeline.Window()
    private val main = Handler(Looper.getMainLooper())

    override fun onMediaItemTransition(eventTime: AnalyticsListener.EventTime, mediaItem: MediaItem?, reason: Int) {
        if (playingId != mediaItem?.mediaId) playingId?.let { songs.remove(it) }
        if (mediaItem == null) {
            songs.clear()
            readingId = null
        }
        playingId = mediaItem?.mediaId
        _details.value = playingId?.let(::entryFor) ?: StreamDetails()
    }

    override fun onAudioInputFormatChanged(
        eventTime: AnalyticsListener.EventTime,
        format: Format,
        decoderReuseEvaluation: DecoderReuseEvaluation?,
    ) {
        val id = mediaIdOf(eventTime) ?: return
        readingId = id
        onInput(id, format)
        edit(id) { old ->
            old.copy(
                containerMime = format.containerMimeType,
                sampleMime = format.sampleMimeType,
                codecs = format.codecs,
                bitrate = format.averageBitrate.takeIf { it > 0 } ?: format.bitrate.takeIf { it > 0 },
                sampleRate = format.sampleRate.takeIf { it > 0 },
                channels = format.channelCount.takeIf { it > 0 },
                sourceBitDepth = com.mochyy.mochymusic.playback.audio.AudioDecoderPolicy.sourceBitDepth(format),
            )
        }
    }

    override fun onAudioDecoderInitialized(
        eventTime: AnalyticsListener.EventTime,
        decoderName: String,
        initializedTimestampMs: Long,
        initializationDurationMs: Long,
    ) {
        edit(mediaIdOf(eventTime)) { it.copy(decoderName = decoderName, decoderInitMs = initializationDurationMs) }
    }

    override fun onAudioTrackInitialized(eventTime: AnalyticsListener.EventTime, audioTrackConfig: AudioSink.AudioTrackConfig) {
        refreshRoute()
        edit(mediaIdOf(eventTime)) {
            it.copy(
                outputEncoding = audioTrackConfig.encoding,
                outputSampleRate = audioTrackConfig.sampleRate,
                outputChannelConfig = audioTrackConfig.channelConfig,
                outputBufferBytes = audioTrackConfig.bufferSize,
                offload = audioTrackConfig.offload,
                tunneling = audioTrackConfig.tunneling,
            )
        }
    }

    override fun onAudioUnderrun(eventTime: AnalyticsListener.EventTime, bufferSize: Int, bufferSizeMs: Long, elapsedSinceLastFeedMs: Long) {
        edit(playingId) { it.copy(underruns = it.underruns + 1) }
    }

    override fun onLoadCompleted(eventTime: AnalyticsListener.EventTime, loadEventInfo: LoadEventInfo, mediaLoadData: MediaLoadData) {
        if (mediaLoadData.dataType != C.DATA_TYPE_MEDIA) return
        val size = totalSizeOf(loadEventInfo.responseHeaders) ?: return
        edit(mediaIdOf(eventTime)) { if (it.fileSizeBytes == size) it else it.copy(fileSizeBytes = size) }
    }

    // the decoder's pcm, as the sink is configured with it; arrives on the playback thread
    fun onSinkConfigured(format: Format) {
        val encoding = format.pcmEncoding.takeIf { it != Format.NO_VALUE }
        val rate = format.sampleRate.takeIf { it > 0 }
        val channels = format.channelCount.takeIf { it > 0 }
        main.post {
            edit(readingId) { it.copy(decodedEncoding = encoding, decodedSampleRate = rate, decodedChannels = channels) }
        }
    }

    // what the precision sink is doing to the song's samples; arrives on the playback thread
    fun onProcessing(resampler: com.mochyy.mochymusic.playback.audio.SincResampler?, dithered: Boolean) {
        val from = resampler?.inRate
        val to = resampler?.outRate
        val taps = resampler?.taps
        val passband = resampler?.passbandHz
        main.post {
            edit(readingId) {
                it.copy(resampledFrom = from, resampledTo = to, resamplerTaps = taps, resamplerPassbandHz = passband, dithered = dithered)
            }
        }
    }

    private fun mediaIdOf(eventTime: AnalyticsListener.EventTime): String? {
        val timeline = eventTime.timeline
        if (timeline.isEmpty || eventTime.windowIndex !in 0 until timeline.windowCount) return null
        return timeline.getWindow(eventTime.windowIndex, window).mediaItem.mediaId
    }

    private fun edit(mediaId: String?, change: (StreamDetails) -> StreamDetails) {
        val id = mediaId ?: return
        val next = change(entryFor(id))
        songs[id] = next
        if (id == playingId) _details.value = next
    }

    // A reused track may emit no event. Leave its format unknown until confirmed for this item.
    private fun entryFor(id: String): StreamDetails = songs[id] ?: run {
        val fresh = StreamDetails(mediaId = id)
        songs[id] = fresh
        while (songs.size > KeptSongs) songs.remove(songs.keys.first())
        fresh
    }

    companion object {
        private const val KeptSongs = 4

        fun bitDepthOf(encoding: Int): Int? = when (encoding) {
            C.ENCODING_PCM_8BIT -> 8
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_16BIT_BIG_ENDIAN -> 16
            C.ENCODING_PCM_24BIT, C.ENCODING_PCM_24BIT_BIG_ENDIAN -> 24
            C.ENCODING_PCM_32BIT, C.ENCODING_PCM_32BIT_BIG_ENDIAN, C.ENCODING_PCM_FLOAT -> 32
            else -> null
        }

        // "bytes 0-1023/31415926" names the whole file; a plain length could be one chunk or one hls segment, so it's not trusted
        private fun totalSizeOf(headers: Map<String, List<String>>): Long? =
            headers.entries.firstOrNull { it.key.equals("Content-Range", ignoreCase = true) }?.value?.firstOrNull()
                ?.substringAfterLast('/')?.trim()?.toLongOrNull()?.takeIf { it > 0 }
    }
}
