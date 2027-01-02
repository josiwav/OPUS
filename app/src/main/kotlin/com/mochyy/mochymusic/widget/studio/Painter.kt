package com.mochyy.mochymusic.widget.studio

import android.content.Context
import android.graphics.*
import androidx.core.content.ContextCompat
import com.mochyy.mochymusic.R
import android.text.TextPaint
import kotlin.math.*

internal fun color(hex: String) = Color.parseColor("#" + hex)
internal fun alpha(c: Int, a: Float) = (c and 0xffffff) or ((a.coerceIn(0f,1f)*255).roundToInt() shl 24)
internal const val white = Color.WHITE
internal const val black = Color.BLACK

/** Shared, immutable masks of the same vectors used in OPUS. Drawable instances are never shared across threads. */
internal class WidgetArt(private val context: Context) {
    fun label(@androidx.annotation.StringRes id: Int): String = context.getString(id)
    private val masks = mutableMapOf<Int,Bitmap>()
    @Synchronized fun mask(id: Int) = masks.getOrPut(id) {
        val size = if (id == R.drawable.ic_launcher_mark) 192 else 112
        val drawable = requireNotNull(ContextCompat.getDrawable(context,id)).mutate()
        Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { mask ->
            drawable.setBounds(0, 0, size, size)
            drawable.draw(Canvas(mask))
        }
    }
}

/** The same renderer supplies the home screen and the live catalogue. Hotspots stay in artwork coordinates. */
internal class Painter(val d: Design, val f: Frame, width: Int, val logo: WidgetArt, val animated: Boolean = false) {
    val w = d.w.toFloat()
    val h = d.h.toFloat()
    private val bitmap = Bitmap.createBitmap(width, (width/d.ratio).roundToInt(), Bitmap.Config.ARGB_8888)
    val c = Canvas(bitmap).apply { scale(width/w, bitmap.height/h) }
    val targets = mutableListOf<Target>()
    private val p = TextPaint()
    fun render(): Drawing {
        when (d) {
            Design.W01, Design.W13 -> chromatic()
            Design.W02 -> folder()
            Design.W03, Design.W04, Design.W05 -> horizontal()
            Design.W06, Design.W07 -> classic()
            Design.W08 -> volume()
            Design.W09 -> deck()
            Design.W10 -> immersive()
            Design.W11A, Design.W11D, Design.W11B, Design.W11C -> cards()
            Design.W12 -> sleeve()
        }
        return Drawing(bitmap, targets)
    }

