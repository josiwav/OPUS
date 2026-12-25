package com.mochyy.mochymusic.ui.player.info

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import com.mochyy.mochymusic.playback.MusicService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// Sample only while a route sheet is open. Never poll from the renderer or retain a released track.
@Composable
internal fun observedRoute(service: MusicService?, casting: Boolean, mediaId: String? = null): Int? =
    key(service, casting, mediaId) {
        val id by produceState<Int?>(null) {
            if (service == null || casting) return@produceState
            while (true) {
                val player = service.playerFlow.value
                val inspector = player?.let(service::inspectorOf)
                val route = withContext(Dispatchers.IO) { inspector?.routedId() }
                value = route?.takeIf {
                    player != null && player === service.playerFlow.value && player.isPlaying &&
                        (mediaId == null || player.currentMediaItem?.mediaId == mediaId)
                }
                delay(500)
            }
        }
        id
    }
