// GestureScreen.kt

package com.mochyy.mochymusic.ui.screens.gesture

import com.mochyy.mochymusic.ui.component.ReadableAccent
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.MaterialTheme
import com.mochyy.mochymusic.ui.theme.OpusPage
import com.mochyy.mochymusic.constants.DefaultCoverRadius
import com.mochyy.mochymusic.ui.component.LocalRedesignedSettings
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.ui.component.HomeHeaderHeight
import com.mochyy.mochymusic.ui.component.TopFadeBlur
import com.mochyy.mochymusic.ui.component.captureControlBackdrop
import com.mochyy.mochymusic.ui.component.headerTop
import com.mochyy.mochymusic.ui.component.rememberEdgeOpacity
import com.mochyy.mochymusic.ui.component.rememberPageGlass
import com.mochyy.mochymusic.ui.theme.OpusForeground
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.constants.DarkModeKey
import com.mochyy.mochymusic.ui.screens.DarkMode
import com.mochyy.mochymusic.ui.screens.audiolab.LabSegmented
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.HomeStyle
import com.mochyy.mochymusic.constants.HomeStyleKey
import com.mochyy.mochymusic.constants.PlayerStyle
import com.mochyy.mochymusic.constants.PlayerStyleKey
import com.mochyy.mochymusic.constants.PlaylistStyle
import com.mochyy.mochymusic.constants.PlaylistStyleKey
import com.mochyy.mochymusic.constants.PlaylistStyleCustomisationVisible
import com.mochyy.mochymusic.constants.SwipeLeftActionKey
import com.mochyy.mochymusic.constants.SwipeRightActionKey
import com.mochyy.mochymusic.constants.ThumbnailCornerRadiusKey
import com.mochyy.mochymusic.ui.component.DefaultSwipeLeft
import com.mochyy.mochymusic.ui.component.DefaultSwipeRight
import com.mochyy.mochymusic.ui.component.HomeCardCornerRadius
import com.mochyy.mochymusic.ui.component.LocalMenuState
import com.mochyy.mochymusic.ui.component.LocalPlayerBottomSheetState
import com.mochyy.mochymusic.ui.component.SheetIcon
import com.mochyy.mochymusic.ui.component.SheetOptionRow
import com.mochyy.mochymusic.ui.component.SongSwipeAction
import com.mochyy.mochymusic.ui.component.bleedHorizontally
import com.mochyy.mochymusic.ui.screens.audiolab.LabBackButton
import com.mochyy.mochymusic.ui.screens.audiolab.LabCard
import com.mochyy.mochymusic.ui.screens.audiolab.LabColors
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.constants.PlayerSwipeDownAnywhereKey
import com.mochyy.mochymusic.constants.PlayerSwipeUpFollowsKey
import com.mochyy.mochymusic.ui.screens.audiolab.LabToggleRow
import com.mochyy.mochymusic.utils.rememberEnumPreference
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.ui.utils.stableStatusBars
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import com.mochyy.mochymusic.ui.component.LocalSettingsScroll
import com.mochyy.mochymusic.ui.component.SettingsHighlight
import com.mochyy.mochymusic.ui.component.SettingsPlacement
import com.mochyy.mochymusic.ui.component.SettingsScroll
import com.mochyy.mochymusic.ui.component.reveal
import com.mochyy.mochymusic.ui.component.SubSettingsSearchBar
import com.mochyy.mochymusic.ui.screens.settings.BottomBarHighlightKey
import com.mochyy.mochymusic.ui.screens.settings.TopBarHighlightKey
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter

private val CardPadding = 20.dp

// past this the page stops widening, so a tablet reads like a wide phone; landscape spreads into two columns
private val PageMaxWidth = 680.dp
private val LandscapePageMaxWidth = 1080.dp

private val PageTitleStyleCache = com.mochyy.mochymusic.ui.theme.headingTextStyle(
    TextStyle(fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 38.sp, letterSpacing = (-0.04).em),
)
private val PageTitleStyle: TextStyle get() = PageTitleStyleCache.current()

@Composable
fun GestureScreen(navController: NavController) = CustomisationScreen(navController)

