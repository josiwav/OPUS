package com.mochyy.mochymusic.ui.screens.update

import androidx.compose.ui.unit.em
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.mochyy.mochymusic.BuildConfig
import com.mochyy.mochymusic.R
import androidx.compose.runtime.collectAsState
import com.mochyy.mochymusic.core.updater.InstalledReleaseNotes
import com.mochyy.mochymusic.core.updater.fetchInstalledReleaseNotes
import com.mochyy.mochymusic.core.updater.checkOpusUpdate
import com.mochyy.mochymusic.core.updater.installedUpdateChannel
import com.mochyy.mochymusic.core.updater.opusUpdateState
import com.mochyy.mochymusic.core.updater.OpusReleasePage
import com.mochyy.mochymusic.core.updater.GithubRelease
import com.mochyy.mochymusic.core.updater.UpdateChannel
import com.mochyy.mochymusic.core.updater.UpdateState
import com.mochyy.mochymusic.core.updater.saveUpdateChannel
import com.mochyy.mochymusic.core.updater.updateChannel
import com.mochyy.mochymusic.core.updater.downloadApk
import com.mochyy.mochymusic.core.updater.formatBytes
import com.mochyy.mochymusic.core.updater.installApk
import com.mochyy.mochymusic.ui.component.BetaBadge
import com.mochyy.mochymusic.ui.component.PopupSheetState
import com.mochyy.mochymusic.ui.component.pressBounce
import com.mochyy.mochymusic.ui.player.menu.MenuRowSurface
import com.mochyy.mochymusic.ui.player.menu.MenuSurface
import com.mochyy.mochymusic.ui.screens.donate.showSupportSheet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import com.mochyy.mochymusic.ui.component.RemoteFocus
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.ui.component.opusCardShadow
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.component.sheetHandleRoom

@Composable
fun rememberUpdateState(): androidx.compose.runtime.State<UpdateState> = opusUpdateState.collectAsState()

/** shows the app version sheet as a PopupSheet, see docs/popup-sheet.skill.md */
fun PopupSheetState.showUpdateSheet(updateState: UpdateState) {
    val popup = this
    showWithHandle(
        themedSurface = { SettingsAppearance.page },
        buttonBar = { SheetPrimaryButton(stringResource(R.string.done), popup::dismiss, blue = true) },
    ) {
        UpdateSheetContent(initialState = updateState, popup = popup)
    }
}

private fun PopupSheetState.showUpdateDetailSheet(release: GithubRelease) {
    val popup = this
    popup.show {
        UpdateDetailContent(
            release = release,
            // pushed on top of the version sheet, so back just pops down to it again
            onBack = popup::dismiss,
            // locks this same sheet during a download, re-showing it locked would push a second copy with fresh state
            onLocked = popup::setLocked,
        )
    }
}

@Composable
internal fun SheetPrimaryButton(text: String, onClick: () -> Unit, blue: Boolean = false) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .pressBounce(interaction, pressedScale = 0.97f)
            .fillMaxWidth()
            .height(50.dp)
            .clip(if (blue) RoundedCornerShape(13.dp) else CircleShape)
            .background(if (blue) SettingsAppearance.selected else Color.White.copy(alpha = 0.26f))
            .clickable(interactionSource = interaction, indication = RemoteFocus, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            color = if (blue) Color.White else Color.Unspecified,
        )
    }
}

private val StableGreen = Color(0xFF9CF58A)
private const val StableLabel = "STABLE"

/** "8.1.0 build#1165" -> "8.1.0", "8.0.2 (1100)" -> "8.0.2" */
internal fun shortVersion(version: String): String = version.substringBefore(' ')

