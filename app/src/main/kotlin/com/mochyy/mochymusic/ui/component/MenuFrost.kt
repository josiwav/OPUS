// BitChord 7709344: IosMenu.menuBackdropFrost, PlayerFrost and AndroidPlayerHost.
// GPL-3.0, see NOTICE. Each OPUS menu host samples only its sibling.
package com.mochyy.mochymusic.ui.component

import android.os.Build
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.constants.DisableBlurKey
import com.mochyy.mochymusic.ui.component.backdrop.backdrops.SnapshotBackdrop
import com.mochyy.mochymusic.ui.component.backdrop.backdrops.rememberSnapshotBackdrop
import com.mochyy.mochymusic.ui.component.backdrop.backdrops.snapshotBackdropSource
import com.mochyy.mochymusic.ui.component.backdrop.drawBackdrop
import com.mochyy.mochymusic.ui.component.backdrop.effects.blur
import com.mochyy.mochymusic.ui.component.backdrop.effects.colorControls
import com.mochyy.mochymusic.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

internal val LocalLiveMenu = staticCompositionLocalOf<dev.chrisbanes.haze.HazeState?> { null }
internal val LocalMenuBackdrop = staticCompositionLocalOf<SnapshotBackdrop?> { null }

@Composable
internal fun rememberMenuBackdrop(open: () -> Boolean): SnapshotBackdrop? {
    val (disabled) = rememberPreference(DisableBlurKey, false)
    if (disabled || LocalGlassRecovery.current || Build.VERSION.SDK_INT < 31 ||
        !LocalView.current.isHardwareAccelerated) return null
    val still = rememberSnapshotBackdrop()
    val visible by rememberUpdatedState(open)
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner, still) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> still.release()
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> if (visible()) still.capture()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            still.release()
        }
    }
    LaunchedEffect(still) {
        snapshotFlow { visible() }.collectLatest {
            if (it) still.capture() else {
                delay(400L)
                still.release()
            }
        }
    }
    return still
}

@Composable
internal fun Modifier.menuSource(still: SnapshotBackdrop?, floor: Color = Color.Transparent) =
    if (still == null) this else snapshotBackdropSource(still, floor)

@Composable
internal fun Modifier.menuSurface(
    shape: Shape,
    base: Color,
    fallback: Modifier,
    player: Boolean = false,
    contextual: Boolean = false,
): Modifier {
    val light = base.luminance() > .5f
    val fill = if (light) Color(0xFFF6F6F7) else MenuFrostDark
    val alpha = when {
        player && !contextual -> MENU_FROST_ALPHA
        light -> .72f
        contextual -> .60f
        else -> .80f
    }
    val live = LocalLiveMenu.current
    if (live != null && live.areas.isNotEmpty()) return clip(shape).liveMenuFrost(live, fill, alpha)
    val backdrop = LocalMenuBackdrop.current
    if (backdrop == null || !backdrop.hasStill) return then(fallback)
    // Convert before entering the scaled layer so the 24 dp radius scales once.
    val radius = with(LocalDensity.current) { 24.dp.toPx() } * .25f
    return clip(shape).drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            colorControls(saturation = 1.8f)
            blur(radius)
        },
        highlight = null,
        shadow = null,
        onDrawSurface = { drawRect(fill.copy(alpha = alpha)) },
        backdropScale = .25f,
    )
}