// the customize page's parts in order, with what a search or a settings result can find each one by
private enum class CustomiseSection(@StringRes val titleRes: Int, val keys: List<String>, val words: String) {
    THEME(R.string.dark_theme, listOf("Dark theme"), "appearance theme light dark system mode"),
    ICONS(R.string.customise_icons, listOf("Icons", "App icon"), "icon icons app launcher home screen mochy outline anime material you white black dark transparent"),
    WIDGETS(R.string.opus_widgets, listOf("Widgets"), "widgets pantalla inicio home screen"),
    FONT(R.string.customise_font, listOf(FontHighlightKey), "font typeface ttf otf import system heading subheading global bold italic light customizer 폰트 글꼴"),
    COLLECTION_COVERS(R.string.opus_collection_covers, listOf("Full-screen collection covers"), "album playlist collection covers full screen portadas pantalla completa"),
    ROUNDING(R.string.customise_cover_rounding, listOf("Cover rounding"), "cover rounding corner radius square rounded art"),
    PLAYLIST(R.string.customise_playlist_styles, listOf("Playlist styles"), "playlist styles flow classic minimal header"),
    PLAYER(R.string.customise_player_styles, listOf("Player styles"), "player styles opus vintage poster lyrics editor customize"),
    HOME(R.string.customise_home_styles, listOf("Home styles"), "home styles listen now hop in hero"),
    BLUR(R.string.appearance_blur, listOf("Blur", "Progressive blur"), "blur liquid glass bitchord frosted progressive flat desenfoque progresivo superior"),
    ELEMENT_BLUR(R.string.customise_element_blur, listOf("Element blur"), "element blur lyrics lines cover zoom titles menus page swipes"),
    ANIMATION(R.string.appearance_animation, listOf("Animation", "Animation speed"), "animation speed motion transitions off faster slower"),
    LYRICS(R.string.appearance_lyrics_animation, listOf("Lyrics animation"), "lyrics animation style 1 2 boring plain shader glow wave"),
    TOP_BAR(R.string.customise_top_bar, listOf(TopBarHighlightKey), "top bar status bar player clock battery icons hide"),
    BOTTOM_BAR(R.string.customise_bottom_bar, listOf(BottomBarHighlightKey), "bottom bar navigation bar nav buttons gesture handle back home recents player hide"),
    GESTURE(R.string.customise_gesture, listOf("Gesture", "Swipe right", "Swipe left", "Swipe down anywhere to close"), "gesture swipe left right slide songs player close down");

    // launcher icons only switch on android 8+, where launchers draw adaptive icons
    val available: Boolean get() = when (this) {
        PLAYLIST -> PlaylistStyleCustomisationVisible
        ICONS -> android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O
        else -> true
    }

    // every word typed has to show up in the section's english words, its names, or its title in the app's language
    fun matches(query: String, shownTitle: String): Boolean {
        val words = query.trim().lowercase().split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return true
        val haystack = (this.words + " " + keys.joinToString(" ") + " " + shownTitle).lowercase()
        return words.all { it in haystack }
    }
}

// Keep search targets and preference keys attached to their original sections.
private val customiseGroups = linkedMapOf(
    R.string.opus_look to listOf(CustomiseSection.THEME, CustomiseSection.ICONS, CustomiseSection.FONT),
    R.string.opus_widgets to listOf(CustomiseSection.WIDGETS),
    R.string.opus_layouts to listOf(CustomiseSection.HOME, CustomiseSection.PLAYLIST, CustomiseSection.ROUNDING, CustomiseSection.COLLECTION_COVERS),
    R.string.opus_player_layout to listOf(CustomiseSection.PLAYER, CustomiseSection.TOP_BAR, CustomiseSection.BOTTOM_BAR),
    R.string.opus_motion to listOf(CustomiseSection.BLUR, CustomiseSection.ELEMENT_BLUR, CustomiseSection.ANIMATION),
    R.string.opus_reading to listOf(CustomiseSection.LYRICS),
    R.string.customise_gesture to listOf(CustomiseSection.GESTURE),
)

