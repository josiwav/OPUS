package com.mochyy.mochymusic.widget.studio

import android.graphics.*

internal fun Painter.immersive() {
    box(0f,0f,w,h,41f,f.palette.tint(black,.79f))
    art(12f,12f,258f,258f,31f)
    box(12f,12f,258f,258f,31f,white,shader=gradient(172f,270f,0,0x33000000,0xca000000.toInt()))
    val tint = 0xb0000000.toInt()
    box(21f,21f,139f,42f,22f,tint)
    art(24f,24f,36f,36f,18f)
    text(f.title,66f,35.5f,11.5f,white,87f,true)
    text(f.artist,66f,49f,11f,0xcaffffff.toInt(),87f)
    dot(190f,42f,18.5f,tint)
    dot(239f,42f,18.5f,tint)
    val ink = if(f.live) white else 0x88ffffff.toInt()
    c.drawPath(Path().apply {
        moveTo(187f,40f); lineTo(184.5f,40f); lineTo(184.5f,49f)
        lineTo(195.5f,49f); lineTo(195.5f,40f); lineTo(193f,40f)
        moveTo(190f,43f); lineTo(190f,35f); moveTo(187f,38f); lineTo(190f,35f); lineTo(193f,38f)
    },paint(ink,1.4f))
    val heart = Path().apply {
        moveTo(239f,49f); cubicTo(227f,40f,232f,31f,239f,37.5f)
        cubicTo(246f,31f,251f,40f,239f,49f); close()
    }
    c.drawPath(heart,paint(if(f.liked) sky else ink,if (f.liked) 0f else 1.5f))
    if (f.live) {
        hit(Action.PLAYER,15f,17f,149f,50f)
        hit(Action.SHARE,167f,18f,46f,47f)
        hit(Action.LIKE,216f,18f,46f,47f)
    }
    text(f.elapsed,35f,198f,11f,white,67f,true,shadow=true)
    text(f.remaining,247f,198f,11f,white,67f,true,Paint.Align.RIGHT,true)
    bar(35f,210f,212f,3f,0x50000000,white,tap=17f)
    for (i in -1..1) dot(141f+i*48,241f,19f,tint)
    transport(141f,241f,48f,14f,white,44f,true)
}

internal fun Painter.cards() {
    val list = d == Design.W11B || d == Design.W11C
    val dark = d == Design.W11D || d == Design.W11C
    val fg = if (dark) white else color("191919")
    val bg = if (dark) f.palette.tint(black,.68f) else f.palette.tint(white,.09f)
    val accent = if (dark) sky else deep
    val activeText = if (dark) sky else androidx.core.graphics.ColorUtils.blendARGB(deep,black,.16f)
    val secondary = alpha(fg,.73f)
    box(0f,0f,w,h,19f,bg,shader=if (dark) ambient(black,.48f) else ambient(white,.11f))
    if (list) {
        c.save()
        c.clipPath(Path().apply { addRoundRect(0f,0f,w,225f,19f,19f,Path.Direction.CW) })
        if (f.queue.isEmpty()) {
            center(if(f.spanish) "Cola vacía" else "Queue empty",118f,111f,15f,secondary,205f)
        }
        f.queue.forEachIndexed { i, track ->
            val y = i*55f+30
            if (i>0) line(11f,y-27,225f,y-27,.7f,alpha(fg,.13f))
            art(11f,y-22,45f,45f,10f,track.cover)
            val current = track.index == f.song?.index && track.id == f.song.id
            if (current) box(3f,y-16f,3f,32f,1.5f,accent)
            text(track.title,68f,y-7,12.5f,if (current) activeText else fg,112f,true)
            text(track.artist,68f,y+9,11.5f,secondary,112f)
            text(time(track.duration),225f,y+7,11f,secondary,40f,align=Paint.Align.RIGHT)
            hit(Action.TRACK,0f,y-27,w,54f,i)
        }
        c.restore()
        c.drawRoundRect(0f,223f,w,h,18f,18f,paint(bg).apply { setShadowLayer(15f,0f,-3f,0x38000000) })
        art(11f,235f,45f,45f,11f)
        box(11f,235f,45f,45f,11f,0x44000000)
        toggle(34f,257f,17f,white,55f)
        skip(96f,251f,15f,false,fg,42f,true)
        skip(190f,251f,15f,true,fg,42f,true)
        center(f.title,143f,243f,13f,activeText,71f,true)
        center(f.artist,143f,260f,12f,secondary,71f)
        bar(72f,277f,144f,4f,alpha(fg,.15f),accent,knob=4f,tap=11f)
    } else {
        art(0f,0f,w,210f,21f)
        if (dark || !f.playing) {
            dot(w/2,99f,55f,0x23000000)
            toggle(w/2,99f,67f,white,181f)
        } else hit(Action.TOGGLE,0f,0f,w,206f)
        skip(35f,237f,21f,false,fg,53f,true)
        skip(202f,237f,21f,true,fg,53f,true)
        center(f.title,w/2,229f,16f,fg,139f,true)
        center(f.artist,w/2,249f,14f,secondary,139f)
        bar(24f,269f,188f,6f,alpha(fg,.13f),accent,knob=4.5f,tap=12f)
    }
}
