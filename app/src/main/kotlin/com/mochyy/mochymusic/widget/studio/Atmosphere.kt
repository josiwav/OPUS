package com.mochyy.mochymusic.widget.studio

import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.mochyy.mochymusic.ui.player.LyricsLineState
import com.mochyy.mochymusic.ui.player.restingAlphaOf
import com.mochyy.mochymusic.ui.player.restingScaleOf
import com.mochyy.mochymusic.ui.theme.vintageCoverColors

// Same stops and direction as drawable/opus_isotipo.xml.
internal val charcoal = color("222224")
internal val sky = color("00C6FF")
internal val blue = color("008FFA")
internal val deep = color("2563FF")
internal fun brand(x: Float, y: Float, width: Float) = LinearGradient(x,y,x+width,y+width*40/242,
    intArrayOf(sky,blue,deep,sky),floatArrayOf(0f,.28f,.56f,1f),Shader.TileMode.CLAMP)

internal data class Atmosphere(val top: Int = 0xff202126.toInt(), val mid: Int = 0xff17181c.toInt(),
                               val bottom: Int = 0xff101114.toInt(), val accent: Int = 0xffeeeeee.toInt()) {
    fun tint(base: Int, amount: Float) = ColorUtils.blendARGB(base,mid,amount)
    fun shades(base: Int, amount: Float) = intArrayOf(top,mid,bottom).map {
        ColorUtils.blendARGB(base,it,amount)
    }.toIntArray()
    companion object {
        fun from(cover: Bitmap): Atmosphere = cover.vintageCoverColors().run {
            // Retain local highlights as well as the global palette used by the player.
            fun zone(row: Int): Int {
                var red = 0f; var green = 0f; var blue = 0f; var weight = 0f
                for (y in 0..5) for (x in 0..11) {
                    val pixel = cover.getPixel((2*x+1)*cover.width/24, (2*(row*6+y)+1)*cover.height/36)
                    val r = Color.red(pixel); val g = Color.green(pixel); val b = Color.blue(pixel)
                    val k = (maxOf(r,g,b)-minOf(r,g,b)+14f)*Color.alpha(pixel)/255f
                    red += k*r; green += k*g; blue += k*b; weight += k
                }
                if (weight == 0f) return black
                return Color.rgb((red/weight).roundToInt(),(green/weight).roundToInt(),(blue/weight).roundToInt())
            }
            val zones = List(3,::zone)
            val hsv = FloatArray(3)
            val vivid = zones.maxBy { Color.colorToHSV(it,hsv); hsv[1]*hsv[2] + .15f*hsv[2] }
            Color.colorToHSV(vivid,hsv)
            val accent = Color.HSVToColor(floatArrayOf(hsv[0],(hsv[1]*1.1f).coerceAtMost(1f),.98f))
            fun layer(base: Int, i: Int): Int {
                Color.colorToHSV(zones[i],hsv)
                hsv[1] = (hsv[1]*1.22f).coerceAtMost(1f)
                hsv[2] = (.09f+hsv[2]*.48f).coerceAtMost(.51f)
                return ColorUtils.blendARGB(base,Color.HSVToColor(hsv),.52f)
            }
            Atmosphere(layer(top.toArgb(),0),layer(side.toArgb(),1),layer(bottom.toArgb(),2),accent)
        }
    }
}

internal fun Painter.ambient(base: Int, strength: Float, start: Float = 0f, end: Float = h) =
    gradient(start,end,*f.palette.shades(base,strength))

internal fun Painter.glass(r: Float) {
    box(0f,0f,w,h,r,white,shader=ambient(black,.93f))
    val shine = f.palette.accent
    box(0f,0f,w,h,r,white,shader=radial(w*.8f,h*.24f,w*.62f,alpha(shine,.19f),0))
    box(0f,0f,w,h,r,white,shader=radial(0f,h,w*.74f,alpha(f.palette.bottom,.74f),0))
    // Narrow, offset reflections along portions of the rim. The gaps stay fully transparent.
    fun reflection(inset: Float, thickness: Float, x: Float, y: Float, light: Int) {
        val s = radial(x,y,w*.39f,light,alpha(light,Color.alpha(light)/740f),alpha(light,0f))
        box(inset,inset,w-2*inset,h-2*inset,r-inset,white,thickness,s)
    }
    for ((x,y) in listOf(r to 0f, w-r to h)) {
        reflection(5f,7f,x,y,alpha(shine,.24f))
        reflection(3.3f,2.8f,x,y,alpha(black,.43f))
        reflection(1.15f,2.2f,x,y,alpha(white,.91f))
    }
    reflection(1.3f,2.2f,w,r*.58f,alpha(shine,.56f))
    reflection(2f,3f,0f,h-r,alpha(white,.28f))
}

internal fun fittedCue(value: String, width: Int, height: Float, size: Float, paint: TextPaint): StaticLayout {
    val text = value.replace(Regex("\\s+")," ").trim()
    fun layout(px: Float): StaticLayout {
        paint.textSize = px
        return StaticLayout.Builder.obtain(text,0,text.length,paint,width)
            .setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE)
            .setIncludePad(true).build()
    }
    fun fits(l: StaticLayout) = l.lineCount <= 3 && l.height <= height &&
        (0 until l.lineCount).all { l.getLineWidth(it) <= width + .01f }
    val initial = layout(size)
    if (fits(initial)) return initial
    var low = 0f
    var high = size
    repeat(12) {
        val mid = (low+high)/2
        if (fits(layout(mid))) low = mid else high = mid
    }
    return layout(low.coerceAtLeast(.01f))
}

internal fun Painter.lyrics(x: Float, y: Float, width: Float, step: Float, size: Float) {
    val cue = f.lines.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return
    val active = LyricsLineState.ACTIVE
    val p = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        typeface = if (f.synced) Painter.sung else Painter.resting
        color = alpha(white,if (f.synced) restingAlphaOf(active) else .73f)
    }
    val layout = fittedCue(cue,width.toInt(),step*3,size*restingScaleOf(active),p)
    c.save()
    c.translate(x,y-layout.height/2f)
    layout.draw(c)
    c.restore()
}
