package com.mochyy.mochymusic.widget.studio

import android.graphics.*
import com.mochyy.mochymusic.R

internal fun Painter.chromatic() {
    val square = d == Design.W01
    val rad = if (square) 85f else 37f
    glass(rad)
    if (square) {
        art(40f,55f,252f,252f,32f,shadow=21f)
        symbol(455f,102f,119f)
        text(f.title,42f,349f,40f,white,489f,true)
        text(f.artist,42f,408f,38f,alpha(white,.8f),490f)
        box(37f,457f,257f,92f,46f,alpha(white,.18f))
        val ink = if (f.live) white else alpha(white,.56f)
        icon(if (f.playing) R.drawable.podium_pause else R.drawable.podium_play,96f,503f,52f,ink)
        center(if (f.playing) "Pause" else "Play",195f,503f,38f,ink,146f,true)
        if (f.live) hit(Action.TOGGLE,28f,446f,277f,120f)
        output(461f,503f,98f,white,150f)
    } else {
        art(25f,25f,191f,191f,15f,shadow=15f)
        symbol(466f,29f,44f)
        center(f.title,361f,68f,19f,white,236f,true)
        center(f.artist,361f,96f,18f,alpha(white,.8f),236f)
        transport(361f,152f,70f,27f,white,63f)
        bar(236f,192f,249f,8.5f,alpha(white,.25f),white,tap=22f)
        text(f.elapsed,238f,207f,12.5f,white,90f)
        text(f.total,482f,207f,12.5f,white,90f,align=Paint.Align.RIGHT)
    }
}

internal fun Painter.folder() {
    box(240f,38f,272f,93f,53f,sky,shader=brand(330f,38f,180f))
    if (f.clock.isNotBlank()) {
        box(369f,49f,108f,36f,18f,0xac000000.toInt())
        center(f.clock,423f,67f,19f,white,100f,true)
    }
    val path = Path().apply {
        moveTo(0f,58f); quadTo(0f,0f,59f,0f); lineTo(234f,0f)
        cubicTo(324f,0f,297f,94f,398f,94f)
        lineTo(499f,94f); quadTo(558f,94f,558f,157f)
        lineTo(558f,540f); quadTo(558f,600f,496f,600f)
        lineTo(62f,600f); quadTo(0f,600f,0f,540f); close()
    }
    c.drawPath(path,paint(black))
    symbol(84f,62f,78f)
    text("OPUS",138f,62f,32f,white,122f,true)
    c.drawRoundRect(29f,139f,529f,280f,26f,26f,paint(color("19191a")).apply {
        setShadowLayer(14f,1f,6f,0x99000000.toInt())
    })
    art(47f,153f,111f,111f,19f)
    lyrics(177f,211f,333f,34f,19f)
    if (f.live) {
        hit(Action.PLAYER,29f,139f,141f,141f)
        hit(Action.LYRICS,170f,139f,359f,141f)
        hit(Action.PLAYER,30f,286f,498f,104f)
    }
    val source = when (f.source) {
        Source.LOCAL -> logo.label(R.string.opus_playback_local)
        Source.DOWNLOAD -> logo.label(R.string.studio_download)
        Source.CACHE -> logo.label(R.string.tv_cached)
        Source.ONLINE -> logo.label(R.string.opus_playback_online)
        null -> ""
    }
    if (source.isNotBlank()) {
        box(404f,121f,114f,35f,17f,deep)
        center(source,461f,138f,17f,white,104f,true)
    }
    center(f.title,279f,328f,25f,white,478f,true)
    center(f.artist,279f,368f,21f,alpha(white,.74f),478f)
    bar(48f,426f,462f,4f,color("555555"),white,knob=5.5f,tap=50f)
    text(f.elapsed+" / "+f.total,510f,452f,17f,0xccffffff.toInt(),240f,align=Paint.Align.RIGHT)
    dot(279f,517f,31f,blue,shader=brand(248f,507f,62f))
    skip(147f,517f,30f,false,white,92f,true)
    toggle(279f,517f,25f,white,92f)
    skip(411f,517f,30f,true,white,92f,true)
}

