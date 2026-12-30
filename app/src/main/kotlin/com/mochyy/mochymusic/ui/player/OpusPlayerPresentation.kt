package com.mochyy.mochymusic.ui.player

import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.draw.drawBehind
import app.podium.rememberPlaybackBackdrop
import app.podium.playbackBackdrop
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.component.controlGlass
import com.mochyy.mochymusic.ui.component.LocalLiquidMode
import com.mochyy.mochymusic.ui.component.MiniLens
import com.mochyy.mochymusic.ui.component.RouteBubble
import com.mochyy.mochymusic.ui.component.homeArtwork
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.ui.player.customize.CoverArtBox
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.mochyy.mochymusic.LocalPlayerConnection
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.eq.EqPresets
import com.mochyy.mochymusic.playback.audio.pass.AudioPass
import com.mochyy.mochymusic.ui.screens.equalizer.builtInPresetName
import com.mochyy.mochymusic.ui.theme.OpusAccentForeground
import com.mochyy.mochymusic.ui.player.models.TrackInfo
import com.mochyy.mochymusic.ui.utils.stableStatusBarsPadding

@Composable
internal fun Modifier.opusTrackBackdrop(artwork: String?, lyrics: Boolean = false): Modifier =
    playbackBackdrop(rememberPlaybackBackdrop(artwork), lyrics)

@Composable
internal fun OpusPlayerHeading(
    title: String, onBack: () -> Unit, subtitle: String = "", modifier: Modifier = Modifier,
    onFullVideo: (() -> Unit)? = null,
    ink: HeadingInk? = null,
    sampleArea: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .stableStatusBarsPadding()
            .padding(horizontal = 9.dp)
            .then(sampleArea).heightIn(min = 48.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 48.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = ink?.title ?: OpusForeground,
                textAlign = TextAlign.Center,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ink?.origin ?: OpusForeground.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        OpusPlayerAction(
            icon = R.drawable.podium_chevron_left,
            label = stringResource(R.string.back_button_desc),
            onClick = onBack,
            tint = ink?.back ?: OpusForeground,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        if (onFullVideo != null) {
            Box(Modifier.align(Alignment.CenterEnd).size(48.dp), contentAlignment = Alignment.Center) {
                ImmersiveVideoAction(onFullVideo, ink = ink?.video ?: OpusForeground)
            }
        }
    }
}

@Composable
internal fun OpusPlayerAction(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    glass: Boolean = true,
    filled: Boolean = true,
    iconSize: Dp = 19.dp,
    tint: Color = OpusForeground,
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            painter = painterResource(icon),
            contentDescription = label,
            tint = if (active) OpusAccentForeground else tint,
            modifier = Modifier
                .then(if (filled) {
                    val base = Modifier.background(tint.copy(alpha = 0.15f), CircleShape)
                    if (glass) Modifier.controlGlass(base) else base
                } else Modifier)
                .padding(if (filled) 8.dp else 0.dp)
                .size(iconSize),
        )
    }
}

@Composable
internal fun OpusLyricsHeader(
    track: TrackInfo,
    onBack: () -> Unit,
    actions: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxWidth().stableStatusBarsPadding()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 36.dp).padding(top = 10.dp),
        ) {
            AsyncImage(
                model = track.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(102.dp).homeArtwork(RoundedCornerShape(com.mochyy.mochymusic.constants.ThumbnailCornerRadius)),
            )
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = OpusForeground,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = OpusForeground.copy(alpha = 0.76f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) { actions() }
        }
        OpusPlayerAction(
            icon = R.drawable.podium_chevron_left,
            label = stringResource(R.string.back_button_desc),
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart).padding(start = 9.dp),
        )
    }
}

// Keep the aspect at full width. Only extend the crop when the picture would
// run out before the title. The mask hides everything below the artist line.
internal val ImmersiveFadeLead = 28.dp
internal val ImmersiveFadeTail = 48.dp
internal fun immersiveArtBox(width: Dp, height: Dp, aspect: Float, title: Dp? = null): CoverArtBox {
    val ratio = aspect.takeIf { it.isFinite() && it > 0f } ?: 1f
    val required = title?.plus(ImmersiveFadeTail) ?: 0.dp
    return CoverArtBox(0.dp, 0.dp, width, minOf(maxOf(width / ratio, required), height))
}

// Reserve the same footer, volume and transport space on the live page and in Studio.
internal fun immersiveControlsInset(footer: Dp, volume: Boolean) =
    footer + 48.dp + if (volume) 28.dp else 0.dp

internal fun immersiveControlGap(height: Dp) = ((height - 510.dp) * 0.07f).coerceIn(10.dp, 32.dp)

// Leave room for the volume line to rise, without shifting the transport on connection.
internal fun immersiveLowerGap(gap: Dp, volume: Boolean) = if (volume) maxOf(gap, 34.dp) else gap

