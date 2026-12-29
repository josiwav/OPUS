package com.mochyy.mochymusic.ui.screens.setup

import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.mochyy.mochymusic.ui.launch.LaunchGate
import com.mochyy.mochymusic.ui.component.backdropClick

private const val SetupAfterIntroMillis = 120L

@Composable
fun SetupWizardContainer(
    isVisible: Boolean,
    revealWithSplash: Boolean = false,
    onInitialStepReady: () -> Unit = {},
    onSetupCompleted: (String, Uri?) -> Unit,
    content: @Composable () -> Unit
) {
    val overlayProgress = remember { Animatable(if (revealWithSplash && isVisible) 1f else 0f) }
    var isFirstLaunch by remember { mutableStateOf(!revealWithSplash) }
    val smoothMotion = tween<Float>(durationMillis = 450, easing = FastOutSlowInEasing)

    LaunchedEffect(isVisible) {
        if (isVisible) {
            if (isFirstLaunch) {
                // first launch: the splash mark flies into home and its bones rise before onboarding comes up
                LaunchGate.awaitIntro()
                kotlinx.coroutines.delay(SetupAfterIntroMillis)
                isFirstLaunch = false
            }
            overlayProgress.animateTo(1f, smoothMotion)
        } else {
            isFirstLaunch = false
            overlayProgress.animateTo(0f, smoothMotion)
        }
    }

    Box(Modifier.fillMaxSize()) {
        content()
        if (overlayProgress.value > 0f) {
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer { alpha = overlayProgress.value }
                    .backdropClick()
            ) {
                SetupWizardScreen(
                    onComplete = onSetupCompleted,
                    onInitialStepReady = onInitialStepReady,
                )
            }
        }
    }
}
