package com.mochyy.mochymusic.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import com.mochyy.mochymusic.ui.component.GlassState
import com.mochyy.mochymusic.ui.component.LocalControlBackdrop
import com.mochyy.mochymusic.ui.component.LocalLiquidMode
import com.mochyy.mochymusic.ui.component.LocalTopFadeEnabled
import com.mochyy.mochymusic.ui.component.MiniLens
import com.mochyy.mochymusic.ui.component.controlGlass
import com.mochyy.mochymusic.ui.component.liquidGlassRim
import com.mochyy.mochymusic.ui.component.glassContentColor
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R

internal class ImmersiveVideo(private val source: State<SongVideo>, val fail: () -> Unit) {
    var enabled by mutableStateOf(false)
    val active get() = source.value.takeIf { enabled }
}

@Composable
internal fun VideoSwitch(
    video: ImmersiveVideo,
    modifier: Modifier = Modifier,
    backdrop: GlassState? = LocalControlBackdrop.current,
) {
    val liquid = LocalLiquidMode.current != MiniLens.Frost
    val blur = LocalTopFadeEnabled.current
    val ink = if (liquid) glassContentColor() else Color.White
    val finish = if (liquid) {
        Modifier.controlGlass(
            fallback = Modifier.background(androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = .8f), CircleShape)
                .liquidGlassRim(CircleShape),
            state = backdrop,
        )
    } else {
        Modifier.background(Color.Black.copy(alpha = if (blur) .42f else .54f), CircleShape)
            .border(if (blur) .5.dp else 1.dp, Color.White.copy(alpha = if (blur) .34f else .22f), CircleShape)
    }
    Box(modifier.heightIn(min = 48.dp).clip(CircleShape)
        .clickable(role = Role.Button) { video.enabled = !video.enabled },
        contentAlignment = Alignment.Center) {
        Row(finish.padding(horizontal = 15.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (video.enabled) Icons.Rounded.MusicNote else Icons.Rounded.Videocam,
                contentDescription = null, tint = ink, modifier = Modifier.size(17.dp))
            Text(stringResource(if (video.enabled) R.string.immersive_audio else R.string.immersive_video),
                color = ink, fontSize = 13.sp)
        }
    }
}

@Composable
internal fun ImmersiveHandle(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onFullVideo: (() -> Unit)? = null,
) {
    val label = stringResource(R.string.immersive_minimize)
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        if (onFullVideo != null) {
            Box(
                Modifier.align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(end = 12.dp).size(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                ImmersiveVideoAction(
                    onFullVideo, size = 40.dp, ink = Color.White,
                    containerColor = Color.Black.copy(alpha = 0.54f),
                )
            }
        }
        Box(Modifier.size(88.dp, 48.dp).clickable(role = Role.Button, onClickLabel = label, onClick = onBack),
            contentAlignment = Alignment.Center) {
            Box(Modifier.size(48.dp, 7.dp).background(Color.Black.copy(alpha = .23f), CircleShape),
                contentAlignment = Alignment.Center) {
                Spacer(Modifier.size(46.dp, 5.dp).background(Color.White.copy(alpha = .85f), CircleShape))
            }
        }
    }
}
