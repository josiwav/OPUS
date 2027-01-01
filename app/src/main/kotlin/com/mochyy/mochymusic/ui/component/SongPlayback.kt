package com.mochyy.mochymusic.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.mochyy.mochymusic.playback.PlayerConnection
import com.mochyy.mochymusic.ui.theme.rememberPlaybackInk

/** Share the player's verified recording aliases across screens, including local copies. */
internal class SongPlayback(
    private val recordings: State<Set<String>>,
    private val playing: State<Boolean>,
) {
    fun active(id: String): Boolean = id in recordings.value
    val isPlaying get() = playing.value
}

internal val LocalSongPlayback = compositionLocalOf<SongPlayback?> { null }

@Composable
internal fun rememberSongPlayback(connection: PlayerConnection?): SongPlayback? {
    if (connection == null) return null
    val ids = connection.activeRecordingIds.collectAsState()
    val playing = connection.isEffectivelyPlaying.collectAsState()
    return remember(connection) { SongPlayback(ids, playing) }
}

@Composable
internal fun songTitleColor(active: Boolean, normal: Color) =
    if (active) rememberPlaybackInk() else normal

internal data class RowPlayback(val active: Boolean, val playing: Boolean)

@Composable
internal fun rowPlayback(id: String?, fallbackActive: Boolean, fallbackPlaying: Boolean): RowPlayback {
    val playback = LocalSongPlayback.current
    if (id == null || playback == null) return RowPlayback(fallbackActive, fallbackActive && fallbackPlaying)
    val active = playback.active(id)
    return RowPlayback(active, active && playback.isPlaying)
}
