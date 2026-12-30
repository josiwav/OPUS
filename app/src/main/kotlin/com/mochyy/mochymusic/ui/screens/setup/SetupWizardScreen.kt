package com.mochyy.mochymusic.ui.screens.setup

import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import com.mochyy.mochymusic.ui.screens.setup.onboarding.OnbButton
import com.mochyy.mochymusic.importer.PlaylistFileFormat
import com.mochyy.mochymusic.ui.component.LocalMenuState
import com.mochyy.mochymusic.ui.component.TopToaster
import com.mochyy.mochymusic.ui.screens.library.LibraryImportProviders
import com.mochyy.mochymusic.ui.screens.library.showPlaylistFileSheet
import com.mochyy.mochymusic.ui.screens.setup.onboarding.LinkImportPage
import com.mochyy.mochymusic.viewmodels.ImportSyncViewModel
import com.mochyy.mochymusic.ui.screens.settings.AppLanguagePicker
import com.mochyy.mochymusic.i18n.activityOrNull
import com.mochyy.mochymusic.i18n.SetupLanguageConfirmedKey
import com.mochyy.mochymusic.i18n.AppLanguage
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.OpusPresentationVisibility
import com.mochyy.mochymusic.constants.DisableBlurKey
import com.mochyy.mochymusic.importer.account.AccountImportState
import com.mochyy.mochymusic.importer.account.AccountService
import com.mochyy.mochymusic.ui.component.backdropClick
import com.mochyy.mochymusic.ui.screens.settings.importsync.CaptureWebContent
import com.mochyy.mochymusic.ui.screens.settings.importsync.YouTubeLoginWebContent
import com.mochyy.mochymusic.ui.screens.settings.importsync.clearWebSession
import com.mochyy.mochymusic.ui.screens.settings.importsync.onSignInTick
import com.mochyy.mochymusic.ui.screens.setup.onboarding.BeforeThatPage
import com.mochyy.mochymusic.ui.screens.setup.onboarding.BlurCapability
import com.mochyy.mochymusic.ui.screens.setup.onboarding.BlurWarningPage
import com.mochyy.mochymusic.ui.screens.setup.onboarding.BrowserSpring
import com.mochyy.mochymusic.ui.screens.setup.onboarding.CardInfo
import com.mochyy.mochymusic.ui.screens.setup.onboarding.CurtainSpan
import com.mochyy.mochymusic.ui.screens.setup.onboarding.CurtainTravel
import com.mochyy.mochymusic.ui.screens.setup.onboarding.DoneStep
import com.mochyy.mochymusic.ui.screens.setup.onboarding.setupSky
import com.mochyy.mochymusic.ui.screens.setup.onboarding.ImportAskPage
import com.mochyy.mochymusic.ui.screens.setup.onboarding.Onb
import com.mochyy.mochymusic.ui.screens.setup.onboarding.OnboardingBrowserSheet
import com.mochyy.mochymusic.ui.screens.setup.onboarding.ProfilePage
import com.mochyy.mochymusic.ui.screens.setup.onboarding.ProviderSetupPage
import com.mochyy.mochymusic.ui.screens.setup.onboarding.RestoringPage
import com.mochyy.mochymusic.ui.screens.setup.onboarding.SyncOptionsPage
import com.mochyy.mochymusic.ui.screens.setup.onboarding.TutorialPage
import com.mochyy.mochymusic.ui.screens.setup.onboarding.WelcomeBackPage
import com.mochyy.mochymusic.ui.screens.setup.onboarding.WhatToSyncPage
import com.mochyy.mochymusic.ui.screens.setup.onboarding.WipeCurtain
import com.mochyy.mochymusic.ui.screens.setup.onboarding.rememberOnboardingCloud
import com.mochyy.mochymusic.ui.utils.AppMotion
import com.mochyy.mochymusic.ui.utils.HighRefreshWhile
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.viewmodels.OnboardingViewModel
import com.mochyy.mochymusic.viewmodels.TransferStep
import com.mochyy.mochymusic.viewmodels.TransferViewModel
import com.mochyy.mochymusic.viewmodels.YouTubeSyncChoices
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.mochyy.mochymusic.utils.dataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal enum class Step {
    Language, Welcome, BeforeThat,
    ImportAsk, Providers, PlaylistLink, ProviderSetup, WhatToSync, SyncOptions,
    WelcomeBack, Restoring,
    Google, CreateProfile, Profile, BlurWarning,
    TutorialEditor, TutorialGestures, TutorialMenu,
    Done,
}