/** the app version sheet: the app, the version you're on and its channel, what's newer, and what you can do about it */
@Composable
private fun ColumnScope.UpdateSheetContent(
    initialState: UpdateState,
    popup: PopupSheetState,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var channel by remember { mutableStateOf(updateChannel(context)) }
    var state by remember { mutableStateOf(initialState) }
    var previous by remember { mutableStateOf<GithubRelease?>(null) }

    suspend fun refresh(force: Boolean) {
        val result = checkOpusUpdate(context, force)
        state = result.state
        if (result.state !is UpdateState.Failed) previous = result.previous
    }

    LaunchedEffect(channel) { refresh(force = false) }
    val checkAgain: () -> Unit = {
        if (state !is UpdateState.Checking) {
            state = UpdateState.Checking
            scope.launch { refresh(force = true) }
        }
    }
    fun switchTo(target: UpdateChannel) {
        saveUpdateChannel(context, target)
        state = UpdateState.Checking
        previous = null
        channel = target
    }

    val installed = shortVersion(BuildConfig.VERSION_NAME)
    // the page starts under the sheet's handle now, so the ring and the first row sit that much lower
    val room = sheetHandleRoom()
    Box(Modifier.fillMaxWidth()) {
        // centred just inside the sheet's top-right corner so its edge cuts the ring off, no size of its own so it never pushes content around
        VersionRing(
            text = "OPUS $installed",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0, maxWidth = Constraints.Infinity, maxHeight = Constraints.Infinity))
                    layout(0, 0) {
                        placeable.place(x = (-195).dp.roundToPx(), y = (room - 134.dp).roundToPx())
                    }
                },
        )

        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = room)) {
            val heroShape = RoundedCornerShape(18.dp)
            val grooveInk = opusColor(Color.White.copy(alpha = 0.09f), Color.Black.copy(alpha = 0.12f))
            Column(verticalArrangement = Arrangement.spacedBy((-12).dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().opusCardShadow(heroShape, radius = 8.dp, offset = 3.dp).clip(heroShape)
                        .background(opusColor(Color(0xFF101011), Color(0xFFF6F6F7)))
                        .border(1.dp, SettingsAppearance.edge, heroShape)
                        .drawBehind {
                            val center = Offset(size.width / 2, size.height * 0.54f)
                            for (index in 1..44) {
                                drawCircle(grooveInk, radius = index * 4.dp.toPx(), center = center, style = Stroke(0.55.dp.toPx()))
                            }
                        }.padding(start = 13.dp, end = 13.dp, top = 13.dp, bottom = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier.size(60.dp).opusCardShadow(RoundedCornerShape(17.dp), radius = 9.dp, offset = 4.dp)
                            .clip(RoundedCornerShape(17.dp)).background(Color(0xFF30323D)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_mochy_mark),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    Text(
                        stringResource(R.string.app_name),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Text(
                        installed,
                        fontSize = 44.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-2).sp,
                    )
                    ChannelBadge()
                }

                UpdateStatusCard(
                    state = state,
                    onUpdate = { popup.showUpdateDetailSheet(it) },
                    onRetry = checkAgain,
                    modifier = Modifier.padding(horizontal = 11.dp),
                )
            }

            Spacer(Modifier.height(8.dp))
            ActionRow(
                icon = R.drawable.podium_note,
                label = stringResource(R.string.opus_installed_notes),
                accent = opusColor(Color(0xFFA8C7FF), Color(0xFF1C58C9)),
                chevron = false,
                onClick = {
                    popup.showWithHandle(themedSurface = { SettingsAppearance.page }) {
                        InstalledNotesContent(onBack = popup::dismiss)
                    }
                },
            )

            Spacer(Modifier.height(22.dp))
            Text(
                stringResource(R.string.update_actions), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 10.dp),
            )
            Spacer(Modifier.height(8.dp))
            val actionsShape = RoundedCornerShape(15.dp)
            Column(
                Modifier.opusCardShadow(actionsShape, radius = 7.dp, offset = 3.dp)
                    .clip(actionsShape).background(SettingsAppearance.card)
                    .border(1.dp, SettingsAppearance.edge, actionsShape),
            ) {
                ActionRow(
                    icon = R.drawable.podium_retry,
                    label = if (state is UpdateState.Checking) stringResource(
                                R.string.update_checking,
                            ) else stringResource(R.string.update_check_for_update),
                    spinning = state is UpdateState.Checking,
                    grouped = true,
                    chevron = false,
                    accent = opusColor(Color(0xFFA8C7FF), Color(0xFF1C58C9)),
                    onClick = checkAgain,
                )
                AnimatedVisibility(
                    visible = previous != null,
                    enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 420f)) + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    previous?.let { older ->
                        UpdateActionDivider()
                        ActionRow(
                            grouped = true,
                            icon = R.drawable.history,
                            label = stringResource(R.string.opus_update_previous, shortVersion(older.version)),
                            onClick = { popup.showUpdateDetailSheet(older) },
                        )
                    }
                }
                if (channel != UpdateChannel.Development && BuildConfig.OPUS_DISTRIBUTION == "foss") {
                    val target = if (channel == UpdateChannel.Stable) UpdateChannel.Beta else UpdateChannel.Stable
                    UpdateActionDivider()
                    ActionRow(
                        grouped = true,
                        accent = opusColor(Color(0xFFCBB6F6), Color(0xFF6A42B5)),
                        icon = R.drawable.update,
                        label = stringResource(if (target == UpdateChannel.Beta) R.string.opus_update_join_beta else R.string.opus_update_join_stable),
                        onClick = { switchTo(target) },
                    )
                }
                UpdateActionDivider()
                ActionRow(
                    grouped = true,
                    icon = R.drawable.podium_credits,
                    label = stringResource(R.string.about_app),
                    onClick = { popup.showAboutSheet() },
                )
                UpdateActionDivider()
                ActionRow(
                    grouped = true,
                    accent = opusColor(Color(0xFFFFB9CE), Color(0xFFB31B4F)),
                    icon = R.drawable.podium_favorite_filled,
                    label = stringResource(R.string.update_help_us),
                    onClick = { popup.showSupportSheet() },
                )
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ChannelBadge() {
    val label = when (installedUpdateChannel) {
        UpdateChannel.Stable -> StableLabel
        UpdateChannel.Beta -> "BETA"
        UpdateChannel.Development -> "DEV"
    }
    AnimatedContent(
        targetState = label,
        transitionSpec = {
            (scaleIn(spring(dampingRatio = 0.5f, stiffness = 500f), initialScale = 0.6f) + fadeIn())
                .togetherWith(scaleOut(targetScale = 0.6f) + fadeOut())
        },
        label = "channelBadge",
    ) { text ->
        // the same outlined tag as every other beta mark in the app, green while this build is stable
        if (text == StableLabel) BetaBadge(label = text, color = StableGreen) else BetaBadge(label = text)
    }
}

