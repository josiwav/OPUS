package com.mochyy.mochymusic.playback.audio

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.*
import java.io.IOException
import java.io.InputStream

@UnstableApi
internal class LocalExtractors(
    private val base: DefaultExtractorsFactory = DefaultExtractorsFactory(),
) : ExtractorsFactory by base {
    override fun createExtractors() = base.createExtractors() + AiffExtractor()
    override fun createExtractors(uri: Uri, responseHeaders: Map<String, List<String>>) =
        base.createExtractors(uri, responseHeaders) + AiffExtractor()
}

@UnstableApi
private class AiffExtractor : Extractor {
    private lateinit var output: ExtractorOutput
    private lateinit var track: TrackOutput
    private var header: AiffPcm? = null
    private val bytes = ParsableByteArray(12288)

    override fun sniff(input: ExtractorInput): Boolean {
        val b = ByteArray(12)
        return input.peekFully(b, 0, 12, true) && String(b, 0, 4, Charsets.US_ASCII) == "FORM" &&
            String(b, 8, 4, Charsets.US_ASCII) == "AIFF"
    }

    override fun init(output: ExtractorOutput) {
        this.output = output
        track = output.track(0, C.TRACK_TYPE_AUDIO)
        output.endTracks()
    }

    override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int {
        val pcm = header ?: try {
            AiffPcm.parse(object : InputStream() {
                private val one = ByteArray(1)
                override fun read() = if (input.read(one, 0, 1) < 0) -1 else one[0].toInt() and 255
                override fun read(b: ByteArray, off: Int, len: Int) = input.read(b, off, len)
            }, input.length).also { h ->
                header = h
                track.format(Format.Builder().setSampleMimeType(MimeTypes.AUDIO_RAW)
                    .setContainerMimeType("audio/aiff").setChannelCount(h.channels).setSampleRate(h.rate)
                    .setPcmEncoding(if (h.bits == 16) C.ENCODING_PCM_16BIT else C.ENCODING_PCM_24BIT).build())
                output.seekMap(object : SeekMap {
                    override fun isSeekable() = true
                    override fun getDurationUs() = h.durationUs
                    override fun getSeekPoints(timeUs: Long): SeekMap.SeekPoints {
                        val frame = (timeUs.coerceIn(0L, h.durationUs) * h.rate / 1_000_000).coerceAtMost(h.frames - 1)
                        return SeekMap.SeekPoints(SeekPoint(frame * 1_000_000 / h.rate, h.start + frame * h.stride))
                    }
                })
            }
        } catch (e: IllegalArgumentException) {
            throw IOException("Unsupported AIFF", e)
        }
        if (input.position < pcm.start) input.skipFully((pcm.start - input.position).toInt())
        val pos = input.position
        if (pos >= pcm.end) return Extractor.RESULT_END_OF_INPUT
        if ((pos - pcm.start) % pcm.stride != 0L) throw IOException("Unaligned AIFF seek")
        val length = minOf(12288L, pcm.end - pos).toInt()
        bytes.reset(length)
        input.readFully(bytes.data, 0, length)
        pcm.littleEndian(bytes.data, length)
        track.sampleData(bytes, length)
        track.sampleMetadata((pos - pcm.start) / pcm.stride * 1_000_000 / pcm.rate, C.BUFFER_FLAG_KEY_FRAME, length, 0, null)
        return Extractor.RESULT_CONTINUE
    }

    override fun seek(position: Long, timeUs: Long) = Unit
    override fun release() = Unit
}
