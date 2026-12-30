package com.mochyy.mochymusic.ui.component.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.IntState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.theme.LocalArtworkForeground
import com.mochyy.mochymusic.ui.theme.artworkForeground

internal class CollectionSleeve(
    val tone: Color,
    val surface: Color,
    val viewportHeight: Int,
    val bottomInset: Dp,
    val compactDetail: Boolean,
    val sectionInset: Dp,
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
    heightIn(min = SleeveFadeLength + SleeveClearance).fadeToPage(surface, SleeveClearance)

// Keep the artwork dark under light labels, even when the title wraps. The main
// transition crosses the middle tone behind the buttons, before the dark description.
internal fun lightDetailMix(y: Float, labelsEnd: Float, end: Float, actionSpan: Float): Float {
    val field = sleeveMix(y, 0f, end)
    val actions = sleeveMix(y, labelsEnd, minOf(end, labelsEnd + actionSpan))
    return 0.1f * field + 0.9f * actions
}

private fun Modifier.fadeToPage(
    surface: Color,
    clearance: Dp,
    limit: Dp = Dp.Infinity,
    labelsHeight: IntState? = null,
) =
    drawWithCache {
        val labels = labelsHeight?.intValue?.toFloat() ?: 0f
        val end = minOf(size.height - clearance.toPx(), labels + limit.toPx()).coerceAtLeast(1f)
        val span = 74.dp.toPx()
        val stops = IntArray(161) { i ->
            val mix = if (labelsHeight != null) lightDetailMix(end * i / 160f, labels, end, span)
                else sleeveMix(i.toFloat(), 0f, 160f)
            surface.copy(alpha = mix).toArgb()
        }
        val paint = android.graphics.Paint(android.graphics.Paint.DITHER_FLAG).apply {
            shader = android.graphics.LinearGradient(0f, 0f, 0f, end, stops, null, android.graphics.Shader.TileMode.CLAMP)
        }
        onDrawBehind { drawContext.canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint) }
    }

@Composable
internal fun SleeveHeader(sleeve: CollectionSleeve, modifier: Modifier, labelsHeight: IntState?, body: @Composable () -> Unit) {
    val ink = artworkForeground(sleeve.tone)
    Box(modifier.fillMaxWidth()) {
        // Sample the artist field at viewport scale. Let tall headers extend it, but never
        // let the backdrop size the lazy item or draw into the first track.
        sleeve.backdrop(Modifier.matchParentSize().clipToBounds().layout { measurable, constraints ->
            val h = maxOf(constraints.maxHeight, sleeve.viewportHeight)
            val field = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
            layout(constraints.maxWidth, constraints.maxHeight) { field.place(0, 0) }
        })
        if (sleeve.compactDetail) {
            DetailCover(sleeve, ink, labelsHeight, body)
        } else Column(Modifier.fillMaxWidth()) {
            sleeve.art()
            CompositionLocalProvider(
                LocalArtworkForeground provides ink,
                LocalCollectionText provides CollectionInk(ink),
                content = body,
            )
        }
    }
}

// The approved layouts place the title about three quarters of a cover width down.
// Shrink the image first if the actual body and the player leave less room.
internal fun detailCoverHeight(width: Int, available: Int, body: Int, row: Int, minimum: Int): Int {
    val target = (width * 0.75f).toInt()
    return (available - body - 3 * row).coerceIn(minOf(target, minimum), target)
}

@Composable
private fun DetailCover(sleeve: CollectionSleeve, ink: Color, labelsHeight: IntState?, body: @Composable () -> Unit) {
    val minimum = collectionTopBarHeight()
    val title = TrackTitleStyle.lineHeight
    val subtitle = TrackSubtitleStyle.lineHeight
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            Box(propagateMinConstraints = true) { sleeve.art() }
            Column(Modifier.fillMaxWidth().fadeToPage(sleeve.surface, 4.dp, SleeveFadeLength, labelsHeight)) {
                CompositionLocalProvider(
                    LocalArtworkForeground provides ink,
                    LocalCollectionText provides CollectionInk(ink),
                    content = body,
                )
            }
        },
    ) { slots, constraints ->
        val info = slots[1].measure(constraints.copy(minHeight = 0))
        // Account for both the album heart hit area and the playlist thumbnail with its padding.
        val text = title.roundToPx() + subtitle.roundToPx()
        val row = maxOf(maxOf(48.dp.roundToPx(), text) + 2 * 5.dp.roundToPx(),
            maxOf(39.dp.roundToPx(), text) + 2 * 9.dp.roundToPx())
        val height = detailCoverHeight(constraints.maxWidth,
            sleeve.viewportHeight - sleeve.bottomInset.roundToPx() - sleeve.sectionInset.roundToPx(), info.height, row, minimum.roundToPx())
        val art = slots[0].measure(constraints.copy(minHeight = height, maxHeight = height))
        layout(constraints.maxWidth, height + info.height) {
            art.place(0, 0)
            info.place(0, height)
        }
    }
}
