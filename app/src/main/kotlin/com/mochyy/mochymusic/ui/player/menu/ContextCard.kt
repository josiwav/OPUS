package com.mochyy.mochymusic.ui.player.menu

import com.mochyy.mochymusic.ui.component.menuSurface
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.ui.component.controlGlass
import com.mochyy.mochymusic.ui.player.video.VideoSongMenuTheme
import com.mochyy.mochymusic.ui.theme.*

@Composable
internal fun Modifier.contextMaterial(shape: RoundedCornerShape): Modifier {
    val solid = MaterialTheme.colorScheme.surface
    return clip(shape)
        .menuSurface(shape, solid, fallback = Modifier.controlGlass(Modifier.background(solid), shape = shape),
            player = true, contextual = true)
        .border(.6.dp, OpusForeground.copy(alpha = .12f), shape)
}

@Composable
internal fun ContextCard(modifier: Modifier, bottom: Boolean, content: @Composable ColumnScope.() -> Unit) {
    VideoSongMenuTheme {
        Column(
            modifier.width(262.dp).contextMaterial(RoundedCornerShape(22.dp))
                .verticalScroll(rememberScrollState(), reverseScrolling = bottom)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            content = content,
        )
    }
}

@Composable
internal fun ContextAction(
    label: String, icon: Int, active: Boolean, separator: Boolean,
    picture: Any? = null, destructive: Boolean = false, onClick: () -> Unit,
) {
    val ink = when {
        destructive -> OpusDestructive
        active -> OpusAccentForeground
        else -> OpusForeground
    }
    if (separator) HorizontalDivider(color = OpusForeground.copy(alpha = .12f), thickness = .5.dp)
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (picture != null) AsyncImage(picture, null, Modifier.size(20.dp))
        else Icon(painterResource(icon), null, Modifier.size(20.dp), tint = ink)
        Text(label, Modifier.weight(1f), color = ink, fontSize = 14.sp, lineHeight = 18.sp)
    }
}
