package com.mochyy.mochymusic.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import kotlin.math.sqrt

// Keep the hue of actual artwork samples, including nearly monochromatic covers.
// Scale RGB together to leave headroom for the light type over the image.
internal fun ambientInk(sample: Color, limit: Float): Color {
    val scale = sqrt(limit / sample.luminance().coerceAtLeast(.001f)).coerceAtMost(1f)
    return Color(sample.red * scale, sample.green * scale, sample.blue * scale)
}

@Composable
internal fun Modifier.coverAtmosphere(
    url: String?,
    fallback: Color,
    palette: List<Color> = emptyList(),
    player: Boolean = false,
): Modifier {
    val context = LocalContext.current
    val samples by produceState(palette, url, palette) {
        value = if (url == null) palette else extractLikedArtworkColors(context, url)
    }
    val primary = samples.firstOrNull() ?: fallback
    @Composable fun tone(index: Int, limit: Float) =
        animateColorAsState(ambientInk(samples.getOrNull(index) ?: primary, limit), tween(550))
    val body = tone(0, .046f)
    val left = tone(3, .095f)
    val right = tone(4, .12f)
    val tail = tone(1, .075f)
    return drawWithCache {
        val w = size.width
        val y = if (player) size.height * .78f else w * .94f
        val radius = maxOf(w * .84f, size.height * .4f, 1f)
        fun glow(sample: Color, x: Float, dy: Float) = Brush.radialGradient(
            listOf(sample, sample.copy(alpha = 0f)), Offset(w * x, y + w * dy), radius
        )
        val a = glow(left.value, .02f, -.10f)
        val b = glow(right.value, .96f, .05f)
        val c = glow(tail.value, .46f, .55f)
        val base = body.value
        onDrawBehind {
            drawRect(base)
            drawRect(a)
            drawRect(b)
            drawRect(c)
        }
    }
}
