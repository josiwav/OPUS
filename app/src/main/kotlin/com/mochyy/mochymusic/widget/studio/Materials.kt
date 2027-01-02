package com.mochyy.mochymusic.widget.studio

import android.graphics.*
import kotlin.math.*

/** Reusable fine grain, anchored to the case, never regenerated for progress ticks. */
private val grain by lazy {
    val random = java.util.Random(117)
    Bitmap.createBitmap(IntArray(192*192) {
        val n = random.nextInt(256)
        Color.argb(13,n,n,n)
    },192,192,Bitmap.Config.ARGB_8888)
}

internal fun Painter.classic() {
    val dark = d == Design.W07
    val r = 32f
    val metal = if (dark) intArrayOf(color("353537"),color("5a595c"),color("656568"),color("414144"),color("212124"))
        else intArrayOf(color("c9c9ca"),color("e7e7e8"),color("f5f5f6"),color("dededf"),color("a7a7a8"))
    box(0f,0f,w,h,r,white,shader=gradient(0f,h,*metal))
    val bevel = if (dark) .42f else .20f
    box(0f,0f,w,h,r,white,shader=LinearGradient(0f,0f,w,0f,
        intArrayOf(alpha(black,bevel),0,0,alpha(black,bevel)),
        floatArrayOf(0f,.085f,.90f,1f),Shader.TileMode.CLAMP))
    box(0f,0f,w,h,r,white,shader=radial(80f,26f,w*.8f,alpha(white,if(dark) .08f else .42f),0))
    box(0f,0f,w,h,r,white,shader=BitmapShader(grain,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT))
    box(1.1f,1.1f,w-2.2f,h-2.2f,r,alpha(white,.48f),1.4f)
    box(3f,3f,w-6,h-6,r-2,alpha(black,.08f),2f)
    val sw = if (dark) 242f else 246f
    box(20f,24f,sw+4,187f,8f,alpha(white,.68f))
    box(21f,23f,sw+2,185f,7f,white,shader=gradient(23f,208f,black,color("47474a"),black))
    box(22f,24f,sw,183f,6f,black)
    val glow = gradient(30f,201f, f.palette.tint(black,.26f), f.palette.top,
        f.palette.mid, androidx.core.graphics.ColorUtils.blendARGB(f.palette.bottom,f.palette.accent,.44f))
    if (f.live) hit(Action.PLAYER,22f,24f,sw,140f)
    box(27f,30f,sw-10,171f,3f,white,shader=glow)
    box(27f,30f,sw-10,171f,3f,white,shader=radial(69f,188f,177f,alpha(f.palette.accent,.29f),0))
    box(27f,30f,sw-10,171f,3f,white,shader=gradient(158f,201f,0,alpha(black,.37f)))
    for (i in 0..8) box(28f+i,31f+i,sw-12-2*i,169f-2*i,2f,alpha(black,.17f-i*.018f),1.7f)
    box(27f,30f,sw-10,171f,3f,alpha(white,.14f),1f)
    val size = if (dark) 124f else 126f
    art(34f,42f,size,size,8f,shadow=6f)
    val x = if (dark) 165f else 168f
    val first = paint(white).apply { typeface=Painter.medium; textSize=19f }.breakText(f.title,true,89f,null)
    val cut = if (first >= f.title.length) first else
        f.title.lastIndexOf(' ',first).takeIf { it > 0 } ?: first
    val one = cut == f.title.length
    text(f.title.take(cut).trimEnd(),x,if (one) 91f else 79f,19f,white,90f,true)
    if (!one) text(f.title.drop(cut).trim(),x,102f,19f,white,90f,true)
    text(f.artist,x,if (one) 115f else 126f,14f,alpha(white,.81f),90f)
    val end = sw+11f
    text(f.elapsed,34f,185f,13f,white,35f)
    text(f.total,end,185f,13f,white,35f,align=Paint.Align.RIGHT)
    bar(70f,185f,end-109f,11.5f,alpha(black,.35f),alpha(f.palette.accent,.84f),tap=40f)
    val cx = w-115
    val cy = h/2
    val wheel = if (dark) gradient(cy-82,cy+82,color("202020"),color("403f42"))
        else gradient(cy-82,cy+82,color("e6e6e6"),color("fdfdfd"))
    dot(cx,cy+1,83.2f,alpha(white,.66f),1.8f)
    dot(cx,cy-.5f,82.7f,alpha(black,if(dark) .61f else .21f),1.8f)
    dot(cx,cy,82f,white,shader=wheel)
    dot(cx,cy,81.5f,if (dark) 0x99000000.toInt() else 0x99ffffff.toInt(),1.2f)
    dot(cx,cy,80f,alpha(white,.15f),1f)
    dot(cx,cy+1,31.3f,alpha(black,.36f),2f)
    dot(cx,cy,31f,white,shader=if (dark) gradient(cy-31,cy+31,color("292929"),color("6e6d70"))
        else gradient(cy-31,cy+31,color("d8d8d8"),color("efefef")))
    dot(cx,cy,31f,white,shader=BitmapShader(grain,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT))
    dot(cx,cy,30f,if(dark) 0xdd000000.toInt() else 0x22ffffff,1.4f)
    dot(cx,cy+1,31f,if(dark) 0x20ffffff else 0x27000000,1f)
    val ink = if (dark) color("e8e8e8") else color("606063")
    center("MUSIC",cx,cy-63,14.5f,ink,82f)
    skip(cx-64,cy,13f,false,ink,55f,true)
    skip(cx+64,cy,13f,true,ink,55f,true)
    val active = if(f.live) ink else alpha(ink,.46f)
    triangle(cx-7,cy+64,13f,active)
    for (i in 0..1) box(cx+1+i*7,cy+58,4f,12f,.7f,active)
    if (f.live) hit(Action.TOGGLE,cx-32,cy+33,64f,59f)
    hit(Action.VINTAGE_LIBRARY,cx-47,cy-89,94f,54f)
    hit(Action.VINTAGE_PLAYER,cx-32,cy-32,64f,64f)
}