/** Geometry from PODIUM ModernPlayer, shared by the morphing art and the controls below it. */
internal fun opusPortraitCover(
    width: Dp, height: Dp, statusTop: Dp, footer: Dp, fontScale: Float,
): CoverArtBox {
    val header = statusTop + 48.dp
    val playerHeight = (height - header - footer - 48.dp).coerceAtLeast(0.dp)
    val reserve = (215 + 60 * fontScale.coerceAtLeast(1f)).dp
    val idealArt = (width - 48.dp).coerceIn(1.dp, 360.dp)
    val compactSpace = ((playerHeight - 440.dp) * 0.2f).coerceIn(8.dp, 68.dp)
    val referenceSpace = height * (265f / 1536f) - header
    val spareSpace = (playerHeight - reserve - idealArt).coerceAtLeast(8.dp)
    val topSpace = maxOf(compactSpace, referenceSpace.coerceAtMost(spareSpace))
    val art = minOf(idealArt, playerHeight - reserve - topSpace).coerceAtLeast(1.dp)
    return CoverArtBox((width - art) / 2, header + topSpace, art, art)
}

@Composable
internal fun OpusNowPlayingChrome(onBack: () -> Unit, onFullVideo: (() -> Unit)? = null, immersive: Boolean = false) {
    val connection = LocalPlayerConnection.current ?: return
    val queue by connection.queueSnapshot.collectAsState()
    val track by connection.uiState.trackInfo.collectAsState()
    val nowPlaying = stringResource(R.string.opus_now_playing)
    val subtitle = queue.title.takeUnless { it.isBlank() || it == nowPlaying } ?: track.album
    if (immersive) {
        immersiveHeadingColors(track.thumbnailUrl) { ink, sample ->
            OpusPlayerHeading(nowPlaying, onBack, subtitle, onFullVideo = onFullVideo, ink = ink, sampleArea = sample)
        }
    } else OpusPlayerHeading(nowPlaying, onBack, subtitle, onFullVideo = onFullVideo)
}

@Composable
internal fun OpusPlayerFooter(
    modifier: Modifier = Modifier,
    showRoute: Boolean = false,
    noticeHeight: androidx.compose.runtime.MutableIntState? = null,
    onAction: (com.mochyy.mochymusic.ui.player.studio.PlayerMenuAction) -> Unit,
) {
    Box(modifier.widthIn(max = 600.dp).fillMaxWidth()) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = com.mochyy.mochymusic.constants.PlayerHorizontalPadding),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly,
    ) {
        for (action in com.mochyy.mochymusic.ui.player.studio.OpusFooterActions) {
            OpusPlayerAction(
                icon = action.icon, label = stringResource(action.labelRes),
                onClick = { onAction(action) }, filled = false, iconSize = 25.dp,
            )
        }
    }
    // SpaceEvenly keeps OUTPUT at the centre. A sibling avoids changing its touch target.
    if (showRoute) ActiveRouteNotice(Modifier.align(Alignment.TopCenter), noticeHeight)
    }
}

