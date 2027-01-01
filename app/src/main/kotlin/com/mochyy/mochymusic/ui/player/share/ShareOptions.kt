package com.mochyy.mochymusic.ui.player.share

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.rounded.Image
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.player.share.verse.ShareAction
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.ui.theme.*
import kotlin.math.abs

@Composable
internal fun shareLabel(es: String, en: String) =
    if (LocalConfiguration.current.locales[0].language == "es") es else en

@Composable
internal fun ShareGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(OpusPanel)
        .padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
internal fun ShareCaption(label: String) {
    Text(label, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
        color = OpusSecondaryForeground, modifier = Modifier.padding(horizontal = 4.dp))
}

@Composable
internal fun ShareOptions(
    labels: List<String>, selected: Int, enabled: Boolean = true, title: String? = null,
    choose: (Int) -> Unit,
) {
    val shape = RoundedCornerShape(13.dp)
    val accent = OpusAccent
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (title != null) ShareCaption(title)
        val usableWidth = (LocalConfiguration.current.screenWidthDp - 72) / LocalDensity.current.fontScale
        val columns = when {
            usableWidth < 165 -> 1
            labels.size == 4 && usableWidth < 316 -> 2
            labels.size == 3 && usableWidth < 248 -> 2
            else -> labels.size
        }
        FlowRow(
            Modifier.fillMaxWidth().selectableGroup().clip(RoundedCornerShape(16.dp))
                .background(OpusForeground.copy(alpha = .055f)).padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            maxItemsInEachRow = columns,
        ) {
            labels.forEachIndexed { index, label ->
                val active = index == selected
                Box(Modifier.weight(1f).clip(shape)
                    .then(if (active) Modifier.background(accent) else Modifier)
                    .selectable(active, enabled, Role.RadioButton) { choose(index) }
                    .heightIn(min = 42.dp).padding(horizontal = if (columns == 4) 2.dp else 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center) {
                    Text(label, fontFamily = InterFontFamily, fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) artworkForeground(accent) else OpusForeground)
                }
            }
        }
    }
}

@Composable
internal fun ShareActions(modifier: Modifier = Modifier, actions: @Composable (Modifier) -> Unit) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth < (304 * LocalDensity.current.fontScale).dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { actions(Modifier.fillMaxWidth()) }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { actions(Modifier.weight(1f)) }
        }
    }
}

@Composable
internal fun ShareButton(modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    ShareAction(shareLabel("Compartir", stringResource(R.string.share)), Icons.Rounded.IosShare,
        accent = true, enabled = enabled, modifier = modifier, onClick = onClick)
}

// Independent actions: neither overwrites the editor's audio format nor saves to the gallery.
@Composable
internal fun LinkActions(link: String?, enabled: Boolean, imageReady: Boolean, onSend: (String, Boolean) -> Unit) {
    if (link.isNullOrBlank()) {
        ShareCaption(shareLabel("Sin enlace disponible", "No link available"))
        return
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(OpusPanel)) {
        listOf(shareLabel("Compartir solo el enlace", "Share link only"),
            shareLabel("Compartir imagen con enlace", "Share image with link")).forEachIndexed { i, label ->
            val allowed = enabled && (i == 0 || imageReady)
            Row(Modifier.fillMaxWidth().clickable(enabled = allowed, role = Role.Button) { onSend(link, i == 1) }
                .heightIn(min = 50.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (i == 0) Icon(painterResource(R.drawable.link), null,
                    tint = OpusSecondaryForeground, modifier = Modifier.size(21.dp))
                else Icon(Icons.Rounded.Image, null, tint = OpusSecondaryForeground, modifier = Modifier.size(21.dp))
                Text(label, fontFamily = InterFontFamily, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                    color = if (allowed) OpusForeground else OpusSecondaryForeground)
            }
            if (i == 0) androidx.compose.material3.HorizontalDivider(Modifier.padding(start = 49.dp),
                color = OpusForeground.copy(alpha = .09f))
        }
    }
}

// Observe without consuming pinch, tap or vertical sheet movement. A zoomed backdrop owns pans.
internal fun Modifier.shareSwipe(enabled: Boolean, change: (Int) -> Unit) =
    if (!enabled) this else pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var single = true
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.size != 1) single = false
                val point = event.changes.first()
                if (single && !point.pressed) {
                    val delta = point.position - down.position
                    if (abs(delta.x) > maxOf(36.dp.toPx(), abs(delta.y) * 1.6f)) {
                        change(if (delta.x < 0) 1 else -1)
                    }
                }
            } while (event.changes.any { it.pressed })
        }
    }
