package com.mochyy.mochymusic.ui.component.detail

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.theme.artworkForeground
import com.mochyy.mochymusic.ui.theme.LocalArtworkForeground
import com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme

private const val FadeLength = 0.38f
// Centre of the original mark below the second album track, normalized to the viewport.
// The same content-space origin applies even if a different collection starts with a grid.
internal fun collectionFadeStart(height: Int): Float = height * 0.83724f

// Only fully revealed base counts, excluding the transition band itself.
internal fun visibleBase(height: Int, scroll: Float): Float {
    if (height <= 0) return 0f
    val end = collectionFadeStart(height) + height * FadeLength
    return ((height + scroll - end) / height).coerceIn(0f, 1f)
}

internal fun collectionWashAlpha(height: Int, y: Float): Float {
    if (height <= 0) return 0f
    val t = ((y - collectionFadeStart(height)) / (height * FadeLength)).coerceIn(0f, 1f)
    return when {
        t < 0.22f -> t * (0.12f / 0.22f)
        t < 0.78f -> 0.12f + (t - 0.22f) * (0.76f / 0.56f)
        else -> 1f - (1f - t) * (0.12f / 0.22f)
    }
}

internal fun collectionTextColor(initial: Color, base: Color, visible: Float): Color {
    val t = ((visible - 0.30f) / 0.15f).coerceIn(0f, 1f)
    // Same easing as artist lettering. The collection supplies one progress value for all text.
    return lerp(initial, artworkForeground(base), t * t * (3f - 2f * t))
}

internal class CollectionFade(
    val state: LazyListState,
    private val anchors: Map<Int, Int>,
    val base: Color,
    private val artwork: State<Color>,
) {
    val height get() = state.layoutInfo.viewportSize.height
    val scroll: Float get() {
        val top = anchors[state.firstVisibleItemIndex] ?: return height * 1.3f
        return (top + state.firstVisibleItemScrollOffset).toFloat()
    }

    fun backdrop(y: Float) = base.copy(alpha = collectionWashAlpha(height, scroll + y)).compositeOver(artwork.value)

    @Composable
    fun ink(): CollectionInk {
        val source = LocalArtworkForeground.current
        val ink by remember(this, source) {
            derivedStateOf {
                val initial = source ?: artworkForeground(artwork.value)
                CollectionInk(collectionTextColor(initial, base, visibleBase(height, scroll)))
            }
        }
        return ink
    }
}

@Composable
internal fun rememberCollectionFade(
    state: LazyListState,
    enabled: Boolean,
    searching: Boolean,
    background: State<Color>,
): CollectionFade? {
    if (!enabled) return null
    val base = if (LocalOpusDarkTheme.current) Color.Black else Color.White
    // Search removes the cover. Keep the original measurements when returning to a scrolled list.
    val normalAnchors = remember(state) { mutableStateMapOf(0 to 0) }
    val searchAnchors = remember(state, searching) { mutableStateMapOf(0 to 0) }
    val anchors = if (searching) searchAnchors else normalAnchors
    // Measure actual rows, including a variable-height cover and description. An average row
    // height would make the gradient jump as soon as the cover leaves the viewport.
    LaunchedEffect(state, searching) {
        snapshotFlow { state.layoutInfo }.collect { layout ->
            val end = layout.viewportSize.height * 1.3f
            for (row in layout.visibleItemsInfo) {
                val top = anchors[row.index] ?: break
                if (top > end) break
                anchors[row.index + 1] = top + row.size + layout.mainAxisItemSpacing
            }
        }
    }
    return remember(state, anchors, base, background, searching) { CollectionFade(state, anchors, base, background) }
}

/** Paint in list coordinates even when drawing into the much shorter header layer. */
internal fun Modifier.collectionWash(fade: CollectionFade?, coverWidth: Dp = 0.dp, above: Boolean = false): Modifier {
    if (fade == null) return this
    return drawWithCache {
        val height = fade.height.coerceAtLeast(1)
        val start = collectionFadeStart(height)
        val base = fade.base
        val wash = Brush.verticalGradient(
            0f to base.copy(alpha = 0f), 0.22f to base.copy(alpha = 0.12f),
            0.78f to base.copy(alpha = 0.88f), 1f to base,
            startY = start, endY = start + height * FadeLength,
        )
        val left = coverWidth.toPx()
        onDrawWithContent {
            if (above) drawContent()
            val scroll = fade.scroll
            translate(top = -scroll) {
                drawRect(wash, Offset(left, scroll), Size((size.width - left).coerceAtLeast(0f), size.height))
            }
            if (!above) drawContent()
        }
    }
}

internal data class CollectionInk(val primary: Color) {
    val secondary = primary.copy(alpha = 0.82f)
    // Uniform halo for text crossing the opposite end of the gradient. No row sampling.
    val shadow = androidx.compose.ui.graphics.Shadow(
        color = artworkForeground(primary).copy(alpha = 0.85f),
        blurRadius = 3f,
    )
}

internal val LocalCollectionText = compositionLocalOf<CollectionInk?> { null }
internal val CollectionText: Color
    @Composable get() = LocalCollectionText.current?.primary ?: OpusForeground

@Composable
internal fun CollectionList(
    state: LazyListState,
    contentPadding: PaddingValues,
    modifier: Modifier,
    fade: CollectionFade?,
    coverWidth: Dp = 0.dp,
    content: LazyListScope.() -> Unit,
) {
    CompositionLocalProvider(LocalCollectionText provides fade?.ink()) {
        LazyColumn(
            modifier = modifier.collectionWash(fade, coverWidth),
            state = state,
            contentPadding = contentPadding,
            content = content,
        )
    }
}
