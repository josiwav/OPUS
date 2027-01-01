package com.mochyy.mochymusic.ui.player.share.song

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.extensions.toMediaItem
import com.mochyy.mochymusic.playback.audio.StreamPcmDecoder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.nio.ShortBuffer
import kotlin.math.sqrt

internal sealed interface SongWave {
    data object Unavailable : SongWave
    class Ready(val levels: FloatArray, val binMs: Long) : SongWave
}

// Accumulate RMS across all channels against decoder timestamps, ignoring encoder preroll.
// Bound memory even for long tracks. No PCM or waveform is persisted.
internal class WaveEnvelope(durationMs: Long) {
    private val binMs = maxOf(25L, (durationMs + 59_999) / 60_000)
    private val energy = DoubleArray(((durationMs + binMs - 1) / binMs).toInt())
    private val count = IntArray(energy.size)

    fun feed(pcm: ShortBuffer, channels: Int, rate: Int, presentationUs: Long) {
        require(channels > 0 && rate > 0)
        var frame = 0L
        while (pcm.remaining() >= channels) {
            val timeUs = presentationUs + frame++ * 1_000_000L / rate
            val index = (timeUs / (binMs * 1000)).toInt()
            var sum = 0.0
            repeat(channels) {
                val value = pcm.get().toInt()
                sum += (value * value).toDouble()
            }
            if (timeUs >= 0 && index in energy.indices) {
                energy[index] += sum
                count[index] += channels
            }
        }
    }

    fun finish(): SongWave {
        if (count.none { it > 0 }) return SongWave.Unavailable
        val levels = FloatArray(count.size) { sqrt(energy[it] / count[it].coerceAtLeast(1)).toFloat() }
        val peak = levels.max().coerceAtLeast(1f)
        for (i in levels.indices) levels[i] /= peak
        return SongWave.Ready(levels, binMs)
    }
}

@Composable
internal fun rememberSongWave(session: SongShareSession): SongWave? {
    val service = LocalPlayerConnection.current?.service
    LaunchedEffect(session, service) {
        if (session.waveform is SongWave.Ready) return@LaunchedEffect
        session.waveform = null
        val duration = session.durationMs
        session.waveform = if (service == null || duration <= 0) SongWave.Unavailable else try {
            withTimeoutOrNull(90_000L) {
                withContext(Dispatchers.IO) {
                    val item = checkNotNull(session.song.toMediaItem().localConfiguration)
                    val envelope = WaveEnvelope(duration)
                    val outcome = StreamPcmDecoder.decode(service.shareDataSourceFactory(), item.uri,
                        item.customCacheKey ?: session.song.id, duration * 1000L, envelope::feed)
                    if (outcome.lastPresentationUs < (duration - 1500L) * 1000L) SongWave.Unavailable
                    else envelope.finish()
                }
            } ?: SongWave.Unavailable
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            SongWave.Unavailable
        }
    }
    return session.waveform
}
