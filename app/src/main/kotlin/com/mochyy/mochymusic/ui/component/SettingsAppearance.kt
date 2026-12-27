package com.mochyy.mochymusic.ui.component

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
    val page: Color
        @Composable get() = MaterialTheme.colorScheme.background
    val card: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant
    val field: Color
        @Composable get() = MaterialTheme.colorScheme.surface
    val iconPlate: Color
        @Composable get() = MaterialTheme.colorScheme.surface
    val divider: Color
        @Composable get() = MaterialTheme.colorScheme.outline
    val edge: Color
        @Composable get() = MaterialTheme.colorScheme.outline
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
