package com.mochyy.mochymusic.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

internal data class LineSpan(val text: Int, val viewport: Int, val gap: Int) {
    val end = (text - viewport).coerceAtLeast(0)
    val period = text + gap

    fun offset(distance: Int): Int = if (end == 0) 0 else distance % period
}

internal class PlayerLine {
    var span by mutableStateOf<LineSpan?>(null)
    val distance = Animatable(0f)
}

internal class PlayerLines {
    val title = PlayerLine()
    val credits = PlayerLine()
}

// A line waits at its last readable position while the other one travels.
// After the first pass, advancing one whole period lands on that same ending.
internal data class MarqueeLeg(val line: PlayerLine, val span: LineSpan) {
    fun target(first: Boolean) = if (first) span.end else span.end + span.period
}

internal fun PlayerLines.sequence() = listOfNotNull(
    title.span?.let { MarqueeLeg(title, it) },
    credits.span?.let { MarqueeLeg(credits, it) },
).filter { it.span.end > 0 }

@Composable
internal fun rememberPlayerMarquee(identity: Any, artists: Any, hasCredits: Boolean): PlayerLines {
    val lines = remember(identity, artists, hasCredits) { PlayerLines() }
    val title = lines.title.span
    val credits = lines.credits.span
    val speed = with(LocalDensity.current) { 32.dp.toPx() }
    LaunchedEffect(lines, title, credits, speed) {
        if (title == null || (hasCredits && credits == null)) return@LaunchedEffect
        lines.title.distance.snapTo(0f)
        lines.credits.distance.snapTo(0f)
        val sequence = lines.sequence()
        if (sequence.isEmpty()) return@LaunchedEffect
        var first = true
        while (true) {
            for (leg in sequence) {
                val target = leg.target(first)
                delay(1200L)
                val distance = leg.line.distance
                val duration = (1000f * (target - distance.value) / speed).roundToInt().coerceAtLeast(1)
                distance.animateTo(target.toFloat(), tween(duration, easing = LinearEasing))
                // Identical pixels on both sides of this normalization. Never
                // rewind to the beginning while the other line is moving.
                if (!first) distance.snapTo(leg.span.end.toFloat())
            }
            first = false
        }
    }
    return lines
}

@Composable
internal fun PlayerMarquee(
    line: PlayerLine,
    modifier: Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Layout(
        modifier = modifier.clipToBounds(),
        content = {
            Row(content = content)
            // Real children keep title and individual artist hit targets aligned
            // on re-entry. Only announce each credit once to screen readers.
            if ((line.span?.end ?: 0) > 0) Row(Modifier.clearAndSetSemantics {}, content = content)
        },
    ) { children, constraints ->
        val natural = constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)
        val original = children.first().measure(natural)
        val copy = children.getOrNull(1)?.measure(natural)
        val width = constraints.constrainWidth(original.width)
        val span = LineSpan(original.width, width, 28.dp.roundToPx())
        line.span = span
        layout(width, original.height) {
            val offset = span.offset(line.distance.value.roundToInt())
            original.placeRelative(-offset, 0)
            if (span.end > 0 && span.period - offset < width) {
                copy?.placeRelative(span.period - offset, 0)
            }
        }
    }
}
