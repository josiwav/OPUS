package com.mochyy.mochymusic.ui.component.detail

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import com.mochyy.mochymusic.ui.theme.LocalArtworkForeground
import com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme

/** Distances in content space. Only the first screen and the transition need anchors. */
internal fun collectionFadeStart(height: Int, bottomInset: Float): Float =
    (height - bottomInset).coerceIn(height * 0.60f, height * 0.84f)

@Composable
internal fun CollectionList(
    state: LazyListState,
    contentPadding: PaddingValues,
    modifier: Modifier,
    artwork: Boolean,
    coverWidth: Dp = 0.dp,
    searching: Boolean = false,
    content: LazyListScope.() -> Unit,
) {
    if (!artwork) {
        LazyColumn(modifier = modifier, state = state, contentPadding = contentPadding, content = content)
        return
    }
    val dark = LocalOpusDarkTheme.current
    val base = if (dark) Color.Black else Color.White
    val ink = if (dark) Color.White else Color.Black
    val source = LocalArtworkForeground.current
    val inset = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
    val bottom = with(LocalDensity.current) { inset.toPx() }
    // Search removes the cover. Keep the original measurements when returning to a scrolled list.
    val normalAnchors = remember(state) { mutableStateMapOf(0 to 0) }
    val searchAnchors = remember(state, searching) { mutableStateMapOf(0 to 0) }
    val anchors = if (searching) searchAnchors else normalAnchors
    fun scrollDistance(height: Float): Float {
        val top = anchors[state.firstVisibleItemIndex] ?: return height * 1.3f
        return (top + state.firstVisibleItemScrollOffset).toFloat()
    }
    // Measure actual rows, including a variable-height cover and description. An average row
    // height would make the gradient jump as soon as the cover leaves the viewport.
    LaunchedEffect(state, searching) {
        snapshotFlow { state.layoutInfo }.collect { layout ->
            val end = layout.viewportSize.height * 1.3f
            for (row in layout.visibleItemsInfo) {
                val top = anchors[row.index] ?: break
                if (top > end) break
                anchors[row.index + 1] = top + row.size + layout.mainAxisItemSpacing
            }
        }
    }
    val background = Modifier.drawWithCache {
        val start = collectionFadeStart(size.height.toInt(), bottom)
        val length = size.height * 0.38f
        val wash = Brush.verticalGradient(
            0f to base.copy(alpha = 0f), 0.22f to base.copy(alpha = 0.12f),
            0.78f to base.copy(alpha = 0.88f), 1f to base,
            startY = start, endY = start + length,
        )
        val left = coverWidth.toPx()
        onDrawBehind {
            val scroll = scrollDistance(size.height)
            translate(top = -scroll) {
                drawRect(wash, Offset(left, scroll), Size((size.width - left).coerceAtLeast(0f), size.height))
            }
        }
    }
    val needsContrast = source != null && (source.luminance() > 0.5f) != dark
    LazyColumn(modifier = modifier.then(background), state = state, contentPadding = contentPadding) {
        if (needsContrast) {
            CollectionRows(this, ink) { index ->
                val info = state.layoutInfo
                val height = info.viewportSize.height
                // The keyboard can resize the viewport before all anchors have been remeasured.
                // Sample the same content coordinate as the brush, including for unmeasured rows.
                val row = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return@CollectionRows false
                val center = row.offset + info.beforeContentPadding + row.size / 2f
                val split = collectionFadeStart(height, bottom) + height * if (dark) 0.23f else 0.16f
                scrollDistance(height.toFloat()) + center > split
            }.content()
        } else content()
    }
}

/** Only switch the ink of rows over the base color, keeping the header on its original palette. */
private class CollectionRows(
    private val list: LazyListScope,
    private val ink: Color,
    private val overBase: (Int) -> Boolean,
) : LazyListScope by list {
    private var next = 0

    @Composable
    private fun RowInk(index: Int, block: @Composable () -> Unit) {
        val useBase by remember(this, index) { derivedStateOf { overBase(index) } }
        CompositionLocalProvider(LocalArtworkForeground provides if (useBase) ink else LocalArtworkForeground.current) {
            block()
        }
    }

    override fun item(key: Any?, contentType: Any?, content: @Composable LazyItemScope.() -> Unit) {
        val index = next++
        list.item(key, contentType) { this@CollectionRows.RowInk(index) { content() } }
    }

    override fun items(
        count: Int,
        key: ((Int) -> Any)?,
        contentType: (Int) -> Any?,
        itemContent: @Composable LazyItemScope.(Int) -> Unit,
    ) {
        val start = next
        next += count
        list.items(count, key, contentType) { i -> this@CollectionRows.RowInk(start + i) { itemContent(i) } }
    }
}
