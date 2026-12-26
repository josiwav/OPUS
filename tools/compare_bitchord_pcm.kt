// Compile together with the two implementations. No audio files or hardware needed.
import androidx.media3.common.C
import com.mochyy.mochymusic.playback.audio.pass.PassPcm
import com.music.bitchord.playback.audio.bitperfect.BitPerfectPcm
import java.nio.ByteBuffer
import java.nio.ByteOrder

fun main() {
    val frames = 4096
    val input = ByteBuffer.allocateDirect(frames * 4)
    val expected = ByteBuffer.allocateDirect(frames * 4)
    val actual = ByteBuffer.allocateDirect(frames * 4)
    for (encoding in listOf(C.ENCODING_PCM_FLOAT, C.ENCODING_PCM_24BIT, C.ENCODING_PCM_24BIT_BIG_ENDIAN)) {
        val big = encoding == C.ENCODING_PCM_24BIT_BIG_ENDIAN
        for (media3 in if (encoding == C.ENCODING_PCM_FLOAT) listOf(false, true) else listOf(false)) {
            for (base in -8388608 until 8388608 step frames) {
                input.clear()
                input.order(ByteOrder.LITTLE_ENDIAN)
                expected.clear()
                actual.clear()
                repeat(frames) { index ->
                    val code = base + index
                    when {
                        encoding == C.ENCODING_PCM_FLOAT ->
                            input.putFloat(if (media3) ((code shl 8) * (1.0 / 0x7FFFFFFF)).toFloat() else code / 8388608f)
                        big -> input.put((code shr 16).toByte()).put((code shr 8).toByte()).put(code.toByte())
                        else -> input.put(code.toByte()).put((code shr 8).toByte()).put((code shr 16).toByte())
                    }
                }
                input.flip()
                check(BitPerfectPcm.convert(input, encoding, 2, 32, expected))
                check(!input.hasRemaining())
                input.rewind()
                check(PassPcm.convert(input, encoding, 2, 24, 32, actual, false))
                check(!input.hasRemaining())
                check(actual.flip() == expected.flip()) { "Byte mismatch at block $base" }
                repeat(frames) { index -> check(actual.int == ((base + index) shl 8)) }
            }
            println("Matched 16777216 signed codes, encoding=$encoding, Media3 scaling=$media3")
        }
    }
}
