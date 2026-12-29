package com.mochyy.mochymusic.ui.component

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

// Only pages covered by the 2.0 designs opt into these surfaces and controls.
internal val LocalRedesignedSettings = staticCompositionLocalOf { false }

internal object SettingsAppearance {
    // Geometry shared by the settings index, detail groups and profile.
    val groupShape = RoundedCornerShape(26.dp)
    val rowInset = 16.dp
    val iconSlot = 30.dp
    val titleInset = rowInset + iconSlot + 12.dp
    val rowHeight = 58.dp

    val page: Color
        @Composable get() = MaterialTheme.colorScheme.background
    val card: Color
        @Composable get() = androidx.compose.ui.graphics.lerp(
            MaterialTheme.colorScheme.surfaceVariant, Color.White, if (com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme.current) .018f else .64f,
        )
    val field: Color
        @Composable get() = MaterialTheme.colorScheme.surface
    val iconPlate: Color get() = Color.Transparent
    val divider: Color
        @Composable get() = opusColor(Color.White.copy(alpha = .135f), Color.Black.copy(alpha = .115f))
    val edge: Color
        @Composable get() = opusColor(Color.White.copy(alpha = .11f), Color.Black.copy(alpha = .085f))
    val optionDivider: Color
        @Composable get() = opusColor(Color.White.copy(alpha = .19f), Color.Black.copy(alpha = .155f))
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
