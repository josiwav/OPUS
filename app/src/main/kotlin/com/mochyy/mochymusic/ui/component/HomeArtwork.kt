package com.mochyy.mochymusic.ui.component

import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme

// Single treatment for OPUS artwork. The owner supplies the effective shape.
@Composable
internal fun artworkEdgeColor(): Color =
    (if (LocalOpusDarkTheme.current) Color.White else Color.Black).copy(alpha = 0.15f)

@Composable
internal fun Modifier.homeArtwork(shape: Shape): Modifier {
    return clip(shape).border(1.dp, artworkEdgeColor(), shape)
}
