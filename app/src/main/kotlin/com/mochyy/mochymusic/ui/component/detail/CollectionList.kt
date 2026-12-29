package com.mochyy.mochymusic.ui.component.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.component.ArtistArtworkScroll
import com.mochyy.mochymusic.ui.theme.OpusForeground

/** The library index and its compact header share this same field. */
data class CollectionBackdrop(val top: Color, val base: Color, val lower: Color) {
    // An automatic endpoint would rescale the diagonal gradient to the shorter bar.
    internal fun brush(viewport: IntSize): Brush = Brush.linearGradient(
        listOf(top, base, lower),
        end = if (viewport == IntSize.Zero) Offset.Infinite else Offset(viewport.width.toFloat(), viewport.height.toFloat()),
    )
}

internal fun collectionActionArrangement(presentation: CollectionPresentation) = Arrangement.spacedBy(
    8.dp,
    if (presentation == CollectionPresentation.Songs) Alignment.Start else Alignment.CenterHorizontally,
)

// Read in the row draw phase. Lists without a transitioning backdrop stay unchanged.
internal fun trackDividerAlpha(fade: Float?): Float {
    if (fade == null || fade >= 1f) return 1f
    if (fade <= 0.62f) return 0f
    // A second smoothstep in Float can round backwards just before full opacity.
    val t = (fade.toDouble() - 0.62) / 0.38
    return (t * t * (3.0 - 2.0 * t)).toFloat()
}

internal data class CollectionInk(val primary: Color, val fade: androidx.compose.runtime.State<Float>) {
    val secondary = primary.copy(alpha = 0.82f)
}

internal val LocalCollectionText = compositionLocalOf<CollectionInk?> { null }
internal val CollectionText: Color
    @Composable get() = LocalCollectionText.current?.primary ?: OpusForeground

@Composable
internal fun CollectionList(
    state: LazyListState,
    contentPadding: PaddingValues,
    modifier: Modifier,
    artworkScroll: ArtistArtworkScroll?,
    content: LazyListScope.() -> Unit,
) {
    CompositionLocalProvider(LocalCollectionText provides artworkScroll?.let { CollectionInk(it.foreground.value, it.fade) }) {
        LazyColumn(
            modifier = modifier,
            state = state,
            contentPadding = contentPadding,
            content = content,
        )
    }
}
