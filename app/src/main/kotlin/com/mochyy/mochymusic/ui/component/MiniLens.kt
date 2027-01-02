/*
 * Port of BitChord's LiquidGlass.kt, GPL-3.0, adapted there from
 * EchoMusicApp/Echo-Music (GPL-3.0). Rendering code is Kyant0/backdrop,
 * Apache-2.0, with BitChord's changes. See NOTICE.
 * OPUS changes the preferences and backdrop capture adapter.
 */
package com.mochyy.mochymusic.ui.component

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Shape
import com.mochyy.mochymusic.ui.component.backdrop.backdrops.LayerBackdrop
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.draw.clip
import com.mochyy.mochymusic.ui.component.backdrop.highlight.HighlightElement
import com.mochyy.mochymusic.ui.component.backdrop.internal.ShapeProvider
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.constants.DisableBlurKey
import com.mochyy.mochymusic.ui.component.backdrop.Backdrop
import com.mochyy.mochymusic.ui.component.backdrop.drawBackdrop
import com.mochyy.mochymusic.ui.component.backdrop.effects.blur
import com.mochyy.mochymusic.ui.component.backdrop.effects.colorControls
import com.mochyy.mochymusic.ui.component.backdrop.effects.lens
import com.mochyy.mochymusic.ui.component.backdrop.highlight.Highlight
import com.mochyy.mochymusic.ui.component.backdrop.shadow.Shadow
import com.mochyy.mochymusic.utils.rememberPreference


private const val VIBRANCY = 1f
private const val BLUR_RADIUS_DP = 8f
private const val LENS_HEIGHT = 0.5f
private const val LENS_AMOUNT = 0.5f
private const val LENS_MAX_DP = 48f

/** BitChord LiquidGlass.SURFACE_OPACITY in both themes. */
internal fun liquidSurfaceTint(surface: Color): Color =
    if (surface.luminance() > 0.5f) Color(0xFFFAFAFA).copy(alpha = 0.40f)
    else Color(0xFF121212).copy(alpha = 0.40f)

/**
 * Resolution fraction the glass surface records and processes its backdrop at.
 *
 * A third, which is what Echo's `glassResolutionScale` comes to at this blur
 * radius. It was briefly raised to a half while the sharp-text bug was being
 * chased — wrongly, as it turned out: the cause was a transparent backdrop, not
 * the resample (see MainActivity's `paintBackdrop`). A third is nine times fewer
 * pixels than full resolution through the colour matrix, the blur and the lens
 * shader, on as many as six surfaces at once in the middle of a fold, and the
 * blur is what hides the upscale.
 */
private const val GLASS_RESOLUTION_SCALE = 0.33f

/**
 * The blur and resolution under BitChord’s performance mode. With no lens to
 * bend what is behind it, the frost alone has to break up a page's text, so it
 * is twice the radius — and that wider blur hides a smaller recording, which
 * takes the surface from about 11% of its pixels to about 6%.
 */
private const val FROST_BLUR_RADIUS_DP = 16f
private const val FROST_RESOLUTION_SCALE = 0.25f


@Composable
internal fun glassContentColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color.Black else Color.White

@Composable
internal fun glassIndicatorColor(): Color =
    Color.White.copy(alpha = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) 0.5f else 0.14f)

@Composable
internal fun liquidInkOr(fallback: Color): Color =
    if (LocalLiquidMode.current == MiniLens.Frost) fallback else glassContentColor()

internal val LocalLiquidMode = staticCompositionLocalOf { MiniLens.Frost }

// A control can sample only its sibling page. The Activity's glassRoot also
// contains the top controls, so using that node here would create a draw cycle.
internal val LocalControlBackdrop = staticCompositionLocalOf<GlassState?> { null }

@Composable
internal fun rememberLiquidMode(): MiniLens {
    val (stored) = rememberPreference(MiniLensKey, MiniLens.Frost.name)
    val requested = MiniLens.read(stored)
    if (requested == MiniLens.Frost) return requested
    val (disabled) = rememberPreference(DisableBlurKey, false)
    return requested.effective(
        api = Build.VERSION.SDK_INT,
        accelerated = LocalView.current.isHardwareAccelerated,
        blurEnabled = !disabled,
        moduleGlass = rememberChromeModuleGlass() != null,
    )
}

@Composable
internal fun rememberControlBackdrop(): GlassState? =
    if (LocalLiquidMode.current == MiniLens.Frost && !LocalTopFadeEnabled.current) null else rememberPageGlass()

internal fun Modifier.captureControlBackdrop(state: GlassState?): Modifier =
    if (state == null) this else glassRoot(state)

// The page and the header field are separate siblings. Record the field only,
// never the controls reading it. Progressive headers already expose the page.
@Composable
internal fun rememberHeaderField(page: GlassState?): GlassState? =
    if (page == null || page.topEdge != null || LocalLiquidMode.current == MiniLens.Frost) null
    else remember(page) { GlassState(underlay = page) }

@Composable
internal fun Modifier.controlGlass(
    fallback: Modifier,
    state: GlassState? = LocalControlBackdrop.current,
    shape: Shape = CircleShape,
): Modifier {
    if (state == null || LocalLiquidMode.current == MiniLens.Frost) return then(fallback)
    val lens = bitChordGlass(state, shape, MaterialTheme.colorScheme.background) ?: return then(fallback)
    return then(lens)
}

