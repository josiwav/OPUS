// SleepTimer.kt

package com.mochyy.mochymusic.playback

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val SleepFadeKey = androidx.datastore.preferences.core.booleanPreferencesKey("sleepTimerFade")

internal fun sleepGain(remainingMs: Long): Float = (remainingMs / 10_000f).coerceIn(0f, 1f)

class SleepTimer(
    private val scope: CoroutineScope,
    player: Player,
    private val targetVolume: (() -> Float)? = null,
) : Player.Listener {
    private var sleepTimerJob: Job? = null
    private var fadeJob: Job? = null
    private var savedVolume: Float? = null
    var player = player
        set(value) {
            restoreVolume()
            field = value
        }
    var fadeEnabled = false
        set(value) {
            if (field == value) return
            field = value
            watchFade()
        }
    var triggerTime by mutableLongStateOf(-1L)
        private set
    var totalDurationMillis by mutableLongStateOf(0L)
        private set
    var isPaused by mutableStateOf(false)
        private set
    var remainingMillisWhenPaused by mutableLongStateOf(0L)
        private set
    var pauseWhenSongEnd by mutableStateOf(false)
        private set

    // a paused timer still counts as set, so the menu row and the cancel button keep showing it
    val isActive: Boolean
        get() = triggerTime != -1L || isPaused || pauseWhenSongEnd

    val isRunning: Boolean
        get() = triggerTime != -1L && !isPaused

    fun start(minute: Int) {
        if (minute == -1) {
            cancelJob()
            pauseWhenSongEnd = true
            triggerTime = -1L
            isPaused = false
            totalDurationMillis = 0L
            remainingMillisWhenPaused = 0L
            watchFade()
        } else {
            startSeconds(minute * 60L)
        }
    }

    fun startSeconds(seconds: Long) {
        cancelJob()
        if (seconds <= 0L) {
            clear()
            return
        }
        pauseWhenSongEnd = false
        isPaused = false
        val millis = seconds * 1000L
        totalDurationMillis = millis
        triggerTime = System.currentTimeMillis() + millis
        scheduleJob(millis)
    }

    fun pause() {
        if (triggerTime > 0L && !isPaused) {
            val left = (triggerTime - System.currentTimeMillis()).coerceAtLeast(0L)
            // The deadline may have passed while the main loop was busy. A paused timer
            // at zero could never resume, and would discard the scheduled pause.
            if (left == 0L) {
                player.pause()
                clear()
                return
            }
            cancelJob()
            remainingMillisWhenPaused = left
            isPaused = true
            triggerTime = -1L
        }
    }

    fun resume() {
        if (isPaused && remainingMillisWhenPaused > 0L) {
            isPaused = false
            val millis = remainingMillisWhenPaused
            triggerTime = System.currentTimeMillis() + millis
            scheduleJob(millis)
        }
    }

    // the -1 / +1 min buttons; going below zero ends the timer right away, like it ran out
    fun adjust(deltaSeconds: Long) {
        val deltaMillis = deltaSeconds * 1000L
        if (isPaused) {
            val newRemaining = (remainingMillisWhenPaused + deltaMillis).coerceAtLeast(0L)
            remainingMillisWhenPaused = newRemaining
            totalDurationMillis = maxOf(totalDurationMillis, newRemaining)
            if (newRemaining == 0L) {
                clear()
            }
        } else if (triggerTime > 0L) {
            val left = (triggerTime - System.currentTimeMillis()) + deltaMillis
            if (left <= 0L) {
                clear()
                player.pause()
            } else {
                cancelJob()
                totalDurationMillis = maxOf(totalDurationMillis, left)
                triggerTime = System.currentTimeMillis() + left
                scheduleJob(left)
            }
        }
    }

    fun clear() {
        cancelJob()
        pauseWhenSongEnd = false
        isPaused = false
        triggerTime = -1L
        totalDurationMillis = 0L
        remainingMillisWhenPaused = 0L
    }

    private fun restoreVolume() {
        val original = savedVolume ?: return
        savedVolume = null
        player.volume = targetVolume?.invoke() ?: original
    }

    // Only the player gain changes. The volume preference and device mixer are untouched.
    private fun watchFade() {
        fadeJob?.cancel()
        restoreVolume()
        if (!fadeEnabled || (!isRunning && !pauseWhenSongEnd)) return
        fadeJob = scope.launch {
            while (isRunning || pauseWhenSongEnd) {
                val left = when {
                    !pauseWhenSongEnd -> triggerTime - System.currentTimeMillis()
                    player.duration <= 0L -> Long.MAX_VALUE
                    else -> ((player.duration - player.currentPosition) /
                        player.playbackParameters.speed.coerceAtLeast(.01f)).toLong()
                }
                if (left <= 10_000L && player.isPlaying) {
                    val base = savedVolume ?: player.volume.also { savedVolume = it }
                    player.volume = (targetVolume?.invoke() ?: base) * sleepGain(left)
                } else {
                    restoreVolume()
                }
                delay(if (left <= 10_000L) 80L else if (pauseWhenSongEnd) 500L else left - 10_000L)
            }
        }
    }

    private fun scheduleJob(millis: Long) {
        watchFade()
        sleepTimerJob = scope.launch {
            delay(millis)
            player.pause()
            clear()
        }
    }

    private fun cancelJob() {
        fadeJob?.cancel()
        fadeJob = null
        restoreVolume()
        sleepTimerJob?.cancel()
        sleepTimerJob = null
    }

    fun notifySongTransition() {
        if (pauseWhenSongEnd) {
            player.pause()
            clear()
        }
    }

    override fun onMediaItemTransition(
        mediaItem: MediaItem?,
        reason: Int,
    ) {
        if (pauseWhenSongEnd) {
            player.pause()
            clear()
        }
    }

    override fun onPlaybackStateChanged(
        @Player.State playbackState: Int,
    ) {
        if (playbackState == Player.STATE_ENDED && pauseWhenSongEnd) {
            player.pause()
            clear()
        }
    }
}
