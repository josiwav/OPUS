package com.mochyy.mochymusic.ui.component

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import com.mochyy.mochymusic.ui.theme.transitioningArtworkForeground

/** The artist banner and its optional release/bio card are the only measured stages. */
internal fun artistArtworkFade(first: Int, offsetPx: Int, height: Int, hasReleaseCard: Boolean): Float {
    val headerEnd = if (hasReleaseCard) 0.78f else 1f
    val progress = if (first >= 2 || (first == 1 && !hasReleaseCard)) {
        1f
    } else {
        val offset = offsetPx / height.coerceAtLeast(1).toFloat()
        if (first == 0) headerEnd * offset else headerEnd + (1f - headerEnd) * offset
    }
    return smoothstep(0.18f, 1f, progress)
}

internal class ArtistArtworkScroll(val fade: State<Float>, chromeTone: Color, surfaceColor: Color) {
    val background = derivedStateOf { lerp(chromeTone, surfaceColor, fade.value) }
    val foreground = derivedStateOf { transitioningArtworkForeground(background.value) }
}

@Composable
internal fun rememberArtistArtworkScroll(
    lazyListState: LazyListState,
    chromeTone: Color,
    surfaceColor: Color,
    hasReleaseCard: Boolean = false,
): ArtistArtworkScroll {
    val fade = remember(lazyListState, hasReleaseCard) {
        derivedStateOf {
            val first = lazyListState.firstVisibleItemIndex
            val height = if (first == 0 || (first == 1 && hasReleaseCard)) {
                lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == first }?.size ?: 0
            } else 0
            artistArtworkFade(first, lazyListState.firstVisibleItemScrollOffset, height, hasReleaseCard)
        }
    }
    return remember(chromeTone, fade, surfaceColor) { ArtistArtworkScroll(fade, chromeTone, surfaceColor) }
}

internal fun Modifier.artistArtworkOpacity(scroll: ArtistArtworkScroll?): Modifier =
    if (scroll == null) this else graphicsLayer { alpha = 1f - scroll.fade.value }
