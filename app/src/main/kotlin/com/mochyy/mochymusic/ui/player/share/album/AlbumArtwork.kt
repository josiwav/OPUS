package com.mochyy.mochymusic.ui.player.share.album

import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.ColorUtils
import com.mochyy.mochymusic.ui.player.share.ShareFill
import com.mochyy.mochymusic.ui.player.share.coverSwatches
import com.mochyy.mochymusic.ui.player.share.shareBackdrop
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.min

internal enum class AlbumStyle { Cover, Currents, Blonde, Vinyl }

internal data class AlbumPrint(
    val title: String, val artist: String, val tracks: List<String>,
    val year: Int? = null, val seconds: Long? = null, val date: String? = null, val label: String? = null,
) {
    val duration: String? get() = seconds?.takeIf { it > 0 }?.let {
        if (it >= 3600) String.format(Locale.ROOT, "%d:%02d:%02d", it/3600, it/60%60, it%60)
        else String.format(Locale.ROOT, "%d:%02d", it/60, it%60)
    }
}

internal fun albumImage(
    data: AlbumPrint, cover: Bitmap, style: AlbumStyle, fill: ShareFill, dark: Boolean,
): Bitmap = when (style) {
    AlbumStyle.Cover -> cover
    AlbumStyle.Currents, AlbumStyle.Blonde -> poster(data, cover, style == AlbumStyle.Currents, dark)
    AlbumStyle.Vinyl -> vinyl(data, cover, fill)
}

// Lay out at export resolution. Wrap long credits and track names before computing the paper height.
private fun block(
    text: String, width: Int, size: Float, ink: Int, condensed: Boolean, right: Boolean = false,
    maxHeight: Int = Int.MAX_VALUE,
): StaticLayout {
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ink
        typeface = Typeface.create(if (condensed) "sans-serif-condensed" else "sans-serif-black", Typeface.BOLD)
        letterSpacing = if (size > 60) -.045f else -.015f
    }
    var scale = size
    while (true) {
        paint.textSize = scale
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setIncludePad(false).setLineSpacing(0f, 1.04f)
            .setAlignment(if (right) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL)
            .build()
        if (layout.height <= maxHeight || scale <= 16f) return layout
        scale *= .91f
    }
}

private fun Canvas.printAt(layout: StaticLayout, x: Float, y: Float) {
    save()
    translate(x, y)
    layout.draw(this)
    restore()
}

private fun Canvas.fullCover(art: Bitmap, x: Float, y: Float, size: Float, radius: Float = 0f) {
    val scale = size / maxOf(art.width, art.height)
    val dx = (size - art.width * scale) / 2
    val dy = (size - art.height * scale) / 2
    val rect = RectF(x+dx, y+dy, x+size-dx, y+size-dy)
    save()
    if (radius > 0) clipPath(Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) })
    drawBitmap(art, null, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    restore()
}

