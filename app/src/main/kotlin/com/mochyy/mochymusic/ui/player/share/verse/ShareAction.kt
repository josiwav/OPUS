// Adapted from TeamBitChord/BitChord 7709344, GPL-3.0. See NOTICE.
package com.mochyy.mochymusic.ui.player.share.verse

import androidx.compose.foundation.border
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
@Composable
internal fun ShareAction(
    label: String,
    icon: ImageVector,
    /** The one that sends it, which is the one that should be reached for. */
    accent: Boolean,
    enabled: Boolean,
    /**
     * The picture has been written out: the button turns into a check and says
     * so, rather than sitting there offering to do it again.
     */
    saved: Boolean = false,
    /** What it says once [saved]; falls back to [label] when null. */
    savedLabel: String? = null,
    /**
     * A non-accent button's fill in place of the theme's, with white on it —
     * for a sheet drawn on the player's dark frost rather than on the theme.
     */
    plainFill: Color? = null,
    /**
     * Working on it — a video being made and written out: a spinner and
     * [busyLabel] in place of the icon and label, until [saved] or back.
     */
    busy: Boolean = false,
    busyLabel: String? = null,
    progress: Int? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val background = if (accent) Color.White else plainFill ?: MaterialTheme.colorScheme.surfaceVariant
    val foreground = if (accent) Color(0xff17181b) else OpusForeground
    val shape = RoundedCornerShape(17.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (enabled || accent) background else background.copy(alpha = .45f))
            .border(1.dp, Color.Black.copy(alpha = if (accent) .16f else .05f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The icon and the word crossfade rather than swap on a frame, so the
        // change reads as the button settling into its new state instead of
        // flickering between two unrelated ones.
        val state = when {
            busy -> ActionState.BUSY
            saved -> ActionState.SAVED
            else -> ActionState.IDLE
        }
        Crossfade(targetState = state, label = "shareAction") { now ->
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (now == ActionState.BUSY) {
                    if (progress != null && progress > 0) {
                        CircularProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.size(17.dp),
                            strokeWidth = 2.dp,
                            color = if (enabled || busy || saved) foreground else foreground.copy(alpha = .52f),
                        )
                    } else {
                        CircularProgressIndicator(
                            modifier = Modifier.size(17.dp),
                            strokeWidth = 2.dp,
                            color = if (enabled || busy || saved) foreground else foreground.copy(alpha = .52f),
                        )
                    }
                } else {
                    Icon(
                        imageVector = if (now == ActionState.SAVED) Icons.Rounded.Check else icon,
                        contentDescription = null,
                        tint = foreground,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when (now) {
                        ActionState.BUSY -> busyLabel ?: label
                        ActionState.SAVED -> savedLabel ?: label
                        ActionState.IDLE -> label
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.W700,
                    color = if (enabled || busy || saved) foreground else foreground.copy(alpha = .52f),
                    fontFamily = InterFontFamily,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (now == ActionState.BUSY && progress != null && progress > 0) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$progress%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (enabled || busy || saved) foreground else foreground.copy(alpha = .52f),
                    )
                }
            }
        }
    }
}

private enum class ActionState { IDLE, BUSY, SAVED }