// settings > customisation: adapts cleanly into a two-column layout with safe cutout insets in landscape
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomisationScreen(navController: NavController) {
    var query by rememberSaveable { mutableStateOf("") }
    val fontSectionState = rememberFontSectionState()
    val statusTop = WindowInsets.stableStatusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
    val direction = LocalLayoutDirection.current
    val sideInsets = WindowInsets.navigationBarsIgnoringVisibility.union(WindowInsets.displayCutout).asPaddingValues()
    val startInset = sideInsets.calculateStartPadding(direction)
    val endInset = sideInsets.calculateEndPadding(direction)
    val titles = CustomiseSection.entries.associateWith { stringResource(it.titleRes) }
    val shown = customiseGroups.mapNotNull { (id, members) ->
        val group = stringResource(id)
        val visible = members.filter { it.available && it.matches(query, "$group ${titles.getValue(it)}") }
        if (visible.isEmpty()) null else group to visible
    }
    val scroll = rememberScrollState()
    val settingsScroll = remember(scroll, statusTop) { SettingsScroll(scroll, statusTop + 16.dp) }

    CompositionLocalProvider(
        LocalSettingsScroll provides settingsScroll,
        LocalRedesignedSettings provides true,
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .background(OpusPage),
        ) {
            val landscape = maxWidth > maxHeight && maxWidth - startInset - endInset >= 740.dp
            val edge = rememberPageGlass().topEdge
            Column(
                modifier = Modifier
                    .captureControlBackdrop(edge)
                    .widthIn(max = if (landscape) LandscapePageMaxWidth else PageMaxWidth)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .padding(
                        start = startInset + CustomisePageMargin,
                        end = endInset + CustomisePageMargin,
                        top = statusTop + headerTop(if (landscape) 52.dp else 32.dp),
                        bottom = bottomInset + 32.dp,
                    ),
            ) {
                if (landscape) {
                    // compact top bar in landscape so the search box sits beside the title instead of eating vertical space
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        LabBackButton(onBack = { navController.navigateUp() })
                        Text(
                            text = stringResource(R.string.customise_title),
                            style = PageTitleStyle.copy(fontSize = 26.sp, lineHeight = 30.sp),
                            color = OpusForeground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.widthIn(max = 320.dp).fillMaxWidth()) {
                            SubSettingsSearchBar(query = query, onQueryChange = { query = it })
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                } else {
                    LabBackButton(onBack = { navController.navigateUp() })
                    Spacer(Modifier.height(14.dp))
                    Text(text = stringResource(R.string.customise_title), style = PageTitleStyle, color = OpusForeground)
                    Spacer(Modifier.height(16.dp))
                    SubSettingsSearchBar(query = query, onQueryChange = { query = it })
                    Spacer(Modifier.height(18.dp))
                }

                if (shown.isEmpty()) {
                    Text(
                        text = stringResource(R.string.customise_nothing_matches, query),
                        fontFamily = InterFontFamily,
                        fontSize = 16.sp,
                        color = OpusForeground.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                    )
                } else if (landscape && shown.size > 1) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        for (column in 0..1) {
                            Column(Modifier.weight(1f)) {
                                CustomiseGroups(shown.filterIndexed { index, _ -> index % 2 == column }, fontSectionState)
                            }
                        }
                    }
                } else {
                    CustomiseGroups(shown, fontSectionState)
                }
            }
            if (edge != null) {
                // This header scrolls away with the page. Keep its controls
                // readable until they pass under the system inset.
                val travel = with(LocalDensity.current) { HomeHeaderHeight.toPx() }
                TopFadeBlur(edge, OpusPage, Modifier.height(statusTop + HomeHeaderHeight),
                    collapsedByPx = { (travel - scroll.value).coerceAtLeast(0f) },
                    opacity = rememberEdgeOpacity(scroll))
            }
        }
    }
}

