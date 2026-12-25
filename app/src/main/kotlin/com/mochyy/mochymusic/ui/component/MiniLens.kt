package com.mochyy.mochymusic.ui.component

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mochyy.mochymusic.constants.DisableBlurKey
import com.mochyy.mochymusic.utils.rememberPreference

internal val MiniLensKey = stringPreferencesKey("miniPlayerLens")
internal val PreviousLensKey = stringPreferencesKey("previousMiniPlayerLens")

internal enum class MiniLens(val amount: Float) {
    Frost(0f), Soft(.085f), Deep(.16f);

    companion object {
        fun read(raw: String) = entries.firstOrNull { it.name == raw } ?: Frost
    }
}

// One sample from the existing frosted layer. Bend inward along the normal of a capsule,
// leaving the centre, controls and foreground outside the refraction pass.
private const val LensSource = """
uniform shader backdrop;
uniform float2 bounds;
uniform float strength;
half4 main(float2 p) {
    float2 mid = bounds * 0.5;
    float2 q = p - mid;
    float halfLine = max(0.0, mid.x - mid.y);
    float2 normal = q - float2(clamp(q.x, -halfLine, halfLine), 0.0);
    float edge = smoothstep(0.42, 1.0, length(normal) / max(mid.y, 1.0));
    float2 uv = p - normal * (strength * edge);
    return backdrop.eval(clamp(uv, float2(0.5), bounds - 0.5));
}
"""

@RequiresApi(33)
private class LensFilter(private val mode: MiniLens) {
    private val shader = RuntimeShader(LensSource).apply { setFloatUniform("strength", mode.amount) }
    private var width = 0f
    private var height = 0f
    private var effect: androidx.compose.ui.graphics.RenderEffect? = null

    fun forSize(w: Float, h: Float): androidx.compose.ui.graphics.RenderEffect? {
        if (w != width || h != height) {
            width = w
            height = h
            effect = runCatching {
                shader.setFloatUniform("bounds", w, h)
                android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "backdrop").asComposeRenderEffect()
            }.getOrNull()
        }
        return effect
    }
}

@Composable
internal fun miniLensModifier(preview: MiniLens? = null): Modifier {
    val (disabled) = rememberPreference(DisableBlurKey, false)
    if (disabled || Build.VERSION.SDK_INT < 33 || !LocalView.current.isHardwareAccelerated) return Modifier
    val (stored) = rememberPreference(MiniLensKey, MiniLens.Frost.name)
    val mode = preview ?: MiniLens.read(stored)
    if (mode == MiniLens.Frost) return Modifier
    val filter = remember(mode) { runCatching { LensFilter(mode) }.getOrNull() } ?: return Modifier
    return Modifier.graphicsLayer {
        renderEffect = if (size.height >= 1f && size.width >= size.height * 2f && size.height <= 100f * density) {
            filter.forSize(size.width, size.height)
        } else null
    }
}
