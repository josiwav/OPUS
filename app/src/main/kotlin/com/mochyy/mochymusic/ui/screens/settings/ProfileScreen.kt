// ProfileScreen.kt
//
// The Mochy page. A dark header holds the profile ID card over a banner gradient, with a giant MOCHY
// column sliding up the right edge. Pull the header down and it fills the screen, the card flips to
// a scratch-off barcode, and scratching it opens the month's recap (ui/screens/recap) - which hands
// back to this header when it's done. Below: listening time (into Stats), version, settings.

package com.mochyy.mochymusic.ui.screens.settings

import com.mochyy.mochymusic.ui.theme.LightControls
import com.mochyy.mochymusic.ui.screens.setup.onboarding.drawDaylight
import com.mochyy.mochymusic.ui.screens.setup.onboarding.drawSetupLight
import com.mochyy.mochymusic.ui.component.SettingsInk
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.em
import com.mochyy.mochymusic.ui.theme.OpusPanel
import com.mochyy.mochymusic.ui.component.headerTop
import com.mochyy.mochymusic.ui.component.HomeHeaderHeight
import com.mochyy.mochymusic.ui.component.rememberPageGlass
import com.mochyy.mochymusic.ui.component.rememberEdgeOpacity
import com.mochyy.mochymusic.ui.component.TopFadeBlur
import com.mochyy.mochymusic.ui.component.captureControlBackdrop
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.ui.component.opusCardShadow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.TextAutoSize
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.OpusBackground
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.component.BlurEffectCache
import com.mochyy.mochymusic.ui.component.rememberDeviceTilt
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.mochyy.mochymusic.BuildConfig
import com.mochyy.mochymusic.LocalAppContentObscured
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.OpusPresentationVisibility
import com.mochyy.mochymusic.constants.InnerTubeCookieKey
import com.mochyy.mochymusic.constants.ProfileCardNumberKey
import com.mochyy.mochymusic.constants.ProfileJoinedEpochDayKey
import com.mochyy.mochymusic.constants.ProfilePicUriKey
import com.mochyy.mochymusic.constants.UsernameKey
import com.mochyy.mochymusic.ui.component.HomeContentInset
import com.mochyy.mochymusic.ui.component.LocalZoomOutOverlayState
import com.mochyy.mochymusic.ui.component.OdometerNumber
import com.mochyy.mochymusic.ui.screens.profile.ProfileMorphHost
import com.mochyy.mochymusic.ui.screens.profile.rememberProfileMorphState
import com.mochyy.mochymusic.ui.screens.profiles.CardLook
import com.mochyy.mochymusic.ui.screens.profiles.LocalProfileSheet
import com.mochyy.mochymusic.ui.screens.profile.zoomsAwayFor
import com.mochyy.mochymusic.ui.screens.recap.DateLong
import com.mochyy.mochymusic.ui.screens.recap.Emphasized
import com.mochyy.mochymusic.ui.screens.recap.GiantTextState
import com.mochyy.mochymusic.ui.screens.recap.HeaderDots
import com.mochyy.mochymusic.ui.screens.recap.HeaderGrey
import com.mochyy.mochymusic.ui.screens.recap.HeaderText
import com.mochyy.mochymusic.ui.screens.recap.IdCardBack
import com.mochyy.mochymusic.ui.screens.recap.RecapAnchors
import com.mochyy.mochymusic.ui.screens.recap.RecapAvailability
import com.mochyy.mochymusic.ui.screens.recap.RecapRepository
import com.mochyy.mochymusic.ui.screens.recap.RecapStoryData
import com.mochyy.mochymusic.ui.screens.recap.RecapStoryHost
import com.mochyy.mochymusic.ui.screens.recap.ScanVerdict
import com.mochyy.mochymusic.ui.screens.recap.ScratchState
import com.mochyy.mochymusic.ui.screens.recap.StoryDark
import com.mochyy.mochymusic.ui.screens.recap.StoryDots
import com.mochyy.mochymusic.ui.screens.recap.StoryTextDark
import com.mochyy.mochymusic.ui.screens.recap.easeOutCubic
import com.mochyy.mochymusic.ui.screens.recap.giantText
import com.mochyy.mochymusic.ui.screens.recap.go
import com.mochyy.mochymusic.ui.screens.recap.lerpF
import com.mochyy.mochymusic.ui.screens.recap.recapBarcodeCaption
import com.mochyy.mochymusic.ui.screens.recap.recapBarcodePayload
import com.mochyy.mochymusic.ui.screens.recap.recapDots
import com.mochyy.mochymusic.ui.screens.recap.rememberRecapTime
import com.mochyy.mochymusic.ui.screens.setup.onboarding.OpusCredentialAspect
import com.mochyy.mochymusic.ui.screens.setup.onboarding.ProfileIdCard
import com.mochyy.mochymusic.ui.screens.update.rememberUpdateState
import com.mochyy.mochymusic.ui.screens.update.showAboutSheet
import com.mochyy.mochymusic.ui.screens.update.showUpdateSheet
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.ui.utils.stableSystemBars
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.viewmodels.UserProfileViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import com.mochyy.mochymusic.ui.component.RemoteFocus
import com.mochyy.mochymusic.ui.component.rememberResourcePainter

private object MochyGreeting {
    private fun pick() = listOf(
        R.string.profile_greeting_hello_again,
        R.string.profile_greeting_hey,
        R.string.profile_greeting_welcome_back,
        R.string.profile_greeting_good_to_see_you,
    ).random()

    // a string id, so the greeting follows the app language
    private val greetingState = mutableIntStateOf(R.string.profile_greeting_hello_again)
    private var wasBackgrounded = false

    val currentRes: Int get() = greetingState.intValue

    init {
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_STOP -> wasBackgrounded = true
                    Lifecycle.Event.ON_START -> if (wasBackgrounded) {
                        greetingState.intValue = pick()
                        wasBackgrounded = false
                    }
                    else -> Unit
                }
            },
        )
    }
}

/** Where the header is in its pull-down / scratch / recap life. */
private enum class HeaderStage { Collapsed, Pulling, Expanding, Expanded, Scanning, Invalid, Story }

