package com.mochyy.mochymusic.playback.audio

import java.io.DataInputStream
import java.io.InputStream

/** Classic uncompressed AIFF. Offsets are absolute and all chunk arithmetic uses Long. */
internal data class AiffPcm(val rate: Int, val channels: Int, val bits: Int, val frames: Long, val start: Long) {
    val stride = channels * (bits / 8)
    val end = start + frames * stride
    val durationUs = frames * 1_000_000 / rate

    fun littleEndian(data: ByteArray, length: Int) {
        val width = bits / 8
        var i = 0
        while (i < length) {
            val last = i + width - 1
            val first = data[i]
            data[i] = data[last]
            data[last] = first
            i += width
        }
    }

    companion object {
        private const val HeaderLimit = 1024L * 1024
        fun parse(source: InputStream, size: Long = -1): AiffPcm {
            val input = DataInputStream(source)
            fun uint() = input.readInt().toLong() and 0xffffffffL
            fun skip(n: Long) {
                require(n in 0..HeaderLimit && input.skipBytes(n.toInt()) == n.toInt())
            }
            require(input.readInt() == 0x464f524d)
            val limit = uint() + 8
            require((size < 0 || limit <= size) && input.readInt() == 0x41494646)
            var pos = 12L
            var channels = 0
            var frames = 0L
            var bits = 0
            var rate = 0
            repeat(256) {
                require(pos + 8 <= minOf(limit, HeaderLimit))
                val type = input.readInt()
                val length = uint()
                pos += 8
                require(pos + length <= limit)
                when (type) {
                    0x434f4d4d -> { // COMM, exact integer rates in 80-bit extended format
                        require(length == 18L && channels == 0)
                        channels = input.readUnsignedShort()
                        frames = uint()
                        bits = input.readUnsignedShort()
                        require(channels in 1..2 && frames > 0 && (bits == 16 || bits == 24))
                        val exp = input.readUnsignedShort() - 16383
                        require(exp in 12..17)
                        val mantissa = input.readLong()
                        rate = (mantissa ushr (63 - exp)).toInt()
                        require(mantissa < 0 && rate in 8000..192000 && (rate.toLong() shl (63 - exp)) == mantissa)
                    }
                    0x53534e44 -> { // SSND
                        require(rate > 0 && length >= 8)
                        val offset = uint()
                        require(uint() == 0L && pos + 8 + offset <= HeaderLimit)
                        val pcm = AiffPcm(rate, channels, bits, frames, pos + 8 + offset)
                        require(pcm.end <= pos + length)
                        skip(offset)
                        return pcm
                    }
                    else -> skip(length + length % 2)
                }
                pos += length + length % 2
            }
            throw IllegalArgumentException("Too many AIFF chunks")
        }
    }
}
