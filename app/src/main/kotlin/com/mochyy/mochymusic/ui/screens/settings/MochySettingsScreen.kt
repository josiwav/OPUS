// MochySettingsScreen.kt

package com.mochyy.mochymusic.ui.screens.settings

import com.mochyy.mochymusic.ui.component.internalFieldEdge
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.LightControls
import com.mochyy.mochymusic.ui.component.rememberEdgeOpacity
import com.mochyy.mochymusic.ui.component.SettingsInk
import com.mochyy.mochymusic.ui.component.captureControlBackdrop
import com.mochyy.mochymusic.ui.component.rememberControlBackdrop
import com.mochyy.mochymusic.ui.theme.OpusPage
import androidx.compose.foundation.layout.heightIn
import com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme
import com.mochyy.mochymusic.ui.theme.OpusBackground
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.component.navigateToTab
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.modules.skin.ActiveSkin
import com.mochyy.mochymusic.ui.screens.devices.showDeviceIntegration
import com.mochyy.mochymusic.ui.screens.settings.integrations.IntegrationsRoute
import com.mochyy.mochymusic.ui.component.SettingsHighlight
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.ui.component.opusCardShadow
import com.mochyy.mochymusic.ui.screens.search.SearchAvatar
import com.mochyy.mochymusic.ui.screens.search.SearchField
import com.mochyy.mochymusic.ui.screens.search.SearchGlassTopBar
import com.mochyy.mochymusic.ui.screens.search.rememberScrollCollapseProgress
import com.mochyy.mochymusic.ui.screens.search.searchTopBarHeight
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.utils.rememberPreference

internal val BubbleColor: Color
        @Composable get() = SettingsAppearance.card
private val SelectedBubbleColor: Color
        @Composable get() = opusColor(SettingsAppearance.edge, LightControls.button)

// the header holds the Opus mark with the big "Settings" under it, taller than search's title-only header
private val SettingsTitleBlockHeight = 66.dp
private val SettingsMarkSize = 34.dp
internal val IconBgColor: Color
        @Composable get() = SettingsAppearance.iconPlate