    fun paint(col: Int, stroke: Float = 0f, fill: Shader? = null): TextPaint = p.apply {
        reset()
        isAntiAlias = true
        isFilterBitmap = true
        isSubpixelText = true
        color = col
        shader = fill
        if (stroke > 0) {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
    }
    fun gradient(y: Float, end: Float, vararg colors: Int) =
        LinearGradient(0f,y,0f,end,colors,null,Shader.TileMode.CLAMP)
    fun radial(x: Float, y: Float, r: Float, vararg colors: Int) =
        RadialGradient(x,y,r,colors,null,Shader.TileMode.CLAMP)
    fun box(x: Float, y: Float, width: Float, height: Float, r: Float, col: Int,
            stroke: Float = 0f, shader: Shader? = null) =
        c.drawRoundRect(x,y,x+width,y+height,r,r,paint(col,stroke,shader))
    fun dot(x: Float, y: Float, r: Float, col: Int, stroke: Float = 0f, shader: Shader? = null) =
        c.drawCircle(x,y,r,paint(col,stroke,shader))
    fun line(x: Float, y: Float, x2: Float, y2: Float, weight: Float, col: Int) =
        c.drawLine(x,y,x2,y2,paint(col,weight))
    fun text(value: String, x: Float, y: Float, size: Float, col: Int, width: Float,
             bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT, shadow: Boolean = false, face: Typeface? = null,
             outline: Int? = null) {
        if (value.isBlank() || width <= 0) return
        val tp = paint(col).apply {
            typeface = face ?: if (bold) medium else Typeface.DEFAULT
            textSize = size
            textAlign = align
            if (shadow) setShadowLayer(3f,0f,1f,0x99000000.toInt())
        }
        val clean = value.replace('\n', ' ')
        val label = if (tp.measureText(clean) <= width) clean else {
            val limit = width - tp.measureText("…")
            if (limit <= 0) return
            var n = tp.breakText(clean, true, limit, null)
            if (n > 0 && clean[n - 1].isHighSurrogate()) n--
            clean.take(n).trimEnd() + "…"
        }
        val start = when (align) {
            Paint.Align.CENTER -> x-width/2
            Paint.Align.RIGHT -> x-width
            else -> x
        }
        c.save()
        val edge = if (outline == null) 0f else 1.5f
        c.clipRect(start-edge,0f,start+width+edge,h)
        val baseline = y-(tp.ascent()+tp.descent())/2
        if (outline != null) {
            tp.style = Paint.Style.STROKE
            tp.strokeJoin = Paint.Join.ROUND
            tp.strokeWidth = 2.4f
            tp.color = outline
            c.drawText(label,x,baseline,tp)
            tp.style = Paint.Style.FILL
            tp.color = col
        }
        c.drawText(label,x,baseline,tp)
        c.restore()
    }
    fun center(value: String, x: Float, y: Float, size: Float, col: Int, width: Float, bold: Boolean = false) =
        text(value,x,y,size,col,width,bold,Paint.Align.CENTER)

    fun art(x: Float, y: Float, width: Float, height: Float, r: Float,
            image: Bitmap? = f.song?.cover, shadow: Float = 0f) {
        val rect = RectF(x,y,x+width,y+height)
        if (shadow > 0) c.drawRoundRect(rect,r,r,paint(0x44000000).apply {
            setShadowLayer(shadow,0f,shadow*.25f,0x99000000.toInt())
        })
        if (image == null) {
            box(x,y,width,height,r,black,shader=gradient(y,y+height,color("393840"),color("14141a")))
            c.drawBitmap(logo.mask(R.drawable.ic_launcher_mark),null,rect,paint(white).apply { alpha = 155 })
            return
        }
        val scale = max(width/image.width,height/image.height)
        val brush = BitmapShader(image,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply {
                setScale(scale,scale)
                postTranslate(rect.centerX()-image.width*scale/2,rect.centerY()-image.height*scale/2)
            })
        }
        box(x,y,width,height,r,white,shader=brush)
    }
    fun disc(x: Float, y: Float, radius: Float, deck: Boolean) {
        if (!animated || !f.playing) return record(x,y,radius,deck)
        // The launcher's rotating image sits under this cut-out. Arm, progress and jacket stay still.
        c.drawCircle(x,y,radius,paint(black).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) })
    }

    fun hit(action: Action, x: Float, y: Float, width: Float, height: Float, value: Int = 0) {
        targets.add(Target(action,x.coerceAtLeast(0f),y.coerceAtLeast(0f),min(x+width,w),min(y+height,h),value))
    }
    fun bar(x: Float, y: Float, width: Float, height: Float, track: Int, fill: Int,
            fraction: Float = f.progress, knob: Float = 0f, seek: Boolean = true, tap: Float = 28f) {
        box(x,y-height/2,width,height,height/2,track)
        if (fraction > 0f) {
            c.save()
            c.clipRect(x,y-height,x+width*fraction,y+height)
            box(x,y-height/2,width,height,height/2,fill)
            c.restore()
        }
        if (knob > 0 && f.duration > 0) dot(x+width*fraction,y,knob,fill)
        if (seek && f.seekable && f.duration > 0) {
            for (n in 0..7) hit(Action.SEEK,x+n*width/8,y-tap/2,width/8,tap,n)
        }
    }

    fun icon(id: Int, x: Float, y: Float, size: Float, col: Int) {
        val r = size/2
        val brush = paint(white).apply {
            colorFilter = PorterDuffColorFilter(col,PorterDuff.Mode.SRC_IN)
        }
        c.drawBitmap(logo.mask(id),null,RectF(x-r,y-r,x+r,y+r),brush)
    }
    fun symbol(x: Float, y: Float, width: Float) {
        // The adaptive foreground has 220 units of padding on each side of its 1080-unit viewport.
        icon(R.drawable.ic_launcher_mark,x,y,width*1080/640,white)
    }
    fun triangle(x: Float, y: Float, size: Float, col: Int) {
        val tri = Path().apply {
            moveTo(x-size*.39f,y-size*.5f)
            lineTo(x+size*.47f,y)
            lineTo(x-size*.39f,y+size*.5f)
            close()
        }
        c.drawPath(tri,paint(col).apply { pathEffect = CornerPathEffect(size*.093f) })
    }
    fun toggle(x: Float, y: Float, size: Float, col: Int, touch: Float = size*2, forced: Boolean? = null) {
        val ink = if (f.live) col else alpha(col,.4f)
        icon(if (forced ?: f.playing) R.drawable.podium_pause else R.drawable.podium_play,x,y,size*1.15f,ink)
        if (f.live) hit(Action.TOGGLE,x-touch/2,y-touch/2,touch,touch)
    }
    fun skip(x: Float, y: Float, size: Float, next: Boolean, col: Int, touch: Float, single: Boolean = false) {
        val enabled = if (next) f.next else f.previous
        val ink = if (enabled) col else alpha(col,.31f)
        if (d == Design.W06 || d == Design.W07) {
            c.save()
            if (!next) c.scale(-1f,1f,x,y)
            triangle(x-size*.13f,y,size,ink)
            box(x+size*.31f,y-size/2,size*.15f,size,size*.04f,ink)
            c.restore()
        } else {
            icon(if (next) R.drawable.podium_next else R.drawable.podium_previous,
                x,y,size*(if(single) 1.24f else 1.68f),ink)
        }
        if (enabled) hit(if (next) Action.NEXT else Action.BACK,x-touch/2,y-touch/2,touch,touch)
    }
    fun transport(x: Float,y: Float,spacing: Float,size: Float,col: Int,touch: Float,single: Boolean=false) {
        skip(x-spacing,y,size*(if(single) .88f else .61f),false,col,touch,single)
        toggle(x,y,size,col,touch)
        skip(x+spacing,y,size*(if(single) .88f else .61f),true,col,touch,single)
    }

    fun output(x: Float, y: Float, size: Float, col: Int, touch: Float) {
        if (f.headphones) {
            icon(R.drawable.podium_headphones,x,y,size,col)
            hit(Action.OUTPUT,x-touch/2,y-touch/2,touch,touch)
            return
        }
        c.save()
        c.translate(x,y)
        c.scale(size/100f,size/100f)
        for (r in listOf(46f,28f)) c.drawArc(-r,-r,r,r,137f,266f,false,paint(col,7f))
        dot(0f,0f,9f,col,7f)
        c.drawPath(Path().apply {
            moveTo(-29f,39f); lineTo(0f,14f); lineTo(29f,39f); quadTo(0f,58f,-29f,39f); close()
        },paint(col).apply { pathEffect=CornerPathEffect(4f) })
        c.restore()
        hit(Action.OUTPUT,x-touch/2,y-touch/2,touch,touch)
    }
    fun speaker(x: Float, y: Float, size: Float, col: Int, loud: Boolean) {
        icon(if (loud) R.drawable.podium_volume_up else R.drawable.podium_volume_down,x,y,size*1.28f,col)
    }
    companion object {
        val medium: Typeface = Typeface.create("sans-serif-medium",Typeface.NORMAL)
        @Volatile var sung: Typeface = Typeface.DEFAULT_BOLD
        @Volatile var resting: Typeface = Typeface.DEFAULT_BOLD
    }
}