@Composable
private fun CustomiseGroups(groups: List<Pair<String, List<CustomiseSection>>>, font: FontSectionState) {
    groups.forEachIndexed { index, (title, members) ->
        val widgets = members == listOf(CustomiseSection.WIDGETS)
        if (index > 0) Spacer(Modifier.height(if (widgets) 0.dp else 18.dp))
        if (!widgets) Text(title, modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp), color = OpusForeground,
            fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, fontFamily = InterFontFamily)
        val bars = listOf(CustomiseSection.TOP_BAR, CustomiseSection.BOTTOM_BAR)
        val pair = members.containsAll(bars) && LocalDensity.current.fontScale <= 1.12f
        members.forEach { section ->
            if (pair && section == CustomiseSection.BOTTOM_BAR) return@forEach
            androidx.compose.runtime.key(section) {
                Spacer(Modifier.height(if (section == CustomiseSection.GESTURE) 12.dp else 8.dp))
                if (pair && section == CustomiseSection.TOP_BAR) {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        if (maxWidth >= 320.dp) {
                            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                bars.forEach { bar ->
                                    Box(Modifier.weight(1f).fillMaxHeight().highlightTarget(bar.keys), propagateMinConstraints = true) {
                                        SystemBarCard(top = bar == CustomiseSection.TOP_BAR)
                                    }
                                }
                            }
                        } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            bars.forEach { bar -> Box(Modifier.highlightTarget(bar.keys)) { CustomiseSectionContent(bar, font) } }
                        }
                    }
                } else Box(Modifier.fillMaxWidth().highlightTarget(section.keys)) {
                    CustomiseSectionContent(section, font)
                }
            }
        }
    }
}

@Composable
private fun CustomiseSectionContent(section: CustomiseSection, fontSectionState: FontSectionState) {
    when (section) {
        CustomiseSection.ICONS -> IconsSection()
        CustomiseSection.WIDGETS -> {
            var gallery by rememberSaveable { mutableStateOf(false) }
            LabCard(modifier = Modifier.clickable { gallery = true }, padding = 14.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.opus_widgets), Modifier.weight(1f), fontSize = 16.sp,
                        fontFamily = InterFontFamily, fontWeight = FontWeight.Medium, color = OpusForeground)
                    Text("Beta", Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = .14f),
                        RoundedCornerShape(7.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
                        color = ReadableAccent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Spacer(Modifier.width(10.dp))
                    Icon(androidx.compose.ui.res.painterResource(R.drawable.podium_chevron_right), null,
                        Modifier.size(18.dp), tint = OpusForeground)
                }
            }
            if (gallery) com.mochyy.mochymusic.widget.studio.WidgetGallery { gallery = false }
        }
        CustomiseSection.FONT -> FontSection(fontSectionState)
        CustomiseSection.COLLECTION_COVERS -> {
            val (enabled, setEnabled) = rememberPreference(com.mochyy.mochymusic.constants.ImmersiveCollectionsKey, false)
            LabCard(padding = 12.dp) {
                LabToggleRow(
                    title = stringResource(R.string.opus_collection_covers),
                    subtitle = stringResource(R.string.opus_collection_covers_desc),
                    checked = enabled,
                    onCheckedChange = setEnabled,
                )
            }
        }
        CustomiseSection.ROUNDING -> {
            val (coverRadiusPx, onCoverRadiusChange) = rememberPreference(ThumbnailCornerRadiusKey, defaultValue = DefaultCoverRadius)
            CoverRoundingSection(
                radiusPx = coverRadiusPx,
                onRadiusChange = { next ->
                    onCoverRadiusChange(next)
                    HomeCardCornerRadius = next.dp
                },
            )
        }
        CustomiseSection.PLAYLIST -> {
            val (coverRadiusPx) = rememberPreference(ThumbnailCornerRadiusKey, defaultValue = DefaultCoverRadius)
            val (playlistStyle, onPlaylistStyleChange) = rememberEnumPreference(PlaylistStyleKey, defaultValue = PlaylistStyle.FLOW)
            StylePagerSection(
                category = stringResource(R.string.customise_playlist_styles),
                styles = PlaylistStyle.entries,
                selected = playlistStyle,
                nameOf = { it.displayName },
                onSelect = onPlaylistStyleChange,
            ) { PlaylistStylePreview(style = it, coverRadius = coverRadiusPx.dp) }
        }
        CustomiseSection.THEME -> AppearanceSection()
        CustomiseSection.PLAYER -> PlayerSection()
        CustomiseSection.HOME -> {
            val (coverRadiusPx) = rememberPreference(ThumbnailCornerRadiusKey, defaultValue = DefaultCoverRadius)
            val (homeStyle, onHomeStyleChange) = rememberEnumPreference(HomeStyleKey, defaultValue = HomeStyle.HOP_IN)
            StylePagerSection(
                category = stringResource(R.string.customise_home_styles),
                styles = HomeStyle.entries,
                selected = homeStyle,
                nameOf = { it.displayName },
                onSelect = onHomeStyleChange,
            ) { HomeStylePreview(style = it, coverRadius = coverRadiusPx.dp) }
        }
        CustomiseSection.BLUR -> BlurSection()
        CustomiseSection.ELEMENT_BLUR -> ElementBlurSection()
        CustomiseSection.ANIMATION -> AnimationSection()
        CustomiseSection.LYRICS -> LyricsStyleSection()
        CustomiseSection.TOP_BAR -> TopBarSection()
        CustomiseSection.BOTTOM_BAR -> BottomBarSection()
        CustomiseSection.GESTURE -> GestureSection()
    }
}