// BitChord DetailScreen keeps the control fill and only adds the directional edge.
@Composable
internal fun Modifier.liquidGlassRim(shape: CornerBasedShape): Modifier {
    if (LocalLiquidMode.current == MiniLens.Frost) return this
    val shapeProvider = remember(shape) { ShapeProvider { shape } }
    return then(HighlightElement(shapeProvider = shapeProvider, highlight = { Highlight.Default }))
}

@Composable
internal fun Modifier.lightweightLiquidGlass(): Modifier {
    if (LocalLiquidMode.current == MiniLens.Frost) return this
    val tint = liquidSurfaceTint(MaterialTheme.colorScheme.surface)
    return clip(CircleShape).background(tint, CircleShape)
        .liquidGlassRim(CircleShape).border(0.5.dp, Color.White.copy(alpha = 0.10f), CircleShape)
        .padding(horizontal = 10.dp, vertical = 5.dp)
}

@Composable
internal fun bitChordGlass(
    state: GlassState,
    shape: Shape,
    foundation: Color,
    preview: MiniLens? = null,
    exportedBackdrop: LayerBackdrop? = null,
): Modifier? {
    val (disabled) = rememberPreference(DisableBlurKey, false)
    if (LocalGlassRecovery.current || disabled || Build.VERSION.SDK_INT < 31 || !LocalView.current.isHardwareAccelerated ||
        !state.captureEnabled || !state.backdropReady) return null
    val mode = preview ?: LocalLiquidMode.current
    if (mode == MiniLens.Frost) return null
    // On S/Sv2 the normal lens loses its shader, not its sampling scale.
    // Keep LiquidStartup and the progressive header's mode selection untouched.
    val requested = if (Build.VERSION.SDK_INT < 33 && preview == null)
        MiniLens.read(rememberPreference(MiniLensKey, MiniLens.Frost.name).value) else mode
    val glassPerformance = requested == MiniLens.Soft
    val backdrop = chromeOrPageBackdrop(state, foundation)
    val density = LocalDensity.current
    val resolutionScale = if (glassPerformance) FROST_RESOLUTION_SCALE else GLASS_RESOLUTION_SCALE
    val blurRadiusDp = if (glassPerformance) FROST_BLUR_RADIUS_DP else BLUR_RADIUS_DP
    val blurPx = with(density) { blurRadiusDp.dp.toPx() } * resolutionScale
    val lensHeightPx = with(density) { (LENS_HEIGHT * LENS_MAX_DP).dp.toPx() } * resolutionScale
    val lensAmountPx = with(density) { (LENS_AMOUNT * LENS_MAX_DP).dp.toPx() } * resolutionScale
    val surfaceTintColor = liquidSurfaceTint(MaterialTheme.colorScheme.surface)

    return Modifier.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            colorControls(saturation = 1f + 0.5f * VIBRANCY)
            blur(blurPx)
            if (!glassPerformance && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx,
                    depthEffect = true,
                    chromaticAberration = true,
                    cornerDensity = density,
                )
            }
        },
        highlight = { if (shape === RouteBubble) RouteBubble.highlight else Highlight.Default },
        shadow = { Shadow.Default },
        onDrawSurface = {
            drawRect(color = surfaceTintColor, size = size)
        },
        exportedBackdrop = exportedBackdrop,
        backdropScale = resolutionScale,
    )
}

/** BitChord's effect samples the existing OPUS display list in window coordinates. */
internal class OpusBackdrop(private val state: GlassState, private val foundation: Color) : Backdrop {
    override val isCoordinatesDependent = true
    private var loggedDraw = false

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        // This layer is already scaled and padded. Fill its entire clip, including
        // the blur margin, so transparent pages cannot leak sharp text through it.
        drawIntoCanvas { it.nativeCanvas.drawColor(foundation.toArgb()) }
        if (Build.VERSION.SDK_INT < 31 || coordinates == null || !coordinates.isAttached ||
            !state.captureEnabled || !state.backdropReady) return
        val origin = coordinates.localToWindow(Offset.Zero)
        state.underlay?.let { drawLayerAt(it, origin) }
        drawLayerAt(state, origin)
    }

    private fun DrawScope.drawLayerAt(layer: GlassState, origin: Offset) {
        if (Build.VERSION.SDK_INT < 31 || !layer.backdropReady || !layer.captureEnabled) return
        val node = layer.renderNode ?: return
        val offset = origin - layer.rootPosition
        if (!offset.x.isFinite() || !offset.y.isFinite()) return
        translate(-offset.x, -offset.y) {
            drawIntoCanvas { canvas ->
                if (canvas.nativeCanvas.isHardwareAccelerated) {
                    canvas.nativeCanvas.drawGlassNode(node)
                    if (com.mochyy.mochymusic.BuildConfig.DEBUG && !loggedDraw) {
                        loggedDraw = true
                        android.util.Log.i("OpusGlass", "Backdrop drawn")
                    }
                }
            }
        }
    }
}

// MainActivity owns the navigation layer. Page-local and header sources never
// sample that layer (which contains the page itself).
internal val LocalChromeLayer = staticCompositionLocalOf<Pair<GlassState, LayerBackdrop>?> { null }

@Composable
internal fun chromeOrPageBackdrop(state: GlassState, foundation: Color): Backdrop {
    val chrome = LocalChromeLayer.current
    return if (chrome != null && chrome.first === state) chrome.second
    else remember(state, foundation) { OpusBackdrop(state, foundation) }
}