/** pages that play once and move on by themselves, back never returns to them */
private val AutoSteps = setOf(Step.Done, Step.Restoring)

private val TutorialSteps = listOf(Step.TutorialEditor, Step.TutorialGestures, Step.TutorialMenu)
private val VisibleTutorialSteps = TutorialSteps.filter {
    when (it) {
        Step.TutorialEditor -> OpusPresentationVisibility.TutorialEditor
        Step.TutorialGestures -> OpusPresentationVisibility.TutorialGestures
        Step.TutorialMenu -> OpusPresentationVisibility.TutorialMenu
        else -> false
    }
}

/** Only registration asks to import. A CSV opened from Welcome Back still leads to its profile form. */
internal fun Step.afterProfileOrImport(blurWarning: Boolean): Step = when (this) {
    Step.CreateProfile -> Step.ImportAsk
    Step.WelcomeBack -> Step.Profile
    Step.Profile, Step.ImportAsk, Step.Providers, Step.WhatToSync, Step.SyncOptions ->
        if (blurWarning) Step.BlurWarning else VisibleTutorialSteps.firstOrNull() ?: Step.Done
    else -> error("Unexpected profile/import step: $this")
}

// eases in and out like a slow breath, so the sweep never jolts and keeps its pace through the middle
private val CurtainEasing = CubicBezierEasing(0.37f, 0f, 0.63f, 1f)

private val ZipTypes = arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
private val CsvTypes = arrayOf("text/*", "application/csv", "application/vnd.ms-excel", "application/octet-stream")