@Composable
private fun AppearanceSection() {
    var mode by rememberEnumPreference(DarkModeKey, DarkMode.AUTO)
    val modes = DarkMode.entries
    LabSegmented(
        options = listOf(
            stringResource(R.string.dark_theme_follow_system),
            stringResource(R.string.cd_dark_mode),
            stringResource(R.string.cd_light_mode),
        ),
        selectedIndex = modes.indexOf(mode),
        onSelect = { mode = modes[it] },
        height = 39.dp,
        rectangular = true,
    )
}

// the player has its own editor (covering both portrait and landscape cover styles), so this card opens it directly
@Composable
private fun PlayerSection() {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current
    val playerSheetState = LocalPlayerBottomSheetState.current
    val playerStyle by rememberEnumPreference(PlayerStyleKey, defaultValue = PlayerStyle.FLAGSHIP)
    val playFirst = stringResource(R.string.customise_play_first)
    PlayerStyleCard(
        selected = playerStyle.modernStyle,
        onOpenEditor = {
            val hasMedia = playerConnection?.player?.currentMediaItem != null
            if (hasMedia) {
                playerSheetState?.expandSoft()
                playerConnection?.requestPlayerStudio()
            } else {
                Toast.makeText(context, playFirst, Toast.LENGTH_SHORT).show()
            }
        },
    )
}

@Composable
private fun GestureSection() {
    val (right, setRight) = rememberEnumPreference(SwipeRightActionKey, defaultValue = DefaultSwipeRight)
    val (left, setLeft) = rememberEnumPreference(SwipeLeftActionKey, defaultValue = DefaultSwipeLeft)
    Column {
        SwipeCard(
            title = stringResource(R.string.customise_swipe_right),
            subtitle = stringResource(R.string.customise_swipe_right_desc),
            toRight = true,
            action = right,
            onPick = setRight,
        )
        Spacer(Modifier.height(12.dp))
        SwipeCard(
            title = stringResource(R.string.customise_swipe_left),
            subtitle = stringResource(R.string.customise_swipe_left_desc),
            toRight = false,
            action = left,
            onPick = setLeft,
        )
        Spacer(Modifier.height(12.dp))
        PlayerGestureCard()
    }
}

