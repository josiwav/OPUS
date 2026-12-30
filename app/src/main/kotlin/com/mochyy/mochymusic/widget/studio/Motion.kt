package com.mochyy.mochymusic.widget.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.widget.RemoteViews
import com.mochyy.mochymusic.R
import kotlin.math.roundToInt

/** The launcher animates the small moving parts. Never stream whole widget frames at animation speed. */
internal class Motion(private val ctx: Context, private val d: Design, private val f: Frame) {
    private val deck = d == Design.W09
    private val record by lazy {
        val painter = Painter(d,f,if (deck) 520 else 286, WidgetHub.logo(ctx))
        // Isolated record with no background, arm or sleeve.
        val disc = Bitmap.createBitmap(208,208,Bitmap.Config.ARGB_8888)
        painter.c.setBitmap(disc)
        painter.c.setMatrix(null)
        painter.record(104f,104f,104f,deck)
        disc
    }
    private val frames by lazy {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (d == Design.W03) white else black }
        val heights = intArrayOf(12,22,32,18,26,10)
        List(6) { step ->
            Bitmap.createBitmap(48,48,Bitmap.Config.ARGB_8888).also { b ->
                val canvas = Canvas(b)
                repeat(6) { i ->
                    val x = 4f + 8*i
                    val v = heights[(i+step)%6]/2f
                    canvas.drawRoundRect(x-2,24-v,x+2,24+v,2f,2f,p)
                }
            }
        }
    }

    fun applyTo(root: RemoteViews, dx: Float, dy: Float, scale: Float, previous: Bitmap?) {
        fun place(id: Int, x: Float, y: Float, r: Float) = root.setViewPadding(id,
            (dx+(x-r)*scale).roundToInt(),(dy+(y-r)*scale).roundToInt(),
            (dx+(d.w-x-r)*scale).roundToInt(),(dy+(d.h-y-r)*scale).roundToInt())
        root.removeAllViews(R.id.studio_turn)
        root.removeAllViews(R.id.studio_waves)
        root.removeAllViews(R.id.studio_fade)
        if (f.playing && (deck || d == Design.W12)) {
            if (deck) place(R.id.studio_turn,346f,114f,93f) else place(R.id.studio_turn,121f,111f,100f)
            root.addView(R.id.studio_turn,RemoteViews(ctx.packageName,R.layout.opus_turn).apply {
                setImageViewBitmap(R.id.opus_record_a,record)
                setImageViewBitmap(R.id.opus_record_b,record)
                setDisplayedChild(R.id.opus_turn_switch,1)
            })
        }
        if (f.playing && d in Design.W03..Design.W05) {
            place(R.id.studio_waves,d.w-49f,if (d==Design.W05) 49f else 55f,18f)
            root.addView(R.id.studio_waves,RemoteViews(ctx.packageName,R.layout.opus_waves).apply {
                val ids = intArrayOf(R.id.opus_wave_0,R.id.opus_wave_1,R.id.opus_wave_2,
                    R.id.opus_wave_3,R.id.opus_wave_4,R.id.opus_wave_5)
                ids.forEachIndexed { i,id -> setImageViewBitmap(id,frames[i]) }
            })
        }
        if (previous != null) {
            root.addView(R.id.studio_fade,RemoteViews(ctx.packageName,R.layout.opus_fade).apply {
                setImageViewBitmap(R.id.opus_old_face,previous)
                setDisplayedChild(R.id.opus_fade_switch,1)
            })
        }
    }
}