internal fun Painter.record(x: Float, y: Float, r: Float, deck: Boolean) {
    dot(x,y,r,white,shader=SweepGradient(x,y,intArrayOf(color("131313"),color("303030"),black,
        color("171717"),color("454546"),color("111111"),color("131313")),null))
    dot(x,y,r*.985f,alpha(white,.21f),.8f)
    for (n in 1..44) {
        val t = 1f-n*.014f
        dot(x,y,r*t,if (n%8==0) 0xab000000.toInt() else 0x29ffffff,.46f)
        if (n%8==0) dot(x,y,r*t-1,0x44ffffff,.45f)
    }
    dot(x,y,r*.41f,0xb0000000.toInt())
    dot(x,y,r*.382f,0x50ffffff,.6f)
    if (deck) {
        val a = r*.355f
        art(x-a,y-a,2*a,2*a,a)
        dot(x,y,3.3f,black)
        dot(x-.4f,y-.6f,2.1f,white,shader=radial(x-1,y-1,3f,white,color("57575a")))
    } else {
        dot(x,y,r*.28f,white,shader=gradient(y-r*.28f,y+r*.28f,f.palette.top,f.palette.bottom))
        dot(x,y,4f,black)
    }
}

internal fun Painter.deck() {
    box(0f,0f,w,h,32f,white,shader=ambient(color("202124"),.8f))
    box(0f,0f,w,h,32f,white,shader=radial(478f,133f,241f,alpha(f.palette.top,.4f),0))
    val state = when {
        !f.live -> "OPUS"
        f.playing -> logo.label(com.mochyy.mochymusic.R.string.now_playing)
        else -> logo.label(com.mochyy.mochymusic.R.string.rc_new_paused)
    }
    text(state,27f,28f,17f,alpha(white,.8f),216f)
    if (f.live) {
        hit(Action.TOGGLE,0f,0f,232f,52f)
        hit(Action.LYRICS,0f,52f,240f,91f)
        hit(Action.PLAYER,0f,143f,242f,86f)
        hit(Action.TOGGLE,253f,20f,186f,187f)
    }
    lyrics(27f,96f,213f,27f,17f)
    text(f.artist,27f,164f,17f,alpha(white,.77f),215f)
    text(f.title,27f,193f,22f,white,218f,true)
    disc(346f,114f,93f,true)
    c.save()
    if (f.playing) c.rotate(22f,436f,24f)
    val arm = Path().apply {
        moveTo(443f,31f); lineTo(438f,66f)
        cubicTo(438f,78f,461f,122f,458f,142f)
    }
    c.drawPath(arm,paint(0x99000000.toInt(),6f).apply { setShadowLayer(3f,2f,3f,black) })
    c.drawPath(arm,paint(color("a7a7a8"),3.5f))
    c.translate(-1f,0f); c.drawPath(arm,paint(white,1f))
    line(458f,146f,455f,158f,6f,black)
    line(459f,146f,456f,158f,1f,color("a4a4a4"))
    line(439f,37f,435f,64f,1.3f,alpha(white,.8f))
    c.rotate(14f,456f,148f)
    box(451f,142f,10f,21f,1.4f,color("161619"))
    box(452f,143f,7f,15f,1f,white,shader=gradient(143f,158f,color("aaaaad"),color("505055")))
    line(453f,163f,451f,166f,1.4f,white)
    c.restore()
    dot(436f,25f,19f,0xaa000000.toInt())
    dot(436f,24f,19f,white,shader=radial(431f,16f,26f,white,color("727378"),color("bcbcbe")))
    repeat(14) {
        line(436f,13f,436f,17f,1.5f,0x99000000.toInt())
        c.rotate(360f/14,436f,24f)
    }
    dot(436f,24f,8f,0xff303038.toInt(),2f)
    dot(436f,24f,4f,0xff5b5b60.toInt())
}

internal fun Painter.sleeve() {
    val cx = w/2
    disc(cx,110f,108f,false)
    if (f.live) {
        hit(Action.TOGGLE,43f,4f,214f,91f)
        hit(Action.PLAYER,46f,245f,208f,48f)
    }
    center(f.title,cx,22f,13f,white,104f,true)
    center(f.elapsed,cx,39f,15f,white,96f,true)
    c.drawArc(cx-55,49f,cx+55,159f,180f,180f,false,paint(0x3cffffff,6f))
    c.drawArc(cx-55,49f,cx+55,159f,180f,180f*f.progress,false,paint(white,6f))
    val sleeve = Path().apply {
        moveTo(45f,96f); lineTo(144f,96f); cubicTo(146f,103f,154f,103f,156f,96f)
        lineTo(255f,96f); lineTo(255f,296f); lineTo(45f,296f); close()
    }
    c.drawPath(sleeve,paint(f.palette.tint(white,.17f)).apply { setShadowLayer(5f,0f,1f,0xa0000000.toInt()) })
    art(53f,104f,194f,184f,0f)
    box(53f,226f,194f,62f,0f,white,shader=gradient(226f,288f,0,0xe8000000.toInt()))
    center(f.artist,cx,if(f.genre.isBlank()) 273f else 260f,15f,white,182f,true)
    if (f.genre.isNotBlank()) center(f.genre,cx,278f,11f,alpha(white,.9f),182f)
    c.drawCircle(cx,191f,24f,paint(0xbaffffff.toInt()).apply { setShadowLayer(5f,0f,1f,0x88000000.toInt()) })
    toggle(cx,191f,16f,black,86f)
}
