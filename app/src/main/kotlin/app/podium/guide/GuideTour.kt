package app.podium.guide

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import app.podium.core.designsystem.i18n.LocalAppLanguage
import app.podium.core.designsystem.shell.DeviceAppearance
import app.podium.core.designsystem.shell.ShellPalette
import app.podium.core.designsystem.shell.palette
import app.podium.core.designsystem.theme.PodiumTheme
import com.mochyy.mochymusic.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/** The Canvas stage and success beat come from PODIUM's GuideTour.kt (GPL-3.0). */
@Composable
internal fun GuideEssentials(step: GuideStep, guide: GuideState, palette: ShellPalette, reducedMotion: Boolean) {
    val phase = guide.phase
    val passed = step in guide.passed
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(step, phase, passed, reducedMotion, lifecycle) {
        if (!step.isCheckpoint) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (passed) {
                delay(1_100L)
                if (guide.step == step) guide.next()
            } else if (phase == LessonPhase.Demonstration) {
                delay(if (reducedMotion) 900L else (Demo.period(step) * 1_000).toLong())
                guide.finishDemonstration(step)
            }
        }
    }
    BackHandler(onBack = guide::back)
    BoxWithConstraints(Modifier.fillMaxSize().background(PodiumTheme.colors.canvas)) {
        val instructionHeight = maxHeight * .35f
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (step.isCheckpoint) GuideProgress(step, guide::skip, GuideStep.ESSENTIAL_CHECKPOINTS)
            ModelStage(
                step = step,
                palette = palette,
                onPass = { guide.pass(step) },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                practicing = step.isCheckpoint && phase == LessonPhase.Practice,
                reducedMotion = reducedMotion,
            )
            GuideInstruction(step, instructionHeight, guide.takeIf { step.isCheckpoint })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (step.isCheckpoint) {
                    GuideKey(stringResource(R.string.previous), guide::back, Modifier.weight(1f))
                    if (phase == LessonPhase.Practice && !passed) {
                        GuideKey(stringResource(R.string.retry), { guide.repeatDemonstration(step) }, Modifier.weight(1f))
                    }
                } else {
                    GuideKey(stringResource(R.string.onb_skip), guide::skip, Modifier.weight(1f))
                    GuideKey(stringResource(R.string.onb_continue_button), guide::begin, Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * The stage: the model, the camera's shot for [step], the looping demonstration, and the
 * listener's own tries ([onPass] when one works). [geometry] maps between the stage and the model.
 */
@Composable
internal fun ModelStage(
    step: GuideStep,
    palette: ShellPalette,
    onPass: () -> Unit,
    modifier: Modifier = Modifier,
    geometry: StageGeometry = remember { StageGeometry() },
    practicing: Boolean = false,
    reducedMotion: Boolean = false,
    staticPreview: Boolean = false,
) {
    val reduced = staticPreview || reducedMotion || PodiumTheme.motion.reduced
    val modelInk = remember(palette) { ModelInk.of(palette) }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val typeface = PodiumTheme.type.row
    val language = LocalAppLanguage.current
    val labels = remember(measurer, density, typeface, language) { ModelLabels(measurer, density, typeface, language) }
    var clock by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(reduced) {
        if (reduced) return@LaunchedEffect
        val start = androidx.compose.runtime.withFrameNanos { it }
        while (isActive) androidx.compose.runtime.withFrameNanos { clock = (it - start) / 1e9f }
    }
    var stepStart by remember { mutableFloatStateOf(0f) }
    val user = remember(step, practicing) { TourUser(step) }
    val camera = remember { Camera() }
    LaunchedEffect(step, practicing, reduced) {
        stepStart = clock
        camera.moveTo(Shot.of(step), reduced)
    }
    val pass by rememberUpdatedState(onPass)
    val primaryLabel = when (step) {
        GuideStep.TURN -> stringResource(R.string.opus_guide_wheel)
        GuideStep.CENTER -> stringResource(R.string.opus_guide_center)
        GuideStep.MENU -> stringResource(R.string.opus_guide_menu)
        GuideStep.PLAY -> stringResource(R.string.play)
        else -> stringResource(R.string.opus_guide_title)
    }
    val nextLabel = stringResource(R.string.flagship_next)
    Canvas(
        modifier
            .clipToBounds()
            .semantics {
                contentDescription = primaryLabel
                if (practicing) {
                    customActions = buildList {
                        add(CustomAccessibilityAction(primaryLabel) {
                            if (user.tryAccessible(step, clock)) pass()
                            true
                        })
                        if (step == GuideStep.PLAY) add(CustomAccessibilityAction(nextLabel) {
                            if (user.practiceTransport(clock, direction = 1)) pass()
                            true
                        })
                    }
                }
            }
            .then(if (staticPreview || !practicing) Modifier else Modifier.pointerInput(step, user) {
                tourGestures(step, user, geometry, { clock }, { pass() })
            }),
    ) {
        val now = if (reduced) 0f else clock
        val scene = if (practicing && (user.active(now) || step.isEssentials)) {
            user.scene(step, now, reduced)
        } else {
            Demo.scene(step, if (reduced) Demo.stillFrame(step) else (now - stepStart).coerceAtLeast(0f) % Demo.period(step))
        }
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
        onPass = {},
        modifier = modifier.background(TourBackground),
        staticPreview = true,
    )
}

private val TourBackground = Color(0xFF09090B)
