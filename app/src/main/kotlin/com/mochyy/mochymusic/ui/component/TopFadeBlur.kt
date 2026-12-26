// BitChord TopFadeBlur.kt and MainActivity.kt, GPL-3.0. See NOTICE.
// Adapted to OPUS insets and a page-local sibling source, below interactive controls.
package com.mochyy.mochymusic.ui.component

import android.os.Build
import androidx.compose.animation.core.Easing
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.runtime.remember
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.mochyy.mochymusic.utils.rememberPreference
import dev.chrisbanes.haze.hazeSource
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
import dev.chrisbanes.haze.HazeEffectScope
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeProgressive
import androidx.compose.ui.platform.LocalDensity
import dev.chrisbanes.haze.hazeEffect

internal val LiquidEdgeKey = booleanPreferencesKey("liquidTopFade")

@Composable
internal fun rememberPageGlass(): GlassState {
    val enabled = LocalLiquidMode.current != MiniLens.Frost &&
        rememberPreference(LiquidEdgeKey, false).value
    return remember(enabled) { GlassState(progressiveEdge = enabled) }
}

internal fun Modifier.captureTopEdge(state: GlassState): Modifier =
    state.edgeHaze?.let { hazeSource(it) } ?: this

// Keep a strong blur under the controls. The last 40 dp are painted below
// the measured header without adding padding or enlarging its hit targets.
private val FADE_RUN = 40.dp
private val HeaderEasing = Easing { y ->
    EaseInOut.transform(((y - 0.45f) / 0.55f).coerceIn(0f, 1f))
}

/**
 * The blur along the very top edge, where it is at its strongest: enough that
 * whatever scrolls under the status bar reads as frosted rather than legible.
 */
private val BLUR_MAX = 24.dp

private const val FOOT_FADE_START = 0.75f

/** Enough stops that the eased fade does not band across a near-flat colour. */
private const val FOOT_FADE_STOPS = 8

/** The strip's opacity: whole down to [FOOT_FADE_START], then eased out to none at its foot. */
private val FootFade = Brush.verticalGradient(
    colorStops = Array(FOOT_FADE_STOPS + 1) { i ->
        val t = i / FOOT_FADE_STOPS.toFloat()
        val at = FOOT_FADE_START + (1f - FOOT_FADE_START) * t
        at to Color.Black.copy(alpha = 1f - EaseInOut.transform(t))
    },
)

// On Android 15 and 16 SwiftShader stalled with both progressive and
// masked Haze layers. Read the existing OPUS display list directly there.
// Each pass covers the weaker one completely above its band and fades into
// it below. The layers use the same source and never sample each other.
private const val EDGE_PASSES = 3
private val edgeMasks = List(EDGE_PASSES) { pass ->
    Brush.verticalGradient(
        colorStops = Array(17) { stop ->
            val y = stop / 16f
            val weight = (1f - HeaderEasing.transform(y)) * EDGE_PASSES - pass
            y to Color.Black.copy(alpha = weight.coerceIn(0f, 1f))
        },
    )
}

@OptIn(ExperimentalHazeApi::class)
private fun HazeEffectScope.edgeDefaults(pageColor: Color) {
    // Haze 1.3.1 defaults to a tint on API 31. OPUS has already checked
    // hardware acceleration, Android 12+ and the user's blur preference.
    blurEnabled = true
    backgroundColor = pageColor
    tints = emptyList()
    noiseFactor = 0f
    inputScale = HazeInputScale.Fixed(0.33f)
}

@OptIn(ExperimentalHazeApi::class)
@Composable
internal fun TopFadeBlur(
    state: GlassState,
    pageColor: Color,
    modifier: Modifier,
    collapsedByPx: () -> Float = { 0f },
    opacity: () -> Float = { 1f },
) {
    val hazeState = state.edgeHaze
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
                drawRect(FootFade, blendMode = BlendMode.DstIn)
                if (com.mochyy.mochymusic.BuildConfig.DEBUG && !drawReported[0]) {
                    drawReported[0] = true
                    android.util.Log.i("OpusGlass", "Edge drawn heightDp=${(size.height / density).toInt()}")
                }
            }
    ) {
        if (hazeState == null && Build.VERSION.SDK_INT >= 35) {
            val radius = with(LocalDensity.current) { BLUR_MAX.toPx() }
            repeat(EDGE_PASSES) { pass ->
                GlassPillBackground(
                    state = state,
                    blurRadius = { radius * (pass + 1f) / EDGE_PASSES },
                    foundationColor = pageColor,
                    mask = edgeMasks[pass],
                    tileMode = android.graphics.Shader.TileMode.CLAMP,
                    coarseSampling = true,
                    modifier = Modifier.matchParentSize(),
                )
            }
        } else if (hazeState != null) {
            Box(Modifier.matchParentSize().hazeEffect(state = hazeState) {
                edgeDefaults(pageColor)
                blurRadius = BLUR_MAX
                progressive = HazeProgressive.verticalGradient(
                    easing = HeaderEasing,
                    startIntensity = 1f,
                    endIntensity = 0f,
                )
            })
        }
    }
}
