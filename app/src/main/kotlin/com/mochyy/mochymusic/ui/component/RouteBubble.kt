package com.mochyy.mochymusic.ui.component

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.component.backdrop.RuntimeShader
import com.mochyy.mochymusic.ui.component.backdrop.RuntimeShaderCache
import com.mochyy.mochymusic.ui.component.backdrop.highlight.Highlight
import com.mochyy.mochymusic.ui.component.backdrop.highlight.HighlightStyle
import com.mochyy.mochymusic.ui.component.backdrop.internal.BubbleHighlightShaderString
import kotlin.math.PI

/** One perimeter for clipping, shadow, directional light and refraction, including the pointer. */
internal object RouteBubble : Shape {
    val tipHeight = 6.dp

    // The two shader passes use different pixel densities. Measure in each pass's own space.
    fun geometry(size: Size, density: Density): FloatArray = with(density) {
        val height = tipHeight.toPx().coerceAtMost(size.height)
        val radius = ((size.height - height) / 2f).coerceAtMost(size.width / 2f)
        val halfTip = 7.dp.toPx().coerceAtMost(size.width / 2f - radius)
        floatArrayOf(height, halfTip, radius, size.width / 2f)
    }

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val (height, halfTip, r, center) = geometry(size, density)
        val base = size.height - height
        return Outline.Generic(Path().apply {
            moveTo(r, 0f)
            arcTo(Rect(size.width - 2 * r, 0f, size.width, base), -90f, 180f, false)
            lineTo(center + halfTip, base)
            lineTo(center, size.height)
            lineTo(center - halfTip, base)
            arcTo(Rect(0f, 0f, 2 * r, base), 90f, 180f, false)
            close()
        })
    }

    private val lighting = HighlightStyle.Default
    val highlight = Highlight(style = object : HighlightStyle by lighting {
        override fun DrawScope.createShader(shape: Shape, runtimeShaderCache: RuntimeShaderCache): RuntimeShader =
            runtimeShaderCache.obtainRuntimeShader("BubbleHighlight", BubbleHighlightShaderString).apply {
                setFloatUniform("size", size.width, size.height)
                setFloatUniform("cornerRadii", geometry(size, this@createShader))
                setColorUniform("color", lighting.color.copy(alpha = 1f))
                setFloatUniform("angle", lighting.angle * (PI / 180f).toFloat())
                setFloatUniform("falloff", lighting.falloff)
            }
    })
}
