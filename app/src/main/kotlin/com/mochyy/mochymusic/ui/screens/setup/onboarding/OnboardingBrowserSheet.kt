// the sign-in browser sheet that opens inside the onboarding sheet, the page behind it recedes like a covered popup sheet

package com.mochyy.mochymusic.ui.screens.setup.onboarding

import com.mochyy.mochymusic.ui.component.SettingsInk
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.theme.OpusPanel
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.importer.account.AccountService
import com.mochyy.mochymusic.ui.component.SheetGrabber
import com.mochyy.mochymusic.ui.component.rememberSheetGrabberBend
import kotlinx.coroutines.launch

/** one spring for the sheet and the page behind it so the two never drift apart */
internal val BrowserSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow, visibilityThreshold = 0.0005f)

/** the browser bar is solid behind its text, then fades out over the top of the web page */
private val BarSolidHeight = 76.dp
private val BarFadeHeight = 28.dp

/** how far the page behind shrinks and how much of its top shows above the browser sheet */
internal const val BehindScale = 0.92f
internal val BrowserPeek = 26.dp

/** the browser sheet, presence goes 0 hidden to 1 open and the caller recedes the page behind with it */
@Composable
internal fun OnboardingBrowserSheet(
    service: AccountService,
    presence: Animatable<Float, AnimationVector1D>,
    fullScreen: Boolean = false,
    onClose: () -> Unit,
    content: @Composable (onUrlChange: (String) -> Unit, onLoadingChange: (Boolean) -> Unit, modifier: Modifier) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("https://") }
    var dragPx by remember { mutableStateOf(0f) }
    var sheetHeightPx by remember { mutableStateOf(1f) }
    val surface = SettingsAppearance.page
    val barTop = SettingsAppearance.card
    val barBottom = SettingsAppearance.card
    val arrowAfterPx = with(LocalDensity.current) { 8.dp.toPx() }
    // the bar folds into an arrow while it's pulled down and while the sheet slides away, like every other sheet's
    val bend = rememberSheetGrabberBend { dragPx > arrowAfterPx || (presence.isRunning && presence.targetValue == 0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = if (fullScreen) 0.dp else BrowserPeek)
            .onSizeChanged { sheetHeightPx = it.height.toFloat().coerceAtLeast(1f) }
            .graphicsLayer {
                if (fullScreen) alpha = presence.value
                else translationY = (1f - presence.value) * size.height + dragPx
            }
            .then(if (fullScreen) Modifier else Modifier.clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)))
            .background(surface)
            .then(if (fullScreen) Modifier.statusBarsPadding() else Modifier),
    ) {
        // the page starts right under the bar's solid part; the bar's fade then lies over the page
        content({ url = it }, { }, Modifier.fillMaxSize().padding(top = BarSolidHeight).navigationBarsPadding())

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarSolidHeight + BarFadeHeight)
                .background(
                    Brush.verticalGradient(
                        0f to barTop,
                        BarSolidHeight / (BarSolidHeight + BarFadeHeight) to barBottom,
                        1f to barBottom.copy(alpha = 0f),
                    )
                )
                .pointerInput(fullScreen) {
                    if (fullScreen) return@pointerInput
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragPx > sheetHeightPx * 0.22f) {
                                onClose()
                            }
                            scope.launch {
                                val start = dragPx
                                androidx.compose.animation.core.animate(start, 0f, animationSpec = BrowserSpring) { v, _ -> dragPx = v }
                            }
                        },
                    ) { change, delta ->
                        change.consume()
                        dragPx = (dragPx + delta).coerceAtLeast(0f)
                    }
                },
        ) {
            if (!fullScreen) Box(Modifier.fillMaxWidth().height(14.dp), contentAlignment = Alignment.TopCenter) {
                SheetGrabber(bend = { bend.value }, modifier = Modifier.offset(y = 5.dp), color = OpusForeground.copy(alpha = 0.9f))
            }
            BrowserSheetBar(
                icon = { ProviderSquircle(service, size = 38.dp) },
                title = stringResource(R.string.onb_sign_in_to, service.label),
                url = url,
                onClose = onClose,
            )
        }
    }
}

/** the browser's bar: whose sign-in it is, the address it's on, and a close button; the module sign-in sheet shows the same one */
@Composable
internal fun BrowserSheetBar(
    icon: @Composable () -> Unit,
    title: String,
    url: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(start = 20.dp, end = 16.dp, top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = OpusForeground,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                url.removePrefix("https://").removePrefix("www.").substringBefore('?').ifEmpty { "https://" },
                color = SettingsInk,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(opusColor(Color.Black.copy(alpha = 0.28f), Color(0xFFD6D6D6)))
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.podium_close), contentDescription = stringResource(R.string.onb_close), tint = OpusForeground, modifier = Modifier.size(20.dp))
        }
    }
}
