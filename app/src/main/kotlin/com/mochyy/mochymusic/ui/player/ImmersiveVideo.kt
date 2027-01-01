package com.mochyy.mochymusic.ui.player

import androidx.compose.foundation.background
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
internal fun VideoSwitch(video: ImmersiveVideo, modifier: Modifier = Modifier) {
    Box(modifier.heightIn(min = 48.dp).clip(CircleShape)
        .clickable(role = Role.Button) { video.enabled = !video.enabled },
        contentAlignment = Alignment.Center) {
        Text(
            stringResource(if (video.enabled) R.string.immersive_audio else R.string.immersive_video),
            color = Color.White, fontSize = 13.sp,
            modifier = Modifier.background(Color.Black.copy(alpha = .54f), CircleShape)
                .padding(horizontal = 15.dp, vertical = 7.dp),
        )
    }
}

@Composable
internal fun ImmersiveHandle(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.immersive_minimize)
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.size(88.dp, 48.dp).clickable(role = Role.Button, onClickLabel = label, onClick = onBack),
            contentAlignment = Alignment.Center) {
            Box(Modifier.size(48.dp, 7.dp).background(Color.Black.copy(alpha = .23f), CircleShape),
                contentAlignment = Alignment.Center) {
                Spacer(Modifier.size(46.dp, 5.dp).background(Color.White.copy(alpha = .85f), CircleShape))
            }
        }
    }
}