/** the card under the version: what github said, and the one thing to do about it */
@Composable
private fun UpdateStatusCard(
    state: UpdateState,
    onUpdate: (GithubRelease) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier.fillMaxWidth()
            .opusCardShadow(shape)
            .clip(shape)
            .background(SettingsAppearance.card)
            .border(1.dp, SettingsAppearance.edge, shape)
            .padding(horizontal = 13.dp, vertical = 9.dp),
    ) {
        AnimatedContent(
            targetState = state,
            contentKey = { it::class },
            transitionSpec = {
                (fadeIn(tween(220, delayMillis = 80)) + slideInVertically(spring(dampingRatio = 0.8f, stiffness = 400f)) { it / 4 })
                    .togetherWith(fadeOut(tween(120)))
                    .using(SizeTransform(clip = false))
            },
            label = "updateStatus",
        ) { shown ->
            when (shown) {
                is UpdateState.Available -> StatusRow(
                    title = stringResource(R.string.update_status_new_update),
                    big = shortVersion(shown.release.version),
                    action = stringResource(R.string.update_action_update_now),
                    onAction = { onUpdate(shown.release) },
                )
                UpdateState.Checking -> StatusRow(title = stringResource(R.string.update_status_looking), big = "…", pulsing = true)
                UpdateState.UpToDate -> Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val green = opusColor(Color(0xFFA8E7C0), Color(0xFF22673E))
                    Box(
                        Modifier.size(21.dp).clip(CircleShape).background(green.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.podium_check), null, tint = green, modifier = Modifier.size(12.dp))
                    }
                    Text(stringResource(R.string.update_status_all_good), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                UpdateState.NoCompatibleApk -> StatusRow(
                    title = stringResource(R.string.opus_update_no_compatible),
                    big = "—",
                    action = stringResource(R.string.update_open_web),
                    onAction = { context.openUrl(OpusReleasePage) },
                )
                UpdateState.ManagedExternally -> StatusRow(title = stringResource(R.string.opus_update_managed), big = "—")
                is UpdateState.Failed -> StatusRow(
                    title = stringResource(R.string.update_status_failed),
                    big = stringResource(R.string.update_status_offline),
                    action = stringResource(R.string.update_action_try_again),
                    onAction = onRetry,
                )
            }
        }
    }
}

