// Selection lens adapted from BitChord GlassSelectionPill.kt (GPL-3.0).
// OPUS keeps its tab drag springs and records the material and tabs together.
package com.mochyy.mochymusic.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.component.backdrop.backdrops.layerBackdrop
import com.mochyy.mochymusic.ui.component.backdrop.backdrops.LayerBackdrop
import com.mochyy.mochymusic.ui.component.backdrop.backdrops.rememberCombinedBackdrop
import com.mochyy.mochymusic.ui.component.backdrop.backdrops.rememberLayerBackdrop
import com.mochyy.mochymusic.ui.component.backdrop.drawBackdrop
import com.mochyy.mochymusic.ui.component.backdrop.effects.lens
import com.mochyy.mochymusic.ui.component.backdrop.highlight.Highlight
import com.mochyy.mochymusic.ui.component.backdrop.shadow.Shadow
import kotlin.math.roundToInt

private val LiftShadow = Shadow(
    radius = 12.dp,
    offset = DpOffset(0.dp, 2.dp),
    color = Color.Black.copy(alpha = 0.3f),
)

/** Only the tab row is recorded, never the overlay that samples it. */
@Composable
internal fun LiquidTabLayer(
    pill: NavPillState,
    tabCount: Int,
    barGlass: LayerBackdrop? = null,
    content: @Composable () -> Unit,
) {
    val mode = LocalLiquidMode.current
    if (mode == MiniLens.Frost || tabCount == 0) {
        content()
        return
    }
    val tabs = rememberLayerBackdrop()
    Box(Modifier.fillMaxSize().layerBackdrop(tabs)) { content() }
    val lifted by remember(pill) { derivedStateOf { pill.shown.value > 0f && pill.lift.value > 0.01f } }
    if (!lifted) return
    Box(
        Modifier.layout { measurable, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val inset = NavRowPadding.toPx()
            val rect = pill.rect(Size(width - inset * 2f, height.toFloat()), tabCount, this)
            val grow = pill.lift.value * 3.dp.toPx()
            val x = ((rect?.left ?: 0f) + inset - grow).roundToInt()
            val y = ((rect?.top ?: 0f) - grow).roundToInt()
            val w = ((rect?.width ?: 0f) + 2 * grow).roundToInt().coerceIn(1, width.coerceAtLeast(1))
            val h = ((rect?.height ?: 0f) + 2 * grow).roundToInt().coerceIn(1, height.coerceAtLeast(1))
            val lens = measurable.measure(Constraints.fixed(w, h))
            layout(width, height) { lens.place(x, y) }
        }.drawBackdrop(
            backdrop = if (barGlass == null) tabs else rememberCombinedBackdrop(barGlass, tabs),
            shape = { CircleShape },
            effects = {
                if (mode == MiniLens.Deep) {
                    val lift = pill.lift.value.coerceIn(0f, 1f)
                    lens(
                        refractionHeight = 12.dp.toPx() * lift,
                        refractionAmount = 14.dp.toPx() * lift,
                        chromaticAberration = true,
                    )
                }
            },
            highlight = { Highlight.Default.copy(alpha = pill.lift.value.coerceIn(0f, 1f)) },
            shadow = { LiftShadow.copy(alpha = pill.lift.value.coerceIn(0f, 1f)) },
        ),
    )
}
