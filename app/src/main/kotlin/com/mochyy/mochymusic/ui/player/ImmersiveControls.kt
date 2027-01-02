package com.mochyy.mochymusic.ui.player

import androidx.compose.ui.draw.clipToBounds
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import com.mochyy.mochymusic.R
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import com.mochyy.mochymusic.constants.LyricsHighBloomKey
import com.mochyy.mochymusic.constants.LyricsMotionStyle
import com.mochyy.mochymusic.constants.LyricsMotionStyleKey
import com.mochyy.mochymusic.lyrics.LyricsUtils
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.utils.rememberEnumPreference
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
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
internal fun ImmersiveVideoAction(
    onClick: () -> Unit,
    size: Dp = 34.dp,
    ink: Color = OpusForeground,
    containerColor: Color = ink.copy(alpha = 0.15f),
) {
    val action = PlayerMenuAction.FULL_VIDEO
    PressScaleActionButton(
        icon = action.icon, contentDescription = stringResource(action.labelRes),
        tint = ink.copy(alpha = 0.85f), containerColor = containerColor,
        glass = false, size = size, onClick = onClick,
    )
}

internal fun immersiveLineIndex(lines: List<LyricsEntry>, position: Long): Int {
    if (lines.isEmpty() || position < lines.first().time) return -1
    val slot = tickerSlot(lines, position)
    return if (slot.kind == TickerSlot.LINE) slot.index else -1
}

internal fun immersiveInfoLift(lineHeight: Dp, present: Boolean, playing: Boolean) =
    if (present && playing) lineHeight + 8.dp else 0.dp

@Composable
internal fun ImmersiveLyric(
    active: Boolean,
    modifier: Modifier = Modifier,
    preview: Boolean = false,
    onOpen: (() -> Unit)? = null,
) {
    val connection = LocalPlayerConnection.current
    val lyrics = if (connection == null || !active) null else {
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
        lyrics.takeIf { it.mediaId == track.mediaId }
    }
    val lines = lyrics?.lines.orEmpty()
    val clock = remember(connection) {
        if (connection == null) null else PlaybackClock(connection) { connection.lyricsOffsetMs.value.toLong() }
    }
    val slot = if (connection != null && clock != null && lines.isNotEmpty()) {
        val flow = remember(connection, lines) {
            combine(connection.progressState, connection.lyricsOffsetMs) { progress, offset ->
                immersiveLineIndex(lines, progress.position + offset)
            }.distinctUntilChanged()
        }
        key(flow) { flow.collectAsState(initial = immersiveLineIndex(lines, clock())).value }
    } else -1
    val playing = connection?.isEffectivelyPlaying?.collectAsState()?.value == true || preview
    val present = !lines.getOrNull(slot)?.text.isNullOrBlank()
    val lineHeight = with(LocalDensity.current) { TickerLineHeight.toDp() }
    val space by animateDpAsState(
        immersiveInfoLift(lineHeight, present, playing), tween(290), label = "lyricSpace",
    )
    Box(modifier.fillMaxWidth().height(space).clipToBounds().padding(horizontal = PlayerHorizontalPadding),
        contentAlignment = Alignment.BottomStart) {
        if (clock != null && present) key(lyrics?.mediaId, lines) {
            Box(Modifier.requiredHeight(lineHeight)) {
                ImmersiveLyricLink(lines, slot, clock, playing, onOpen)
            }
        }
    }
}

@Composable
internal fun ImmersiveLyricLink(
    lines: List<LyricsEntry>,
    slot: Int,
    clock: () -> Long,
    playing: Boolean,
    onOpen: (() -> Unit)?,
) {
    val opacity = animateFloatAsState(if (playing) 1f else 0f, tween(220), label = "immersiveLyrics")
    if (lines.getOrNull(slot)?.text.isNullOrBlank() || (!playing && opacity.value == 0f)) return
    val link = if (playing && onOpen != null) Modifier.clickable(
        role = Role.Button, onClickLabel = stringResource(R.string.lyrics), onClick = onOpen,
    ) else Modifier
    Row(Modifier.fillMaxWidth().graphicsLayer { alpha = opacity.value }.then(link),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { ImmersiveLyricText(lines, slot, clock) }
        Icon(painterResource(R.drawable.podium_chevron_right), contentDescription = null,
            tint = OpusForeground, modifier = Modifier.size(18.dp))
    }
}

@Composable
internal fun ImmersiveLyricText(lines: List<LyricsEntry>, slot: Int, clock: () -> Long) {
    val entry = lines.getOrNull(slot) ?: return
    val motion by rememberEnumPreference(LyricsMotionStyleKey, LyricsMotionStyle.MOTION)
    val bloom by rememberPreference(LyricsHighBloomKey, true)
    key(slot) {
        TickerLine(
            entry = entry, dim = false, lineEndMs = LyricsUtils.lineEndMs(lines, slot),
            positionProvider = clock, motionStyle = motion, waveEnabled = motion.shaded,
            highBloom = bloom, morph = null,
        )
    }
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
