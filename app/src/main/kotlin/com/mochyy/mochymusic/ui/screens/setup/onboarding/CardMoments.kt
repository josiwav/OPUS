// Final profile card. Motion runs off one frame clock.

package com.mochyy.mochymusic.ui.screens.setup.onboarding

import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.res.stringResource
import com.mochyy.mochymusic.ui.component.rememberDeviceTilt
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import kotlin.math.min
import kotlin.math.sin

/** Time before completing setup. */
internal const val CardMomentMillis = 3000L

internal data class CardInfo(
    val username: String,
    val photo: Any?,
    val cardNumber: String,
    val joinedText: String,
)

@Composable
internal fun DoneStep(card: CardInfo, onFinished: () -> Unit) {
    var time by remember { mutableFloatStateOf(0f) }
    val deviceTilt = rememberDeviceTilt()
    val currentOnFinished by rememberUpdatedState(onFinished)
    LaunchedEffect(Unit) {
        var start = 0L
        while (time * 1000f < CardMomentMillis) {
            withFrameNanos { now ->
                if (start == 0L) start = now
                time = (now - start) / 1_000_000_000f
            }
        }
        currentOnFinished()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().setupSky().safeDrawingPadding()) {
        val cardWidth = minOf(maxWidth.value * 0.90f, maxHeight.value * .85f, 420f).dp

        // a faint wave out from the tick as it lands
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ring = easeOut(((time - 0.1f) / 1.0f).coerceIn(0f, 1f))
            if (ring in 0.001f..0.999f) {
                drawCircle(
                    Color.White.copy(alpha = 0.22f * (1f - ring)),
                    radius = size.width * 0.9f * ring,
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }

        Column(
            modifier = Modifier.align(Alignment.Center).padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .graphicsLayer {
                        val s = easeOutBack((time / 0.5f).coerceIn(0f, 1f))
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(Onb.Badge),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.podium_check), contentDescription = null, tint = Color(0xFF1C1C1C), modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text(
                stringResource(R.string.onb_all_good),
                color = Onb.Title,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.graphicsLayer { alpha = ((time - 0.2f) / 0.4f).coerceIn(0f, 1f) },
            )
            Spacer(Modifier.height(if (this@BoxWithConstraints.maxHeight < 480.dp) 14.dp else 30.dp))
            ProfileIdCard(
                username = card.username,
                photo = card.photo,
                cardNumber = card.cardNumber,
                joinedText = card.joinedText,
                opusCredential = true,
                showVinyl = true,
                sheen = { 0.3f + time / 3f + deviceTilt.rotationY / 45f },
                modifier = Modifier
                    .width(cardWidth)
                    .graphicsLayer {
                        val p = easeOutBack(((time - 0.15f) / 0.8f).coerceIn(0f, 1f))
                        translationY = (1f - p) * size.height * 1.4f
                        alpha = ((time - 0.15f) / 0.3f).coerceIn(0f, 1f)
                        rotationZ = -6f + (1f - p) * 10f
                        rotationY = sin(time * 1.2f) * 6f + deviceTilt.rotationY
                        rotationX = deviceTilt.rotationX
                        cameraDistance = 14f * this.density
                    },
            )
        }
    }
}

private fun easeOut(t: Float): Float = 1f - (1f - t) * (1f - t) * (1f - t)

private fun easeOutBack(t: Float): Float {
    val c1 = 1.4f
    val c3 = c1 + 1f
    val x = t - 1f
    return 1f + c3 * x * x * x + c1 * x * x
}
