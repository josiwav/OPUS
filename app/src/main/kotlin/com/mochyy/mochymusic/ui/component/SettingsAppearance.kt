package com.mochyy.mochymusic.ui.component

import com.mochyy.mochymusic.ui.theme.OpusCardRule
import com.mochyy.mochymusic.ui.theme.OpusCardSurface
import com.mochyy.mochymusic.ui.theme.LightControls
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.readableArtworkColor
import com.mochyy.mochymusic.ui.theme.artworkForeground
import com.mochyy.mochymusic.ui.theme.OpusAccent
import com.mochyy.mochymusic.ui.theme.OpusPanel

// Only pages covered by the 2.0 designs opt into these surfaces and controls.
internal val LocalRedesignedSettings = staticCompositionLocalOf { false }

// Contrast is evaluated against the panel, the more demanding of the two neutral grounds.
internal val SettingsInk: Color
    @Composable get() {
        val colors = MaterialTheme.colorScheme
        return readableArtworkColor(colors.onSurfaceVariant, colors.onSurface, OpusCardSurface, 4.56f)
    }

internal val ReadableAccent: Color
    @Composable get() = readableArtworkColor(OpusAccent, artworkForeground(OpusPanel), OpusPanel, 4.56f)

// Material text buttons normally use the fill accent, which is too pale on a light panel.
@Composable
internal fun PanelTextButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = ReadableAccent),
        content = content,
    )
}

// BitChord 7709344, SettingsSheet.kt. Keep these dimensions local to account and settings UI.
internal object SettingsAppearance {
    // Geometry shared by the settings index, detail groups and profile.
    val groupShape = RoundedCornerShape(14.dp)
    val rowInset = 16.dp
    val iconSlot = 22.dp
    val titleInset = rowInset + iconSlot + 14.dp
    val rowHeight = 52.dp

    val page: Color
        @Composable get() = MaterialTheme.colorScheme.background
    val card: Color
        @Composable get() = OpusCardSurface
    val rule: Color
        @Composable get() = OpusCardRule
    val field: Color
        @Composable get() = opusColor(MaterialTheme.colorScheme.surface, LightControls.inset)
    val iconPlate: Color get() = Color.Transparent
    val divider: Color
        @Composable get() = opusColor(Color.White.copy(alpha = .135f), LightControls.rule)
    val edge: Color
        @Composable get() = opusColor(Color.White.copy(alpha = .11f), LightControls.rule)
    val optionDivider: Color
        @Composable get() = opusColor(Color.White.copy(alpha = .19f), Color.Black.copy(alpha = .24f))
    val selected: Color
        @Composable get() = MaterialTheme.colorScheme.primary
}

@Composable
internal fun Modifier.opusCardShadow(
    shape: Shape,
    radius: Dp = 5.dp,
    offset: Dp = 2.dp,
    opacity: Float = 0.07f,
): Modifier = dropShadow(
    shape,
    Shadow(
        radius = radius,
        color = opusColor(Color.Black.copy(alpha = opacity * 2), Color.Black.copy(alpha = opacity)),
        offset = DpOffset(0.dp, offset),
    ),
)