@Composable
fun ProfileScreen(navController: NavController) {
    val pageBackground = OpusBackground
    val expandedBackground = opusColor(StoryDark, OpusPanel)
    val context = LocalContext.current
    val database = LocalDatabase.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val zoomOutState = LocalZoomOutOverlayState.current
    val updateState by rememberUpdateState()
    val obscured = LocalAppContentObscured.current
    val windowHeight = LocalWindowInfo.current.containerSize.height.toFloat()
    val statusBarTop = WindowInsets.stableSystemBars.asPaddingValues().calculateTopPadding()
    val topPx = with(density) { statusBarTop.toPx() }
    val cornerPx = with(density) { 26.dp.toPx() }

    val (localUsername) = rememberPreference(UsernameKey, "")
    val (innerTubeCookie) = rememberPreference(InnerTubeCookieKey, "")
    val (profilePicUri) = rememberPreference(ProfilePicUriKey, "")
    val (cardNumberPref, setCardNumber) = rememberPreference(ProfileCardNumberKey, "")
    val (joinedEpochDay, setJoinedEpochDay) = rememberPreference(ProfileJoinedEpochDayKey, -1L)
    val (forceRecap) = rememberPreference(com.mochyy.mochymusic.constants.ForceMonthlyRecapKey, false)

    // the profile page that opens out of the card (ui/screens/profile)
    val profile = rememberProfileMorphState()
    val profileSheet = LocalProfileSheet.current
    val cardPress = remember { MutableInteractionSource() }
    val cardPressed by cardPress.collectIsPressedAsState()
    val profileViewModel: UserProfileViewModel = hiltViewModel()

    var liveAccountName by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(innerTubeCookie) {
        if (innerTubeCookie.isBlank()) {
            liveAccountName = null
            return@LaunchedEffect
        }
        com.music.innertube.YouTube.cookie = innerTubeCookie
        com.music.innertube.YouTube.accountInfo().onSuccess { liveAccountName = it.name }
    }
    val accountName = localUsername.ifBlank { liveAccountName.orEmpty() }
    val totalListeningMs by remember(database) { database.totalListeningTimeMs() }.collectAsState(initial = 0L)

    // the onboarding writes the card's number and join date; an install from before it gets them once, here
    LaunchedEffect(cardNumberPref, joinedEpochDay) {
        if (cardNumberPref.isBlank()) setCardNumber((10_000_000_000L + Random.nextLong(89_999_999_999L)).toString())
        if (joinedEpochDay < 0L) setJoinedEpochDay((RecapRepository.firstPlayDate(database) ?: LocalDate.now()).toEpochDay())
    }
    val cardNumber = cardNumberPref.ifBlank { "00000000000" }
    val joinedDate = if (joinedEpochDay >= 0L) LocalDate.ofEpochDay(joinedEpochDay) else LocalDate.now()
    val joinedText = stringResource(R.string.profile_joined_at, joinedDate.format(DateLong))
    val photo: Any? = profilePicUri.takeIf { it.isNotBlank() }?.let { if (it.contains("://")) it else "file://$it" }

    val portraitTone by com.mochyy.mochymusic.ui.theme.rememberCoverThemeColor(photo as? String)
    // The mark's cyan, blue and indigo (opus_logo_vertical) carry an empty profile.
    val headerTopColor = lerp(pageBackground, portraitTone ?: Color(0xFF00C6FF), 0.44f)
    val headerMidColor = lerp(pageBackground, portraitTone ?: Color(0xFF008FFA), 0.32f)
    val darkProfile = com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme.current
    val headerGradient = Brush.verticalGradient(
        0f to headerTopColor,
        0.54f to headerMidColor,
        0.80f to lerp(pageBackground, portraitTone ?: Color(0xFF2563FF), 0.18f),
        1f to pageBackground,
    )

    // keep the morphing card's look current if Edit Profile changes the active profile while the sheet is open
    LaunchedEffect(profileSheet.isOpen, accountName, photo, cardNumber, joinedText) {
        if (profileSheet.isOpen) {
            profileSheet.updateLook(CardLook(accountName, photo, cardNumber, joinedText))
        }
    }

    // ---- header state -------------------------------------------------------------------------
    var stage by remember { mutableStateOf(HeaderStage.Collapsed) }
    var expand by remember { mutableFloatStateOf(0f) }
    var expandJob by remember { mutableStateOf<Job?>(null) }
    var pullPx by remember { mutableFloatStateOf(0f) }
    var downInHeader by remember { mutableStateOf(false) }
    val flip = remember { Animatable(0f) }
    val tiltX = remember { Animatable(0f) }
    val tiltY = remember { Animatable(0f) }
    var tiltTarget by remember { mutableStateOf(Offset.Zero) }
    val deviceTilt = rememberDeviceTilt()
    var scratchKey by remember { mutableIntStateOf(0) }
    val scratch = remember(scratchKey) { ScratchState() }
    val scan = remember { Animatable(0f) }
    var verdict by remember { mutableStateOf<ScanVerdict?>(null) }
    var recapKey by remember { mutableIntStateOf(0) }
    var recap by remember { mutableStateOf<RecapAvailability?>(null) }
    var story by remember { mutableStateOf<Pair<RecapStoryData, RecapAnchors>?>(null) }
    var storyCovering by remember { mutableStateOf(false) }
    var cardHidden by remember { mutableStateOf(false) }
    val contentIn = remember { Animatable(1f) }
    var rootOnScreen by remember { mutableStateOf(Offset.Zero) }
    var cardOnScreen by remember { mutableStateOf(Rect.Zero) }

    // the player covering the page is a hold, not a stop, so opening it doesn't recompose the whole page
    val time = rememberRecapTime(running = !storyCovering, held = { profile.holdsPage || obscured.value })
    val measurer = rememberTextMeasurer()
    val giantHeaderInk = opusColor(HeaderText, OpusForeground.copy(alpha = 0.86f))
    val giantExpandedInk = opusColor(StoryTextDark, OpusForeground.copy(alpha = 0.10f))
    val giant = remember(giantHeaderInk, giantExpandedInk) {
        GiantTextState("OPUS", filledRows = 0..0).apply { color = { lerp(giantHeaderInk, giantExpandedInk, expand) } }
    }

    // whether there's a recap waiting, so the pull hint can say so now and then
    var recapWaiting by remember { mutableStateOf(false) }
    LaunchedEffect(forceRecap) {
        recapWaiting = runCatching {
            RecapRepository.recapFor(database, LocalDate.now(), force = forceRecap) is RecapAvailability.Ready
        }.getOrDefault(false)
    }
    // 0 = the chevron, 1 = "swipe down here!!"; it turns into the words every few seconds and back
    val hintWords = remember { Animatable(0f) }
    LaunchedEffect(recapWaiting, stage) {
        if (!recapWaiting || stage != HeaderStage.Collapsed) {
            hintWords.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
            return@LaunchedEffect
        }
        while (true) {
            delay(3600)
            // nobody sees it under the profile page
            snapshotFlow { profile.isActive }.first { !it }
            hintWords.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
            delay(2400)
            hintWords.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
        }
    }

    LaunchedEffect(recapKey) {
        if (recapKey == 0) return@LaunchedEffect
        recap = null
        recap = RecapRepository.recapFor(database, LocalDate.now(), force = forceRecap)
    }
    // the finger's tilt, eased so the card feels weighty rather than glued on
    LaunchedEffect(Unit) {
        snapshotFlow { tiltTarget }.collect { t ->
            val settle = t == Offset.Zero
            val spec = if (settle) spring<Float>(dampingRatio = 0.42f, stiffness = Spring.StiffnessLow) else spring(stiffness = Spring.StiffnessMediumLow)
            launch { tiltX.animateTo(t.y, spec) }
            launch { tiltY.animateTo(t.x, spec) }
        }
    }

    fun animateExpand(target: Float, ms: Int) {
        expandJob?.cancel()
        val from = expand
        expandJob = scope.launch { animate(from, target, animationSpec = tween(ms, easing = Emphasized)) { v, _ -> expand = v } }
    }

    fun collapse() {
        stage = HeaderStage.Collapsed
        pullPx = 0f
        animateExpand(0f, 650)
        scope.launch { flip.animateTo(0f, tween(650, easing = FastOutSlowInEasing)) }
        scope.launch {
            delay(650)
            scratchKey++
            scan.snapTo(0f)
            verdict = null
        }
    }

    fun expandFully() {
        stage = HeaderStage.Expanding
        pullPx = 0f
        tiltTarget = Offset.Zero
        recapKey++
        haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
        animateExpand(1f, 760)
        scope.launch {
            delay(140)
            flip.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
            stage = HeaderStage.Expanded
        }
    }

    var collapsedCoverHeight by remember { mutableFloatStateOf(0f) }
    var collapsedTextureHeight by remember { mutableFloatStateOf(0f) }

    fun onScratched() {
        if (stage != HeaderStage.Expanded) return
        stage = HeaderStage.Scanning
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        scope.launch {
            scratch.dissolve.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
            val r = recap ?: snapshotFlow { recap }.filterNotNull().first()
            when (r) {
                is RecapAvailability.Ready -> {
                    stage = HeaderStage.Story
                    val headerTop = rootOnScreen.y
                    val top = topPx
                    story = RecapStoryData(
                        stats = r.stats,
                        monthProgress = r.monthProgressPercent,
                        username = accountName,
                        photo = photo,
                        cardNumber = cardNumber,
                        joinedText = joinedText,
                        joinedDate = joinedDate,
                        allTimeMs = totalListeningMs,
                    ) to RecapAnchors(
                        expandedCard = cardOnScreen,
                        headerCard = Rect(
                            offset = Offset(cardOnScreen.left, headerTop + top + with(density) { CardTopDp.dp.toPx() }),
                            size = Size(cardOnScreen.width, collapsedTextureHeight.coerceAtLeast(1f)),
                        ),
                        headerHeight = headerTop + top + CardTopDp * density.density + collapsedCoverHeight,
                        topInset = headerTop + top,
                    )
                }
                is RecapAvailability.NotYet -> {
                    verdict = ScanVerdict.Invalid
                    scan.animateTo(1f, tween(1950, easing = LinearEasing))
                    haptics.performHapticFeedback(HapticFeedbackType.Reject)
                    stage = HeaderStage.Invalid
                }
            }
        }
    }

    BackHandler(enabled = stage == HeaderStage.Expanded || stage == HeaderStage.Invalid || stage == HeaderStage.Pulling) { collapse() }

    // on its side the card sits at the left and the cards at the right; the recap only plays upright
    val landscape = com.mochyy.mochymusic.ui.utils.isLandscapeLayout()
    // the recap asked for from the sideways page: the window turns upright first, then the card flips
    var recapAsked by remember { mutableStateOf(false) }
    com.mochyy.mochymusic.ui.utils.HoldOrientation(
        orientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
        active = recapAsked || stage != HeaderStage.Collapsed || story != null,
    )
    LaunchedEffect(recapAsked, landscape) {
        if (recapAsked && !landscape) {
            recapAsked = false
            expandFully()
        }
    }

    val scrollState = rememberScrollState()
    val bottomBarInset = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()

    // the Mochy page, and over it the profile page when the card has been tapped
    Box(modifier = Modifier.fillMaxSize().background(pageBackground)) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(pageBackground)
                .onGloballyPositioned { rootOnScreen = it.positionOnScreen() }
                .pointerInput(Unit) {
                    // a new touch is "in the header" only if the header itself says so (it sees it next)
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        downInHeader = false
                    }
                }
                // zooms towards you and fades as the profile page opens out of the card
                .zoomsAwayFor(profile),
        ) {
            val viewportH = constraints.maxHeight.toFloat()
            val inset = with(density) { HomeContentInset.toPx() }
            // on its side the header is the left pane, the card as big as fits between the logo and the bottom bar
            // upright on a tablet the id card stops at 380dp instead of stretching across the screen
            val maxCardW = with(density) { 380.dp.toPx() }
            val paneW = if (landscape) constraints.maxWidth * LandscapePaneShare else constraints.maxWidth.toFloat()
            val landscapeTop = topPx + with(density) { LandscapeCardTop.toPx() }
            val landscapeBottom = viewportH - with(density) { (bottomBarInset + LandscapeHintRoom).toPx() }
            val cardW = if (landscape) {
                minOf(paneW - 2 * inset, (landscapeBottom - landscapeTop).coerceAtLeast(1f) * OpusCredentialAspect)
            } else {
                minOf(constraints.maxWidth - 2 * inset, maxCardW)
            }
            val cardH = cardW / OpusCredentialAspect
            val coverH = cardW / ProfileCoverAspect
            val avatarSize = 52.dp
            val coverSectionHeight = with(density) { (36.dp + maxOf(avatarSize, 44.dp * fontScale) + maxOf(48.dp, 36.dp * fontScale + 12.dp)).toPx() }
            androidx.compose.runtime.SideEffect {
                collapsedCoverHeight = coverSectionHeight
                collapsedTextureHeight = coverH
            }
            val collapsedH = if (landscape) viewportH else topPx + CardTopDp * density.density + coverSectionHeight
            val cardTopCollapsed = if (landscape) {
                landscapeTop + ((landscapeBottom - landscapeTop - cardH) / 2f).coerceAtLeast(0f)
            } else {
                topPx + with(density) { CardTopDp.dp.toPx() }
            }
            val cardTopExpanded = viewportH * 0.49f - cardH / 2f
            val pullRange = (viewportH - collapsedH).coerceAtLeast(1f)
            val collapseProgress by remember { derivedStateOf { (scrollState.value / with(density) { 120.dp.toPx() }).coerceIn(0f, 1f) } }

            val pullConnection = remember(pullRange) {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        if (stage != HeaderStage.Pulling || available.y >= 0f) return Offset.Zero
                        val before = pullPx
                        pullPx = (pullPx + available.y).coerceAtLeast(0f)
                        expand = (pullPx * 0.62f / pullRange).coerceIn(0f, 0.8f)
                        if (pullPx == 0f) stage = HeaderStage.Collapsed
                        return Offset(0f, pullPx - before)
                    }

                    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                        val canPull = stage == HeaderStage.Collapsed || stage == HeaderStage.Pulling
                        if (!canPull || !downInHeader || source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                        stage = HeaderStage.Pulling
                        pullPx += available.y
                        expand = (pullPx * 0.62f / pullRange).coerceIn(0f, 0.8f)
                        return Offset(0f, available.y)
                    }

                    override suspend fun onPreFling(available: Velocity): Velocity {
                        if (stage != HeaderStage.Pulling) return Velocity.Zero
                        if (expand > 0.16f || available.y > 1600f) expandFully() else collapse()
                        return available
                    }
                }
            }

            val profileEdge = rememberPageGlass().topEdge
            // ---- the scrolling page ---------------------------------------------------------------
            Box(
                modifier = Modifier
                    .fillMaxSize().captureControlBackdrop(profileEdge),
            ) {
                ProfilePageLayout(
                    landscape = landscape,
                    pageModifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(pullConnection),
                    scroll = Modifier.verticalScroll(scrollState, enabled = stage == HeaderStage.Collapsed || stage == HeaderStage.Pulling),
                    header = {
                    // header: grows to the viewport as it's pulled
                    Box(
                        modifier = Modifier
                            .then(if (landscape) Modifier.width(with(density) { paneW.toDp() }) else Modifier.fillMaxWidth())
                            .layout { measurable, constraints ->
                                val h = lerpF(collapsedH, viewportH, expand).roundToInt()
                                val p = measurable.measure(Constraints.fixed(constraints.maxWidth, h))
                                layout(constraints.maxWidth, h) { p.place(0, 0) }
                            }
                            .pointerInput(Unit) {
                                // tilt follows the finger; nothing is consumed, so scrolling still works
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    downInHeader = true
                                    var acc = Offset.Zero
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) break
                                        if (stage == HeaderStage.Collapsed || stage == HeaderStage.Pulling) {
                                            acc += change.positionChange()
                                            tiltTarget = Offset(
                                                (acc.x * 0.09f).coerceIn(-26f, 26f),
                                                (-acc.y * 0.07f).coerceIn(-18f, 18f),
                                            )
                                        }
                                    }
                                    tiltTarget = Offset.Zero
                                }
                            }
                            .pointerInput(stage) {
                                if (stage != HeaderStage.Expanded && stage != HeaderStage.Invalid) return@pointerInput
                                // expanded: a swipe up folds it away again
                                var dy = 0f
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        if (dy < -with(density) { 64.dp.toPx() }) collapse() else animateExpand(1f, 300)
                                        dy = 0f
                                    },
                                    onDragCancel = { animateExpand(1f, 300) },
                                ) { change, amount ->
                                    change.consume()
                                    dy += amount
                                    expand = (1f + dy.coerceAtMost(0f) / pullRange * 0.8f).coerceIn(0.4f, 1f)
                                }
                            }
                            .then(if (landscape) Modifier.clipEndRounded(cornerPx) else Modifier.clipBottomRounded { cornerPx * (1f - expand) })
                            .drawBehind {
                                val photoColor = portraitTone
                                when {
                                    photoColor == null -> drawSetupLight(darkProfile)
                                    darkProfile -> drawRect(headerGradient)
                                    else -> drawDaylight(lerp(Color.Black, photoColor, .62f), photoColor, size.height)
                                }
                                drawRect(expandedBackground, alpha = expand.coerceIn(0f, 1f))
                            }
                            .then(
                                if (landscape || stage != HeaderStage.Collapsed && expand > 0.16f) {
                                    Modifier.giantText(giant, time, measurer, centerY = { windowHeight / 2f - rootOnScreen.y })
                                } else Modifier
                            ),
                    ) {
                        // the card: tilts with the finger, drifts a little on its own, flips to the barcode
                        val showBack by remember { derivedStateOf { flip.value >= 0.5f } }
                        val showCover = !landscape && !showBack && expand <= 0.16f
                        val coatingGone by remember(scratch) { derivedStateOf { scratch.dissolve.value >= 1f } }
                        val cardPressScale by animateFloatAsState(
                            targetValue = if (cardPressed && stage == HeaderStage.Collapsed && !profileSheet.isOpen && !profile.isActive) 0.965f else 1f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                            label = "idCardPressScale",
                        )
                        Box(
                            modifier = Modifier
                                .then(
                                    if (landscape) {
                                        Modifier
                                            .padding(start = with(density) { ((paneW - cardW) / 2f).toDp() })
                                            .width(with(density) { cardW.toDp() })
                                    } else {
                                        Modifier
                                            .align(Alignment.TopCenter)
                                            .widthIn(max = 380.dp + HomeContentInset * 2)
                                            .fillMaxWidth()
                                            .padding(horizontal = HomeContentInset)
                                    }
                                )
                                .then(if (showCover) {
                                    Modifier.height(with(density) { coverSectionHeight.toDp() })
                                } else {
                                    Modifier.aspectRatio(OpusCredentialAspect)
                                })
                                .offset { androidx.compose.ui.unit.IntOffset(0, lerpF(cardTopCollapsed, cardTopExpanded, expand).roundToInt()) }
                                .onPlaced { profile.cardSlot = it }
                                .onGloballyPositioned { coords ->
                                    val p = coords.positionOnScreen()
                                    cardOnScreen = Rect(p, Size(coords.size.width.toFloat(), coords.size.height.toFloat()))
                                }
                                .graphicsLayer {
                                    // under the profile page the card holds still (no frames for nobody),
                                    // and it eases back into leaning as the page closes over it again
                                    val follow = profile.cardFollow.value
                                    var leanX = profile.heldTiltX
                                    var leanY = profile.heldTiltY
                                    if (follow > 0f) {
                                        val live = stage == HeaderStage.Collapsed || stage == HeaderStage.Pulling
                                        val sway = if (live) 1f else 0f
                                        val t = time.sway
                                        // the phone's lean too; half as much on the back, so scratching stays steady
                                        val lean = if (flip.value >= 0.5f) 0.5f else 1f
                                        val liveY = flip.value * 180f + tiltY.value + deviceTilt.rotationY * lean + sway * sin(t * 0.9f) * 3f
                                        val liveX = tiltX.value + deviceTilt.rotationX * lean + sway * cos(t * 0.7f) * 2f - (if (stage == HeaderStage.Pulling) expand * 14f else 0f)
                                        leanX = lerpF(leanX, liveX, follow)
                                        leanY = lerpF(leanY, liveY, follow)
                                    }
                                    rotationX = if (showCover) 0f else leanX
                                    rotationY = if (showCover) 0f else leanY
                                    scaleX = cardPressScale
                                    scaleY = cardPressScale
                                    // the profile page's flying copies lean the same way when they take off or land
                                    profile.cardTiltX = rotationX
                                    profile.cardTiltY = rotationY
                                    cameraDistance = 14f * this.density
                                    // while the profile sheet is up its copy of the card is the one on screen
                                    alpha = if (cardHidden || profileSheet.isOpen) 0f else 1f
                                }
                                .combinedClickable(
                                    enabled = stage == HeaderStage.Collapsed,
                                    interactionSource = cardPress,
                                    indication = RemoteFocus,
                                    // holding the card morphs it into the profile sheet, to switch or manage profiles
                                    onLongClick = {
                                        if (expand > 0f) return@combinedClickable
                                        val slot = profile.cardSlot?.takeIf { it.isAttached } ?: return@combinedClickable
                                        val from = Rect(slot.positionInRoot(), slot.size.toSize())
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        profileSheet.open(
                                            popup = zoomOutState,
                                            from = from,
                                            look = CardLook(accountName, photo, cardNumber, joinedText),
                                            tiltX = profile.cardTiltX,
                                            tiltY = profile.cardTiltY,
                                            pressScale = cardPressScale,
                                            anchors = profile.card,
                                        )
                                    },
                                ) {
                                    if (expand > 0f) return@combinedClickable
                                    haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                                    profile.open()
                                },
                        ) {
                            if (showCover) {
                                ProfileCover(
                                    username = accountName,
                                    photo = photo,
                                    joinedText = joinedText,
                                    cardNumber = cardNumber,
                                    avatarSize = avatarSize,
                                    anchors = profile.card,
                                    partsAlpha = { if (profile.coversCard) 0f else 1f },
                                    onViewProfile = {
                                        if (stage == HeaderStage.Collapsed && expand <= 0f) {
                                            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                                            profile.open()
                                        }
                                    },
                                    onRecap = ::expandFully,
                                )
                            } else if (!showBack) {
                                ProfileIdCard(
                                    username = accountName,
                                    photo = photo,
                                    cardNumber = cardNumber,
                                    joinedText = joinedText,
                                    showIdCardOf = true,
                                    opusCredential = true,
                                    anchors = profile.card,
                                    partsAlpha = { if (profile.coversCard) 0f else 1f },
                                    showEditHint = true,
                                    pressed = { cardPressed && stage == HeaderStage.Collapsed && !profileSheet.isOpen },
                                )
                            } else {
                                val range = (recap as? RecapAvailability.Ready)?.stats?.range
                                val payload = recapBarcodePayload(range)
                                IdCardBack(
                                    username = accountName,
                                    payload = payload,
                                    caption = recapBarcodeCaption(payload, cardNumber),
                                    scratch = scratch.takeIf { !coatingGone && (stage == HeaderStage.Expanding || stage == HeaderStage.Expanded || stage == HeaderStage.Scanning) },
                                    time = time,
                                    scan = { scan.value },
                                    verdict = { verdict },
                                    onScratchProgress = { if (it >= 0.55f) onScratched() },
                                    opusCredential = true,
                                    modifier = Modifier.graphicsLayer { rotationY = 180f },
                                )
                            }
                        }

                        // A sideways tap still turns the phone upright for the recap.
                        if (landscape) Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset { androidx.compose.ui.unit.IntOffset(0, (cardTopCollapsed + cardH + 14.dp.toPx()).roundToInt()) }
                                .height(30.dp)
                                .then(
                                    if (landscape) {
                                        Modifier.clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = RemoteFocus,
                                            enabled = stage == HeaderStage.Collapsed,
                                        ) { recapAsked = true }
                                    } else Modifier
                                )
                                .graphicsLayer {
                                    alpha = (1f - expand * 4f).coerceIn(0f, 1f) * contentIn.value
                                    translationY = ((sin(time.sway * 2.4f) + 1f) / 2f) * 4.dp.toPx()
                                },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.expand_more),
                                contentDescription = stringResource(R.string.profile_pull_down_cd),
                                tint = OpusForeground.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .size(30.dp)
                                    .graphicsLayer {
                                        val w = hintWords.value
                                        alpha = 1f - w
                                        scaleX = 1f - 0.3f * w
                                        scaleY = 1f - 0.3f * w
                                    },
                            )
                            if (recapWaiting) {
                                Text(
                                    text = if (landscape) stringResource(R.string.recap_tap_hint) else stringResource(R.string.profile_swipe_down_hint),
                                    style = MonoSmall.copy(color = OpusForeground.copy(alpha = 0.7f)),
                                    maxLines = 1,
                                    modifier = Modifier.graphicsLayer {
                                        val w = hintWords.value
                                        alpha = w
                                        scaleX = 0.85f + 0.15f * w
                                        scaleY = 0.85f + 0.15f * w
                                    },
                                )
                            }
                        }

                        // under the expanded card: "scratch!", or why the code didn't scan
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset { androidx.compose.ui.unit.IntOffset(0, (cardTopExpanded + cardH + 34.dp.toPx()).roundToInt()) }
                                .padding(horizontal = 40.dp)
                                .graphicsLayer {
                                    alpha = ((expand - 0.75f) / 0.25f).coerceIn(0f, 1f)
                                    translationY = (1f - expand) * 40.dp.toPx()
                                },
                        ) {
                            val invalid = stage == HeaderStage.Invalid
                            Text(
                                text = if (invalid) stringResource(
                                            R.string.profile_come_back_later,
                                        ) else stringResource(R.string.profile_scratch_hint),
                                style = PageTitle.copy(fontSize = 20.sp, textAlign = TextAlign.Center),
                                modifier = Modifier.graphicsLayer { alpha = if (invalid) 1f else 1f - scratch.dissolve.value },
                            )
                            if (invalid) {
                                Text(
                                    text = (recap as? RecapAvailability.NotYet)?.comeBackText?.invoke(context).orEmpty(),
                                    style = PageTitle.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, color = OpusForeground.copy(alpha = 0.7f)),
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                                Text(
                                    text = stringResource(R.string.profile_swipe_up_to_close),
                                    style = MonoSmall.copy(color = OpusForeground.copy(alpha = 0.65f)),
                                    modifier = Modifier.padding(top = 26.dp),
                                )
                            }
                        }
                    }

                    },
                    content = {
                    // ---- everything under the header (beside it, on its side) ----
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .graphicsLayer {
                                alpha = contentIn.value * (1f - expand * 2f).coerceIn(0f, 1f)
                                translationY = (1f - contentIn.value) * 60.dp.toPx()
                            },
                    ) {
                        if (landscape) {
                            Spacer(Modifier.height(statusBarTop + 30.dp))
                        }
                        Spacer(Modifier.height(12.dp))
                        ListeningTimeCard(totalListeningMs, onViewStats = { navController.navigate("stats") })
                        Spacer(Modifier.height(12.dp))
                        val hasUpdate = updateState is com.mochyy.mochymusic.core.updater.UpdateState.Available
                        VersionCard(
                            updateHeadline = if (hasUpdate) stringResource(R.string.opus_update_available) else null,
                            onCardClick = { zoomOutState.showUpdateSheet(updateState) },
                            onPillClick = {
                                if (hasUpdate) {
                                    zoomOutState.showUpdateSheet(updateState)
                                } else {
                                    zoomOutState.showAboutSheet()
                                }
                            },
                        )
                        Spacer(Modifier.height(22.dp))
                        Text(
                            stringResource(R.string.general).uppercase(java.util.Locale.getDefault()),
                            style = PageTitle.copy(fontSize = 11.sp, letterSpacing = .3.sp, color = SettingsInk),
                            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                        )
                        Column(Modifier.fillMaxWidth().profileSummarySurface()) {
                            OpenSettingsRow(onClick = { navController.navigate("mochy_settings") })
                            ProfileRowDivider()
                            OpenSettingsRow(
                                onClick = { navController.navigate(VintageInformationRoute) },
                                title = R.string.opus_vintage_mode,
                                icon = R.drawable.podium_note,
                            )
                            ProfileRowDivider()
                            OpenSettingsRow(
                                onClick = { navController.navigate(ProfileTransferRoute) },
                                title = R.string.opus_profile_transfer,
                                icon = R.drawable.backup,
                            )
                        }
                        Spacer(Modifier.height(180.dp))
                    }
                    },
                )
            }

            val showTopBarScrim by remember {
                derivedStateOf { collapseProgress > 0.005f && stage == HeaderStage.Collapsed }
            }
            if (profileEdge != null && stage == HeaderStage.Collapsed) {
                TopFadeBlur(profileEdge, pageBackground, Modifier.height(statusBarTop + HomeHeaderHeight),
                    opacity = rememberEdgeOpacity(scrollState))
            } else if (showTopBarScrim) {
                Box(
                    Modifier.fillMaxWidth().height(statusBarTop + 84.dp)
                        .align(Alignment.TopCenter)
                        .drawWithCache {
                            val fade = Brush.verticalGradient(
                                0f to headerTopColor,
                                0.75f to headerMidColor,
                                1f to headerMidColor.copy(alpha = 0f),
                            )
                            onDrawBehind { drawRect(fade, alpha = (collapseProgress / 0.35f).coerceAtMost(1f)) }
                        },
                )
            }

            // ---- logo, and the greeting sliding into the bar beside it ----
            Row(
                Modifier.fillMaxWidth().padding(horizontal = HomeContentInset).padding(top = statusBarTop + TopBarLogoTop),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.opus_isotipo),
                    contentDescription = stringResource(R.string.app_name),
                    tint = Color.Unspecified,
                    modifier = Modifier
                        .size(width = 34.dp, height = 37.dp)
                        .graphicsLayer {
                            val k = 1f - collapseProgress * 0.10f
                            scaleX = k
                            scaleY = k
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        },
                )
                val showTopBarGreeting by remember { derivedStateOf { collapseProgress > 0.01f } }
                if (showTopBarGreeting) {
                    Text(
                        text = stringResource(R.string.profile_greeting_format, stringResource(MochyGreeting.currentRes), accountName.ifBlank { stringResource(R.string.profile_greeting_fallback) }),
                        style = PageTitle.copy(fontSize = 18.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .graphicsLayer {
                                val p = ((collapseProgress - 0.35f) / 0.65f).coerceIn(0f, 1f)
                                alpha = easeOutCubic(p)
                                translationY = (1f - easeOutCubic(p)) * 12.dp.toPx()
                            },
                    )
                }
            }
        }

        ProfileMorphHost(
            state = profile,
            username = accountName,
            photo = photo,
            navController = navController,
            viewModel = profileViewModel,
        )
    }

    story?.let { (data, anchors) ->
        val payload = recapBarcodePayload(data.stats.range)
        val caption = recapBarcodeCaption(payload, cardNumber)
        val handleCovered: () -> Unit = {
            // hidden under the story: reset to the collapsed header, card and content tucked away
            storyCovering = true
            expandJob?.cancel()
            expand = 0f
            cardHidden = true
            scope.launch {
                flip.snapTo(0f)
                scan.snapTo(0f)
                contentIn.snapTo(0f)
                scrollState.scrollTo(0)
            }
            scratchKey++
            verdict = null
        }
        val handleReturned: () -> Unit = {
            cardHidden = false
            storyCovering = false
            stage = HeaderStage.Collapsed
        }
        val handleClosed: () -> Unit = {
            story = null
            scope.launch { contentIn.go(1f, 900, Emphasized) }
        }
        RecapStoryHost(
            data = data,
            anchors = anchors,
            payload = payload,
            caption = caption,
            onCovered = handleCovered,
            onReturned = handleReturned,
            onClosed = handleClosed,
        )
    }
}

