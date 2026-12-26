/*
 * Copyright (C) 2026 BitChord Project
 *
 * Adapted from Mornye (https://github.com/mornyeapp/Mornye),
 * android/app/src/main/kotlin/com/zarz/mornye/BitPerfectPcm.kt,
 * Copyright 2026 zarzet.
 *
 * SPDX-License-Identifier: LGPL-3.0-only
 */
// Ported sample conversion from BitChord; OPUS retains source-depth and mute checks.
package com.mochyy.mochymusic.playback.audio.pass

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.util.UnstableApi
import com.mochyy.mochymusic.playback.audio.AudioDecoderPolicy
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.round

/** decoder pcm into the dac's integer container: only the packing changes, never a sample's value, no gain, no dither */
@UnstableApi
internal object PassPcm {

    /** Integer PCM in either byte order, and the float path used by 24-bit FLAC. */
    val Encodings = setOf(
        C.ENCODING_PCM_16BIT, C.ENCODING_PCM_24BIT, C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT,
        C.ENCODING_PCM_16BIT_BIG_ENDIAN, C.ENCODING_PCM_24BIT_BIG_ENDIAN, C.ENCODING_PCM_32BIT_BIG_ENDIAN,
    )

    fun bytesPerSample(encoding: Int): Int = when (encoding) {
        C.ENCODING_PCM_16BIT, C.ENCODING_PCM_16BIT_BIG_ENDIAN -> 2
        C.ENCODING_PCM_24BIT, C.ENCODING_PCM_24BIT_BIG_ENDIAN -> 3
        else -> 4
    }

    /** how many bits the song really has: the file's own depth (including FLAC/ALAC CSD headers) when known, else what the decoder handed over */
    fun sourceBits(encoding: Int, source: Format?): Int =
        AudioDecoderPolicy.sourceBitDepth(source) ?: sourceBits(encoding, source?.pcmEncoding)

    fun sourceBits(encoding: Int, fileEncoding: Int?): Int = when (fileEncoding) {
        C.ENCODING_PCM_16BIT, C.ENCODING_PCM_16BIT_BIG_ENDIAN -> 16
        C.ENCODING_PCM_24BIT, C.ENCODING_PCM_24BIT_BIG_ENDIAN -> 24
        C.ENCODING_PCM_32BIT, C.ENCODING_PCM_32BIT_BIG_ENDIAN -> 32
        else -> when (encoding) {
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_16BIT_BIG_ENDIAN -> 16
            C.ENCODING_PCM_32BIT, C.ENCODING_PCM_32BIT_BIG_ENDIAN -> 32
            else -> 24
        }
    }

    /** packs every whole frame of input into output; false when a float sample wasn't a whole step of the song's depth, so it wasn't lossless to begin with */
    fun convert(
        input: ByteBuffer,
        encoding: Int,
        channels: Int,
        sourceBits: Int,
        outBits: Int,
        output: ByteBuffer,
        muted: Boolean,
    ): Boolean {
        input.order(byteOrder(encoding))
        output.order(ByteOrder.LITTLE_ENDIAN)
        val inBytes = bytesPerSample(encoding)
        val samples = minOf(input.remaining() / (inBytes * channels), output.remaining() / (outBits / 8 * channels)) * channels
        var exact = !muted && sourceBits <= outBits &&
            sourceBits <= (if (encoding == C.ENCODING_PCM_FLOAT) 24 else inBytes * 8)
        repeat(samples) {
            val sample = when (inBytes) {
                2 -> input.short.toInt() shl 16
                3 -> read24(input, isBigEndian(encoding)) shl 8
                else -> if (encoding == C.ENCODING_PCM_FLOAT) {
                    val value = input.float
                    val recovered = if (value.isFinite()) recover24(value) else 0
                    if (exact && !isExact24(value, recovered)) exact = false
                    recovered shl 8
                } else input.int
            }
            if (exact && outBits < 32 && (sample shl outBits) != 0) exact = false
            putSample(output, if (muted) 0 else sample, outBits)
        }
        return exact
    }

    private const val MEDIA3_FLOAT_FACTOR = 1.0 / 0x7FFFFFFF

    /** Writes a sample left-aligned in 32 bits to a little-endian container of [outputBits]. */
    internal fun putSample(output: ByteBuffer, sample: Int, outputBits: Int) {
        when (outputBits) {
            16 -> output.putShort((sample shr 16).toShort())
            24 -> {
                output.put((sample shr 8).toByte())
                output.put((sample shr 16).toByte())
                output.put((sample shr 24).toByte())
            }
            else -> output.putInt(sample)
        }
    }

    internal fun byteOrder(encoding: Int): ByteOrder =
        if (isBigEndian(encoding)) ByteOrder.BIG_ENDIAN else ByteOrder.LITTLE_ENDIAN

    /** The 24-bit integer a float sample stands for, clamped to range. */
    internal fun recover24(value: Float): Int {
        if (value.isNaN()) return 0
        val scaled = round(value.toDouble() * 0x7FFFFFFF / 256.0)
        return scaled.coerceIn(-8_388_608.0, 8_388_607.0).toInt()
    }

    /** Whether [value] is exactly what either known scaling makes of [sample]. */
    internal fun isExact24(value: Float, sample: Int): Boolean =
        value == sample / 8_388_608f ||
            value == (MEDIA3_FLOAT_FACTOR * (sample shl 8)).toFloat()

    private fun isBigEndian(encoding: Int): Boolean =
        encoding == C.ENCODING_PCM_16BIT_BIG_ENDIAN ||
            encoding == C.ENCODING_PCM_24BIT_BIG_ENDIAN ||
            encoding == C.ENCODING_PCM_32BIT_BIG_ENDIAN

    private fun read24(input: ByteBuffer, bigEndian: Boolean): Int {
        val a = input.get().toInt() and 255
        val b = input.get().toInt() and 255
        val c = input.get().toInt()
        // The last byte read is the most significant one in little-endian
        // order; sign-extend from whichever byte is most significant.
        return if (bigEndian) {
            (a shl 24 shr 8) or (b shl 8) or (c and 255)
        } else {
            (c shl 16) or (b shl 8) or a
        }
    }
}
