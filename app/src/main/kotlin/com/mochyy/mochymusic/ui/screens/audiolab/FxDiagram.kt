package com.mochyy.mochymusic.ui.screens.audiolab

import android.graphics.Paint
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.stringResource
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.theme.opusColor
import kotlin.math.*

internal enum class Diagram { Room, Mixer, Tail, Orbit, Gain, Stereo, Surround, Rate, Curve }

/** All the illustrations share a 330 by 110 drawing space and the page's text colour. */
@Composable
internal fun FxDiagram(
    diagram: Diagram, active: Boolean,
    amount: Float = 1f, secondary: Float = 1f,
    levels: ((Int) -> Float)? = null,
) {
    val ink = LabColors.Primary
    val paper = LabColors.Stage
    val blue = opusColor(Color(0xFF93C6FF), Color(0xFF09539A))
    val pink = opusColor(Color(0xFFFFB9D6), Color(0xFFA12359))
    val mint = opusColor(Color(0xFF94E5D2), Color(0xFF00735B))
    val gold = opusColor(Color(0xFFFFC45B), Color(0xFF9F5000))
    val ids = when (diagram) {
        Diagram.Room -> listOf(R.string.fx_sources, R.string.fx_listener)
        Diagram.Mixer -> listOf(R.string.fx_input_label, R.string.fx_output_label)
        Diagram.Tail -> listOf(R.string.fx_direct, R.string.fx_tail)
        Diagram.Orbit -> listOf(R.string.fx_around)
        Diagram.Gain -> listOf(R.string.fx_input_label, R.string.fx_adjusted)
        Diagram.Stereo -> listOf(R.string.fx_left_label, R.string.fx_right_label)
        Diagram.Surround -> listOf(R.string.fx_channels)
        Diagram.Rate -> listOf(R.string.fx_speed, R.string.fx_pitch)
        Diagram.Curve -> listOf(R.string.fx_vol_label, R.string.fx_linear, R.string.fx_expo, R.string.fx_control)
    }
    val labels = ids.map { stringResource(it) }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9.5f } }
    PictureCanvas(respectMotion = diagram == Diagram.Tail) { t, clock ->
        val unit = min(size.width/330f, size.height/110f)
        val pulse = if (active) clock.level.level.coerceIn(0f,1f) else 0f
        translate(center.x - 165f*unit, center.y - 55f*unit) {
            scale(unit, unit, Offset.Zero) {
                val faint = ink.copy(alpha=.22f)
                fun label(i: Int, x: Float, y: Float, color: Color = ink) {
                    paint.color = color.toArgb()
                    drawContext.canvas.nativeCanvas.drawText(labels[i],x,y,paint)
                }
                fun line(x: Float, y: Float, u: Float, v: Float, c: Color = faint, w: Float = .65f, dash: Boolean = false) =
                    drawLine(c,Offset(x,y),Offset(u,v),w,pathEffect=if (dash) PathEffect.dashPathEffect(floatArrayOf(3f,3f)) else null)
                fun arrow(x: Float, y: Float, u: Float, v: Float, c: Color) {
                    line(x,y,u,v,c,1f)
                    rotate(atan2(v-y,u-x)*180f/PI.toFloat(),Offset(u,v)) {
                        line(u-5,v-2.5f,u,v,c,1f)
                        line(u-5,v+2.5f,u,v,c,1f)
                    }
                }
                fun box(x: Float,y: Float,w: Float,h: Float,c: Color = faint, r: Float = 6f) =
                    drawRoundRect(c, Offset(x,y), Size(w,h),CornerRadius(r),style=Stroke(.8f))
                fun speaker(x: Float, y: Float, c: Color) {
                    drawRoundRect(paper,Offset(x-10,y-13),Size(20f,26f),CornerRadius(4f))
                    box(x-10,y-13,20f,26f,c,4f)
                    drawCircle(c,1.6f,Offset(x,y-7))
                    drawCircle(c,5.1f+pulse,Offset(x,y+3),style=Stroke(1f))
                    drawCircle(c,1.8f,Offset(x,y+3))
                }
                fun headset(x: Float,y: Float) {
                    drawCircle(paper,10f,Offset(x,y))
                    drawCircle(ink,10f,Offset(x,y),style=Stroke(.7f))
                    drawArc(ink,180f,180f,false, Offset(x-14,y-14),Size(28f,28f),style=Stroke(1.1f))
                    for (dx in listOf(-16,12)) box(x+dx,y-2,4f,9f,ink,1f)
                }
                fun ellipse(rx: Float,ry: Float,y: Float) =
                    drawOval(faint,Offset(165-rx,y-ry),Size(2*rx,2*ry),style=Stroke(.55f))
                fun plot(start: Float, width: Float, c: Color, dashed: Boolean=false, y: (Float)->Float) {
                    val path = Path()
                    for (i in 0..240) {
                        val p=i/240f
                        if (i==0) path.moveTo(start,y(p)) else path.lineTo(start+width*p,y(p))
                    }
                    drawPath(path,c,style=Stroke(1.25f,pathEffect=if(dashed) PathEffect.dashPathEffect(floatArrayOf(3f,2f)) else null))
                }
                when (diagram) {
                    Diagram.Room -> {
                        val back = Offset(158f,11f)
                        for (p in listOf(Offset(77f,26f),back,Offset(239f,36f))) line(p.x,p.y,p.x,p.y+36)
                        line(77f,26f,158f,11f)
                        line(158f,11f,239f,36f)
                        for(i in 0..5) {
                            val x=i*16.2f
                            line(77+x,62f-3*i,158+x,87f-3*i,if (i%5==0) ink else faint)
                            line(77+x,62f+5*i,158+x,47f+5*i,if (i%5==0) ink else faint)
                        }
                        label(0,19f,45f)
                        arrow(61f,41f,86f,45f,blue)
                        line(105f,51f,166f,63f,blue,.8f,true)
                        line(150f,37f,166f,63f,gold,.8f,true)
                        line(211f,51f,166f,63f,mint,.8f,true)
                        speaker(103f,48f,blue)
                        speaker(149f,35f,gold)
                        speaker(211f,49f,mint)
                        scale(.66f,.66f,Offset(166f,62f)) { headset(166f,62f) }
                        arrow(247f,73f,183f,67f,ink)
                        label(1,253f,75f)
                    }
                    Diagram.Mixer -> {
                        for(i in 0..1) {
                            val x=59f+146*i
                            val c=if (i==0) blue else mint
                            box(x,16f,46f,68f)
                            val count=((levels?.invoke(i) ?: 0f)*14).roundToInt().coerceIn(1,14)
                            repeat(14) { n ->
                                val y=77f-n*4.1f
                                box(x+11,y,22f,2.4f,if (n<count) c else faint,1f)
                                if(n<count) line(x+12,y+1,x+32,y+1,c,2f)
                                line(x+36,y+1,x+40,y+1)
                            }
                            label(i,x+4,99f)
                        }
                        arrow(114f,50f,137f,50f,blue)
                        arrow(175f,50f,198f,50f,mint)
                        box(139f,30f,34f,40f,ink)
                        repeat(3) { i ->
                            val x=148f+i*8
                            line(x,38f,x,62f)
                            drawCircle(ink,2.4f,Offset(x,44f+i*6))
                        }
                    }
                    Diagram.Tail -> {
                        speaker(33f,54f,blue)
                        arrow(48f,54f,76f,54f,blue)
                        line(87f,69f,298f,69f)
                        // An illustrative impulse and delayed echoes, independent of playback.
                        val phase = (t % 2.8f) / 2.8f
                        val decay = if (active) 3.8f - amount * 1.6f else 3.1f
                        val front = phase * 1.45f
                        val fade = ((1f - phase) * 6f).coerceIn(0f, 1f)
                        repeat(8) { i ->
                            val x = 88f + 24f * i
                            val age = front - i / 8f
                            val echo = if (age < 0f) 0f else exp(-6f * age) * fade
                            val color = if (i == 0) blue else if (i < 4) pink else gold
                            val height = (21f + 24f * echo) * exp(-decay * i / 8)
                            val c = color.copy(alpha = .45f + .55f * echo)
                            line(x, 69f, x, 69f - height, c, 1.6f)
                            line(x, 69f - height, x + 4, 69f, c)
                            if (echo > .03f) drawCircle(c, 2.5f * echo, Offset(x, 69f - height))
                        }
                        plot(92f, 206f, pink) { u ->
                            val arrival = (1f - abs(front - u) * 5f).coerceAtLeast(0f)
                            69f + (7f + 12f * arrival) * sin(u * 52f - phase * 4f * PI.toFloat()) * exp(-u * decay)
                        }
                        label(0,70f,91f)
                        label(1,155f,91f)
                    }
                    Diagram.Orbit -> {
                        ellipse(96f,33f,60f)
                        ellipse(76f,24f,58f)
                        headset(165f,55f)
                        val phase = if(active) t*amount*6.283185f else 0f
                        listOf(3.6f,4.03f,4.57f,5.04f,5.42f,5.84f,6.3f,.45f,1.21f).forEachIndexed { i, a ->
                            val x=165+96*cos(a+phase)
                            val y=55+33*sin(a+phase)
                            drawCircle(if(i<6) blue else pink,2.2f+if(active) secondary*.5f else 0f, Offset(x,y))
                        }
                        arrow(218f,83f,245f,76f,pink)
                        label(0,12f,99f)
                    }
                    Diagram.Gain, Diagram.Rate -> {
                        val rate=diagram==Diagram.Rate
                        repeat(2) { i ->
                            val x=if (rate) 30f+i*152 else 23f+i*159
                            val c=if(i==0) blue else if(rate) pink else mint
                            if (rate) {
                                box(x,19f,117f,60f)
                                repeat(11) { line(x+7+it*10,27f,x+7+it*10,72f) }
                                if(i==0) arrow(x+37,33f,x+80,33f,c)
                                else line(x+58,29f,x+58,69f,c,.85f,true)
                            }
                            val cycles=if(!rate) 58f else 49f * (if(i==0) amount else secondary).coerceIn(.55f,1.8f)
                            val amplitude=if(rate) 10f else if(i==0) 11f else if(active) 12f+amount else 14f
                            plot(x+if(rate) 10 else 4,if(rate) 97f else 114f,c) {
                                49f + (amplitude+pulse*3)*sin(cycles*it)*(if(rate) .88f else .79f-.32f*cos(it*42))
                            }
                            label(i,x,96f)
                        }
                        if(!rate) arrow(145f,49f,172f,49f,ink)
                    }
                    Diagram.Stereo, Diagram.Surround -> {
                        val surround=diagram==Diagram.Surround
                        ellipse(111f,28f,56f)
                        ellipse(82f,23f,56f)
                        if(surround) {
                            listOf(81f to 42f,117f to 28f,114f to 65f,216f to 64f,229f to 27f,250f to 45f).forEachIndexed { i, (x,y) ->
                                val c=listOf(blue,mint,gold,pink,blue,mint)[i]
                                line(x,y,165f,55f,c,.7f,true)
                                scale(.9f,.9f,Offset(x,y)) { speaker(x,y,c) }
                            }
                            label(0,202f,99f)
                        } else {
                            speaker(84f,37f,blue)
                            speaker(246f,37f,pink)
                            arrow(102f,42f,142f,53f,blue)
                            arrow(228f,42f,188f,53f,pink)
                            label(0,59f,95f)
                            label(1,225f,95f)
                        }
                        headset(165f,55f)
                    }
                    Diagram.Curve -> {
                        repeat(6) { line(47f,85f-it*11,274f,85f-it*11) }
                        repeat(6) { line(47f+it*44,85f,47f+it*44,23f) }
                        line(47f,86f,47f,22f,ink)
                        line(47f,86f,273f,86f,ink)
                        line(47f,85f,269f,25f,ink,1.25f)
                        plot(47f,222f,pink,true) { 85f-60f*it.pow(amount) }
                        label(0,46f,15f)
                        label(1,91f,47f)
                        label(2,155f,70f,pink)
                        label(3,238f,102f)
                    }
                }
            }
        }
    }
}
