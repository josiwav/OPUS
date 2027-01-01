package com.mochyy.mochymusic.ui.player.share

import android.graphics.*
import androidx.core.graphics.ColorUtils

internal enum class ShareFill { Blur, Ambient, Solid }

// Give substantial coloured regions priority over a black sleeve or white margins.
// Average only within each bucket so adjacent hues stay distinct on the poster.
internal fun coverSwatches(cover: Bitmap?): List<Int> {
    val fallback = listOf(0xff374254.toInt(), 0xff202229.toInt())
    if (cover == null) return fallback
    val sample = Bitmap.createScaledBitmap(cover, 40, 40, true)
    val pixels = IntArray(1600)
    sample.getPixels(pixels, 0, 40, 0, 0, 40, 40)
    val buckets = pixels.filter { Color.alpha(it) > 128 }.groupBy {
        (Color.red(it) shr 5) * 64 + (Color.green(it) shr 5) * 8 + (Color.blue(it) shr 5)
    }
    val colors = mutableListOf<Int>()
    val ranked = buckets.values.sortedByDescending { group ->
        val sampleColor = group.first()
        val r = Color.red(sampleColor)
        val g = Color.green(sampleColor)
        val b = Color.blue(sampleColor)
        val chroma = maxOf(r, g, b) - minOf(r, g, b)
        group.size * (if (chroma < 28) .08f else .5f + chroma / 160f)
    }
    for (group in ranked) {
        val rgb = Color.rgb(group.sumOf(Color::red) / group.size, group.sumOf(Color::green) / group.size,
            group.sumOf(Color::blue) / group.size)
        if (colors.none { other ->
            kotlin.math.abs(Color.red(rgb) - Color.red(other)) + kotlin.math.abs(Color.blue(rgb) - Color.blue(other)) +
                kotlin.math.abs(Color.green(rgb) - Color.green(other)) < 72
        }) colors.add(rgb)
        if (colors.size == 5) break
    }
    return colors.ifEmpty { fallback }
}

internal fun Canvas.shareBackdrop(
    cover: Bitmap?, fill: ShareFill, palette: List<Int> = coverSwatches(cover),
    w: Float = width.toFloat(), h: Float = height.toFloat(),
) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    fun tone(index: Int, light: Float): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(palette[index % palette.size], hsl)
        hsl[2] = (hsl[2] * .4f + light * .6f).coerceAtMost(light)
        return ColorUtils.HSLToColor(hsl)
    }
    when (fill) {
        ShareFill.Blur -> {
            drawColor(tone(0, .32f))
            if (cover != null) {
                val image = Bitmap.createScaledBitmap(cover, 9, 9, true)
                val side = maxOf(w, h)
                drawBitmap(image, null, RectF((w-side)/2, (h-side)/2, (w+side)/2, (h+side)/2), paint)
                paint.shader = LinearGradient(0f, 0f, 0f, h, 0x75000000, 0xa6000000.toInt(), Shader.TileMode.CLAMP)
                drawPaint(paint)
            }
        }
        ShareFill.Ambient -> {
            drawColor(tone(0, .18f))
            fun glow(x: Float, y: Float, radius: Float, color: Int) {
                paint.shader = RadialGradient(w*x, h*y, maxOf(w,h)*radius, color,
                    ColorUtils.setAlphaComponent(color, 0), Shader.TileMode.CLAMP)
                drawPaint(paint)
            }
            glow(.78f, .12f, .78f, tone(1, .48f))
            glow(.05f, .72f, .64f, tone(2, .45f))
            glow(.94f, .99f, .52f, tone(3, .28f))
            drawColor(0x45000000)
        }
        ShareFill.Solid -> drawColor(solidSurface(palette))
    }
}

internal fun solidSurface(palette: List<Int>): Int {
    var color = palette.firstOrNull {
        val rgb = intArrayOf(Color.red(it), Color.green(it), Color.blue(it))
        rgb.max() - rgb.min() >= 40
    } ?: palette.first()
    while (ColorUtils.calculateContrast(Color.WHITE, color) < 5.0)
        color = ColorUtils.blendARGB(color, Color.BLACK, .1f)
    return color
}