private const val CardTopDp = 54f
private val TopBarLogoTop = headerTop(37.dp)

// on its side: the card's pane takes this share of the width, the card starts under the logo and keeps room under it for the hint
private const val LandscapePaneShare = 0.46f
private val LandscapeCardTop = 92.dp
private val LandscapeHintRoom = 50.dp

// upright the header and the cards scroll as one column; on its side the header stands still at the left and the cards scroll beside it
@Composable
private fun ProfilePageLayout(
    landscape: Boolean,
    pageModifier: Modifier,
    scroll: Modifier,
    header: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    if (landscape) {
        Row(modifier = pageModifier) {
            header()
            Column(modifier = Modifier.weight(1f).fillMaxHeight().then(scroll)) { content() }
        }
    } else {
        Column(modifier = pageModifier.then(scroll)) {
            header()
            content()
        }
    }
}

// the header pane on its side: rounded on the side that faces the cards
private fun Modifier.clipEndRounded(radius: Float): Modifier = graphicsLayer {
    clip = true
    shape = OverhangRoundedShape(radius, overhangStart = true)
}

// a whole rounded rect hanging past the edge that stays square: the gpu clips that directly, where a path clip got rasterised on the cpu every frame the giant words moved
private data class OverhangRoundedShape(val radius: Float, val overhangStart: Boolean) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        if (overhangStart) Outline.Rounded(RoundRect(-radius, 0f, size.width, size.height, CornerRadius(radius)))
        else Outline.Rounded(RoundRect(0f, -radius, size.width, size.height, CornerRadius(radius)))
}

