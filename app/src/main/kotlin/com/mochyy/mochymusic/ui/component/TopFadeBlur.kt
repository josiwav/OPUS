// BitChord TopFadeBlur.kt and MainActivity.kt, GPL-3.0. See NOTICE.
// Adapted to OPUS insets and a page-local sibling source, below interactive controls.
package com.mochyy.mochymusic.ui.component

import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.runtime.remember
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.animation.core.EaseInOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.hazeEffect


internal val LocalTopFadeEnabled = compositionLocalOf { false }

@Composable
internal fun rememberPageGlass(): GlassState {
    val enabled = LocalTopFadeEnabled.current
    return remember(enabled) { GlassState(progressiveEdge = enabled) }
}

// Home places its 62.4 dp mark between two 4 dp insets, below the system bars.
internal val HomeHeaderHeight = 70.4.dp
internal fun headerTop(control: androidx.compose.ui.unit.Dp) =
    ((HomeHeaderHeight - control) / 2).coerceAtLeast(0.dp)

private val FADE_RUN = 30.dp

internal fun scrollEdgeOpacity(first: Int, offset: Int, ramp: Float): Float {
    if (first > 0) return 1f
    val progress = (offset / ramp.coerceAtLeast(1f)).coerceIn(0f, 1f)
    return progress * (2f - progress)
}

// Read viewport motion in the graphics layer. Title visibility and its delayed
// collapse animation are deliberately independent of the first pixel of scroll.
@Composable
internal fun rememberEdgeOpacity(list: androidx.compose.foundation.lazy.LazyListState): () -> Float {
    val ramp = with(androidx.compose.ui.platform.LocalDensity.current) { 40.dp.toPx() }
    return remember(list, ramp) {
        { scrollEdgeOpacity(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset, ramp) }
    }
}

@Composable
internal fun rememberEdgeOpacity(list: androidx.compose.foundation.lazy.grid.LazyGridState): () -> Float {
    val ramp = with(androidx.compose.ui.platform.LocalDensity.current) { 40.dp.toPx() }
    return remember(list, ramp) {
        { scrollEdgeOpacity(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset, ramp) }
    }
}

@Composable
internal fun rememberEdgeOpacity(scroll: androidx.compose.foundation.ScrollState): () -> Float {
    val ramp = with(androidx.compose.ui.platform.LocalDensity.current) { 40.dp.toPx() }
    return remember(scroll, ramp) { { scrollEdgeOpacity(0, scroll.value, ramp) } }
}

/**
 * The blur along the very top edge, where it is at its strongest: enough that
 * whatever scrolls under the status bar reads as frosted rather than legible.
 */
private val BLUR_MAX = 24.dp

// Keep a full-strength area behind the glyphs. The old gradient was nearly
// clear by the title baseline, even with the strip measured to the right size.
private const val FOOT_FADE_START = 0.72f
private const val HEADER_FADE_START = 0.64f
private val HeaderFalloff = androidx.compose.animation.core.Easing { y ->
    EaseInOut.transform(((y - HEADER_FADE_START) / (1f - HEADER_FADE_START)).coerceIn(0f, 1f))
}

// Mask the composited sample (including tint and downsampling), even on fallback paths.
// Leave the final pixels completely clear to avoid a seam at fractional offsets.
internal fun edgeOpacity(t: Float): Float {
    val position = t.coerceIn(0f, 1f)
    return 1f - position * position * (3f - 2f * position)
}

private fun edgeFade(reverse: Boolean, start: Float = FOOT_FADE_START) = Brush.verticalGradient(
    colorStops = Array(33) { i ->
        val t = i / 32f
        val at = start + (0.98f - start) * t
        (if (reverse) 1f - at else at) to Color.Black.copy(alpha = edgeOpacity(t))
    }.apply { if (reverse) this.reverse() },
)
private val HeaderFade = edgeFade(false, HEADER_FADE_START)
private val FootFade = edgeFade(false)
private val HeadFade = edgeFade(true)

internal fun Modifier.progressiveEnd(direction: BlurDirection?) =
    if (direction == null) this else graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawRect(if (direction == BlurDirection.BottomToTop) FootFade else HeadFade, blendMode = BlendMode.DstIn)
        }

@OptIn(ExperimentalHazeApi::class)
@Composable
internal fun TopFadeBlur(
    state: GlassState,
    pageColor: Color,
    modifier: Modifier,
    collapsedByPx: () -> Float = { 0f },
    opacity: () -> Float,
) {
    val hazeState = state.hazeState
    val drawReported = remember(state) { booleanArrayOf(false) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                // matchParentSize measures this sibling after the header. Search
                // and settings translate controls without changing layout bounds.
                val header = constraints.maxHeight
                val height = headerBlurHeight(header, collapsedByPx(), FADE_RUN.roundToPx())
                val strip = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
                layout(constraints.maxWidth, header) { strip.place(0, 0) }
            }
            // The strip is a third-resolution copy of the page, softer than the
            // page itself even where the blur has run out, so ending it outright
            // left a line across whatever text it ended on. Its last stretch
            // fades out instead, handing over to the page underneath.
            .graphicsLayer {
                alpha = opacity().coerceIn(0f, 1f)
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
                drawContent()
                drawRect(HeaderFade, blendMode = BlendMode.DstIn)
                if (com.mochyy.mochymusic.BuildConfig.DEBUG && !drawReported[0]) {
                    drawReported[0] = true
                    android.util.Log.i("OpusGlass", "Edge drawn heightDp=${(size.height / density).toInt()}")
                }
            }
            .hazeEffect(state = hazeState) {
                blurEnabled = true
                backgroundColor = pageColor
                tints = emptyList()
                blurRadius = BLUR_MAX
                noiseFactor = 0f
                inputScale = HazeInputScale.Fixed(0.33f)
                progressive = HazeProgressive.verticalGradient(
                    easing = HeaderFalloff,
                    startIntensity = 1f,
                    endIntensity = 0f,
                )
            },
    )
}
