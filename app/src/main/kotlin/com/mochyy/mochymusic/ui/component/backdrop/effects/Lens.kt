/*
 * Vendored from Kyant0/backdrop v2.0.0 (io.github.kyant0:backdrop)
 * https://github.com/Kyant0/backdrop — Copyright 2025 Kyant0, Apache License 2.0
 *
 * Vendored so the library ships as source with this app (binary AARs compiled
 * against older Compose broke at runtime) and to add a backdrop resolution
 * scale for cheaper effect rendering. KMP expect/actual declarations were
 * merged into this single Android source set. Package renamed accordingly.
 */
package com.mochyy.mochymusic.ui.component.backdrop.effects

import androidx.annotation.FloatRange
import com.mochyy.mochymusic.ui.component.RouteBubble
import com.mochyy.mochymusic.ui.component.backdrop.internal.BubbleRefractionShaderString
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.fastCoerceAtLeast
import androidx.compose.ui.util.fastCoerceAtMost
import com.mochyy.mochymusic.ui.component.backdrop.BackdropEffectScope
import com.mochyy.mochymusic.ui.component.backdrop.internal.RoundedRectRefractionShaderString
import com.mochyy.mochymusic.ui.component.backdrop.internal.RoundedRectRefractionWithDispersionShaderString
import com.mochyy.mochymusic.ui.component.backdrop.internal.RuntimeShaderEffect
import com.mochyy.mochymusic.ui.component.backdrop.isRuntimeShaderSupported

fun BackdropEffectScope.lens(
    @FloatRange(from = 0.0) refractionHeight: Float,
    @FloatRange(from = 0.0) refractionAmount: Float,
    depthEffect: Boolean = false,
    chromaticAberration: Boolean = false,
    // Only the BitChord lens samples dp corners at display density. Other
    // surfaces keep the scaled density of the layer and its own clip.
    cornerDensity: Density = this,
) {
    if (!isRuntimeShaderSupported()) return
    if (refractionHeight <= 0f || refractionAmount <= 0f) return

    if (padding > 0f) {
        padding = (padding - refractionHeight).fastCoerceAtLeast(0f)
    }

    val bubble = shape === RouteBubble && chromaticAberration
    val cornerRadii = if (bubble) RouteBubble.geometry(size, this) else cornerRadii(cornerDensity)
    val effect =
        if (cornerRadii != null) {
            val shader =
                if (bubble) {
                    obtainRuntimeShader("BubbleRefraction", BubbleRefractionShaderString)
                } else if (!chromaticAberration) {
                    obtainRuntimeShader(
                        "Refraction",
                        RoundedRectRefractionShaderString
                    )
                } else {
                    obtainRuntimeShader(
                        "RefractionWithDispersion",
                        RoundedRectRefractionWithDispersionShaderString
                    )
                }
            shader.apply {
                setFloatUniform("size", size.width, size.height)
                setFloatUniform("offset", -padding, -padding)
                setFloatUniform("cornerRadii", cornerRadii)
                setFloatUniform("refractionHeight", refractionHeight)
                setFloatUniform("refractionAmount", -refractionAmount)
                setFloatUniform("depthEffect", if (depthEffect) 1f else 0f)
                if (chromaticAberration) {
                    setFloatUniform("chromaticAberration", 1f)
                }
            }
            RuntimeShaderEffect(shader, "content")
        } else {
            throwUnsupportedSDFException()
        }
    effect(effect)
}

// Vendored change: support for io.github.kyant0:shapes' RoundedRectangularShape was
// dropped so the vendored sources have no external dependency; this app only passes
// CornerBasedShape here.
private fun BackdropEffectScope.cornerRadii(cornerDensity: Density): FloatArray? =
    when (val shape = shape) {
        is AbsoluteRoundedCornerShape -> {
            val size = size
            val maxRadius = size.minDimension / 2f
            val topLeft = shape.topStart.toPx(size, cornerDensity)
            val topRight = shape.topEnd.toPx(size, cornerDensity)
            val bottomRight = shape.bottomEnd.toPx(size, cornerDensity)
            val bottomLeft = shape.bottomStart.toPx(size, cornerDensity)
            floatArrayOf(
                topLeft.fastCoerceAtMost(maxRadius),
                topRight.fastCoerceAtMost(maxRadius),
                bottomRight.fastCoerceAtMost(maxRadius),
                bottomLeft.fastCoerceAtMost(maxRadius)
            )
        }

        is CornerBasedShape -> {
            val size = size
            val maxRadius = size.minDimension / 2f
            val isLtr = layoutDirection == LayoutDirection.Ltr
            val topLeft =
                if (isLtr) shape.topStart.toPx(size, cornerDensity)
                else shape.topEnd.toPx(size, cornerDensity)
            val topRight =
                if (isLtr) shape.topEnd.toPx(size, cornerDensity)
                else shape.topStart.toPx(size, cornerDensity)
            val bottomRight =
                if (isLtr) shape.bottomEnd.toPx(size, cornerDensity)
                else shape.bottomStart.toPx(size, cornerDensity)
            val bottomLeft =
                if (isLtr) shape.bottomStart.toPx(size, cornerDensity)
                else shape.bottomEnd.toPx(size, cornerDensity)
            floatArrayOf(
                topLeft.fastCoerceAtMost(maxRadius),
                topRight.fastCoerceAtMost(maxRadius),
                bottomRight.fastCoerceAtMost(maxRadius),
                bottomLeft.fastCoerceAtMost(maxRadius)
            )
        }

        else -> null
    }

private fun throwUnsupportedSDFException(): Nothing {
    throw UnsupportedOperationException(
        "Only RoundedRectangularShape or CornerBasedShape is supported in lens effects."
    )
}