/** The logo's top below the status bar: Settings and Library centre a 32dp mark in a 62dp block 18dp down. */

/** Inner padding every card on this page shares. */
private val CardPadding = PaddingValues(horizontal = 17.dp, vertical = 13.dp)

/** The collapsed header: inset, logo, greeting, the card, and room for the pull hint. */

/** Clips to the bounds with only the bottom corners rounded, by a radius that can change every frame. */
private fun Modifier.clipBottomRounded(radius: () -> Float): Modifier = graphicsLayer {
    val r = radius()
    clip = r > 0.5f
    if (clip) shape = OverhangRoundedShape(r, overhangStart = false)
}

private val PageTitleCache = com.mochyy.mochymusic.ui.theme.headingTextStyle(
    TextStyle(fontWeight = FontWeight.Bold, fontSize = 23.sp, letterSpacing = (-0.6).sp),
)
private val PageTitle: TextStyle
    @Composable get() = PageTitleCache.current().copy(color = OpusForeground)

private val MonoSmall = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp)

/** A big figure's size in dp: it follows the card's width, not the font-size setting, so it never overflows. */
@Composable
internal fun figureSp(dp: Float): TextUnit = with(LocalDensity.current) { dp.dp.toSp() }

/** How much the cards' figures grow or shrink from the design's 360dp-wide phone, by the width they actually get. */
private fun widthScale(cardWidthDp: Float): Float = (cardWidthDp / 320f).coerceIn(0.72f, 1.2f)

