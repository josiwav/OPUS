package com.mochyy.mochymusic.playback.audio.pass

import androidx.media3.common.C
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** checks pcm container packing for audio pass, including non-finite decoder samples */
class PassPcmTest {

    @Test
    fun `float non-finite samples turn into silence instead of crashing`() {
        val input = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
        input.putFloat(Float.NaN)
        input.putFloat(Float.POSITIVE_INFINITY)
        input.putFloat(Float.NEGATIVE_INFINITY)
        input.putFloat(0.5f)
        input.flip()

        val output = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
        val exact = PassPcm.convert(input, C.ENCODING_PCM_FLOAT, channels = 2, sourceBits = 24, outBits = 32, output = output, muted = false)
        output.flip()

        assertFalse(exact)
        assertEquals(0, output.int)
        assertEquals(0, output.int)
        assertEquals(0, output.int)
        assertEquals(0x40000000, output.int)
    }

    @Test
    fun `float packing flags non-integer depth steps as not bit-exact`() {
        val input = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
        input.putFloat(0.1234567f)
        input.putFloat(-0.7654321f)
        input.flip()

        val output = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN)
        val exact = PassPcm.convert(input, C.ENCODING_PCM_FLOAT, channels = 2, sourceBits = 16, outBits = 16, output = output, muted = false)
        assertFalse(exact)
    }

    @Test
    fun `16-bit pcm packs cleanly into 24-bit and mutes to zero when asked`() {
        val input = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN)
        input.putShort(0x1234)
        input.putShort((-0x1234).toShort())
        input.flip()

        val output = ByteBuffer.allocate(6).order(ByteOrder.LITTLE_ENDIAN)
        assertTrue(PassPcm.convert(input, C.ENCODING_PCM_16BIT, channels = 2, sourceBits = 16, outBits = 24, output = output, muted = false))
        output.flip()
        assertEquals(0x00, output.get().toInt() and 0xff)
        assertEquals(0x34, output.get().toInt() and 0xff)
        assertEquals(0x12, output.get().toInt() and 0xff)

        input.rewind()
        output.clear()
        assertFalse(PassPcm.convert(input, C.ENCODING_PCM_16BIT, channels = 2, sourceBits = 16, outBits = 24, output = output, muted = true))
        output.flip()
        repeat(6) { assertEquals(0, output.get().toInt()) }
    }

    @Test
    fun `split PCM retains original silence and adds no frames at the boundary`() {
        val samples = ByteArray(44100 * 4) { (it * 31).toByte() }
        samples.fill(0, 88000, 88400)
        val output = ByteBuffer.allocate(samples.size)
        for (part in listOf(0 until 88200, 88200 until samples.size)) {
            val input = ByteBuffer.wrap(samples, part.first, part.last + 1 - part.first)
            assertTrue(PassPcm.convert(input, C.ENCODING_PCM_16BIT, 2, 16, 16, output, false))
        }
        assertEquals(samples.size, output.position())
        org.junit.Assert.assertArrayEquals(samples, output.array())
    }

    @Test
    fun `truncated integer low bits cannot be marked exact`() {
        val input = ByteBuffer.wrap(byteArrayOf(1, 0, 0, 0))
        assertFalse(PassPcm.convert(input, C.ENCODING_PCM_32BIT, 1, 24, 24, ByteBuffer.allocate(3), false))
    }

    @Test
    fun `BitChord float recovery preserves both decoder scalings`() {
        val samples = intArrayOf(-8388608, -8388607, -65537, -1, 0, 1, 65537, 8388606, 8388607)
        for (media3 in listOf(false, true)) {
            val input = ByteBuffer.allocate(samples.size * 4).order(ByteOrder.LITTLE_ENDIAN)
            for (sample in samples) {
                input.putFloat(if (media3) ((1.0 / 0x7FFFFFFF) * (sample shl 8)).toFloat() else sample / 8388608f)
            }
            input.flip()
            val output = ByteBuffer.allocate(samples.size * 4)
            assertTrue(PassPcm.convert(input, C.ENCODING_PCM_FLOAT, 1, 24, 32, output, false))
            output.flip()
            for (sample in samples) assertEquals(sample shl 8, output.int)
        }
    }

    @Test
    fun `BitChord packed big-endian PCM keeps all signed sample bits`() {
        val input = ByteBuffer.wrap(byteArrayOf(0x80.toByte(), 0x12, 0x34, 0x7f, 0x56, 0x78))
        val output = ByteBuffer.allocate(6)
        assertTrue(PassPcm.convert(input, C.ENCODING_PCM_24BIT_BIG_ENDIAN, 1, 24, 24, output, false))
        org.junit.Assert.assertArrayEquals(byteArrayOf(0x34, 0x12, 0x80.toByte(), 0x78, 0x56, 0x7f), output.array())
    }
}
