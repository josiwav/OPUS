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
    collectionActions: Boolean = false,
    compactCollectionActions: Boolean = false,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val cards = actions.take(2)
        if (cards.isNotEmpty()) {
            SheetActionCardRow {
                cards.forEachIndexed { index, action ->
                    val primary = collectionActions && index == 0
                    val ink = if (primary) opusColor(Color.Black, Color.White) else OpusForeground
                    val background = when {
                        primary -> opusColor(Color(0xFFEDEDF1), Color(0xFF18181D))
                        collectionActions -> CollectionMenuCard
                        else -> com.mochyy.mochymusic.ui.player.menu.MenuRowSurface
                    }
                    val onClick = rememberTapTrigger(action)
                    if (collectionActions) {
                        CollectionActionCard(
                            action = action,
                            ink = ink,
                            background = background,
                            onClick = onClick,
                            compact = compactCollectionActions,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        SheetActionCard(
                            icon = { TintedMenuIcon(24.dp, ink, action.icon) },
                            title = action.text,
                            onClick = onClick,
                            enabled = action.enabled,
                            modifier = Modifier.weight(1f),
                            containerColor = background,
                            contentColor = ink,
                        )
                    }
                }
            }
        }
        val additional = actions.drop(2)
        if (collectionActions) {
            Material3MenuGroup(
                joined = true,
                spacious = true,
                items = additional.map { action ->
                    val click = rememberTapTrigger(action)
                    Material3MenuItemData(
                        icon = { CompositionLocalProvider(LocalContentColor provides OpusForeground) { action.icon() } },
                        title = { Text(action.text) },
                        onClick = click.takeIf { action.enabled },
                    )
                },
            )
        } else {
            additional.forEach { action ->
                MenuItemRow(
                    icon = { TintedMenuIcon(SheetIconSize, OpusForeground, action.icon) },
                    enabled = action.enabled,
                    onClick = rememberTapTrigger(action),
                ) {
                    Text(text = action.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun CollectionActionCard(
    action: NewAction,
    ink: Color,
    background: Color,
    onClick: () -> Unit,
    compact: Boolean,
    modifier: Modifier,
) {
    val inline = compact && androidx.compose.ui.platform.LocalDensity.current.fontScale <= 1.4f
    val shape = RoundedCornerShape(16.dp)
    val tile = modifier.fillMaxHeight()
        .heightIn(min = if (inline) 55.dp else 92.dp)
        .graphicsLayer { alpha = if (action.enabled) 1f else 0.38f }
        .clip(shape)
        .background(background)
        .border(1.dp, SettingsAppearance.edge.copy(alpha = 0.55f), shape)
        .clickable(enabled = action.enabled, onClick = onClick)
        .padding(horizontal = if (inline) 8.dp else 14.dp, vertical = 12.dp)
    val icon: @Composable () -> Unit = { TintedMenuIcon(19.dp, ink, action.icon) }
    val title: @Composable () -> Unit = {
        Text(action.text, color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
    if (inline) {
        Row(
            tile,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            title()
        }
    } else {
        Column(tile, verticalArrangement = Arrangement.SpaceBetween) {
            icon()
            title()
        }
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
