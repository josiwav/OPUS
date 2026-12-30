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
    val shell = if (dark) intArrayOf(color("646363"),color("474646"),color("262626"))
        else intArrayOf(color("f7f7f7"),color("eeeeee"),color("acacac"))
    val r = 32f
    box(0f,0f,w,h,r,white,shader=gradient(0f,h,shell[1],shell[0],shell[0],shell[1]))
    val shade = radial(w/2,h*.44f,w*.57f,alpha(shell[2],0f),alpha(shell[2],.04f),shell[2])
    shade.setLocalMatrix(Matrix().apply { setScale(1f,.56f,w/2,h*.44f) })
    box(0f,0f,w,h,r,white,shader=shade)
    box(0f,0f,w,h,r,white,shader=gradient(0f,h,alpha(shell[2],.35f),0,0,alpha(black,.22f)))
    box(0f,0f,w,h,r,white,shader=BitmapShader(grain,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT))
    box(1f,1f,w-2,h-2,r,alpha(white,.14f),1f)
    val sw = if (dark) 242f else 246f
    box(21f,24f,sw+2,185f,7f,0x99ffffff.toInt(),1.5f)
    box(22f,24f,sw,183f,6f,black)
    val glow = if (dark) gradient(30f,201f,color("060606"),color("333334"),color("d7d7d7"))
        else LinearGradient(27f,60f,262f,121f,intArrayOf(color("07090a"),color("1b3441"),color("020303")),null,Shader.TileMode.CLAMP)
    box(27f,30f,sw-10,171f,2f,white,shader=glow)
    for (i in 0..9) box(28f+i,31f+i,sw-12-2*i,169f-2*i,2f,alpha(white,.085f-i*.008f),1.3f)
    val size = if (dark) 124f else 126f
    art(34f,42f,size,size,8f,shadow=6f)
    val x = if (dark) 165f else 168f
    val first = paint(white).apply { typeface=Painter.medium; textSize=19f }.breakText(f.title,true,89f,null)
    val cut = if (first >= f.title.length) first else
        f.title.lastIndexOf(' ',first).takeIf { it > 0 } ?: first
    val one = cut == f.title.length
    text(f.title.take(cut).trimEnd(),x,if (one) 91f else 79f,19f,white,90f,true)
    if (!one) text(f.title.drop(cut).trim(),x,102f,19f,white,90f,true)
    text(f.artist,x,if (one) 115f else 126f,14f,alpha(white,if(dark) .61f else .5f),90f)
    val end = sw+11f
    text(f.elapsed,34f,185f,13f,white,35f)
    text(f.total,end,185f,13f,white,35f,align=Paint.Align.RIGHT)
    bar(70f,185f,end-109f,11.5f,alpha(black,.29f),if (dark) white else color("244455"),tap=40f)
    val cx = w-115
    val cy = h/2
    val wheel = if (dark) gradient(cy-82,cy+82,color("202020"),color("403f42"))
        else gradient(cy-82,cy+82,color("e6e6e6"),color("fdfdfd"))
    dot(cx,cy,83f,alpha(black,.12f),2f)
    dot(cx,cy,82f,white,shader=wheel)
    dot(cx,cy,81.5f,if (dark) 0x99000000.toInt() else 0x99ffffff.toInt(),1.2f)
    dot(cx,cy,31f,white,shader=if (dark) gradient(cy-31,cy+31,color("292929"),color("6e6d70"))
        else gradient(cy-31,cy+31,color("d8d8d8"),color("efefef")))
    dot(cx,cy,31f,white,shader=BitmapShader(grain,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT))
    dot(cx,cy,30f,if(dark) 0xdd000000.toInt() else 0x22ffffff,1.4f)
    dot(cx,cy+1,31f,if(dark) 0x20ffffff else 0x27000000,1f)
    val ink = if (dark) color("e8e8e8") else color("a4a2a4")
    center("MUSIC",cx,cy-63,14.5f,ink,82f)
    skip(cx-64,cy,13f,false,ink,55f,true)
    skip(cx+64,cy,13f,true,ink,55f,true)
    val active = if(f.live) ink else alpha(ink,.46f)
    triangle(cx-7,cy+64,13f,active)
    for (i in 0..1) box(cx+1+i*7,cy+58,4f,12f,.7f,active)
    if (f.live) hit(Action.TOGGLE,cx-32,cy+33,64f,59f)
    // The central button and MUSIC open OPUS via the parent action.
}

private fun Painter.record(x: Float, y: Float, r: Float, deck: Boolean) {
    dot(x,y,r,white,shader=SweepGradient(x,y,intArrayOf(color("131313"),color("303030"),black,
        color("171717"),color("454546"),color("111111"),color("131313")),null))
    for (n in 1..42) dot(x,y,r*(1-n*.017f),if (n%6==0) 0x77000000 else 0x1affffff,.42f)
    dot(x,y,r*.68f,0x66000000)
    if (deck) {
        val a = r*.625f
        art(x-a,y-a,2*a,2*a,a)
    } else {
        dot(x,y,r*.28f,white,shader=gradient(y-r*.28f,y+r*.28f,color("b5c6bd"),color("2f473e")))
        dot(x,y,4f,black)
    }
}

internal fun Painter.deck() {
    box(0f,0f,w,h,32f,white,shader=gradient(0f,h,color("797b80"),color("505156")))
    box(0f,0f,w,h,32f,white,shader=radial(478f,133f,241f,0x4307131b,0x00000000))
    val es = f.spanish
    val state = when {
        !f.live -> "OPUS"
        f.playing -> if(es) "Reproduciendo" else "Playing"
        else -> if(es) "En pausa" else "Paused"
    }
    text(state,27f,39f,19f,0x67ffffff,216f)
    if (f.live) hit(Action.TOGGLE,0f,0f,232f,82f)
    text(if(es) "Abrir OPUS" else "Click to launch app",27f,156f,19f,0x88ffffff.toInt(),215f)
    text(f.title,27f,188f,22f,white,218f,true)
    record(346f,114f,93f,true)
    if (f.live) hit(Action.TOGGLE,254f,20f,184f,187f)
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
    record(121f,111f,100f,false)
    center(f.song?.album.orEmpty(),121f,29f,10f,color("dadada"),92f)
    center(f.elapsed,121f,43f,13f,white,94f,true)
    c.drawArc(64f,54f,178f,168f,180f,180f,false,paint(0x24ffffff,6f))
    c.drawArc(64f,54f,178f,168f,180f,180f*f.progress,false,paint(color("ededed"),6f))
    val sleeve = Path().apply {
        moveTo(16f,101f); lineTo(115f,101f); cubicTo(117f,108f,125f,108f,127f,101f)
        lineTo(226f,101f); lineTo(226f,311f); lineTo(16f,311f); close()
    }
    c.drawPath(sleeve,paint(color("e7e7e7")).apply { setShadowLayer(13f,2f,8f,0xe9000000.toInt()) })
    art(25f,110f,192f,192f,0f)
    c.drawCircle(121f,206f,24f,paint(0x9cffffff.toInt()).apply { setShadowLayer(5f,0f,1f,0x88000000.toInt()) })
    toggle(121f,206f,13f,black,86f)
    // A fine light edge keeps the original dark title readable on a black wallpaper.
    text(f.title,25f,330.7f,17f,alpha(white,.75f),196f,true)
    text(f.title,25f,330f,17f,black,196f,true)
    text(f.artist,25f,350f,14f,white,196f,shadow=true)
    text(f.genre,25f,370f,14f,color("c5c5c5"),196f,shadow=true)
}
