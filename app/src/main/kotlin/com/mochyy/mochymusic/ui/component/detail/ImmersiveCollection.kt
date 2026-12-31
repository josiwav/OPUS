package com.mochyy.mochymusic.ui.component.detail

import androidx.compose.ui.layout.layout
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.MutableIntState
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.theme.LocalArtworkForeground

internal class CollectionSleeve(
    val surface: Color,
    val viewportHeight: Int,
    val bottomInset: Dp,
    val compactDetail: Boolean,
    val sectionInset: Dp,
    val artHeight: MutableIntState,
    val labels: MutableIntState,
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

// Keep the artwork dark under light labels, even when the title wraps. The main
// transition crosses the middle tone behind the buttons, before the dark description.
internal fun lightDetailMix(y: Float, labelsEnd: Float, end: Float, actionSpan: Float): Float {
    // Start behind the credits, then cross the midtone behind the action icons.
    // Bound the lead by the available span too, so a short layout cannot bleach
    // the last line of white text. Keep a separate long tail behind the tracks.
    val span = minOf(end - labelsEnd, actionSpan * .95f)
    val start = maxOf(0f, labelsEnd - span * .36f)
    val field = sleeveMix(y, labelsEnd, end)
    val actions = sleeveMix(y, start, labelsEnd + span)
    return .31f * field + .69f * actions
}

// Draw in list coordinates so the tail can pass behind the description and first tracks.
internal fun Modifier.followSleeve(sleeve: CollectionSleeve, list: LazyListState, dark: Boolean) =
    layout { measurable, constraints ->
        // A short viewport can end before the color tail. Draw beyond it as it scrolls in.
        val height = maxOf(constraints.maxHeight, constraints.maxWidth * 2)
        val field = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
        layout(constraints.maxWidth, constraints.maxHeight) { field.place(0, 0) }
    }.drawWithCache {
        val art = sleeve.artHeight.intValue.toFloat()
        val labels = sleeve.labels.intValue.toFloat()
        val start = art - 74.dp.toPx()
        val pivot = art + labels
        val end = pivot + maxOf(260.dp.toPx(), size.width * .78f)
        val stops = IntArray(161) { i ->
            val y = start + (end - start) * i / 160f
            val mix = if (dark) sleeveMix(y, start, end)
                else lightDetailMix(y - start, pivot - start, end - start, 74.dp.toPx())
            sleeve.surface.copy(alpha = mix).toArgb()
        }
        val paint = android.graphics.Paint(android.graphics.Paint.DITHER_FLAG).apply {
            shader = android.graphics.LinearGradient(0f, start, 0f, end, stops, null, android.graphics.Shader.TileMode.CLAMP)
        }
        onDrawWithContent {
            if (list.firstVisibleItemIndex == 0) {
                val dy = list.firstVisibleItemScrollOffset.toFloat()
                val fade = sleeveMix(dy, pivot, pivot + 110.dp.toPx())
                if (fade < 1f) {
                    translate(top = -dy) {
                        this@onDrawWithContent.drawContent()
                        drawContext.canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint)
                    }
                    if (fade > 0f) drawRect(sleeve.surface, alpha = fade)
                }
            }
        }
    }

@Composable
internal fun SleeveHeader(sleeve: CollectionSleeve, modifier: Modifier, body: @Composable () -> Unit) {
    val ink = Color.White
    Box(modifier.fillMaxWidth()) {
        if (sleeve.compactDetail) {
            DetailCover(sleeve, ink, body)
        } else Column(Modifier.fillMaxWidth()) {
            Box(Modifier.onSizeChanged { sleeve.artHeight.intValue = it.height }) { sleeve.art() }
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
private fun DetailCover(sleeve: CollectionSleeve, ink: Color, body: @Composable () -> Unit) {
    val minimum = collectionTopBarHeight()
    val title = TrackTitleStyle.lineHeight
    val subtitle = TrackSubtitleStyle.lineHeight
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            Box(propagateMinConstraints = true) { sleeve.art() }
            Column(Modifier.fillMaxWidth()) {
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
            sleeve.artHeight.intValue = height
            art.place(0, 0)
            info.place(0, height)
        }
    }
}
