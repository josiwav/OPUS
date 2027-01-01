package com.mochyy.mochymusic.ui.component.detail

import com.mochyy.mochymusic.ui.theme.extractLikedArtworkColors
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.luminance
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

// The source hue and saturation come from each side of the actual artwork.
// Calibrate the two exposures separately: the shadow lifts earlier, while the
// brighter side carries colour past the controls. Neutral covers stay neutral.
internal fun sleeveInk(sample: Color, lit: Boolean): Color {
    val peak = maxOf(sample.red, sample.green, sample.blue)
    val floor = minOf(sample.red, sample.green, sample.blue)
    val saturation = ((peak - floor) / peak.coerceAtLeast(.08f) * 1.32f).coerceAtMost(.84f)
    val intensity = if (lit) .122f else .041f
    fun channel(value: Float) = 1f - saturation * (peak - value) / (peak - floor).coerceAtLeast(.001f)
    val r = channel(sample.red)
    val g = channel(sample.green)
    val b = channel(sample.blue)
    // Very saturated blue cannot reach the exposure just by increasing gain.
    fun tint(gain: Float) = Color((r * gain).coerceAtMost(1f), (g * gain).coerceAtMost(1f), (b * gain).coerceAtMost(1f))
    var lo = 0f
    var hi = 4f
    repeat(12) {
        val mid = (hi + lo) * .5f
        if (tint(mid).luminance() < intensity) lo = mid else hi = mid
    }
    return tint(hi)
}

// The shoulders of the curve follow the measured credits and the action row.
// Progress beyond the controls stretches with the collection width.
internal fun lightDetailMix(y: Float, labelsEnd: Float, end: Float, actionSpan: Float, lit: Boolean = false): Float {
    val reach = (end - labelsEnd).coerceAtLeast(1f)
    val center = minOf(actionSpan * .54f, reach * .64f)
    val lead = minOf(labelsEnd, actionSpan * 1.18f)
    val offset = y - labelsEnd
    val atLabel = if (lit) .047f else .196f
    val atButton = if (lit) .257f else .402f
    val rise = (atButton - atLabel) / center
    val labelSlope = minOf(rise * .64f, 2f * atLabel / lead.coerceAtLeast(1f))
    val tail = reach - center
    val buttonSlope = minOf(rise, 2.14f * (1f - atButton) / tail)
    fun curve(t: Float, a: Float, b: Float, da: Float, db: Float): Float {
        val u = t.coerceIn(0f, 1f)
        return a + u * (da + u * (3f * (b - a) - 2f * da - db + u * (da + db - 2f * (b - a))))
    }
    return when {
        offset <= -lead -> 0f
        offset < 0f -> curve(1f + offset / lead, 0f, atLabel, 0f, labelSlope * lead)
        offset < center -> curve(offset / center, atLabel, atButton, labelSlope * center, buttonSlope * center)
        offset >= reach -> 1f
        else -> curve((offset - center) / tail, atButton, 1f, buttonSlope * tail, 0f)
    }
}

internal fun mixSleeve(ink: Color, surface: Color, amount: Float): Color {
    fun blend(a: Float, b: Float) = a + (b - a) * amount.coerceIn(0f, 1f)
    return Color(blend(ink.red, surface.red), blend(ink.green, surface.green), blend(ink.blue, surface.blue))
}

@Composable
internal fun Modifier.daylightSleeve(sleeve: CollectionSleeve, url: String?, fallback: Color): Modifier {
    val context = LocalContext.current
    val samples by produceState(emptyList<Color>(), url) {
        value = emptyList()
        if (url != null) value = extractLikedArtworkColors(context, url, spatial = true)
    }
    @Composable fun tone(index: Int, lit: Boolean): androidx.compose.runtime.State<Color> {
        val sample = samples.getOrNull(index) ?: samples.firstOrNull() ?: fallback
        return animateColorAsState(remember(sample) { sleeveInk(sample, lit) }, androidx.compose.animation.core.tween(420))
    }
    val left = tone(2, false)
    val right = tone(3, true)
    return drawWithCache {
        val pivot = sleeve.artHeight.intValue + sleeve.labels.intValue.toFloat()
        val start = maxOf(0f, pivot - 92.dp.toPx())
        val end = pivot + maxOf(260.dp.toPx(), size.width * .78f)
        val clamp = android.graphics.Shader.TileMode.CLAMP
        fun wash(ink: Color, lit: Boolean, rim: Boolean = false): android.graphics.Shader {
            val colors = IntArray(145) { index ->
                val y = start + (end - start) * index / 144f
                val mix = lightDetailMix(y - start, pivot - start, end - start, 74.dp.toPx(), lit)
                // The open edge catches more light than the area behind the white credits.
                // Its extra exposure dies away as the wash crosses the controls.
                val lift = if (rim) {
                    val highlight = .14f + .095f * sleeveMix(y, start, pivot - 16.dp.toPx())
                    highlight * (1f - sleeveMix(y, pivot, pivot + 52.dp.toPx()))
                } else 0f
                mixSleeve(ink, sleeve.surface, mix + lift * (1f - mix)).toArgb()
            }
            return android.graphics.LinearGradient(0f, start, 0f, end, colors, null, clamp)
        }
        fun bias(startX: Float, endX: Float) = android.graphics.LinearGradient(0f, 0f, size.width, 0f,
            IntArray(33) { (255 * sleeveMix(it / 32f, startX, endX)).toInt() shl 24 }, null, clamp)
        val paint = android.graphics.Paint(android.graphics.Paint.DITHER_FLAG).apply {
            fun layer(base: android.graphics.Shader, glow: android.graphics.Shader, mask: android.graphics.Shader): android.graphics.Shader {
                val light = android.graphics.ComposeShader(glow, mask, android.graphics.PorterDuff.Mode.DST_IN)
                return android.graphics.ComposeShader(base, light, android.graphics.PorterDuff.Mode.SRC_OVER)
            }
            val body = layer(wash(left.value, false), wash(right.value, true), bias(.2f, .94f))
            shader = layer(body, wash(right.value, true, rim = true), bias(.53f, .99f))
        }
        onDrawBehind { drawContext.canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint) }
    }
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
        val paint = if (!dark) null else android.graphics.Paint(android.graphics.Paint.DITHER_FLAG).apply {
            val stops = IntArray(161) { i ->
                val y = start + (end - start) * i / 160f
                sleeve.surface.copy(alpha = sleeveMix(y, start, end)).toArgb()
            }
            shader = android.graphics.LinearGradient(0f, start, 0f, end, stops, null, android.graphics.Shader.TileMode.CLAMP)
        }
        onDrawWithContent {
            if (list.firstVisibleItemIndex == 0) {
                val dy = list.firstVisibleItemScrollOffset.toFloat()
                val fade = sleeveMix(dy, pivot, pivot + 110.dp.toPx())
                if (fade < 1f) {
                    translate(top = -dy) {
                        this@onDrawWithContent.drawContent()
                        if (paint != null) drawContext.canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint)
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
