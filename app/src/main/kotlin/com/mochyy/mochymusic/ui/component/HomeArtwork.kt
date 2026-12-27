package com.mochyy.mochymusic.ui.component

import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme

// Shared shelves also appear outside Home. Keep their existing clipping there.
internal val LocalHomeArtwork = staticCompositionLocalOf { false }

@Composable
internal fun Modifier.homeArtwork(shape: Shape): Modifier {
    val clipped = clip(shape)
    if (!LocalHomeArtwork.current) return clipped
    val edge = if (LocalOpusDarkTheme.current) Color.White else Color.Black
    return clipped.border(1.dp, edge.copy(alpha = 0.15f), shape)
}
