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
import androidx.compose.ui.graphics.lerp

// Keep the hue of actual artwork samples, including nearly monochromatic covers.
// Scale RGB together to leave headroom for the light type over the image.
internal fun ambientInk(sample: Color, limit: Float): Color {
    if (sample.luminance() <= limit) return sample
    var lo = 0f
    var hi = 1f
    repeat(10) {
        val mid = (lo + hi) * .5f
        val tone = Color(sample.red * mid, sample.green * mid, sample.blue * mid)
        if (tone.luminance() <= limit) lo = mid else hi = mid
    }
    return Color(sample.red * lo, sample.green * lo, sample.blue * lo)
}

// A heavily textured image may not have even one dominant bin on each side.
// Sample the actual lower corners, weighting saturated pixels over grey padding.
internal fun coverLightSamples(pixels: IntArray, width: Int, height: Int, palette: List<Color>): List<Color> {
    val key = palette.firstOrNull() ?: return emptyList()
    fun corner(right: Boolean): Color {
        var total = 0f
        var r = 0f
        var g = 0f
        var b = 0f
        for (y in height / 3 until height) for (x in 0 until width) {
            val pixel = pixels[y * width + x]
            if (pixel ushr 24 < 224) continue
            val red = (pixel ushr 16 and 255) / 255f
            val green = (pixel ushr 8 and 255) / 255f
            val blue = (pixel and 255) / 255f
            val color = maxOf(red, green, blue) - minOf(red, green, blue)
            val side = (if (right) x + .5f else width - x - .5f) / width
            val weight = (.06f + color) * side * side * (y + 1)
            total += weight
            r += red * weight
            g += green * weight
            b += blue * weight
        }
        return if (total == 0f) key else lerp(Color(r / total, g / total, b / total), key, .20f)
    }
    return listOf(key, palette.getOrElse(1) { key }, corner(false), corner(true))
}

@Composable
internal fun Modifier.coverAtmosphere(
    url: String?,
    fallback: Color,
    palette: List<Color> = emptyList(),
    player: Boolean = false,
    sleeveHeight: androidx.compose.runtime.IntState? = null,
): Modifier {
    val context = LocalContext.current
    val samples by produceState(palette, url, palette, sleeveHeight != null) {
        value = if (url == null) palette else extractLikedArtworkColors(context, url, spatial = true, collection = sleeveHeight != null)
    }
    val primary = samples.firstOrNull() ?: fallback
    @Composable fun tone(index: Int, limit: Float) =
        animateColorAsState(ambientInk(samples.getOrNull(index) ?: primary, limit), tween(550))
    val body = tone(0, .046f)
    val left = tone(2, .061f)
    val right = tone(3, .121f)
    val tail = tone(1, .095f)
    return drawWithCache {
        val w = size.width
        val y = if (player) size.height * .78f else (sleeveHeight?.intValue?.toFloat() ?: w) * .94f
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

// Keep the existing four lights. For the two edge lights, average only the dominant
// local colour family, so e.g. neighbouring red and blue don't produce a purple wash.
internal fun collectionSamples(pixels: IntArray, width: Int, height: Int, palette: List<Color>): List<Color> {
    val key = palette.firstOrNull() ?: return emptyList()
    fun edge(right: Boolean): Color {
        val weights = FloatArray(4096)
        val reds = FloatArray(4096)
        val greens = FloatArray(4096)
        val blues = FloatArray(4096)
        var best = 0
        for (y in height / 3 until height) for (x in 0 until width) {
            val argb = pixels[y * width + x]
            if (argb ushr 24 < 224) continue
            val r = argb ushr 16 and 255
            val g = argb ushr 8 and 255
            val b = argb and 255
            val bin = (r shr 4) * 256 + (g shr 4) * 16 + (b shr 4)
            val side = (if (right) x + .5f else width - x - .5f) / width
            val chroma = (maxOf(r, g, b) - minOf(r, g, b)) / 255f
            val weight = side * side * (y + 1) * (.22f + chroma)
            weights[bin] += weight
            reds[bin] += r * weight
            greens[bin] += g * weight
            blues[bin] += b * weight
            if (weights[bin] > weights[best]) best = bin
        }
        if (weights[best] == 0f) return key
        fun channel(sum: Float) = (sum / weights[best] / 255f).coerceIn(0f, 1f)
        return Color(channel(reds[best]), channel(greens[best]), channel(blues[best]))
    }
    return listOf(key, palette.getOrElse(1) { key }, edge(false), edge(true))
}