@Composable
private fun Modifier.profileSummarySurface(): Modifier {
    val shape = SettingsAppearance.groupShape
    return clip(shape).background(SettingsAppearance.card)
}

@Composable
private fun ListeningTimeCard(totalMs: Long, onViewStats: () -> Unit) {
    val totalMinutes = (totalMs / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .profileSummarySurface()
            .clickable(onClick = onViewStats)
            .padding(horizontal = 16.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
            val k = widthScale(maxWidth.value + 32f) * when {
                hours >= 10000 -> .74f
                hours >= 1000 -> .86f
                else -> 1f
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TimeValue(hours.toString(), stringResource(R.string.profile_unit_hour_short), k)
                Box(
                    Modifier.padding(horizontal = (10 * k).dp).width(1.dp).height((32 * k).dp)
                        .background(SettingsAppearance.rule),
                )
                TimeValue((totalMinutes % 60).toString(), stringResource(R.string.profile_unit_minute_short), k)
                Text(
                    stringResource(R.string.profile_total_listening_time),
                    style = MonoSmall.copy(color = SettingsInk, textAlign = TextAlign.End),
                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                    autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 14.sp),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(.5.dp).background(SettingsAppearance.rule))
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.profile_view_stats).trimEnd().removeSuffix(">").trimEnd(),
                style = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = OpusForeground),
                modifier = Modifier.weight(1f),
            )
            ProfileRowChevron()
        }
    }
}

