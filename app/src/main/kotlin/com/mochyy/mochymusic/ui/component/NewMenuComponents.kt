// NewMenuComponents.kt

package com.mochyy.mochymusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.theme.opusColor

/**
 * The actions at the top of a menu. The first two are the ones people use every time they open
 * this menu, so they're drawn as two big cards side by side, as in the sheet mock. Any more
 * follow as ordinary rows, the same as the rest of the menu (see Material3MenuGroup). Put the two
 * that matter most first. [columns] is accepted and ignored.
 */
@Composable
fun NewActionGrid(
    actions: List<NewAction>,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") columns: Int = 3,
    compactPlayback: Boolean = false,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (actions.isNotEmpty()) {
            SheetActionCardRow(separate = compactPlayback) {
                actions.take(2).forEach { action ->
                    SheetActionCard(
                        icon = { TintedMenuIcon(if (compactPlayback) 20.dp else 23.dp, OptionInk, action.icon) },
                        compact = compactPlayback,
                        title = action.text, onClick = rememberTapTrigger(action),
                        enabled = action.enabled, modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Material3MenuGroup(
            items = actions.drop(2).map { action ->
                val click = rememberTapTrigger(action)
                Material3MenuItemData(
                    icon = { TintedMenuIcon(22.dp, OptionInk, action.icon) },
                    title = { Text(action.text) },
                    onClick = click.takeIf { action.enabled },
                )
            },
        )
    }
}

/**
 * [NewAction.onClick] is a composable, so a tap can't call it directly. The tap raises a flag,
 * the next composition runs the action once, and the flag drops again.
 */
@Composable
private fun rememberTapTrigger(action: NewAction): () -> Unit {
    var tapped by remember { mutableStateOf(false) }
    if (tapped) {
        action.onClick()
        LaunchedEffect(Unit) { tapped = false }
    }
    return { tapped = true }
}

/** The actions bring their existing icons, tinted to stay readable on the card. */
@Composable
private fun TintedMenuIcon(size: Dp, tint: Color, icon: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .graphicsLayer { colorFilter = ColorFilter.tint(tint, BlendMode.SrcIn) },
    ) {
        icon()
    }
}

data class NewAction(
    val icon: @Composable () -> Unit,
    val text: String,
    val onClick: @Composable () -> Unit,
    val enabled: Boolean = true,
    val backgroundColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified
)
