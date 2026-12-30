package com.mochyy.mochymusic.ui.player

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.constants.PlayerHorizontalPadding
import com.mochyy.mochymusic.lyrics.LyricsEntry
import com.mochyy.mochymusic.ui.player.studio.PlayerMenuAction
import com.mochyy.mochymusic.ui.player.styles.rememberStyleLyrics
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.viewmodels.LyricsScreenViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
internal fun ImmersiveVideoAction(onClick: () -> Unit, size: Dp = 34.dp, ink: Color = OpusForeground) {
    val action = PlayerMenuAction.FULL_VIDEO
    PressScaleActionButton(
        icon = action.icon, contentDescription = stringResource(action.labelRes),
        tint = ink.copy(alpha = 0.85f), containerColor = ink.copy(alpha = 0.15f),
        glass = false, size = size, onClick = onClick,
    )
}

internal fun immersiveLine(lines: List<LyricsEntry>, position: Long): String {
    if (lines.isEmpty() || position < lines.first().time) return ""
    val slot = tickerSlot(lines, position)
    return if (slot.kind == TickerSlot.LINE) lines[slot.index].text else ""
}

@Composable
internal fun ImmersiveLyric(active: Boolean, modifier: Modifier = Modifier, preview: Boolean = false) {
    val connection = LocalPlayerConnection.current
    val line = if (connection == null || !active) "" else {
        val track by connection.uiState.trackInfo.collectAsState()
        val metadata by connection.mediaMetadata.collectAsState()
        if (!preview) {
            val loader: LyricsScreenViewModel = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel()
            LaunchedEffect(metadata?.id, track.mediaId) {
                metadata?.takeIf { it.id == track.mediaId }?.let(loader::ensureLyricsLoaded)
            }
        }
        // Shares the parser and the synced-only filter of the other player styles.
        val lyrics = rememberStyleLyrics(readings = false)
        if (lyrics.mediaId != track.mediaId || lyrics.lines.isEmpty()) "" else key(track.mediaId, lyrics.lines) {
            val flow = remember(connection) {
                combine(connection.progressState, connection.lyricsOffsetMs) { progress, offset ->
                    immersiveLine(lyrics.lines, progress.position + offset)
                }.distinctUntilChanged()
            }
            flow.collectAsState(initial = "").value
        }
    }
    ImmersiveLyricText(line, modifier)
}

@Composable
internal fun ImmersiveLyricText(line: String, modifier: Modifier = Modifier) {
    // Keep the baseline reserved while loading or between verses.
    Text(
        text = line, modifier = modifier.padding(horizontal = PlayerHorizontalPadding),
        color = OpusForeground.copy(alpha = 0.86f), fontSize = 12.sp, lineHeight = 16.sp,
        maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun Modifier.avoidRouteNotice(height: IntState): Modifier {
    // The bubble sits 4 dp above the footer. Keep another 2 dp clear of its top.
    val clearance = with(LocalDensity.current) { 6.dp.roundToPx() }
    val lift by animateIntAsState(
        if (height.intValue > 0) height.intValue + clearance else 0,
        animationSpec = tween(190), label = "immersiveVolumeLift",
    )
    return offset { IntOffset(0, -lift) }
}
