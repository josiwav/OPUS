package com.mochyy.mochymusic.ui.player.share

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
internal fun ShareOptions(labels: List<String>, selected: Int, enabled: Boolean = true, choose: (Int) -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val accent = OpusAccent
    Row(
        Modifier.fillMaxWidth().clip(shape).background(OpusPanel).selectableGroup()
            .horizontalScroll(rememberScrollState()).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, androidx.compose.ui.Alignment.CenterHorizontally),
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                color = if (active) artworkForeground(accent) else OpusForeground,
                modifier = Modifier.clip(shape)
                    .then(if (active) Modifier.background(accent) else Modifier)
                    .selectable(active, enabled, Role.RadioButton) { choose(index) }
                    .padding(horizontal = 14.dp, vertical = 12.dp))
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