@Composable
private fun StatusRow(
    title: String,
    big: String,
    action: String? = null,
    onAction: () -> Unit = {},
    pulsing: Boolean = false,
) {
    val pulse = if (pulsing) {
        rememberInfiniteTransition(label = "statusPulse").animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
            label = "statusPulseAlpha",
        )
    } else {
        null
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
            Text(
                big,
                autoSize = TextAutoSize.StepBased(minFontSize = 17.sp, maxFontSize = 40.sp),
                lineHeight = 1.15.em,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.035).em,
                maxLines = 2,
                modifier = Modifier.graphicsLayer { alpha = pulse?.value ?: 1f },
            )
        }
        if (action != null) {
            val interaction = remember { MutableInteractionSource() }
            Text(
                action,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.6.sp,
                modifier = Modifier
                    .pressBounce(interaction)
                    .clip(CircleShape)
                    .heightIn(min = 44.dp)
                    .background(SettingsAppearance.field)
                    .border(0.5.dp, SettingsAppearance.edge, CircleShape)
                    .clickable(interactionSource = interaction, indication = RemoteFocus, onClick = onAction)
                    .wrapContentHeight()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

/** a row under actions: a light disc with the icon, then the label, dimmed ones can't be tapped */
@Composable
private fun ActionRow(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    hint: String? = null,
    enabled: Boolean = true,
    spinning: Boolean = false,
    grouped: Boolean = false,
    chevron: Boolean = true,
    accent: Color = Color.Unspecified,
) {
    val interaction = remember { MutableInteractionSource() }
    val contentAlpha = if (enabled) 1f else 0.55f
    val contentColor = MaterialTheme.colorScheme.onSurface
    val hintColor = MaterialTheme.colorScheme.onSurfaceVariant
    val spin = remember { Animatable(0f) }
    LaunchedEffect(spinning) {
        if (spinning) {
            while (true) {
                spin.animateTo(spin.value + 360f, tween(900, easing = LinearEasing))
            }
        } else {
            // finish the turn it's on instead of snapping back
            val rest = (spin.value / 360f).let { kotlin.math.ceil(it) * 360f }
            spin.animateTo(rest, spring(dampingRatio = 0.7f, stiffness = 300f))
        }
    }
    val tileShape = RoundedCornerShape(15.dp)
    val tile = if (grouped) Modifier else Modifier.opusCardShadow(tileShape)
        .clip(tileShape).background(SettingsAppearance.card).border(1.dp, SettingsAppearance.edge, tileShape)
    val iconColor = if (accent == Color.Unspecified) contentColor else accent
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .pressBounce(interaction, pressedScale = 0.97f)
            .fillMaxWidth()
            .heightIn(min = if (grouped) 52.dp else 48.dp)
            .then(tile)
            .clickable(enabled = enabled, interactionSource = interaction, indication = RemoteFocus, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .graphicsLayer { alpha = contentAlpha }
                .size(25.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (accent == Color.Unspecified) SettingsAppearance.iconPlate else accent.copy(alpha = 0.14f)),
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier
                    .size(15.dp)
                    .graphicsLayer { rotationZ = spin.value },
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = (if (grouped) contentColor else iconColor).copy(alpha = contentAlpha),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (hint != null) {
            Text(hint, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = hintColor.copy(alpha = contentAlpha))
        } else if (chevron) {
            Icon(painterResource(R.drawable.podium_chevron_right), null, tint = hintColor, modifier = Modifier.size(12.dp))
        }
    }
}

@Composable
private fun UpdateActionDivider() {
    HorizontalDivider(Modifier.padding(start = 46.dp), color = SettingsAppearance.divider)
}

private sealed interface NotesState {
    data object Loading : NotesState
    data object Unpublished : NotesState
    data object Failed : NotesState
    data class Published(val notes: InstalledReleaseNotes) : NotesState
}

@Composable
private fun InstalledNotesContent(onBack: () -> Unit) {
    val context = LocalContext.current
    val installed = BuildConfig.VERSION_NAME
    var attempt by remember { mutableStateOf(0) }
    var state by remember { mutableStateOf<NotesState>(NotesState.Loading) }
    LaunchedEffect(attempt) {
        state = NotesState.Loading
        state = try {
            fetchInstalledReleaseNotes(installed)?.let { NotesState.Published(it) } ?: NotesState.Unpublished
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            NotesState.Failed
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(top = sheetHandleRoom(), bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).clickable(onClick = onBack).padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(painterResource(R.drawable.arrow_back), null, modifier = Modifier.size(14.dp))
                Text(stringResource(R.string.update_back_desc), fontSize = 12.sp)
            }
            Column(
                Modifier.weight(2f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    "${stringResource(R.string.app_name)} ${shortVersion(installed)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                ChannelBadge()
            }
            Spacer(Modifier.weight(1f))
        }
        HorizontalDivider(color = SettingsAppearance.divider)
        val notesShape = RoundedCornerShape(16.dp)
        Column(
            modifier = Modifier.fillMaxWidth().opusCardShadow(notesShape)
                .clip(notesShape).background(SettingsAppearance.card)
                .border(1.dp, SettingsAppearance.edge, notesShape).padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(
                stringResource(R.string.update_changelog),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            val shown = state
            if (shown is NotesState.Published && shown.notes.markdown.isNotBlank()) {
                ChangelogMarkdown(
                    markdown = shown.notes.markdown,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    strongColor = MaterialTheme.colorScheme.onSurface,
                )
            } else {
                Text(
                    stringResource(
                        when (shown) {
                            NotesState.Loading -> R.string.loading_changelog
                            NotesState.Unpublished -> R.string.opus_installed_notes_unpublished
                            NotesState.Failed -> R.string.error_loading_changelog
                            is NotesState.Published -> R.string.opus_installed_notes_empty
                        },
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        when (val shown = state) {
            is NotesState.Published -> ActionRow(
                icon = R.drawable.web_link,
                label = stringResource(R.string.update_open_web),
                onClick = { context.openUrl(shown.notes.url) },
            )
            NotesState.Unpublished, NotesState.Failed -> ActionRow(
                icon = R.drawable.podium_retry,
                label = stringResource(R.string.update_action_try_again),
                onClick = { attempt++ },
            )
            NotesState.Loading -> Unit
        }
    }
}

@Composable
private fun ColumnScope.UpdateDetailContent(
    release: GithubRelease,
    onBack: () -> Unit,
    onLocked: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var downloading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val progress = remember { mutableFloatStateOf(0f) }

    // a tv remote starts on Install, the back row at the top would close this the moment OK is pressed
    val installFocus = remember { FocusRequester() }
    val remote = LocalInputModeManager.current.inputMode == InputMode.Keyboard
    LaunchedEffect(Unit) {
        if (remote && release.apkUrl != null) runCatching { installFocus.requestFocus() }
    }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = sheetHandleRoom())) {

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = !downloading,
                interactionSource = remember { MutableInteractionSource() },
                indication = RemoteFocus,
                onClick = onBack,
            )
            .padding(vertical = 4.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.arrow_back),
            contentDescription = stringResource(R.string.update_back_desc),
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            painter = painterResource(R.drawable.ic_mochy_mark),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = release.title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MenuRowSurface)
            .padding(16.dp)
            .animateContentSize()
    ) {
        Text(text = stringResource(R.string.update_changelog), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        ChangelogMarkdown(
            markdown = release.body,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            strongColor = MaterialTheme.colorScheme.onSurface,
        )
    }

    Spacer(modifier = Modifier.height(18.dp))

    release.apk?.let { asset ->
        Text(
            text = stringResource(R.string.update_to_be_installed),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MenuRowSurface)
                .padding(14.dp)
        ) {
            AppIconImage(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = asset.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${asset.applicationId} · ${formatBytes(asset.size)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    error?.let {
        Spacer(modifier = Modifier.height(10.dp))
        Text(text = it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
    }

    Spacer(modifier = Modifier.height(18.dp))

    val animatedProgress by animateFloatAsState(
        targetValue = progress.floatValue,
        animationSpec = tween(durationMillis = 120),
        label = "downloadProgress",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(MenuRowSurface)
            .focusRequester(installFocus)
            .clickable(
                // stays pressable while downloading, so a tv remote resting on it isn't thrown off the sheet
                enabled = release.apkUrl != null,
                interactionSource = remember { MutableInteractionSource() },
                indication = RemoteFocus,
                onClick = {
                    if (downloading) return@clickable
                    error = null
                    downloading = true
                    onLocked(true)
                    progress.floatValue = 0f
                    scope.launch {
                        try {
                            downloadApk(context, release) { progress.floatValue = it }.fold(
                                onSuccess = { file -> error = installApk(context, file, release)?.let(context::getString) },
                                onFailure = { error = it.message ?: context.getString(R.string.update_download_failed) },
                            )
                        } finally {
                            downloading = false
                            onLocked(false)
                        }
                    }
                },
            )
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(fraction = animatedProgress)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        )
        Text(
            text = when {
                downloading -> stringResource(R.string.update_downloading_progress, (animatedProgress * 100).toInt())
                release.apkUrl == null -> stringResource(R.string.update_no_apk)
                else -> stringResource(R.string.update_install_here)
            },
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
    }

    Spacer(modifier = Modifier.height(10.dp))

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(MenuRowSurface)
            .clickable(
                enabled = !downloading,
                interactionSource = remember { MutableInteractionSource() },
                indication = RemoteFocus,
                onClick = { context.openUrl(release.htmlUrl) },
            )
    ) {
        Text(text = stringResource(R.string.update_open_web), fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
    }
}

internal fun android.content.Context.openUrl(url: String) {
    if (!com.mochyy.mochymusic.core.updater.ApkVerifier.isSafeExternalWebUrl(url)) return
    runCatching {
        startActivity(
            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

@Composable
internal fun AppIconImage(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val icon = remember(context) {
        runCatching {
            context.packageManager
                .getApplicationIcon(context.packageName)
                .toBitmap(width = 192, height = 192)
                .asImageBitmap()
        }.getOrNull()
    }

    if (icon != null) {
        Image(bitmap = icon, contentDescription = null, modifier = modifier)
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.background(MenuSurface),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_mochy_mark),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(0.6f),
            )
        }
    }
}