@Composable
private fun TimeValue(value: String, unit: String, k: Float) {
    Row(verticalAlignment = Alignment.Bottom) {
        OdometerNumber(
            value = value,
            fontSize = figureSp(36f * k),
            fontWeight = FontWeight.Bold,
            fontFamily = InterFontFamily,
            color = OpusForeground,
            letterSpacing = (-.5).sp,
        )
        Text(
            unit,
            style = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = figureSp(14f * k), color = SettingsInk),
            modifier = Modifier.padding(start = 1.dp, bottom = (6 * k).dp),
        )
    }
}

@Composable
private fun VersionCard(
    updateHeadline: String?,
    onCardClick: () -> Unit,
    onPillClick: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth().profileSummarySurface()) {
        val k = widthScale(maxWidth.value)
        val stacked = maxWidth < 300.dp || LocalDensity.current.fontScale > 1.2f
        val showAction = updateHeadline == null || OpusPresentationVisibility.ProfileUpdateButton
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onCardClick)
                .padding(CardPadding),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        // "7.1.1 build#1093" -> "7.1.1"
                        BuildConfig.VERSION_NAME.substringBefore(' '),
                        style = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, letterSpacing = (-0.035).em, color = OpusForeground),
                        autoSize = TextAutoSize.StepBased(minFontSize = figureSp(14f), maxFontSize = figureSp(26f * k)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        stringResource(R.string.app_version),
                        style = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = SettingsInk),
                    )
                    if (updateHeadline != null) {
                        Text(updateHeadline, style = TextStyle(fontFamily = InterFontFamily, fontSize = 12.sp, color = opusColor(Color(0xFF88FF76), Color(0xFF2B6521))), maxLines = 2)
                    }
                }
                Icon(
                    painter = painterResource(R.drawable.opus_isotipo),
                    contentDescription = null,
                    tint = OpusForeground.copy(alpha = .25f),
                    modifier = Modifier.padding(horizontal = 8.dp).size((42 * k).dp),
                )
                if (showAction && !stacked) {
                    Spacer(Modifier.width(10.dp))
                    VersionCapsule(update = updateHeadline != null, onAbout = onPillClick)
                }
            }
            if (showAction && stacked) {
                Spacer(Modifier.height(10.dp))
                VersionCapsule(update = updateHeadline != null, onAbout = onPillClick)
            }
        }
    }
}

