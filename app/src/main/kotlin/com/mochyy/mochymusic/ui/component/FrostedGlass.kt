// FrostedGlass.kt

package com.mochyy.mochymusic.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import dev.chrisbanes.haze.materials.HazeMaterials
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import com.mochyy.mochymusic.ui.theme.opusColor
import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.constants.ChromeGlassStyle
import com.mochyy.mochymusic.constants.ChromeGlassStyleKey
import com.mochyy.mochymusic.constants.DisableBlurKey
import com.mochyy.mochymusic.utils.rememberEnumPreference
import com.mochyy.mochymusic.utils.rememberPreference

/*
 * The floating nav bar and mini player sample the same blurred app backdrop. A theme tint,
 * an inset hairline and a faint shadow keep the controls distinct from the page.
 * Both bars use what's here, so they can't drift apart.
 */

/** The hairline is 2 real pixels on every screen, not 2dp: any thicker and it reads as a border. */
private const val ChromeOutlineWidthPx = 2f

private val ChromeOutlineStroke = Stroke(ChromeOutlineWidthPx)

/** Lifts the chrome off a light page without looking like a dark halo on a black one. */
val ChromeShadow = Shadow(radius = 6.3.dp, color = Color.Black.copy(alpha = 0.12f), spread = 2.dp)

/** The lit tab's pill in the nav bar, and the round press behind the mini player's buttons. */
val ChromeHighlightColor = Color.White.copy(alpha = 0.1f)

// BitChord 7709344 MiniPlayer and FloatingBottomBar. See NOTICE.
@Composable
fun FrostedChromeGlass(
    state: GlassState,
    pureBlack: Boolean,
    modifier: Modifier = Modifier,
    // which bar this is, so a look's glass shader can draw each one its own way
    surface: ChromeSurface = ChromeSurface.NavBar,
    // the lit tab's pill for a glass that draws it, given the bar's size; read while drawing
    pill: ((Size) -> ChromePill?)? = null,
    // enables gpu fallback blur on android 10-11 for module bars while keeping default chrome zero-overhead
    fallbackBlur: Boolean = false,
    liquidAllowed: Boolean = true,
    exportedBackdrop: com.mochyy.mochymusic.ui.component.backdrop.backdrops.LayerBackdrop? = null,
) {
    val moduleGlass = rememberChromeModuleGlass()
    if (moduleGlass != null) {
        if (moduleGlass.isNative && moduleGlass.shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ModuleChromeGlass(state, moduleGlass, pureBlack, surface, modifier, pill)
            return
        }
        val transpiled = moduleGlass.shader as? TranspiledAgsl
        if (!moduleGlass.isNative && transpiled != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            var glFailed by remember(moduleGlass) { mutableStateOf(false) }
            if (!glFailed) {
                FallbackModuleChromeGlass(
                    state = state,
                    glass = moduleGlass,
                    transpiled = transpiled,
                    pureBlack = pureBlack,
                    surface = surface,
                    onFailed = { glFailed = true },
                    modifier = modifier,
                    pill = pill,
                )
                return
            }
        }
        moduleGlass.fallback?.let { staticFallback ->
            StaticFallbackChromeGlass(staticFallback, pureBlack, modifier)
            return
        }
    }
    val shape = if (surface == ChromeSurface.MiniPlayer) MiniPlayerShape else NavBarShape
    // Both BitChord lens modes already supply their own directional highlight.
    if (liquidAllowed && LocalLiquidMode.current != MiniLens.Frost) {
        val lens = bitChordGlass(state, shape, MaterialTheme.colorScheme.background, exportedBackdrop = exportedBackdrop)
        if (lens != null) {
            Box(modifier.reportChromeDraw(surface, LocalLiquidMode.current).then(lens))
            return
        }
    }
    // Match BitChord MiniPlayer and FloatingBottomBar on the actual frosted
    // surface, including lens fallback. Modules and the expanded sheet own their edges.
    val frosted = if (liquidAllowed && moduleGlass == null) {
        modifier.reportChromeDraw(surface, MiniLens.Frost).bitChordFrostEdge(shape)
    } else modifier
    ChromeFrost(state, surface, shape, frosted)
}

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
internal fun chromeMaterial(surface: ChromeSurface, container: Color) =
    if (surface == ChromeSurface.MiniPlayer) HazeMaterials.thin(container)
    else HazeMaterials.regular(container)

