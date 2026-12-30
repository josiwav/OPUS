package com.mochyy.mochymusic.ui.component.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.theme.LocalArtworkForeground
import com.mochyy.mochymusic.ui.theme.artworkForeground

internal class CollectionSleeve(
    val tone: Color,
    val surface: Color,
    val viewportHeight: Int,
    val backdrop: @Composable (Modifier) -> Unit,
    val art: @Composable () -> Unit,
)

internal val LocalImmersiveSleeve = staticCompositionLocalOf<CollectionSleeve?> { null }
internal val SleeveActionGap = 42.dp
internal val SleeveFadeLength = 216.dp
internal val SleeveClearance = 16.dp

internal fun sleeveMix(y: Float, start: Float, end: Float): Float {
    val t = ((y - start) / (end - start).coerceAtLeast(1f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

// This column begins at the actual Play row, even with wrapped titles or extra controls.
// Reveal the theme over the live artwork field, leaving the controls themselves untouched.
internal fun Modifier.sleeveGradient(surface: Color): Modifier =
    heightIn(min = SleeveFadeLength + SleeveClearance).drawWithCache {
        val end = (size.height - SleeveClearance.toPx()).coerceAtLeast(1f)
        val stops = IntArray(161) { i -> surface.copy(alpha = sleeveMix(i.toFloat(), 0f, 160f)).toArgb() }
        val paint = android.graphics.Paint(android.graphics.Paint.DITHER_FLAG).apply {
            shader = android.graphics.LinearGradient(0f, 0f, 0f, end, stops, null, android.graphics.Shader.TileMode.CLAMP)
        }
        onDrawBehind { drawContext.canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint) }
    }

@Composable
internal fun SleeveHeader(sleeve: CollectionSleeve, modifier: Modifier, body: @Composable () -> Unit) {
    val ink = artworkForeground(sleeve.tone)
    Box(modifier.fillMaxWidth()) {
        // Sample the artist field at viewport scale. Let tall headers extend it, but never
        // let the backdrop size the lazy item or draw into the first track.
        sleeve.backdrop(Modifier.matchParentSize().clipToBounds().layout { measurable, constraints ->
            val h = maxOf(constraints.maxHeight, sleeve.viewportHeight)
            val field = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
            layout(constraints.maxWidth, constraints.maxHeight) { field.place(0, 0) }
        })
        Column(Modifier.fillMaxWidth()) {
            sleeve.art()
            CompositionLocalProvider(
                LocalArtworkForeground provides ink,
                LocalCollectionText provides CollectionInk(ink),
                content = body,
            )
        }
    }
}