/** Registration collects the profile before import. Returning users keep the existing restore path. */
@Composable
fun SetupWizardScreen(
    onComplete: (String, Uri?) -> Unit,
    onInitialStepReady: () -> Unit = {},
) {
    val context = LocalContext.current
    val vm: OnboardingViewModel = hiltViewModel()
    val scope = rememberCoroutineScope()

    // empty until setup knows whether it's carrying on after a restore, so the welcome never flashes first
    val history = remember { mutableStateListOf<Step>() }
    var forward by remember { mutableStateOf(true) }
    // set for the one change the welcome's wipe makes while it covers the page, which needs no slide of its own
    var cutUnderWipe by remember { mutableStateOf(false) }
    val step = history.lastOrNull()

    fun go(next: Step, replaceCurrent: Boolean = false) {
        forward = true
        if (replaceCurrent && history.size > 1) history.removeAt(history.lastIndex)
        history.add(next)
    }

    // ---- profile ----
    var username by rememberSaveable { mutableStateOf("") }
    var profilePicUri by remember { mutableStateOf<Uri?>(null) }
    var selectedUncroppedUri by remember { mutableStateOf<Uri?>(null) }
    var lastPickedUri by remember { mutableStateOf<Uri?>(null) }
    var prefilled by remember { mutableStateOf(false) }
    var googlePhoto by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(googlePhoto) {
        val url = googlePhoto ?: return@LaunchedEffect
        val photo = vm.accountPhoto(url)
        if (profilePicUri == null && googlePhoto == url) profilePicUri = photo
    }
    var isLeavingWelcome by remember { mutableStateOf(false) }
    // after a restore the profile came back with the backup, and the card at the end shows it as it was
    var resumed by remember { mutableStateOf(false) }
    val nextAfterWelcome = Step.BeforeThat
    var language by rememberSaveable { mutableStateOf<String?>(null) }
    var applyingLanguage by remember { mutableStateOf(false) }
    var languageError by remember { mutableStateOf(false) }
    var restoredCard by remember { mutableStateOf<CardInfo?>(null) }

    LaunchedEffect(Unit) {
        vm.reset()
        val prefs = context.dataStore.data.first()
        if (!vm.resumingAfterRestore()) {
            if (prefs[SetupLanguageConfirmedKey] != true) {
                if (language == null) {
                    language = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { AppLanguage.selection(context) }
                }
                history.add(Step.Language)
            } else {
                history.add(
                    when {
                        OpusPresentationVisibility.Welcome -> Step.Welcome
                        else -> Step.BeforeThat
                    }
                )
            }
            return@LaunchedEffect
        }
        resumed = true
        val profile = vm.restoredProfile()
        username = profile.username
        restoredCard = CardInfo(
            username = profile.username,
            photo = profile.photo,
            cardNumber = profile.cardNumber ?: vm.cardNumber,
            joinedText = vm.joinedText(profile.joinedEpochDay),
        )
        history.add(VisibleTutorialSteps.firstOrNull() ?: Step.Done)
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { picked ->
        if (picked != null) {
            lastPickedUri = picked
            selectedUncroppedUri = picked
        }
    }
    fun openPhotoPicker() = photoPicker.launch(
        androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    )

    fun advanceFrom(from: Step) {
        if (history.lastOrNull() != from) return
        go(from.afterProfileOrImport(OpusPresentationVisibility.BlurWarning && vm.blur?.verdict == BlurCapability.Verdict.Laggy))
    }

    val fileSheet = LocalMenuState.current
    val linkVm: ImportSyncViewModel = hiltViewModel(key = "setup-playlist-link")
    var playlistLink by rememberSaveable { mutableStateOf("") }

    // ---- a playlist .csv, from tunemymusic and the like ----
    var importError by remember { mutableStateOf<String?>(null) }
    fun importCsv(uri: Uri, from: Step) {
        scope.launch {
            val error = vm.importBackup(uri)
            importError = error
            if (error == null) advanceFrom(from)
        }
    }
    val csvPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importCsv(uri, Step.Providers)
    }

    // ---- a whole backup from a file: the export from the old app or another phone ----
    val transfer: TransferViewModel = hiltViewModel()
    val importStep by transfer.import.collectAsState()
    val transferManifest by transfer.manifest.collectAsState()
    var waitingForPermission by remember { mutableStateOf<Uri?>(null) }
    fun startRestoring(uri: Uri) {
        transfer.importFrom(uri)
        go(Step.Restoring)
    }
    // local songs come back through the phone's music library, so ask first; a no still imports everything else
    val audioPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        waitingForPermission?.let { uri ->
            waitingForPermission = null
            startRestoring(uri)
        }
    }
    // one button for both kinds of file: a playlist .csv imports right away, anything else is checked as a backup zip
    val localPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            if (vm.isCsv(uri)) {
                importCsv(uri, Step.WelcomeBack)
                return@launch
            }
            transfer.check(uri)
                .onSuccess { manifest ->
                    if (transfer.wantsAudioPermission(manifest)) {
                        waitingForPermission = uri
                        audioPermission.launch(TransferViewModel.AudioPermission)
                    } else {
                        startRestoring(uri)
                    }
                }
                .onFailure { importError = it.message ?: context.getString(R.string.onb_not_a_backup) }
        }
    }
    // a failed import goes back to the choices and says why there
    LaunchedEffect(importStep) {
        when (val now = importStep) {
            // unpacked, and mochy restarts in a moment: setup carries on after it instead of starting over
            TransferStep.Done -> vm.markResumeAfterRestore()
            is TransferStep.Failed -> {
                if (step == Step.Restoring) {
                    forward = false
                    history.removeAt(history.lastIndex)
                }
                importError = now.message
                transfer.clearImport()
            }
            else -> Unit
        }
    }
    val cloud = rememberOnboardingCloud(onRestored = vm::markResumeAfterRestore)

    val session = vm.session
    val stateFlow: StateFlow<AccountImportState?> = remember(session) { session?.state ?: MutableStateFlow(null) }
    val sessionState by stateFlow.collectAsState()
    val readyFlow = remember(session) { session?.ready ?: MutableStateFlow(null) }
    val readyImport by readyFlow.collectAsState()
    var syncChoices by remember { mutableStateOf(YouTubeSyncChoices()) }

    // ---- the browser sheet ----
    val browserPresence = remember { Animatable(0f) }
    var browserShown by remember { mutableStateOf(false) }
    var browserWanted by remember { mutableStateOf(false) }

    fun openBrowser() {
        if (session == null || browserWanted) return
        browserWanted = true
        browserShown = true
        scope.launch { browserPresence.animateTo(1f, BrowserSpring) }
    }

    fun closeBrowser() {
        if (!browserWanted) return
        browserWanted = false
        scope.launch {
            browserPresence.animateTo(0f, BrowserSpring)
            if (!browserWanted) browserShown = false
        }
    }

    fun back() {
        if (history.size <= 1 || step == null || step in AutoSteps) return
        forward = false
        val leaving = history.removeAt(history.lastIndex)
        if (leaving == Step.PlaylistLink) linkVm.dismissPending()
        // leaving the sign-in or its playlists returns to choosing a provider, signed out of this one
        if (leaving == Step.ProviderSetup || leaving == Step.WhatToSync) {
            closeBrowser()
            vm.closeProvider()
        }
    }

    // ---- the wipe from the welcome to the access page ----
    val wipe = remember { Animatable(0f) }
    var wiping by remember { mutableStateOf(false) }
    // the curtain only draws, and android 15+ drops a draw-only sweep to 60hz unless something asks
    HighRefreshWhile { wiping }

    fun leaveWelcome() {
        // a second tap while she's on her way out would skip a page
        if (isLeavingWelcome) return
        isLeavingWelcome = true
        if (!AppMotion.enabled) {
            go(nextAfterWelcome)
            isLeavingWelcome = false
            return
        }
        scope.launch {
            wiping = true
            wipe.snapTo(0f)
            // one unbroken sweep; the curtain is wider than the page, so the access page swaps in while it covers everything and it never has to stop
            val sweep = launch { wipe.animateTo(CurtainTravel, tween(780, easing = CurtainEasing)) }
            snapshotFlow { wipe.value >= 1f }.first { it }
            cutUnderWipe = true
            go(nextAfterWelcome)
            isLeavingWelcome = false
            // two frames for the access page to come up under the curtain before its left edge gets there
            withFrameNanos { }
            withFrameNanos { }
            cutUnderWipe = false
            sweep.join()
            wiping = false
        }
    }

    // the provider page opens its browser after a beat, once the user has read what's about to happen
    LaunchedEffect(step, session) {
        if (step != Step.ProviderSetup || session == null) return@LaunchedEffect
        delay(900)
        val state = session.state.value
        if (state is AccountImportState.SigningIn || state is AccountImportState.NeedsYouTubeSignIn) openBrowser()
    }

    // signed in and the library is read: close the browser and show the playlists
    LaunchedEffect(sessionState, step) {
        if (step == Step.ProviderSetup && sessionState is AccountImportState.Choosing) {
            closeBrowser()
            delay(250)
            go(Step.WhatToSync, replaceCurrent = true)
        }
    }

    // the picked playlists are read: the importer takes them from here, onboarding moves on
    LaunchedEffect(readyImport) {
        val parsed = readyImport ?: return@LaunchedEffect
        vm.startImport(parsed)
        session?.consumeReady()
        if (step == Step.WhatToSync || step == Step.SyncOptions) advanceFrom(step)
    }

    // the account's own name and picture start the profile, once
    LaunchedEffect(step) {
        if ((step != Step.Profile && step != Step.CreateProfile) || prefilled) return@LaunchedEffect
        prefilled = true
        // a profile made from "Create new profile" already has a name and maybe a picture
        com.mochyy.mochymusic.profiles.Profiles.active()?.let { made ->
            if (username.isBlank() && made.name.isNotBlank()) username = made.name
            if (profilePicUri == null) made.avatarPath?.let { profilePicUri = Uri.fromFile(java.io.File(it)) }
        }
        if (username.isBlank()) vm.accountName()?.let { username = it }
        if (profilePicUri == null) {
            val photo = vm.accountPhoto()
            if (profilePicUri == null && photo != null) profilePicUri = photo
        }
    }

    // ---- settings the last pages flip ----
    val (disableBlur, onDisableBlurChange) = rememberPreference(DisableBlurKey, defaultValue = false)

    val card = restoredCard ?: CardInfo(username = username, photo = profilePicUri, cardNumber = vm.cardNumber, joinedText = stringResource(R.string.profile_joined_at, vm.joinedDateText))

    BackHandler(enabled = !browserWanted) {
        if (selectedUncroppedUri != null) selectedUncroppedUri = null else back()
    }

    com.mochyy.mochymusic.ui.screens.setup.onboarding.SetupAppearance {
    PhotoCropperContainer(
        uri = selectedUncroppedUri,
        fullScreen = true,
        onDone = { cropped ->
            googlePhoto = null
            profilePicUri = cropped
            selectedUncroppedUri = null
        },
        onCancel = { selectedUncroppedUri = null },
        onSelectNewImage = { openPhotoPicker() },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Onb.Page),
        ) {
            Box(Modifier.fillMaxSize()) {
                if (step != null) {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            val auto = targetState in AutoSteps || initialState in AutoSteps
                            when {
                                cutUnderWipe -> EnterTransition.None togetherWith ExitTransition.None
                                auto -> (fadeIn(tween(420)) + scaleIn(tween(520), initialScale = 0.96f)) togetherWith fadeOut(tween(260))
                                forward -> slideInHorizontally(tween(380)) { it / 3 } + fadeIn(tween(320)) togetherWith
                                    slideOutHorizontally(tween(380)) { -it / 4 } + fadeOut(tween(220))
                                else -> slideInHorizontally(tween(380)) { -it / 3 } + fadeIn(tween(320)) togetherWith
                                    slideOutHorizontally(tween(380)) { it / 4 } + fadeOut(tween(220))
                            }.using(SizeTransform(clip = false))
                        },
                        label = "onboardingStep",
                        modifier = Modifier.fillMaxSize()
                            .onGloballyPositioned { onInitialStepReady() },
                    ) { current ->
                        when (current) {
                            Step.Language -> Column(
                                Modifier.fillMaxSize().setupSky().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 14.dp),
                            ) {
                                AppLanguagePicker(
                                    selected = language.orEmpty(),
                                    modifier = Modifier.weight(1f).padding(bottom = 12.dp),
                                    setup = true,
                                    onPick = { if (!applyingLanguage) language = it },
                                )
                                if (languageError) Text(
                                    stringResource(R.string.app_language_update_failed),
                                    color = com.mochyy.mochymusic.ui.screens.setup.onboarding.OnbError,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                                OnbButton(
                                    text = stringResource(R.string.onb_continue_button),
                                    enabled = !applyingLanguage && language != null,
                                    onClick = {
                                        val activity = context.activityOrNull()
                                        val tag = language
                                        if (activity != null && tag != null && !applyingLanguage) {
                                            applyingLanguage = true
                                            languageError = false
                                            scope.launch {
                                                try {
                                                    if (AppLanguage.confirmSetupLanguage(activity, tag)) {
                                                        applyingLanguage = false
                                                        go(if (OpusPresentationVisibility.Welcome) Step.Welcome else Step.BeforeThat)
                                                    }
                                                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                                    throw cancelled
                                                } catch (_: Exception) {
                                                    languageError = true
                                                    applyingLanguage = false
                                                }
                                            }
                                        }
                                    },
                                )
                            }

                            // A tap anywhere on the welcome page moves on.
                            Step.Welcome -> WelcomeStep(isHiding = isLeavingWelcome, onNext = ::leaveWelcome)

                            Step.BeforeThat -> BeforeThatPage(
                                onGoogle = {
                                    googlePhoto = null
                                    go(Step.Google)
                                },
                                onNew = { go(Step.CreateProfile) },
                                onReturning = {
                                    importError = null
                                    go(Step.WelcomeBack)
                                },
                            )

                            Step.Google -> OnboardingBrowserSheet(
                                service = AccountService.YOUTUBE_MUSIC,
                                presence = remember { Animatable(1f) },
                                fullScreen = true,
                                onClose = ::back,
                            ) { onUrlChange, onLoadingChange, modifier ->
                                YouTubeLoginWebContent(
                                    onSignedIn = { account ->
                                        if (step == Step.Google) {
                                            prefilled = true
                                            username = account?.name.orEmpty().trim().take(32)
                                            lastPickedUri = null
                                            profilePicUri = null
                                            googlePhoto = account?.thumbnailUrl
                                            go(Step.CreateProfile, replaceCurrent = true)
                                        }
                                    },
                                    onExit = ::back,
                                    onUrlChange = onUrlChange,
                                    onLoadingChange = onLoadingChange,
                                    modifier = modifier,
                                )
                            }

                            Step.ImportAsk -> ImportAskPage(
                                onYes = {
                                    importError = null
                                    go(Step.Providers)
                                },
                                onSkip = { advanceFrom(current) },
                            )

                            Step.Providers -> LibraryImportProviders(
                                setup = true,
                                onPick = { service ->
                                    vm.startProvider(service)
                                    go(Step.ProviderSetup)
                                },
                                onPasteLink = {
                                    importError = null
                                    go(Step.PlaylistLink)
                                },
                                onFile = { format ->
                                    importError = null
                                    when (format) {
                                        // Preserve the multi-playlist CSV and backup importer.
                                        PlaylistFileFormat.CSV -> csvPicker.launch(CsvTypes)
                                        PlaylistFileFormat.M3U -> fileSheet.showPlaylistFileSheet(format) {
                                            advanceFrom(Step.Providers)
                                        }
                                    }
                                },
                                error = importError,
                                onBack = ::back,
                            )

                            Step.PlaylistLink -> {
                                val pending by linkVm.pending.collectAsState()
                                LinkImportPage(
                                    link = playlistLink,
                                    onLinkChange = { changed ->
                                        playlistLink = changed
                                        linkVm.dismissPending()
                                    },
                                    pending = pending,
                                    onRead = { linkVm.loadLink(playlistLink.trim()) },
                                    onImport = { parsed ->
                                        if (history.lastOrNull() == Step.PlaylistLink) {
                                            if (linkVm.startImport(parsed, mirrorToYouTube = false)) {
                                                history.removeAt(history.lastIndex)
                                                advanceFrom(Step.Providers)
                                            } else {
                                                TopToaster.show(context.getString(R.string.lib_import_still_running), iconRes = R.drawable.podium_library)
                                            }
                                        }
                                    },
                                    onBack = ::back,
                                )
                            }

                            Step.WelcomeBack -> WelcomeBackPage(
                                waiting = cloud.waiting,
                                message = importError ?: cloud.message,
                                isProblem = importError != null || cloud.isProblem,
                                onCloud = { kind ->
                                    importError = null
                                    cloud.pick(kind)
                                },
                                onLocal = {
                                    importError = null
                                    localPicker.launch(ZipTypes + CsvTypes)
                                },
                                onBack = ::back,
                            )

                            Step.Restoring -> RestoringPage(step = importStep, manifest = transferManifest)

                            Step.ProviderSetup -> {
                                val service = session?.service ?: AccountService.SPOTIFY
                                ProviderSetupPage(
                                    service = service,
                                    state = sessionState,
                                    browserOpen = browserWanted,
                                    onOpenBrowser = ::openBrowser,
                                    onRetry = {
                                        clearWebSession(service.webOrigins)
                                        session?.signInAgain()
                                        openBrowser()
                                    },
                                    onBack = ::back,
                                )
                            }

                            Step.WhatToSync -> WhatToSyncPage(
                                service = session?.service ?: AccountService.SPOTIFY,
                                state = sessionState,
                                onToggle = { session?.toggle(it) },
                                onSelectAll = { session?.selectAll() },
                                onSelectNone = { session?.selectNone() },
                                onConfirm = {
                                    // youtube music can also stay in sync, the others just import
                                    if (session?.service == AccountService.YOUTUBE_MUSIC) go(Step.SyncOptions) else session?.readSelected()
                                },
                                onCancelReading = { session?.cancelReading() },
                                onBack = ::back,
                            )

                            Step.SyncOptions -> SyncOptionsPage(
                                choices = syncChoices,
                                onChange = { syncChoices = it },
                                reading = sessionState as? AccountImportState.Reading,
                                onSync = {
                                    // synced playlists come in through sync itself, linked rather than copied
                                    val selected = (sessionState as? AccountImportState.Choosing)?.selected.orEmpty()
                                    vm.startYouTubeSync(selected, likedId = "LM", choices = syncChoices)
                                    advanceFrom(current)
                                },
                                onJustImport = { session?.readSelected() },
                                onBack = { if (sessionState is AccountImportState.Reading) session?.cancelReading() else back() },
                            )

                            Step.CreateProfile, Step.Profile -> ProfilePage(
                                username = username,
                                onUsernameChange = { username = it },
                                photo = profilePicUri,
                                onPhotoClick = {
                                    val existing = lastPickedUri
                                    if (existing != null) selectedUncroppedUri = existing else openPhotoPicker()
                                },
                                onNext = { if (username.isNotBlank()) advanceFrom(current) },
                            )

                            Step.BlurWarning -> BlurWarningPage(
                                disableBlur = disableBlur,
                                onDisableBlurChange = onDisableBlurChange,
                                detected = vm.blur?.summary,
                                onContinue = { go(VisibleTutorialSteps.firstOrNull() ?: Step.Done) },
                            )

                            Step.TutorialEditor, Step.TutorialGestures, Step.TutorialMenu -> {
                                val page = TutorialSteps.indexOf(current)
                                val next = VisibleTutorialSteps.getOrNull(VisibleTutorialSteps.indexOf(current) + 1) ?: Step.Done
                                TutorialPage(
                                    page = page,
                                    onNext = { go(next) },
                                    onSkip = { go(next) },
                                )
                            }

                            Step.Done -> DoneStep(
                                card = card,
                                onFinished = {
                                    if (resumed) {
                                        // the card, the name and the photo came back with the backup and stay as they were
                                        vm.finishResume()
                                        onComplete(username.trim(), null)
                                    } else {
                                        vm.saveCard()
                                        vm.closeProvider()
                                        onComplete(username.trim(), profilePicUri)
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // The curtain is drawn over all pages while it sweeps.
            if (wiping) WipeCurtain(progress = { wipe.value })

            if (browserShown && session != null) {
                // dims the page behind, and a tap on that strip closes the browser
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = browserPresence.value }
                        .background(Color.Black.copy(alpha = 0.45f))
                        .backdropClick(::closeBrowser),
                )
                OnboardingBrowserSheet(
                    service = session.service,
                    presence = browserPresence,
                    fullScreen = true,
                    onClose = ::closeBrowser,
                ) { onUrlChange, onLoadingChange, modifier ->
                    if (session.service == AccountService.YOUTUBE_MUSIC) {
                        YouTubeLoginWebContent(
                            onSignedIn = {
                                closeBrowser()
                                session.refreshYouTube()
                            },
                            onExit = ::closeBrowser,
                            onUrlChange = onUrlChange,
                            onLoadingChange = onLoadingChange,
                            modifier = modifier,
                        )
                    } else {
                        CaptureWebContent(
                            startUrl = session.service.loginUrl.orEmpty(),
                            playerOrigins = session.service.playerOrigins,
                            apiHosts = session.service.apiHosts,
                            desktopSite = session.service.desktopSite,
                            onHeader = session::onHeader,
                            onTick = { view -> session.service.onSignInTick(view, session::onApplePageProbe, session::onCookies) },
                            onExit = ::closeBrowser,
                            onUrlChange = onUrlChange,
                            onLoadingChange = onLoadingChange,
                            modifier = modifier,
                        )
                    }
                }
            }
        }
    }
    }
}
