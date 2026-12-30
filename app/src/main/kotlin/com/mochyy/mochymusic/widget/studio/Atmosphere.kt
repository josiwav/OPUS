package com.mochyy.mochymusic.widget.studio

import android.graphics.*
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.mochyy.mochymusic.ui.player.LyricsLineState
import com.mochyy.mochymusic.ui.player.restingAlphaOf
import com.mochyy.mochymusic.ui.player.restingScaleOf
import com.mochyy.mochymusic.ui.theme.vintageCoverColors

// Same stops and direction as drawable/opus_isotipo.xml.
internal val sky = color("00C6FF")
internal val blue = color("008FFA")
internal val deep = color("2563FF")
internal fun brand(x: Float, y: Float, width: Float) = LinearGradient(x,y,x+width,y+width*40/242,
    intArrayOf(sky,blue,deep,sky),floatArrayOf(0f,.28f,.56f,1f),Shader.TileMode.CLAMP)

internal data class Atmosphere(val top: Int = 0xff202126.toInt(), val mid: Int = 0xff17181c.toInt(),
                               val bottom: Int = 0xff101114.toInt()) {
    fun tint(base: Int, amount: Float) = ColorUtils.blendARGB(base,mid,amount)
    fun shades(base: Int, amount: Float) = intArrayOf(top,mid,bottom).map {
        ColorUtils.blendARGB(base,it,amount)
    }.toIntArray()
    companion object {
        fun from(cover: Bitmap): Atmosphere = cover.vintageCoverColors().run {
            Atmosphere(top.toArgb(),side.toArgb(),bottom.toArgb())
        }
    }
}

internal fun Painter.ambient(base: Int, strength: Float, start: Float = 0f, end: Float = h) =
    gradient(start,end,*f.palette.shades(base,strength))

internal fun Painter.lyrics(x: Float, y: Float, width: Float, step: Float, size: Float) {
    val states = listOf(LyricsLineState.PAST,LyricsLineState.ACTIVE,LyricsLineState.UPCOMING)
    states.forEachIndexed { i, state ->
        val line = f.lines.getOrNull(i).orEmpty()
        if (line.isBlank() || (!f.synced && i != 1)) return@forEachIndexed
        val active = i == 1
        val face = if (active && f.synced) Painter.sung else Painter.resting
        val weight = if (f.synced) restingScaleOf(state) else .94f
        text(line,x,y+(i-1)*step,size*weight,alpha(white,if (f.synced) restingAlphaOf(state) else .73f),
            width,face=face)
    }
}