// a section a search result or a related row points at scrolls into view and its outline flashes once
@Composable
private fun Modifier.highlightTarget(keys: List<String>): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val flash = remember { Animatable(0f) }
    val highlightInk = OpusForeground
    val settingsScroll = LocalSettingsScroll.current
    val density = LocalDensity.current
    val placement = remember { SettingsPlacement() }
    LaunchedEffect(keys) {
        // watched, not keyed on: clearing the request restarted the effect and cut it off before it scrolled
        snapshotFlow { SettingsHighlight.pending }.filter { it in keys }.collect {
            SettingsHighlight.pending = null
            // let the page finish opening first, or it scrolls while still sliding in
            delay(320)
            val target = placement.coords
            if (settingsScroll != null && target != null) settingsScroll.reveal(target, density) else requester.bringIntoView()
            flash.animateTo(1f, tween(220))
            flash.animateTo(0f, tween(900))
        }
    }
    return this
        .bringIntoViewRequester(requester)
        .onPlaced { placement.coords = it }
        .drawWithContent {
            drawContent()
            val a = flash.value
            if (a > 0f) {
                drawRoundRect(
                    color = highlightInk.copy(alpha = 0.9f * a),
                    cornerRadius = CornerRadius(22.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }
}

@Composable
private fun SwipeCard(
    title: String,
    subtitle: String,
    toRight: Boolean,
    action: SongSwipeAction,
    onPick: (SongSwipeAction) -> Unit,
) {
    val sheets = LocalMenuState.current
    LabCard(padding = CardPadding) {
        Text(
            title,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            letterSpacing = (-0.02).em,
            color = LabColors.Primary,
        )
        Text(
            subtitle,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = LabColors.Secondary,
            modifier = Modifier.padding(top = 2.dp),
        )
        Spacer(Modifier.height(9.dp))
        SwipePreview(action, toRight, Modifier.clip(com.mochyy.mochymusic.ui.component.MiniPlayerShape))
        Spacer(Modifier.height(9.dp))
        ActionDropdown(action) {
            sheets.show {
                ActionPicker(selected = action) { picked ->
                    onPick(picked)
                    sheets.dismiss()
                }
            }
        }
    }
}

@Composable
private fun ActionDropdown(action: SongSwipeAction, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(LabColors.Row)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
    ) {
        ActionOptionBadge(action = action)
        Crossfade(targetState = action, animationSpec = tween(180), modifier = Modifier.weight(1f), label = "swipeAction") { shown ->
            Text(
                stringResource(shown.title),
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                letterSpacing = (-0.01).em,
                color = LabColors.Primary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Icon(
            painter = painterResource(R.drawable.expand_more),
            contentDescription = null,
            tint = LabColors.Secondary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun ActionPicker(selected: SongSwipeAction, onPick: (SongSwipeAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 12.dp)) {
        SongSwipeAction.entries.forEach { option ->
            SheetOptionRow(
                title = stringResource(option.title),
                onClick = { onPick(option) },
                leading = { ActionOptionBadge(action = option) },
                trailing = {
                    if (option == selected) SheetIcon(R.drawable.podium_check, size = 18.dp)
                },
            )
        }
    }
}

// colored circle badge so each gesture option shows its pill color in the selector and sheet
@Composable
private fun ActionOptionBadge(action: SongSwipeAction) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(action.color.copy(alpha = 0.22f)),
    ) {
        Icon(
            painter = painterResource(action.icon),
            contentDescription = null,
            tint = action.color,
            modifier = Modifier.size(16.dp),
        )
    }
}

/**
 * The open player's own gestures. Out of the box only its top strip and its cover close it with a
 * swipe down, so a crooked swipe over the controls can't throw it away; this brings back closing
 * it from anywhere for those who'd rather not reach for the top of a tall phone (#121).
 */
@Composable
private fun PlayerGestureCard() {
    val (anywhere, setAnywhere) = rememberPreference(PlayerSwipeDownAnywhereKey, defaultValue = false)
    val (follows, setFollows) = rememberPreference(PlayerSwipeUpFollowsKey, defaultValue = true)
    LabCard(padding = CardPadding) {
        Text(
            stringResource(R.string.customise_player_gestures),
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            letterSpacing = (-0.02).em,
            color = LabColors.Primary,
        )
        Text(
            stringResource(R.string.customise_player_gestures_desc),
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = LabColors.Secondary,
            modifier = Modifier.padding(top = 2.dp),
        )
        Spacer(Modifier.height(14.dp))
        LabToggleRow(
            title = stringResource(R.string.customise_swipe_down_anywhere),
            subtitle = stringResource(R.string.customise_swipe_down_anywhere_desc),
            checked = anywhere,
            onCheckedChange = setAnywhere,
        )
        HorizontalDivider(color = SettingsAppearance.rule)
        LabToggleRow(
            title = stringResource(R.string.customise_swipe_up_follows),
            subtitle = stringResource(R.string.customise_swipe_up_follows_desc),
            checked = follows,
            onCheckedChange = setFollows,
        )
    }
}
