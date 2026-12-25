package com.mochyy.mochymusic.ui.component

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
        @Composable get() = opusColor(Color(0xFF121213), Color(0xFFF2F2F4))
    val card: Color
        @Composable get() = opusColor(Color(0xFF1F1F22), Color.White)
    val field: Color
        @Composable get() = opusColor(Color(0xFF2A2A2E), Color(0xFFEBEBEE))
    val iconPlate: Color
        @Composable get() = opusColor(Color(0xFF2E2E32), Color(0xFFEDEDF0))
    val divider: Color
        @Composable get() = opusColor(Color(0xFF38383C), Color(0xFFDDDDDF))
    val edge: Color
        @Composable get() = opusColor(Color(0xFF3A3A3E), Color(0xFFE5E5E8))
    val selected: Color
        @Composable get() = opusColor(Color(0xFF3767DB), Color(0xFF2155C7))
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
