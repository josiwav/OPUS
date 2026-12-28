// the live pictures on the audio fx page, each draws what its effect does to sound and only runs on the frame clock while on screen and uncovered

package com.mochyy.mochymusic.ui.screens.audiolab

import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.constants.EnableElementBlurAnimatorKey
import com.mochyy.mochymusic.constants.AnimationSpeedKey
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.ui.theme.opusColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.eq.AudioFxService
import com.mochyy.mochymusic.eq.LoudnessSettings
import com.mochyy.mochymusic.eq.PlaybackSettings
import com.mochyy.mochymusic.eq.SpatialSettings
import com.mochyy.mochymusic.eq.VolumeSettings
import com.mochyy.mochymusic.eq.audio.AudioTap
import com.mochyy.mochymusic.eq.audio.SpatialMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** a frame clock and a music follower, shared by every picture */
internal class PictureClock {
    val level = LevelFollower()
    private var lastTime = -1f

    /** seconds between this frame and the one before */
    var dt = 0f
        private set

    /** once per drawn frame, works out dt and keeps the music level current */
    fun tick(t: Float) {
        if (t == lastTime) {
            dt = 0f
            return
        }
        dt = if (lastTime < 0f) 0f else (t - lastTime).coerceIn(0f, 0.05f)
        level.update(dt)
        lastTime = t
    }
}

@Composable
internal fun PictureCanvas(respectMotion: Boolean = false, draw: DrawScope.(t: Float, clock: PictureClock) -> Unit) {
    val onScreen = rememberOnScreen()
    val held = rememberPicturesHeld(onScreen)
    val animate = !respectMotion || rememberPreference(EnableElementBlurAnimatorKey, true).value
    val speed = if (respectMotion) rememberPreference(AnimationSpeedKey, 1f).value else 1f
    val time = rememberLabTime(held) { animate }
    val clock = remember { PictureClock() }
    Canvas(Modifier.fillMaxSize().trackOnScreen(onScreen)) {
        val t = time.value * speed
        clock.tick(t)
        draw(t, clock)
    }
}

// ---- loudness: the music's level, lifted by the boost and flattened under the ceiling ---------

private class LevelHistory {
    val values = FloatArray(56)
    var head = 0
    var accumulated = 0f
}

@Composable
fun LoudnessPicture(settings: LoudnessSettings, fx: AudioFxService) {
    val on by animateFloatAsState(if (settings.enabled) 1f else 0f, tween(400), label = "on")
    val ink = LabColors.Primary
    val history = remember { LevelHistory() }
    PictureCanvas { t, clock ->
        history.accumulated += clock.dt
        if (history.accumulated > 1f / 24f) {
            history.accumulated = 0f
            val v = if (AudioTap.isLive) clock.level.level * 2.6f
            else 0.18f + 0.12f * sin(t * 2.1f) + 0.1f * sin(t * 5.3f + 1f) + 0.06f * sin(t * 11f)
            history.values[history.head] = v.coerceIn(0.005f, 1.4f)
            history.head = (history.head + 1) % history.values.size
        }
        val w = size.width
        val h = size.height
        val top = 18.dp.toPx()
        val bottom = h - 14.dp.toPx()
        fun yOf(db: Float) = bottom - ((db + 42f) / 42f).coerceIn(0f, 1f) * (bottom - top)
        val ceiling = yOf(-0.5f)

        val compression = settings.compression
        val threshold = -10f - 24f * compression
        val slope = 1f - 1f / (1f + 3f * compression)
        val makeup = if (compression > 0f) -threshold * slope * 0.5f else 0f

        val n = history.values.size
        val barW = (w - 24.dp.toPx()) / n
        for (k in 0 until n) {
            val v = history.values[(history.head + k) % n]
            val inDb = 20f * log10(max(v, 1e-4f))
            val reduced = if (inDb > threshold) (threshold - inDb) * slope else 0f
            val outDb = (inDb + (settings.boostDb + makeup + reduced) * on).coerceAtMost(-0.5f)
            val x = 12.dp.toPx() + k * barW
            val yIn = yOf(min(inDb, 0f))
            val yOut = yOf(outDb)
            val mid = (top + bottom) / 2f
            // what came in, faint; what goes out, solid, mirrored around the middle like a waveform
            val inHalf = (bottom - yIn) / 2f
            val outHalf = (bottom - yOut) / 2f
            drawRoundRect(ink.copy(alpha = 0.12f), Offset(x, mid - inHalf), Size(barW * 0.62f, inHalf * 2),
                CornerRadius(barW * 0.3f))
            val limited = on > 0.5f && outDb >= -0.6f
            drawRoundRect(
                if (limited) ink else ink.copy(alpha = 0.72f),
                Offset(x, mid - outHalf), Size(barW * 0.62f, outHalf * 2), CornerRadius(barW * 0.3f),
            )
        }
        // the ceiling the limiter holds, top and bottom
        val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
        val mid = (top + bottom) / 2f
        val half = (bottom - ceiling) / 2f
        drawLine(ink.copy(alpha = 0.3f * on + 0.08f), Offset(10.dp.toPx(), mid - half), Offset(w - 10.dp.toPx(), mid - half),
            1.dp.toPx(), pathEffect = dash)
        drawLine(ink.copy(alpha = 0.3f * on + 0.08f), Offset(10.dp.toPx(), mid + half), Offset(w - 10.dp.toPx(), mid + half),
            1.dp.toPx(), pathEffect = dash)
        // how hard it's working right now
        val reduction = (-fx.loudnessReductionDb).coerceIn(0f, 12f) / 12f * on
        if (reduction > 0.01f) {
            val meterH = (bottom - top) * reduction
            drawRoundRect(ink.copy(alpha = 0.85f), Offset(w - 7.dp.toPx(), top), Size(3.dp.toPx(), meterH), CornerRadius(2.dp.toPx()))
        }
    }
}
