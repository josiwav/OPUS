// Adapted from TeamBitChord/BitChord 7709344, GPL-3.0. See NOTICE.
package com.mochyy.mochymusic.ui.player.share.verse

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
    val background = when {
        accent -> MaterialTheme.colorScheme.primary
        plainFill != null -> plainFill
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val foreground = when {
        accent -> MaterialTheme.colorScheme.onPrimary
        plainFill != null -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (plainFill != null && !accent) {
                    background.copy(alpha = background.alpha * if (enabled) 1f else 0.4f)
                } else {
                    background.copy(alpha = if (enabled) 1f else 0.4f)
                },
            )
            .clickable(enabled = enabled, onClick = onClick)
            // The sides carried nothing but the label's own advance, so the
            // words sat against the pill's edges; the vertical rhythm is the
            // one the Replay's buttons use.
            .padding(horizontal = 18.dp, vertical = 15.dp),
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
                            color = foreground,
                        )
                    } else {
                        CircularProgressIndicator(
                            modifier = Modifier.size(17.dp),
                            strokeWidth = 2.dp,
                            color = foreground,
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
                    color = foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (now == ActionState.BUSY && progress != null && progress > 0) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$progress%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = foreground,
                    )
                }
            }
        }
    }
}

private enum class ActionState { IDLE, BUSY, SAVED }