// Both the live preview and the actual controls sit beside the source they read.
@OptIn(ExperimentalHazeMaterialsApi::class, dev.chrisbanes.haze.ExperimentalHazeApi::class)
@Composable
internal fun ChromeFrost(
    state: GlassState,
    surface: ChromeSurface,
    shape: Shape,
    modifier: Modifier,
) {
    val (disabled) = rememberPreference(DisableBlurKey, false)
    val container = MaterialTheme.colorScheme.surface
    val style = chromeMaterial(surface, container)
    // Subscribe to membership, not a snapshot of a layer's release flag.
    // Haze manages recording/replacement of each area during navigation.
    val sourceReady = state.hazeState.areas.isNotEmpty()
    val accelerated = androidx.compose.ui.platform.LocalView.current.isHardwareAccelerated
    val clipped = modifier.clip(shape)
    Box(
        if (disabled || !accelerated || Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !sourceReady) {
            clipped.background(container)
        } else {
            clipped.optimizedHazeEffect(state.hazeState, style) {
                // The player has its own capture layer. Only sample the sibling page,
                // even when the enclosing player's Haze z-index equals the page's.
                canDrawArea = { true }
                blurEnabled = true
            }
        }
    )
}

@Composable
internal fun chromeBaseColor(pureBlack: Boolean): Color =
    if (pureBlack) Color.Black else opusColor(GlassChromeColor, Color(0xFFF3F3F3))

/** the look's glass while the bars draw it, so a bar can leave out the hairline, shadow or pill the glass draws itself; null while they keep mochy's frost */
@Composable
internal fun rememberChromeModuleGlass(): com.mochyy.mochymusic.modules.skin.ActiveGlass? {
    // android 13+ runs native agsl, 10-12 runs the gles 3.0 fallback, and 7-9 uses an optional static fallback; blur off keeps plain chrome
    val (style) = rememberEnumPreference(ChromeGlassStyleKey, defaultValue = ChromeGlassStyle.FROSTED)
    val (blurOff) = rememberPreference(DisableBlurKey, defaultValue = false)
    val glass = com.mochyy.mochymusic.modules.skin.ActiveSkin.glass ?: return null
    if (style != ChromeGlassStyle.MODULE || blurOff) return null
    val liveSupported = when {
        glass.isNative -> glass.shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        else -> glass.shader is TranspiledAgsl && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    }
    return glass.takeIf { liveSupported || it.fallback != null }
}

internal fun Modifier.bitChordFrostEdge(shape: Shape): Modifier =
    border(0.5.dp, Color.White.copy(alpha = 0.10f), shape)

// Check the actual draw path of each surface on the disposable CI device.
// The active preference alone cannot distinguish fallback from a working lens.
@Composable
private fun Modifier.reportChromeDraw(surface: ChromeSurface, mode: MiniLens): Modifier {
    if (!com.mochyy.mochymusic.BuildConfig.DEBUG) return this
    val reported = remember(surface, mode) { booleanArrayOf(false) }
    return drawWithContent {
        drawContent()
        if (!reported[0] && size.minDimension > 0f) {
            reported[0] = true
            android.util.Log.i("OpusGlass", "Chrome drawn ${surface.name} ${mode.name}")
        }
    }
}

/** the bars that share the chrome glass; [kind] is the number a look's glass shader gets for each */
enum class ChromeSurface(val kind: Float) { NavBar(0f), MiniPlayer(1f), WideBar(2f) }

/**
 * The chrome's hairline round a rounded rect, kept just inside it so the parent's clip can't
 * shave half of it off. [alpha] fades it, for the mini player as it opens.
 */
fun DrawScope.drawChromeOutline(
    topLeft: Offset,
    size: Size,
    cornerRadius: Float,
    alpha: Float = 1f,
    edgeColor: Color = Color.White,
) {
    val half = ChromeOutlineWidthPx / 2f
    drawRoundRect(
        brush = Brush.verticalGradient(
            0f to edgeColor.copy(alpha = 0.42f),
            0.48f to edgeColor.copy(alpha = 0.27f),
            1f to edgeColor.copy(alpha = 0.18f),
            startY = topLeft.y,
            endY = topLeft.y + size.height,
        ),
        topLeft = Offset(topLeft.x + half, topLeft.y + half),
        size = Size(size.width - ChromeOutlineWidthPx, size.height - ChromeOutlineWidthPx),
        cornerRadius = CornerRadius((cornerRadius - half).coerceAtLeast(0f)),
        style = ChromeOutlineStroke,
        alpha = alpha,
    )
}
