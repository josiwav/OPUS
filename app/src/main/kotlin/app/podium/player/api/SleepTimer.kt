package app.podium.player.api

import android.content.res.Resources
import android.text.format.DateUtils
import com.mochyy.mochymusic.R
import kotlinx.coroutines.flow.StateFlow

/** What the sleep timer is waiting for (audio-architecture.md §9, D-75). */
sealed interface SleepTimerState {
    data object Off : SleepTimerState

    /** The music stops at [endsAtMs], on the timer's clock; [minutes] is what was chosen. */
    data class Counting(val endsAtMs: Long, val minutes: Int) : SleepTimerState

    /** The music stops when the song playing now ends. */
    data object EndOfSong : SleepTimerState

    /** The music stops when the last song of the album playing now ends. */
    data object EndOfAlbum : SleepTimerState
}

/** Presentation contract. OPUS keeps the only timer in its existing playback service. */
interface SleepTimer {
    val state: StateFlow<SleepTimerState>
    val supportsEndOfAlbum: Boolean
    fun start(minutes: Int)
    fun stopAtEndOfSong()
    fun stopAtEndOfAlbum() {}
    fun cancel()
    fun remainingMs(): Long?

    companion object {
        val CHOICES = listOf(15, 30, 45, 60, 90)
    }
}

object SleepTimerText {
    fun clock(ms: Long): String = DateUtils.formatElapsedTime((ms.coerceAtLeast(0) + 999) / 1000)

    fun note(resources: Resources, state: SleepTimerState, remainingMs: Long?): String? = when (state) {
        SleepTimerState.Off -> null
        is SleepTimerState.Counting -> remainingMs?.let { resources.getString(R.string.opus_sleep_countdown, clock(it)) }
        SleepTimerState.EndOfSong -> resources.getString(R.string.opus_sleep_end_song)
        SleepTimerState.EndOfAlbum -> resources.getString(R.string.opus_sleep_end_album)
    }
}
