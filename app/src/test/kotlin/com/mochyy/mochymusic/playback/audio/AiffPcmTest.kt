package com.mochyy.mochymusic.playback.audio

import java.nio.ByteBuffer
import org.junit.Assert.*
import org.junit.Test

class AiffPcmTest {
    private fun fixture(bits: Int): ByteArray {
        val size = 54 + 4 * bits / 8
        return ByteBuffer.allocate(size).apply {
            putInt(0x464f524d).putInt(size - 8).putInt(0x41494646)
            putInt(0x434f4d4d).putInt(18).putShort(2).putInt(2).putShort(bits.toShort())
            putShort(0x400e).putLong(44100L shl 48)
            putInt(0x53534e44).putInt(size - 46).putLong(0)
            while (hasRemaining()) put(position().toByte())
        }.array()
    }

    @Test fun exactSamplesAndDuration() {
        for (bits in listOf(16, 24)) {
            val file = fixture(bits)
            val header = AiffPcm.parse(file.inputStream(), file.size.toLong())
            assertEquals(44100, header.rate)
            assertEquals(45L, header.durationUs)
            assertEquals(file.size.toLong(), header.end)
            val audio = file.copyOfRange(54, file.size)
            val expected = audio.toList().chunked(bits / 8).flatMap { it.reversed() }.toByteArray()
            header.littleEndian(audio, audio.size)
            assertArrayEquals(expected, audio)
        }
    }

    @Test fun rejectUnsupportedOrMalformedInput() {
        for (file in listOf(fixture(32), fixture(16).copyOf(55), fixture(16).also { it[11] = 67 },
            fixture(16).also { it[42] = -1 }, fixture(16).also { it[24] = 100 })) {
            assertTrue(runCatching { AiffPcm.parse(file.inputStream(), file.size.toLong()) }.isFailure)
        }
    }
}
