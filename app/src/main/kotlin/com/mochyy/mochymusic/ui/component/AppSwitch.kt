// AppSwitch.kt

package com.mochyy.mochymusic.ui.component

import androidx.compose.material3.MaterialTheme
import com.mochyy.mochymusic.ui.theme.OpusAccent
import com.mochyy.mochymusic.ui.theme.opusColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

private val TrackWidth = 52.dp
private val TrackHeight = 32.dp
private val ThumbSize = 24.dp
private val Grey = Color(0xFF8E8E93)

@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    checkedTrackColor: Color? = null,
    thumbContent: (@Composable () -> Unit)? = null,
) {
    val redesigned = LocalRedesignedSettings.current
    // Nested panels share the settings layout but retain their own track and thumb colors.
    val settingsLayout = redesigned || LocalSettingsScroll.current != null
    val trackWidth = if (settingsLayout) 64.dp else TrackWidth
    val trackHeight = if (settingsLayout) 28.dp else TrackHeight
    val thumbSize = if (settingsLayout) 24.dp else ThumbSize
    val thumbWidth = if (settingsLayout) 40.dp else thumbSize
    val thumbInset = (trackHeight - thumbSize) / 2
    val checkedTrack = checkedTrackColor ?: OpusAccent
    val idleTrack = if (settingsLayout) Grey.copy(alpha = if (com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme.current) .36f else .22f) else Color.Transparent
    val idleThumb = if (settingsLayout) Color.White else opusColor(Grey, Color(0xFF68758A))
    val idleOutline = if (settingsLayout) SettingsInk else idleThumb.copy(alpha = 0.45f)
    val alpha = if (enabled) 1f else 0.38f
    val disabledTrack = if (checked) opusColor(Color(0xFF54555D), Color(0xFFA2A4AD)) else idleTrack
    val disabledThumb = if (checked) opusColor(Color(0xFFB6B7BF), Color(0xFFE9E9ED)) else idleThumb
    val animSpec = tween<Color>(150)

    val trackColor by animateColorAsState(
        targetValue = when {
            redesigned && !enabled -> disabledTrack
            checked -> checkedTrack.copy(alpha = alpha)
            else -> idleTrack.copy(alpha = alpha * idleTrack.alpha)
        },
        animationSpec = animSpec,
        label = "trackColor"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            redesigned && !enabled -> idleOutline
            checked && settingsLayout -> com.mochyy.mochymusic.ui.theme.readableArtworkColor(checkedTrack, MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.surfaceVariant, 3.05f)
            checked -> Color.Transparent
            else -> idleOutline.copy(alpha = alpha * idleOutline.alpha)
        },
        animationSpec = animSpec,
        label = "borderColor"
    )
    val thumbColor by animateColorAsState(
        targetValue = when {
            redesigned && !enabled -> disabledThumb
            checked && settingsLayout -> com.mochyy.mochymusic.ui.theme.artworkForeground(checkedTrack).copy(alpha = alpha)
            checked -> (if (checkedTrackColor == null) MaterialTheme.colorScheme.onPrimary else Color.White).copy(alpha = alpha)
            else -> idleThumb.copy(alpha = alpha)
        },
        animationSpec = animSpec,
        label = "thumbColor"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) trackWidth - thumbWidth - thumbInset else thumbInset,
        animationSpec = tween(150),
        label = "thumbOffset"
    )

    Box(
        modifier = modifier
            .then(if (settingsLayout) Modifier.size(trackWidth, 48.dp) else Modifier.size(trackWidth, trackHeight))
            .toggleable(
                value = checked,
                enabled = enabled && onCheckedChange != null,
                role = Role.Switch,
                onValueChange = { onCheckedChange?.invoke(it) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(trackWidth, trackHeight)
                .clip(RoundedCornerShape(50))
                .background(trackColor)
                .border(1.dp, borderColor, RoundedCornerShape(50)),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = thumbOffset)
                    .size(thumbWidth, thumbSize)
                    .then(if (settingsLayout) Modifier.opusCardShadow(CircleShape, 2.dp, 1.dp, 0.18f) else Modifier)
                    .clip(CircleShape)
                    .background(thumbColor),
                contentAlignment = Alignment.Center,
            ) {
                thumbContent?.invoke()
            }
        }
    }
}
