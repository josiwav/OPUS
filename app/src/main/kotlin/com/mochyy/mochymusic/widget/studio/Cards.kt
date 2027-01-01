package com.mochyy.mochymusic.widget.studio

import android.graphics.*
import androidx.core.graphics.ColorUtils
import com.mochyy.mochymusic.R

// Sample the same centred crop used by art(). Evaluate each control independently.
internal fun Painter.lightArea(cx: Float, cy: Float, dx: Float, dy: Float): Boolean {
    val cover = f.song?.cover ?: return false
    val side = minOf(cover.width,cover.height)
    var luminance = 0.0
    for (i in -2..2) for (j in -2..2) {
        val x = (cover.width/2f + (cx+i*dx/2-w/2)*side/w).toInt().coerceIn(0,cover.width-1)
        val y = (cover.height/2f + (cy+j*dy/2-h/2)*side/h).toInt().coerceIn(0,cover.height-1)
        luminance += ColorUtils.calculateLuminance(cover.getPixel(x,y))
    }
    return luminance/25 > .40
}

internal fun Painter.immersive() {
    art(0f,0f,w,h,41f)
    fun controls(x: Float,y: Float,width: Float,height: Float): Int {
        val light = lightArea(x,y,width*.42f,height*.42f)
        val ink = if (light) black else white
        box(x-width/2,y-height/2,width,height,height/2,
            alpha(if (light) white else black,.76f))
        return if (f.live) ink else alpha(ink,.55f)
    }
    val ink = controls(90.5f,42f,139f,42f)
    art(24f,24f,36f,36f,18f)
    text(f.title,66f,35.5f,11.5f,ink,87f,true)
    text(f.artist,66f,49f,11f,alpha(ink,.84f),87f)
    icon(R.drawable.podium_share,190f,42f,21f,controls(190f,42f,37f,37f))
    val heart = controls(239f,42f,37f,37f)
    icon(if (f.liked) R.drawable.podium_favorite_filled else R.drawable.podium_favorite,239f,42f,19f,
        if (!f.liked) heart else if (heart == black) deep else sky)
    if (f.live) {
        hit(Action.PLAYER,15f,17f,149f,50f)
        hit(Action.SHARE,167f,18f,46f,47f)
        hit(Action.LIKE,216f,18f,46f,47f)
    }
    val bright = lightArea(141f,203f,100f,10f)
    val ticks = if (bright) black else white
    val wash = if (bright) white else black
    // Keep the time labels legible even when the two ends of the cover differ.
    val timeWash = LinearGradient(0f,164f,0f,227f,
        intArrayOf(alpha(wash,0f),alpha(wash,.58f),alpha(wash,.75f)),
        floatArrayOf(0f,.40f,1f),Shader.TileMode.CLAMP)
    box(0f,0f,w,h,41f,white,shader=timeWash)
    text(f.elapsed,35f,198f,11f,ticks,67f,true)
    text(f.remaining,247f,198f,11f,ticks,67f,true,Paint.Align.RIGHT)
    bar(35f,210f,212f,3f,alpha(ticks,.3f),ticks,tap=17f)
    for (i in -1..1) {
        val x = 141f+i*48
        val tint = controls(x,241f,38f,38f)
        if (i==0) toggle(x,241f,17f,tint,44f) else skip(x,241f,14f,i>0,tint,44f,true)
    }
}

internal fun Painter.cards() {
    val list = d == Design.W11B || d == Design.W11C
    val dark = d == Design.W11D || d == Design.W11C
    val fg = if (dark) white else black
    val bg = if (!dark) white else if (list) black else charcoal
    val secondary = alpha(fg,.73f)
    c.save()
    c.clipPath(Path().apply { addRoundRect(0f,0f,w,h,19f,19f,Path.Direction.CW) })
    if (list) {
        c.drawColor(bg)
        val accent = if (dark) sky else deep
        if (f.queue.isEmpty()) {
            center(logo.label(R.string.studio_empty_queue),w/2,111f,15f,secondary,248f)
        }
        f.queue.forEachIndexed { i, track ->
            val y = i*55f+30
            if (i>0) line(11f,y-27,w-11,y-27,.7f,alpha(fg,.13f))
            art(11f,y-22,45f,45f,10f,track.cover)
            val current = track.index == f.song?.index && track.id == f.song.id
            if (current) box(3f,y-16f,3f,32f,1.5f,accent)
            text(track.title,68f,y-8,15f,if (current) accent else fg,160f,true)
            text(track.artist,68f,y+10,13f,secondary,160f)
            text(time(track.duration),w-11,y+7,12f,secondary,42f,align=Paint.Align.RIGHT)
            hit(Action.TRACK,0f,y-27,w,54f,i)
        }
        val panel = if (dark) color("29292c") else color("e9e9ec")
        c.drawRoundRect(0f,223f,w,h+20,18f,18f,paint(panel).apply { setShadowLayer(10f,0f,-2f,0x26000000) })
        art(11f,235f,45f,45f,11f)
        box(11f,235f,45f,45f,11f,0x44000000)
        toggle(34f,257f,19f,white,55f)
        skip(92f,249f,18f,false,fg,42f,true)
        skip(251f,249f,18f,true,fg,42f,true)
        center(f.title,171f,241f,14f,fg,114f,true)
        center(f.artist,171f,259f,13f,secondary,114f)
        bar(72f,277f,196f,4f,alpha(fg,.15f),fg,knob=4f,tap=14f)
    } else {
        // The light panel must not show through the antialiased corners of the artwork.
        c.drawRect(0f,190f,w,h,paint(bg))
        c.save()
        c.clipRect(0f,0f,w,210f)
        art(0f,(210f-w)/2,w,w,0f)
        c.restore()
        if (dark || !f.playing) {
            dot(w/2,101f,55f,0x36000000)
            toggle(w/2,101f,67f,white,183f)
        } else hit(Action.TOGGLE,0f,0f,w,206f)
        skip(35f,237f,21f,false,fg,53f,true)
        skip(w-35,237f,21f,true,fg,53f,true)
        center(f.title,w/2,229f,16f,fg,173f,true)
        center(f.artist,w/2,249f,14f,secondary,173f)
        bar(24f,269f,w-48,6f,alpha(fg,.13f),fg,knob=4.5f,tap=12f)
    }
    c.restore()
}
