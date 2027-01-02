// One grouped row style for all media options. Keep the item model compatible with existing actions.

package com.mochyy.mochymusic.ui.component

import com.mochyy.mochymusic.ui.theme.LightControls
import com.mochyy.mochymusic.ui.theme.OpusDestructive
import com.mochyy.mochymusic.ui.theme.OpusForeground
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.ui.player.menu.MenuRowSurface
import com.mochyy.mochymusic.ui.theme.opusColor

// Shared option panels for songs, collections and selection menus.
// Theme and spacing reference: TeamBitChord/BitChord IosMenu.kt, 7709344.
internal val CollectionMenuCard: Color
    @Composable get() = opusColor(Color(0xFF1C1C1E), LightControls.card)

internal val OptionInk: Color
    @Composable get() = opusColor(Color.White, Color(0xFF1A1A1A))

internal val OptionShape = RoundedCornerShape(16.dp)

@Composable
internal fun OptionPanel(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(OptionShape).background(CollectionMenuCard)) {
        CompositionLocalProvider(LocalContentColor provides OptionInk, content = content)
    }
}

@Composable
internal fun OptionSeparator() {
    HorizontalDivider(
        Modifier.padding(start = 54.dp, end = 16.dp),
        thickness = .5.dp,
        color = opusColor(Color.White.copy(alpha = .10f), LightControls.rule),
    )
}

@Composable
fun Material3MenuGroup(items: List<Material3MenuItemData>) {
    if (items.isEmpty()) return
    OptionPanel {
        items.forEachIndexed { index, item ->
            if (index > 0) OptionSeparator()
            MenuItemRow(
                icon = item.icon, enabled = item.onClick != null, onClick = { item.onClick?.invoke() },
                trailing = item.trailingContent, title = item.title, destructive = item.destructive,
            )
        }
    }
}

@Composable
internal fun MenuItemRow(
    icon: (@Composable () -> Unit)?,
    enabled: Boolean,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    destructive: Boolean = false,
    title: @Composable () -> Unit,
) {
    val ink = if (destructive) OpusDestructive else OptionInk
    val contentAlpha = if (enabled) 1f else 0.35f

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .padding(horizontal = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = RemoteFocus,
                onClick = onClick,
            )
            .heightIn(min = 48.dp)
            .padding(start = 10.dp, end = 12.dp, top = 11.dp, bottom = 11.dp),
    ) {
        if (icon != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(22.dp),
                propagateMinConstraints = true,
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides ink.copy(alpha = contentAlpha),
                ) {
                    icon()
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
        }

        Box(modifier = Modifier.weight(1f)) {
            ProvideTextStyle(
                MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 17.sp, lineHeight = 21.sp, letterSpacing = (-.3).sp,
                    fontWeight = FontWeight.Normal,
                    color = if (enabled) ink else SettingsInk,
                )
            ) {
                title()
            }
        }

        trailing?.let {
            Spacer(modifier = Modifier.width(8.dp))
            it()
        }
    }
}

data class Material3MenuItemData(
    val icon: (@Composable () -> Unit)? = null,
    val title: @Composable () -> Unit,
    /** Accepted for source compatibility, never rendered. See the file header. */
    val description: (@Composable () -> Unit)? = null,
    val onClick: (() -> Unit)? = null,
    /** Accepted for source compatibility, never applied. See the file header. */
    val cardColors: CardColors? = null,
    val destructive: Boolean = false,
    val trailingContent: (@Composable () -> Unit)? = null
)