@Composable
fun MochySettingsScreen(navController: NavController, pane: SettingsPane? = null) {
    val focusManager = LocalFocusManager.current
    val sheets = com.mochyy.mochymusic.ui.component.LocalZoomOutOverlayState.current
    val devices = com.mochyy.mochymusic.ui.screens.devices.rememberDevicesLink()
    // on a wide screen the list stays put and its pages open beside it; device integration is a sheet over either
    val open: (String) -> Unit = { route ->
        when {
            route == com.mochyy.mochymusic.ui.screens.devices.DeviceIntegrationRoute -> sheets.showDeviceIntegration(devices)
            pane != null -> navController.openSettingsPage(route)
            else -> navController.navigate(route)
        }
    }
    val selected = pane?.selectedRoute
    val scrollState = rememberScrollState()


    var query by remember { mutableStateOf(TextFieldValue()) }
    var isSearchFocused by remember { mutableStateOf(false) }

    val isSearching = isSearchFocused || query.text.isNotBlank()

    BackHandler(enabled = isSearching) {
        query = TextFieldValue()
        isSearchFocused = false
        focusManager.clearFocus()
    }

    val context = LocalContext.current
    // picked again each time the list opens, so a tip that was just followed stops showing
    val recommendations = remember(context) { pickRecommendations(context) }
    val results = remember(query.text, context) { searchSettings(context, query.text) }

    // Same latch-and-settle collapse as Library/Search: crossing the threshold always finishes
    // the morph, even after the user stops scrolling mid-gesture.
    val collapseProgress by rememberScrollCollapseProgress(scrollState)

    // Animated fade for content when search bar is tapped
    val contentAlpha by animateFloatAsState(
        targetValue = if (isSearching) 0f else 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "contentAlpha"
    )
    // flips only at the ends of the fade, so the page isn't recomposed on every frame of it
    val showContent by remember { derivedStateOf { contentAlpha > 0.001f } }

    val customBg = ActiveSkin.appBackground?.let { bg ->
        bg.background.screens.isEmpty() || "mochy_settings" in bg.background.screens || "settings" in bg.background.screens
    } == true

    val controlGlass = rememberControlBackdrop()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (customBg) Color.Transparent else SettingsAppearance.page),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize().captureControlBackdrop(controlGlass),
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            Spacer(modifier = Modifier.height(searchTopBarHeight(titleBlockHeight = SettingsTitleBlockHeight)))

            // Search results view when user types
            AnimatedVisibility(
                visible = query.text.isNotBlank(),
                enter = fadeIn(tween(160, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(160, easing = FastOutSlowInEasing)) { 20 },
                exit = fadeOut(tween(120, easing = FastOutSlowInEasing))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (results.isEmpty()) {
                        Text(
                            text = stringResource(R.string.settings_nothing_matches, query.text),
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            color = OpusForeground.copy(alpha = 0.6f),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)
                        )
                    } else {
                        results.forEach { entry ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(SettingsAppearance.groupShape)
                                    .background(BubbleColor)
                                    .clickable {
                                        SettingsHighlight.pending = entry.highlightKey
                                        open(entry.route)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(IconBgColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.podium_settings),
                                            contentDescription = null,
                                            tint = OpusForeground,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(11.dp))
                                    Column {
                                        Text(
                                            text = (entry.titleRes ?: LocalizedSettingsTitles[entry.title])?.let { stringResource(it) } ?: entry.title,
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp,
                                            color = OpusForeground
                                        )
                                        Text(
                                            text = (entry.pageRes ?: LocalizedSettingsPages[entry.page])?.let { stringResource(it) } ?: entry.page,
                                            fontFamily = InterFontFamily,
                                            fontSize = 12.sp,
                                            color = SettingsInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Normal Settings Content (fades smoothly to black when search is focused)
            if (showContent) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = contentAlpha }
                ) {
                    RecommendedCard(recommendations = recommendations, open = open)

                    Spacer(Modifier.height(26.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(26.dp),
                    ) {
                        SettingsCategoryGroup(stringResource(R.string.lab_audio_quality)) {
                            com.mochyy.mochymusic.ui.screens.audiolab.QualitySettings()
                        }
                        SettingsCategoryGroup(stringResource(R.string.opus_settings_audio_group)) {
                            CategoryBubble(
                                    grouped = true,
                                title = stringResource(R.string.settings_playback_category),
                                iconRes = R.drawable.podium_play,
                                selected = selected == PlaybackSettingsRoute,
                                onClick = { open(PlaybackSettingsRoute) }
                            )
                            SettingsCategoryDivider()
                            CategoryBubble(
                                    grouped = true,
                                title = stringResource(R.string.settings_now_playing),
                                iconRes = R.drawable.podium_lyrics,
                                selected = selected == NowPlayingSettingsRoute,
                                onClick = { open(NowPlayingSettingsRoute) }
                            )
                            SettingsCategoryDivider()
                            CategoryBubble(
                                    grouped = true,
                                title = stringResource(R.string.settings_audio_lab_category),
                                iconRes = R.drawable.podium_equalizer,
                                selected = selected == "audio_lab",
                                onClick = { open("audio_lab") }
                            )
                        }
                        SettingsCategoryGroup(stringResource(R.string.opus_settings_app_group)) {
                            CategoryBubble(
                                    grouped = true,
                                title = stringResource(R.string.settings_customisation_category),
                                iconRes = R.drawable.podium_palette,
                                selected = selected == "customisation_settings",
                                onClick = { open("customisation_settings") }
                            )
                            SettingsCategoryDivider()
                            CategoryBubble(
                                    grouped = true,
                                title = stringResource(R.string.settings_app_behaviour),
                                iconRes = R.drawable.podium_settings,
                                selected = selected == "general_settings",
                                onClick = { open("general_settings") }
                            )
                            SettingsCategoryDivider()
                            CategoryBubble(
                                    grouped = true,
                                title = stringResource(R.string.storage),
                                iconRes = R.drawable.storage,
                                selected = selected == "storage_settings",
                                onClick = { open("storage_settings") }
                            )
                        }
                        SettingsCategoryGroup(stringResource(R.string.opus_settings_connections_group)) {
                            CategoryBubble(
                                    grouped = true,
                                title = stringResource(R.string.devices_title),
                                iconRes = R.drawable.cast_connected,
                                selected = false,
                                onClick = { open(com.mochyy.mochymusic.ui.screens.devices.DeviceIntegrationRoute) }
                            )
                            SettingsCategoryDivider()
                            CategoryBubble(
                                    grouped = true,
                                title = stringResource(R.string.integrations),
                                iconRes = R.drawable.integration,
                                selected = selected == IntegrationsRoute,
                                onClick = { open(IntegrationsRoute) }
                            )
                            SettingsCategoryDivider()
                            CategoryBubble(
                                    grouped = true,
                                title = stringResource(R.string.settings_modules_category),
                                iconRes = R.drawable.library_add,
                                selected = selected == "modules",
                                onClick = { open("modules") }
                            )
                        }
                        // pages the modules that are on bring to settings, right under modules
                        com.mochyy.mochymusic.ui.screens.settings.modules.ModuleSettingsPages(open = open, selected = selected)
                    }
                }
            }

            val bottomInset = com.mochyy.mochymusic.LocalPlayerAwareWindowInsets.current.asPaddingValues()
            val bottomPadding = bottomInset.calculateBottomPadding()
            val bottomSpacerHeight = bottomPadding + 26.dp

            // Headroom spacer for smooth scrolling past collapse threshold and bottom bar
            Spacer(modifier = Modifier.height(bottomSpacerHeight))
        }
        }

        // Top bar: Mochy mark + "Settings" title slide away on scroll (progressive glass blur
        // behind the gradient, matching Library/Search) while the search field glides up to sit
        // beside the profile avatar.
        SearchGlassTopBar(
            edgeOpacity = rememberEdgeOpacity(scrollState),
            controlGlass = controlGlass,
            progressProvider = { collapseProgress },
            pureBlack = LocalOpusDarkTheme.current,
            title = stringResource(R.string.settings),
            titleBlockHeight = SettingsTitleBlockHeight,
            backgroundColor = OpusPage,
            titleContent = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.settings),
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 34.sp,
                        lineHeight = 40.sp,
                        letterSpacing = (-1).sp,
                        color = OpusForeground,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(
                        painter = painterResource(R.drawable.opus_isotipo_reducido),
                        contentDescription = stringResource(R.string.app_name),
                        tint = Color.Unspecified,
                        modifier = Modifier.size(SettingsMarkSize),
                    )
                }
            },
            trailing = {
                // at rest it sits beside the mark like the design, and drops to the search field's middle as the header folds
                SearchAvatar(
                    modifier = Modifier.graphicsLayer {
                        val lift = (SettingsTitleBlockHeight / 2 - SettingsMarkSize / 2).toPx()
                        translationY = -(1f - collapseProgress) * lift
                    },
                    onClick = {
                        // back to the profile page these were opened from, not a second copy of it on top
                        if (!navController.popBackStack("settings", inclusive = false)) navController.navigateToTab("settings")
                    },
                )
            },
        ) {
            SearchField(
                fieldShape = RoundedCornerShape(13.dp),
                value = query,
                onValueChange = { query = it },
                onSearch = {},
                placeholder = stringResource(R.string.settings_search_placeholder),
                focused = isSearchFocused,
                onFocusChanged = { isSearchFocused = it },
                modifier = Modifier.height(42.dp).then(
                    if (isSearchFocused && !LocalOpusDarkTheme.current) Modifier else Modifier.internalFieldEdge(RoundedCornerShape(13.dp))
                ),
                leading = {
                    Icon(
                        painter = painterResource(R.drawable.podium_search),
                        contentDescription = null,
                        tint = SettingsInk,
                        modifier = Modifier.size(17.dp),
                    )
                },
                trailing = if (query.text.isNotEmpty()) {
                    {
                        Icon(
                            painter = painterResource(R.drawable.podium_close),
                            contentDescription = stringResource(R.string.settings_clear_search),
                            tint = OpusForeground.copy(alpha = 0.7f),
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .clickable { query = TextFieldValue() },
                        )
                    }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
internal fun CategoryBubble(
    title: String,
    iconRes: Int,
    onClick: () -> Unit,
    // lit while its page is open beside the list on a wide screen
    selected: Boolean = false,
    grouped: Boolean = false,
) {
    val shape = if (grouped) RoundedCornerShape(0.dp) else SettingsAppearance.groupShape
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (grouped) SettingsAppearance.rowHeight else 52.dp)
            .clip(shape)
            .background(if (selected) SelectedBubbleColor else if (grouped) SettingsAppearance.card else BubbleColor)
            .clickable(onClick = onClick)
            .padding(horizontal = SettingsAppearance.rowInset, vertical = 11.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(SettingsAppearance.iconSlot),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = OpusForeground,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = OpusForeground,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                painter = painterResource(R.drawable.podium_chevron_right),
                contentDescription = null,
                tint = SettingsInk,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun SettingsCategoryGroup(title: String, content: @Composable () -> Unit) {
    val shape = SettingsAppearance.groupShape
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(
            text = title.uppercase(java.util.Locale.getDefault()),
            fontFamily = InterFontFamily,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = .3.sp,
            color = SettingsInk,
            modifier = Modifier.padding(start = 4.dp),
        )
        Column(
            modifier = Modifier.fillMaxWidth()
                .clip(shape).background(SettingsAppearance.card),
        ) {
            content()
        }
    }
}

@Composable
internal fun SettingsCategoryDivider() {
    androidx.compose.material3.HorizontalDivider(Modifier.padding(start = SettingsAppearance.titleInset, end = SettingsAppearance.rowInset), thickness = .5.dp, color = SettingsAppearance.rule)
}
