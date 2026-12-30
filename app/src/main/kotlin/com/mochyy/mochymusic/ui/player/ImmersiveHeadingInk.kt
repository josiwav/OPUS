package com.mochyy.mochymusic.ui.player

import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import app.podium.core.designsystem.artwork.rememberArtworkState
import kotlinx.coroutines.delay

internal data class HeadingInk(val back: Color, val title: Color, val origin: Color, val video: Color)

private const val Width = 64
private const val Height = 12

// Sample just the heading. The outer strips avoid the icons and the centre median
// rejects lettering. Separate thresholds prevent flips around the contrast boundary.
internal fun headingInk(pixels: IntArray, previous: HeadingInk? = null): HeadingInk {
    fun ink(xs: IntRange, ys: IntRange, last: Color?): Color {
        val samples = FloatArray(xs.count() * ys.count())
        var n = 0
        for (y in ys) for (x in xs) samples[n++] = Color(pixels[y * Width + x]).luminance()
        samples.sort()
        val threshold = when (last) {
            Color.Black -> 0.155f
            Color.White -> 0.21f
            else -> 0.179f
        }
        return if (samples[n / 2] > threshold) Color.Black else Color.White
    }
    return HeadingInk(
        ink(0..1, 2..9, previous?.back), ink(18..45, 0..5, previous?.title),
        ink(20..43, 7..11, previous?.origin), ink(62..63, 2..9, previous?.video),
    )
}

@Composable
internal fun immersiveHeadingColors(art: String?, content: @Composable (HeadingInk?, Modifier) -> Unit) {
    val view = LocalView.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val bounds = remember { android.graphics.Rect() }
    var colors by remember(art) { mutableStateOf<HeadingInk?>(null) }
    if (Build.VERSION.SDK_INT >= 26) {
        LaunchedEffect(view, lifecycle, art) {
            val window = view.context.findActivity()?.window ?: return@LaunchedEffect
            val frame = Bitmap.createBitmap(Width, Height, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(Width * Height)
            val handler = Handler(Looper.getMainLooper())
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    if (!bounds.isEmpty && view.isShown && view.hasWindowFocus() &&
                        copyWindow(window, android.graphics.Rect(bounds), frame, handler)) {
                        frame.getPixels(pixels, 0, Width, 0, 0, Width, Height)
                        colors = headingInk(pixels, colors)
                    }
                    delay(if (colors == null) 80L else 320L)
                }
            }
        }
    } else {
        // Window PixelCopy was added in API 26. Older phones can sample the still cover.
        val cover = rememberArtworkState(art, 96.dp).bitmap
        LaunchedEffect(cover) {
            if (cover == null) return@LaunchedEffect
            val w = cover.width
            val h = cover.height
            val src = IntArray(w * h)
            cover.readPixels(src)
            colors = headingInk(IntArray(Width * Height) {
                val y = (h * (it / Width + 6) / 96).coerceAtMost(h - 1)
                src[y * w + (it % Width) * w / Width]
            })
        }
    }
    content(colors, Modifier.onGloballyPositioned {
        val area = it.boundsInWindow()
        bounds.set(area.left.toInt(), area.top.toInt(), area.right.toInt(), area.bottom.toInt())
    })
}