/**
 * The version card's capsule: "About app", or stringResource(R.string.profile_capsule_update) once one is out. The swap pops - the
 * capsule squashes and springs back past its size while the new word grows in on a bounce and
 * the width springs to fit it.
 */
@Composable
private fun VersionCapsule(update: Boolean, onAbout: () -> Unit) {
    val shown = if (update) stringResource(R.string.profile_capsule_update) else stringResource(R.string.profile_capsule_about)
    val surface = if (update) {
        opusColor(MaterialTheme.colorScheme.outline, LightControls.button)
    } else {
        SettingsAppearance.field
    }

    // the pop: a quick squash, then a spring that carries past full size and settles
    val pop = remember { Animatable(1f) }
    var popped by remember { mutableStateOf(false) }
    LaunchedEffect(shown) {
        // not on first showing - only when the label actually changes
        if (!popped) {
            popped = true
            return@LaunchedEffect
        }
        pop.animateTo(0.86f, tween(durationMillis = 90, easing = FastOutSlowInEasing))
        pop.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = 520f))
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
            .clip(RoundedCornerShape(12.dp))
            .background(surface)
            .clickable(onClick = onAbout)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        AnimatedContent(
            targetState = shown,
            transitionSpec = {
                // the new word grows in on a bounce as the old one shrinks away
                val enter = scaleIn(
                    animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f),
                    initialScale = 0.35f,
                ) + fadeIn(tween(durationMillis = 160))
                val exit = scaleOut(
                    animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                    targetScale = 0.35f,
                ) + fadeOut(tween(durationMillis = 120))
                // and the capsule's width springs to fit it, overshooting a touch
                (enter togetherWith exit) using SizeTransform(clip = false) { _, _ ->
                    spring(
                        dampingRatio = 0.6f,
                        stiffness = 380f,
                        visibilityThreshold = IntSize.VisibilityThreshold,
                    )
                }
            },
            contentAlignment = Alignment.Center,
            label = "versionCapsule",
        ) { label ->
            Text(
                label,
                style = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = OpusForeground),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
internal fun OpenSettingsRow(
    onClick: () -> Unit,
    title: Int = R.string.profile_open_settings,
    icon: Int = R.drawable.podium_settings,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = OpusForeground, modifier = Modifier.size(22.dp))
        Text(
            stringResource(title),
            style = PageTitle.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
            modifier = Modifier.weight(1f),
        )
        ProfileRowChevron()
    }
}


@Composable
private fun ProfileRowDivider() {
    Box(
        Modifier.fillMaxWidth().padding(start = SettingsAppearance.titleInset)
            .height(.5.dp).background(SettingsAppearance.rule),
    )
}

@Composable
private fun ProfileRowChevron() {
    Icon(
        painter = painterResource(R.drawable.podium_chevron_right),
        contentDescription = null,
        tint = SettingsInk,
        modifier = Modifier.size(14.dp),
    )
}
