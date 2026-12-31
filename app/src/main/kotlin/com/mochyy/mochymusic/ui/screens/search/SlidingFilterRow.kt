package com.mochyy.mochymusic.ui.screens.search

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.utils.AppMotion

// Coordinates in the scrolling row, so the pill and the labels travel together.
internal fun filterBounds(widths: List<Int>, position: Float): Pair<Float, Float> {
    val p = position.coerceIn(0f, widths.lastIndex.toFloat())
    val i = p.toInt()
    val t = p - i
    val width = widths[i]
    val nextWidth = widths.getOrElse(i + 1) { width }
    return (widths.take(i).sum() + width * t) to (width + (nextWidth - width) * t)
}

@Composable
internal fun SlidingFilterRow(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
) {
    if (labels.isEmpty()) return
    val inset = 3.dp
    val segment = RoundedCornerShape(8.dp)
    val color = opusColor(Color(0xFF3C3C41), Color.White)
    val scroll = rememberScrollState()
    val animate = AppMotion.enabled
    val position = animateFloatAsState(selected.toFloat(), spring(dampingRatio = 1f, stiffness = 420f),
        label = "filterPosition")
    BoxWithConstraints(
        modifier.fillMaxWidth().padding(horizontal = SearchHorizontalPadding)
            .clip(RoundedCornerShape(11.dp)).background(SearchColors.Field).padding(inset),
    ) {
        val minimum = maxWidth / labels.size.coerceAtMost(5)
        val widths = remember(labels.size) { mutableStateListOf<Int>().apply { repeat(labels.size) { add(0) } } }
        val target = widths.take((selected - 2).coerceAtLeast(0)).sum()
        LaunchedEffect(target, scroll.maxValue, animate) {
            if (scroll.maxValue == Int.MAX_VALUE) return@LaunchedEffect
            val x = target.coerceAtMost(scroll.maxValue)
            if (animate) scroll.animateScrollTo(x) else scroll.scrollTo(x)
        }
        Row(
            Modifier.horizontalScroll(scroll).selectableGroup().drawBehind {
                if (selected !in labels.indices) return@drawBehind
                val (x, width) = filterBounds(widths, if (animate) position.value else selected.toFloat())
                val left = if (layoutDirection == LayoutDirection.Rtl) size.width - x - width else x
                drawRoundRect(color, Offset(left, 0f), Size(width, size.height), CornerRadius(8.dp.toPx()))
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            labels.forEachIndexed { index, label ->
                Box(
                    Modifier.widthIn(min = minimum).heightIn(min = 36.dp)
                        .onSizeChanged { widths[index] = it.width }
                        .clip(segment).selectable(selected == index, role = Role.Tab) { onSelect(index) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, lineHeight = 18.sp),
                        color = SearchColors.Primary, maxLines = 1)
                }
            }
        }
    }
}
