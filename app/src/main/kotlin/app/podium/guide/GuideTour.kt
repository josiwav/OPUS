package app.podium.guide

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import app.podium.core.designsystem.i18n.LocalAppLanguage
import app.podium.core.designsystem.shell.DeviceAppearance
import app.podium.core.designsystem.shell.ShellPalette
import app.podium.core.designsystem.shell.palette
import app.podium.core.designsystem.theme.PodiumTheme
import com.mochyy.mochymusic.R
import kotlinx.coroutines.isActive

/** PODIUM's GPL-3.0 model draws the demonstration only. The OPUS controls own all practice input. */
@Composable
internal fun ModelStage(
    step: GuideStep,
    palette: ShellPalette,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    staticPreview: Boolean = false,
) {
    val reduced = staticPreview || reducedMotion || PodiumTheme.motion.reduced
    val geometry = remember { StageGeometry() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val modelInk = remember(palette) { ModelInk.of(palette) }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val typeface = PodiumTheme.type.row
    val language = LocalAppLanguage.current
    val labels = remember(measurer, density, typeface, language) { ModelLabels(measurer, density, typeface, language) }
    var clock by remember(step) { mutableFloatStateOf(0f) }
    val camera = remember(step) { Camera() }
    LaunchedEffect(step, reduced, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            camera.moveTo(Shot.of(step), reduced = true)
            if (!reduced) {
                val start = androidx.compose.runtime.withFrameNanos { it }
                while (isActive) androidx.compose.runtime.withFrameNanos { clock = (it - start) / 1e9f }
            }
        }
    }
    val description = stringResource(R.string.opus_guide_demonstration)
    Canvas(modifier.clipToBounds().semantics { contentDescription = description }) {
        val now = if (reduced) Demo.stillFrame(step) else clock.coerceAtMost(Demo.period(step))
        val scene = Demo.scene(step, now)
        geometry.update(this, camera, scene)
        drawStage(geometry, camera, modelInk, labels, scene, now)
    }
}

@Composable
internal fun VintageStudioPreview(modifier: Modifier = Modifier) {
    val palette = remember { DeviceAppearance().palette(darkTheme = true) }
    ModelStage(
        GuideStep.WELCOME,
        palette,
        modifier = modifier.background(TourBackground),
        staticPreview = true,
    )
}

private val TourBackground = Color(0xFF09090B)
