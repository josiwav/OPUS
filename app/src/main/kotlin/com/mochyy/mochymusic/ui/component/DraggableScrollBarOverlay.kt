// DraggableScrollBarOverlay.kt

package com.mochyy.mochymusic.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Prefix lengths in content coordinates. Unseen items use the repeating row height,
 * while covers, headings and footers retain their own measured lengths. */
internal class ScrollLengths {
    private var count = 0
    private val measured = HashMap<Int, Int>()
    private val corrections = java.util.TreeMap<Int, Int>()
    private var row = 0
    private var spacing = 0
    private var padding = 0
    private var viewport = 0

    fun update(layout: LazyListLayoutInfo, headers: Int) {
        if (layout.totalItemsCount != count) {
            // Inserts can shift any row or footer. Preserve the measured cover even if
            // a track is removed while the list is scrolled far past it.
            count = layout.totalItemsCount
            measured.keys.removeAll { it >= headers }
            corrections.tailMap(headers).clear()
        }
        viewport = layout.viewportSize.height
        spacing = layout.mainAxisItemSpacing
        padding = layout.beforeContentPadding + layout.afterContentPadding
        val visible = layout.visibleItemsInfo
        if (row == 0) {
            row = visible.filter { it.index >= headers && it.size > 0 }
                .groupingBy { it.size }.eachCount().maxByOrNull { it.value }?.key ?: 0
        }
        for (item in visible) {
            if (measured[item.index] == item.size && row > 0) continue
            measured[item.index] = item.size
            if (item.size == row) corrections.remove(item.index) else corrections[item.index] = item.size
        }
    }

    private fun prefix(index: Int): Int =
        index * (row + spacing) + corrections.headMap(index).values.sumOf { it - row }

    private val travel get() = (prefix(count) - spacing + padding - viewport).coerceAtLeast(0)

    fun progress(index: Int, offset: Int, backward: Boolean, forward: Boolean): Float =
        scrollFraction(prefix(index) + offset, travel, backward, forward)

    fun target(fraction: Float): Pair<Int, Int> {
        if (fraction >= 1f) return (count - 1).coerceAtLeast(0) to 0
        val distance = (fraction * travel).toInt()
        var low = 0
        var high = count
        while (low + 1 < high) {
            val middle = (low + high) / 2
            if (prefix(middle) <= distance) low = middle else high = middle
        }
        return low to (distance - prefix(low)).coerceAtLeast(0)
    }
}

internal fun scrollFraction(offset: Int, travel: Int, backward: Boolean, forward: Boolean): Float = when {
    !backward -> 0f
    !forward -> 1f
    else -> offset.toFloat().div(travel.coerceAtLeast(offset + 1)).coerceIn(0f, 1f)
}

@Composable
fun DraggableScrollbar(
    scrollState: LazyListState,
    modifier: Modifier = Modifier,
    thumbColor: Color = LocalContentColor.current.copy(alpha = 0.8f),
    thumbColorActive: Color = MaterialTheme.colorScheme.secondary,
    thumbHeight: Dp = 72.dp,
    thumbWidth: Dp = 8.dp,
    thumbCornerRadius: Dp = 4.dp,
    trackWidth: Dp = 24.dp,
    minItemCountForScroll: Int = 15,
    headerItems: Int = 0
) {
    val count by remember(scrollState) { derivedStateOf { scrollState.layoutInfo.totalItemsCount } }
    val viewport by remember(scrollState) { derivedStateOf { scrollState.layoutInfo.viewportSize } }
    val lengths = remember(scrollState, viewport, headerItems) { ScrollLengths() }
    if (count - headerItems <= minItemCountForScroll ||
        (!scrollState.canScrollForward && !scrollState.canScrollBackward)) return

    var isDragging by remember(scrollState, lengths) { mutableStateOf(false) }
    val heightPx = with(LocalDensity.current) { thumbHeight.toPx() }
    Box(
        modifier = modifier.width(trackWidth).fillMaxHeight()
            .pointerInput(scrollState, lengths, count, heightPx) {
                detectDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                ) { change, _ ->
                    val travel = size.height - heightPx
                    if (travel <= 0f || count != scrollState.layoutInfo.totalItemsCount) return@detectDragGestures
                    val fraction = ((change.position.y - heightPx / 2f) / travel).coerceIn(0f, 1f)
                    val (index, offset) = lengths.target(fraction)
                    scrollState.requestScrollToItem(index, offset)
                }
            },
    ) {
        Canvas(Modifier.width(thumbWidth).fillMaxHeight().align(Alignment.CenterEnd)) {
            lengths.update(scrollState.layoutInfo, headerItems)
            val progress = lengths.progress(
                scrollState.firstVisibleItemIndex, scrollState.firstVisibleItemScrollOffset,
                scrollState.canScrollBackward, scrollState.canScrollForward,
            )
            val height = heightPx.coerceAtMost(size.height)
            drawRoundRect(
                color = if (isDragging) thumbColorActive else thumbColor,
                topLeft = Offset(0f, progress * (size.height - height)),
                size = Size(size.width, height),
                cornerRadius = CornerRadius(thumbCornerRadius.toPx()),
            )
        }
    }
}
