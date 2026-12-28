// OPUS tab geometry and input adapter for BitChord's GlassSelectionPill (7709344, GPL-3.0).
package com.mochyy.mochymusic.ui.component

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.mochyy.mochymusic.LocalGlassState
import com.mochyy.mochymusic.ui.component.backdrop.backdrops.LayerBackdrop
import com.mochyy.mochymusic.ui.component.backdrop.backdrops.layerBackdrop
import com.mochyy.mochymusic.ui.component.backdrop.backdrops.rememberLayerBackdrop
import com.mochyy.mochymusic.ui.utils.AppMotion
import kotlin.math.roundToInt

internal val LocalGlassMotion = staticCompositionLocalOf<GlassPillMotion?> { null }

@Composable
internal fun LiquidTabLayer(
    selected: Int,
    tabCount: Int,
    barGlass: LayerBackdrop? = null,
    background: @Composable (LayerBackdrop?) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val state = LocalGlassState.current
    if (LocalLiquidMode.current == MiniLens.Frost || tabCount == 0 || state == null || !state.backdropReady) {
        background(null)
        content()
        return
    }
    val foundation = MaterialTheme.colorScheme.background
    val page = remember(state, foundation) { OpusBackdrop(state, foundation) }
    val bar = barGlass ?: rememberLayerBackdrop()
    val tabs = rememberLayerBackdrop()
    val scope = rememberCoroutineScope()
    val motion = remember(tabCount) { GlassPillMotion(scope, selected.coerceAtLeast(0)) }
    motion.reduceMotion = AppMotion.durationScale.scaleFactor == 0f
    var lastIndex by remember { mutableIntStateOf(selected) }
    LaunchedEffect(selected, motion) {
        if (selected >= 0) {
            if (lastIndex < 0) motion.snapTo(selected) else motion.animateTo(selected)
        }
        lastIndex = selected
    }
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var bounds by remember { mutableStateOf(IntSize.Zero) }
    val step = (bounds.width - 2 * with(density) { NavRowPadding.toPx() }) / tabCount
    motion.stepDp = step / density.density
    val rest = with(density) {
        Size((step - NavHighlightGap.toPx()).coerceAtLeast(0f),
            (bounds.height - 2 * NavHighlightInset.toPx()).coerceAtLeast(0f))
    }
    val height = bounds.height + with(density) { PILL_GROW_HEIGHT.toPx() }
    val raised = if (rest.height > 0) Size(height * rest.width / rest.height, height) else rest
    val show = selected in 0 until tabCount && rest.width > 0 && rest.height > 0
    val indicator = glassIndicatorColor()
    Box(Modifier.fillMaxSize().onSizeChanged { bounds = it }) {
        background(bar)
        val placement = Modifier.matchParentSize().pillPlacement(
            center = {
                val x = (motion.position - (tabCount - 1) / 2f) * step
                Offset(bounds.width / 2f + if (rtl) -x else x, bounds.height / 2f)
            },
            size = { motion.liveSize(rest, raised) },
        )
        if (show && motion.isFlat) FlatSelectionPill(indicator, placement)
        // Only glyphs belong in this layer. The lens samples the page, bar, fill and tabs once each.
        CompositionLocalProvider(LocalGlassMotion provides motion) {
            Box(Modifier.fillMaxSize().layerBackdrop(tabs)) { content() }
        }
        if (show && !motion.isFlat) GlassSelectionPill(page, motion, indicator, bar, tabs, placement)
    }
}

@Composable
internal fun Modifier.glassDrag(motion: GlassPillMotion, count: Int, selected: Int, onPick: (Int) -> Unit): Modifier {
    val current by rememberUpdatedState(selected)
    val pick by rememberUpdatedState(onPick)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return pointerInput(motion, count, rtl) {
        var from = -1
        var delta = 0f
        fun position() = (from + delta * count / size.width.coerceAtLeast(1)).coerceIn(0f, count - 1f)
        detectHorizontalDragGestures(
            onDragStart = {
                from = current
                delta = 0f
                if (from >= 0) motion.startDrag()
            },
            onDragCancel = { if (from >= 0) motion.release(current.coerceAtLeast(0)) },
            onDragEnd = {
                if (from >= 0) {
                    val index = position().roundToInt()
                    motion.release(index)
                    if (index != current) pick(index)
                }
            },
            onHorizontalDrag = { _, dx ->
                if (from >= 0) {
                    delta += if (rtl) -dx else dx
                    motion.dragTo(position())
                }
            },
        )
    }
}