@Composable
private fun ActiveRouteNotice(modifier: Modifier, noticeHeight: androidx.compose.runtime.MutableIntState?) {
    val service = LocalPlayerConnection.current?.service ?: return
    val devices by service.audioOutputs.devices.collectAsState()
    val cast = service.castConnectionHandler
    val casting = cast?.isCasting?.collectAsState()?.value == true
    val pass by service.audioPass.status.collectAsState()
    val route = com.mochyy.mochymusic.ui.player.info.observedRoute(service, casting)
    val device = devices.firstOrNull { it.id == route }
    val name = when {
        casting -> cast?.castDeviceName?.collectAsState()?.value
        pass is AudioPass.Status.Playing -> (pass as AudioPass.Status.Playing).device
        device == null || device.kind == com.mochyy.mochymusic.playback.audio.AudioOutputs.Kind.PHONE -> null
        else -> com.mochyy.mochymusic.ui.player.info.deviceName(androidx.compose.ui.platform.LocalContext.current, device)
    }?.trim()?.takeIf { it.isNotEmpty() }
    val previous = remember { mutableStateOf<String?>(null) }
    if (name != null) SideEffect { previous.value = name }
    val fill = OpusForeground.copy(alpha = 0.08f)
    val bubble = RoundedCornerShape(50)
    AnimatedVisibility(
        visible = name != null,
        modifier = modifier.padding(horizontal = 18.dp).layout { measurable, constraints ->
            val notice = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0, maxHeight = 144.dp.roundToPx()))
            layout(notice.width, 0) { notice.place(0, -notice.height - 4.dp.roundToPx()) }
        },
        enter = fadeIn(tween(160)) + slideInVertically(tween(160)) { it / 3 },
        exit = fadeOut(tween(120)) + slideOutVertically(tween(120)) { it / 3 },
    ) {
        val label = name ?: previous.value ?: return@AnimatedVisibility
        androidx.compose.runtime.DisposableEffect(noticeHeight) {
            onDispose { noticeHeight?.intValue = 0 }
        }
        Text(
            stringResource(R.string.car_pair_connected, label),
            modifier = (if (noticeHeight == null) Modifier else Modifier.onSizeChanged { noticeHeight.intValue = it.height })
                .then(if (LocalLiquidMode.current == MiniLens.Deep) {
                Modifier.controlGlass(Modifier.background(fill, RouteBubble), shape = RouteBubble)
                    .padding(bottom = RouteBubble.tipHeight)
            } else Modifier.drawBehind {
                val y = size.height - 6.dp.toPx()
                val x = size.width / 2
                val tip = androidx.compose.ui.graphics.Path().apply {
                    moveTo(x - 7.dp.toPx(), y)
                    lineTo(x, size.height)
                    lineTo(x + 7.dp.toPx(), y)
                    close()
                }
                drawPath(tip, fill)
            }.padding(bottom = 6.dp)
                .controlGlass(Modifier.background(fill, bubble), shape = bubble))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            color = OpusForeground, maxLines = 3, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun OpusPlaybackInfo(
    modifier: Modifier = Modifier,
    onQueue: (() -> Unit)? = null,
    onEqualizer: (() -> Unit)? = null,
) {
    val connection = LocalPlayerConnection.current ?: return
    val queue by connection.queueSnapshot.collectAsState()
    val metadata by connection.mediaMetadata.collectAsState()
    val position = queue.displayedPosition?.let {
        stringResource(R.string.opus_queue_position, it.position, it.total)
    }
    val origin = metadata?.let {
        val local = it.localUri != null
        (if (local) R.drawable.podium_note else R.drawable.podium_radio) to
            stringResource(if (local) R.string.opus_source_local else R.string.opus_source_online)
    }
    val audioLab = connection.service.audioLab
    val eq by audioLab.eq.collectAsState()
    val presets by audioLab.presets.collectAsState()
    val songPreset by audioLab.songPreset.collectAsState()
    val passStatus by connection.service.audioPass.status.collectAsState()
    val presetName = songPreset?.name ?: eq.presetId?.let { id ->
        EqPresets.BuiltIn.firstOrNull { it.id == id }?.let { builtInPresetName(it) }
            ?: presets.firstOrNull { it.id == id }?.name
    }
    val eqStatus = when {
        passStatus is AudioPass.Status.Playing -> stringResource(R.string.opus_eq_bypassed)
        !connection.service.equalizerService.isEnabled() -> stringResource(R.string.opus_eq_off)
        presetName != null -> stringResource(R.string.opus_eq_with_preset, presetName)
        else -> stringResource(R.string.opus_eq_on)
    }
    val parts = listOfNotNull(position?.let { R.drawable.podium_queue to it }, origin, R.drawable.podium_equalizer to eqStatus)
    val ink = OpusForeground.copy(alpha = 0.8f)
    Layout(
        modifier = modifier.controlGlass(
            Modifier.background(OpusForeground.copy(alpha = 0.08f), RoundedCornerShape(12.dp)),
            shape = RoundedCornerShape(12.dp),
        )
            .padding(horizontal = 9.dp, vertical = 5.dp),
        content = {
            parts.forEachIndexed { index, (icon, label) ->
                val action = when (icon) {
                    R.drawable.podium_queue -> onQueue
                    R.drawable.podium_equalizer -> onEqualizer
                    else -> null
                }
                Row(
                    modifier = if (action == null) Modifier else Modifier.clickable(onClick = action),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (index > 0) {
                        Spacer(Modifier.padding(horizontal = 6.dp).width(1.dp).height(12.dp).background(ink.copy(alpha = 0.28f)))
                    }
                    Icon(painterResource(icon), contentDescription = null, tint = ink, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(label, fontSize = 12.sp, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
    ) { groups, constraints ->
        val widths = groups.map { it.maxIntrinsicWidth(constraints.maxHeight) }
        val fits = widths.sum() <= constraints.maxWidth
        var remaining = constraints.maxWidth
        val placeables = groups.mapIndexed { index, group ->
            val limit = if (fits) widths[index] else remaining / (groups.size - index)
            group.measure(Constraints(maxWidth = limit, maxHeight = constraints.maxHeight)).also { remaining -= it.width }
        }
        val height = placeables.maxOf { it.height }
        layout(placeables.sumOf { it.width }, height) {
            var x = 0
            for (element in placeables) {
                element.placeRelative(x, (height - element.height) / 2)
                x += element.width
            }
        }
    }
}