private fun poster(data: AlbumPrint, art: Bitmap, condensed: Boolean, dark: Boolean): Bitmap {
    val ink = if (dark) 0xfff5f3ed.toInt() else 0xff181715.toInt()
    val swatches = coverSwatches(art)
    val coverY = if (condensed) 300f else 90f
    val coverSize = 1260f
    val lowerY = coverY + coverSize + if (condensed) 102f else 36f
    val title = block(data.title.uppercase(), if (condensed) 1260 else 650,
        if (condensed) 156f else 106f, ink, condensed, !condensed, if (condensed) 156 else 288)
    val artist = block(data.artist.uppercase(), if (condensed) 472 else 650,
        if (condensed) 68f else 52f, ink, condensed, true, 164)
    val meta = listOfNotNull(data.date ?: data.year?.toString()?.takeUnless { condensed }, data.duration,
        data.label?.uppercase()).joinToString("\n")
    val credits = block(meta, if (condensed) 472 else 650, 30f, ink, condensed, true)
    val n = data.tracks.size
    val cols = if (condensed) 2 else 1
    val width = if (condensed) 360 else 572
    val size = when { n > 40 -> 22f; n > 18 -> 25f; else -> 30f }
    val columns = data.tracks.mapIndexed { i, track ->
        block("${i + 1}.  ${track.uppercase()}", width, size, ink, condensed)
    }.chunked(maxOf(1, (n + cols - 1) / cols))
    val gap = if (condensed) 13 else 5
    val tracksHeight = columns.maxOfOrNull { group -> group.sumOf { it.height + gap } } ?: 0
    val rightHeight = artist.height + credits.height + if (condensed) 58 else (title.height + 174)
    val height = maxOf(2160, ceil(lowerY).toInt() + maxOf(rightHeight, tracksHeight) + 92)
    // Bound the allocation for unusually large box sets without dropping tracks.
    val scale = min(1f, 6400f / height)
    val page = Bitmap.createBitmap((1440 * scale).toInt().coerceAtLeast(1), (height * scale).toInt(), Bitmap.Config.ARGB_8888)
    val c = Canvas(page)
    c.scale(scale, scale)
    c.drawColor(if (dark) 0xff191a1b.toInt() else if (condensed) 0xfff1eee9.toInt() else 0xfff7f8f3.toInt())
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; strokeWidth = 5f }
    if (condensed) {
        c.drawLine(90f, 66f, 1350f, 66f, paint)
        data.year?.let { c.printAt(block(it.toString(), 220, 50f, ink, true, true), 1130f, 70f) }
        c.printAt(title, 90f, coverY - title.height - 14)
    }
    c.fullCover(art, 90f, coverY, coverSize)
    val step = if (condensed) coverSize / swatches.size else 96f
    val top = if (condensed) lowerY - 66 else lowerY
    swatches.forEachIndexed { index, color ->
        val left = 1350 - step * (swatches.size - index)
        paint.color = color
        c.drawRect(left, top, left + step - if (condensed) 0f else 14f, top + if (condensed) 30f else 82f, paint)
    }
    columns.forEachIndexed { col, group ->
        var y = lowerY
        for (line in group) {
            c.printAt(line, 90f + col * (width + 20), y)
            y += line.height + gap
        }
    }
    if (condensed) {
        c.printAt(artist, 878f, lowerY)
        c.printAt(credits, 878f, lowerY + artist.height + 44)
    } else {
        c.printAt(artist, 700f, lowerY + 102)
        c.printAt(title, 700f, lowerY + 112 + artist.height)
        c.printAt(credits, 700f, height - 90f - credits.height)
    }
    return page
}

private fun vinyl(data: AlbumPrint, art: Bitmap, fill: ShareFill): Bitmap {
    val output = Bitmap.createBitmap(1440, 1740, Bitmap.Config.ARGB_8888)
    val c = Canvas(output)
    val palette = coverSwatches(art)
    c.shareBackdrop(art, fill, palette)
    val x = 902f
    val y = 560f
    val radius = 420f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = SweepGradient(x, y, intArrayOf(0xff07070a.toInt(), 0xff3c3a40.toInt(), 0xff111116.toInt(),
        Color.BLACK, 0xff333237.toInt(), 0xff101015.toInt(), 0xff07070a.toInt()), null)
    c.drawCircle(x, y, radius, paint)
    paint.shader = null
    paint.style = Paint.Style.STROKE
    for (r in 144..420 step 4) {
        paint.color = if (r % 44 == 0) 0xcc000000.toInt() else 0x23ffffff
        paint.strokeWidth = if (r % 44 == 0) 4f else .8f
        c.drawCircle(x, y, r.toFloat(), paint)
    }
    paint.style = Paint.Style.FILL
    paint.color = ColorUtils.blendARGB(palette.first(), Color.BLACK, .24f)
    c.drawCircle(x, y, 135f, paint)
    paint.color = Color.BLACK
    c.drawCircle(x, y, 12f, paint)
    paint.color = 0x65000000
    paint.maskFilter = BlurMaskFilter(42f, BlurMaskFilter.Blur.NORMAL)
    c.drawRoundRect(RectF(115f, 150f, 1000f, 1034f), 25f, 25f, paint)
    c.fullCover(art, 110f, 112f, 896f, 24f)
    c.printAt(block(data.title, 1220, 91f, Color.WHITE, false, maxHeight = 304), 110f, 1130f)
    c.printAt(block(data.artist, 1220, 57f, 0xd9ffffff.toInt(), true, maxHeight = 160), 110f, 1492f)
    return output
}