internal fun Painter.horizontal() {
    val dark = d == Design.W03
    val pearl = d == Design.W05
    val ink = if (dark) color("ebebeb") else color("090909")
    val muted = if (dark) color("adacaf") else alpha(ink,.78f)
    val r = if (pearl) 13f else 36f
    if (pearl) {
        box(0f,0f,w,h,r,white,shader=LinearGradient(0f,0f,w,h,
            f.palette.shades(white,.31f),null,Shader.TileMode.CLAMP))
        box(0f,0f,w,h,r,white,shader=radial(65f,135f,150f,alpha(white,.46f),0))
        box(0f,0f,w,h,r,white,shader=radial(406f,208f,121f,alpha(f.palette.bottom,.16f),0))
    } else if (dark) box(0f,0f,w,h,r,charcoal)
    else box(0f,0f,w,h,r,white,shader=ambient(white,.39f))
    val a = if (dark) 81f else if (pearl) 89f else 77f
    val x = if (pearl) 12f else 19f
    val y = if (pearl) 15f else 20f
    val font = if (dark) 22f else if (pearl) 26f else 19f
    val left = x+a+font*.75f
    art(x,y,a,a,11f,shadow=if (dark) 15f else 0f)
    text(f.title,left,y+a/2-font*.6f,font,ink,w-left-80,true)
    text(f.artist,left,y+a/2+font*.6f,font,muted,w-left-80)
    val mx = w-49
    val my = if (dark) 55f else if(pearl) 49f else 54f
    hit(Action.EQUALIZER,mx-42,my-40,84f,80f)
    // A transport-state glyph. Its bars do not represent an audio level.
    val bars = if (dark) listOf(8,9,15,6,4,3) else listOf(13,17,25,23,17,14)
    if (!animated || !f.playing) bars.forEachIndexed { i, n ->
        val height = if (!f.playing) 3f else n.toFloat()
        box(mx+(i-2.5f)*5.5f-1.5f,my-height/2,3f,height,1.5f,alpha(ink,.73f))
    }
    val by = if (dark) 143f else if (pearl) 134f else 122f
    val sx = if (dark) 80f else if (pearl) 79f else 76f
    val ex = if (dark) 440f else if (pearl) 470f else 446f
    center(f.elapsed,sx*.55f,by,16f,muted,sx-10)
    center(f.remaining,(w+ex)/2,by,16f,muted,w-ex-8)
    bar(sx,by,ex-sx,if (pearl) 11f else 9.5f,alpha(ink,.2f),if (dark) muted else alpha(ink,.48f),tap=36f)
    val cy = if (dark) 216f else if (pearl) 197f else 177f
    transport(w/2,cy,if (pearl) 117f else 108f,if(dark) 43f else 40f,ink,72f)
    output(mx,cy,if (pearl) 40f else 36f,alpha(ink,.81f),72f)
}

internal fun Painter.volume() {
    box(0f,0f,w,h,34f,white,shader=LinearGradient(0f,0f,w,h,
        f.palette.shades(black,.67f),null,Shader.TileMode.CLAMP))
    box(0f,0f,w,h,34f,white,shader=radial(142f,180f,245f,alpha(f.palette.top,.55f),0))
    box(0f,0f,w,h,34f,white,shader=radial(405f,142f,139f,alpha(f.palette.bottom,.36f),0))
    art(19f,19f,221f,221f,11f)
    text(f.title,259f,27f,12.5f,white,252f,true)
    text(f.artist,259f,42f,12.5f,alpha(white,.76f),252f)
    bar(259f,67f,254f,6f,0x36ffffff,color("bcbcbc"),tap=32f)
    text(f.elapsed,259f,82f,10f,color("c1c1c1"),80f)
    text(f.remaining,513f,82f,10f,color("c1c1c1"),80f,align=Paint.Align.RIGHT)
    transport(386f,132f,54f,27f,white,53f)
    val edge = color("79797a")
    speaker(264f,196f,13f,edge,false)
    speaker(500f,196f,13f,edge,true)
    bar(279f,196f,206f,6f,0x3effffff,color("bebec1"),f.volume ?: 0f,seek=false)
    if (!f.fixed) {
        hit(Action.LESS,242f,174f,48f,42f)
        hit(Action.MORE,479f,174f,52f,42f)
    }
    hit(Action.VOLUME,290f,174f,189f,42f)
    val bluetooth = f.output == Output.BLUETOOTH
    val span = (paint(white).apply { textSize=11f }.measureText(f.device)+if (bluetooth) 53 else 43).coerceIn(70f,241f)
    val x = 386f-span/2
    box(x,215f,span,26f,13f,0x20ffffff)
    val deviceIcon = when (f.output) {
        Output.PHONE -> R.drawable.podium_phone_output
        Output.WIRED -> R.drawable.podium_headphones
        Output.BLUETOOTH -> R.drawable.podium_bluetooth
        else -> R.drawable.podium_volume_up
    }
    icon(deviceIcon,x+15,228f,16f,white)
    val padding = if(bluetooth) 39 else 29
    text(f.device,x+padding,228f,11f,white,span-padding-6)
    hit(Action.OUTPUT,x,216f,span,42f)
}
