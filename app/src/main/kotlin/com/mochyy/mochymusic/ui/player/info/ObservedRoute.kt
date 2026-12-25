package com.mochyy.mochymusic.ui.player.info

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import com.mochyy.mochymusic.playback.MusicService

@Composable
internal fun observedRoute(service: MusicService?, casting: Boolean): Int? {
    if (service == null || casting) return null
    val player by service.playerFlow.collectAsState()
    val inspector = player?.let(service::inspectorOf) ?: return null
    return key(inspector) { inspector.observedDevice.collectAsState().value }
}
