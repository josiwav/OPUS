// CustomisationEffects.kt

package com.mochyy.mochymusic.ui.screens.gesture

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import com.mochyy.mochymusic.ui.component.ReadableAccent
import com.mochyy.mochymusic.ui.component.SettingsInk
import com.mochyy.mochymusic.ui.component.selectLens
import com.mochyy.mochymusic.ui.screens.audiolab.LabCard
import com.mochyy.mochymusic.ui.component.opusCardShadow
import com.mochyy.mochymusic.ui.component.MiniLens
import com.mochyy.mochymusic.ui.component.MiniLensKey
import com.mochyy.mochymusic.ui.component.PreviousLensKey
import android.os.Build
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.RadioButton
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.mochyy.mochymusic.ui.component.headerBlurSupported
import com.mochyy.mochymusic.ui.component.LocalGlassRecovery
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.edit
import com.mochyy.mochymusic.utils.dataStore
import kotlinx.coroutines.launch

import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.OpusBackground
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import com.mochyy.mochymusic.ui.theme.OpusForeground
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.AnimationSpeedKey
import androidx.compose.ui.res.stringResource
import com.mochyy.mochymusic.constants.DisableBlurKey
import com.mochyy.mochymusic.constants.ElementBlurKey
import com.mochyy.mochymusic.constants.EnableElementBlurAnimatorKey
import com.mochyy.mochymusic.constants.LyricsMotionStyle
import com.mochyy.mochymusic.constants.LyricsMotionStyleKey
import com.mochyy.mochymusic.constants.PlayerNavBarDefault
import com.mochyy.mochymusic.constants.PlayerNavBarKey
import com.mochyy.mochymusic.constants.PlayerStatusBarDefault
import com.mochyy.mochymusic.constants.PlayerStatusBarKey
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.ui.component.AppSwitch
import com.mochyy.mochymusic.ui.screens.audiolab.LabColors
import com.mochyy.mochymusic.ui.utils.AnimationSpeeds
import com.mochyy.mochymusic.ui.utils.animationSpeedLabel
import com.mochyy.mochymusic.utils.rememberEnumPreference
import com.mochyy.mochymusic.utils.rememberPreference
import kotlin.math.roundToInt

private val PillShape = RoundedCornerShape(14.dp)
private val PillTextStyleCache = com.mochyy.mochymusic.ui.theme.globalTextStyle(
    TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = (-0.02).em),
)
private val PillTextStyle: TextStyle get() = PillTextStyleCache.current()

@Composable
internal fun BlurSection(modifier: Modifier = Modifier) {
    val (disableBlur, onDisableBlur) = rememberPreference(DisableBlurKey, defaultValue = false)
    Column(
        modifier.fillMaxWidth().clip(CardShape)
            .background(LabColors.Card),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(end = 16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                CardTitle(title = stringResource(R.string.appearance_blur), canReset = disableBlur, onReset = { onDisableBlur(false) })
            }
            AppSwitch(!disableBlur, onCheckedChange = { onDisableBlur(!it) })
        }
        GlassExpansion(!disableBlur) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) { GlassControls(interactive = !disableBlur) }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            PreviewFrame(modifier = Modifier.height(106.dp), width = 114.dp, top = 6.dp) {
                BlurPreview(com.mochyy.mochymusic.ui.component.LocalLiquidMode.current)
            }
        }
    }
}

@Composable
private fun GlassExpansion(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(300), expandFrom = Alignment.Top) + fadeIn(tween(210)),
        exit = shrinkVertically(tween(260), shrinkTowards = Alignment.Top) + fadeOut(tween(160)),
    ) { content() }
}

@Composable
internal fun GlassControls(interactive: Boolean = true) {
    // BlurSection owns visibility. Keep the measured content stable during its exit:
    // turning off blur is not a loss of hardware support.
    val (edge, setEdge) = rememberPreference(com.mochyy.mochymusic.ui.component.LiquidEdgeKey, false)
    val (current) = rememberPreference(MiniLensKey, MiniLens.Frost.name)
    val (previous) = rememberPreference(PreviousLensKey, "")
    val mode = MiniLens.read(current)
    val liquidOn = mode != MiniLens.Frost
    val app = LocalContext.current.applicationContext as com.mochyy.mochymusic.App
    val store = app.dataStore
    val edgeAvailable = headerBlurSupported(Build.VERSION.SDK_INT, LocalView.current.isHardwareAccelerated, blurEnabled = true)
    val module = com.mochyy.mochymusic.ui.component.rememberChromeModuleGlass() != null
    val available = edgeAvailable && !module
    val selected = mode.effective(Build.VERSION.SDK_INT, LocalView.current.isHardwareAccelerated, blurEnabled = true, moduleGlass = module)
    fun applyLens(mode: MiniLens) {
        app.applicationScope.launch {
            store.edit { preferences -> preferences.selectLens(mode) }
        }
    }
    Column(Modifier.fillMaxWidth().clip(CardShape).background(LabColors.Row)) {
        GlassSwitchRow(
            title = stringResource(R.string.lens_title),
            checked = liquidOn,
            enabled = interactive && (available || liquidOn),
            onChange = { applyLens(mode.switched(it, previous)) },
        )
        GlassExpansion(liquidOn && available) {
            Column(Modifier.fillMaxWidth()) {
                GlassDivider()
                Column(Modifier.fillMaxWidth().padding(start = 12.dp).selectableGroup()) {
                    for (option in listOf(MiniLens.Soft, MiniLens.Deep)) {
                        val enabled = interactive && (option == MiniLens.Soft || Build.VERSION.SDK_INT >= 33)
                        val checked = selected == option
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                                enabled = enabled,
                                selected = checked,
                                role = Role.RadioButton,
                                onClick = { applyLens(option) },
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                checked, onClick = null, enabled = enabled, modifier = Modifier.size(48.dp),
                                colors = androidx.compose.material3.RadioButtonDefaults.colors(selectedColor = ReadableAccent),
                            )
                            Text(
                                stringResource(if (option == MiniLens.Soft) R.string.lens_soft else R.string.lens_deep),
                                color = if (enabled) OpusForeground else OpusSecondaryForeground,
                            )
                        }
                    }
                }
                if (Build.VERSION.SDK_INT < 33) {
                    Text(stringResource(R.string.lens_refraction_api), style = CaptionStyle, color = OpusSecondaryForeground)
                }
                GlassDivider()
                GlassSwitchRow(
                    title = stringResource(R.string.lens_edge),
                    checked = edge,
                    enabled = interactive,
                    onChange = setEdge,
                )
            }
        }
        val hint = when {
            LocalGlassRecovery.current -> R.string.lens_recovery
            !edgeAvailable -> R.string.lens_unavailable
            !available -> R.string.lens_module
            else -> null
        }
        if (hint != null) Text(stringResource(hint), style = CaptionStyle, color = SettingsInk, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))

    }
}

@Composable
private fun GlassDivider() {
    androidx.compose.material3.HorizontalDivider(Modifier.padding(horizontal = 14.dp),
        thickness = .5.dp, color = com.mochyy.mochymusic.ui.component.SettingsAppearance.rule)
}

@Composable
private fun GlassSwitchRow(title: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(start = 14.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            title, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold,
            color = if (enabled) OpusForeground else OpusSecondaryForeground,
        )
        // A single switch and accessible name for the entire row.
        AppSwitch(checked, onCheckedChange = onChange, enabled = enabled, modifier = Modifier.clearAndSetSemantics { })
    }
}

// blur on things themselves, apart from the glass: lyric lines, the cover zooming away, title morphs, menus, page wipes
@Composable
internal fun ElementBlurSection(modifier: Modifier = Modifier) {
    val (elementBlur, onElementBlur) = rememberPreference(ElementBlurKey, defaultValue = true)
    EffectCard(
        title = stringResource(R.string.customise_element_blur),
        checked = elementBlur,
        onCheckedChange = onElementBlur,
        preview = { ElementBlurPreview() },
        modifier = modifier,
    ) {
        Text(
            text = stringResource(R.string.customise_element_blur_desc),
            style = CaptionStyle,
            color = SettingsInk,
        )
    }
}

// every animation in the app: off stops them all, the speed sits on top of android's own animation scale
@Composable
internal fun AnimationSection(modifier: Modifier = Modifier) {
    val (enabled, onEnabled) = rememberPreference(EnableElementBlurAnimatorKey, defaultValue = true)
    val (speed, onSpeed) = rememberPreference(AnimationSpeedKey, defaultValue = 1f)
    val haptic = LocalHapticFeedback.current
    val stops = AnimationSpeeds
    val index = stops.indexOfFirst { it >= speed - 0.01f }.takeIf { it >= 0 } ?: stops.lastIndex

    Column(modifier.fillMaxWidth()) {
        EffectCard(
            title = stringResource(R.string.appearance_animation),
            checked = enabled,
            onCheckedChange = onEnabled,
            value = if (enabled) animationSpeedLabel(speed) else stringResource(R.string.customise_off),
            preview = { AnimationPreview() },
        ) {
            Text(
                text = stringResource(if (speed == 1f) R.string.customise_animation_follows else R.string.customise_animation_on_top),
                style = CaptionStyle,
                color = SettingsInk,
            )
        }
        Spacer(Modifier.height(8.dp))
        CustomiseSliderCard(
            title = stringResource(R.string.customise_animation_speed),
            valueText = animationSpeedLabel(speed),
            startLabel = stringResource(R.string.customise_slower),
            endLabel = stringResource(R.string.customise_faster),
            fraction = index / stops.lastIndex.toFloat(),
            onFractionChange = { f ->
                val next = stops[(f * stops.lastIndex).roundToInt()]
                if (next != speed) {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onSpeed(next)
                }
            },
            enabled = enabled,
        )
    }
}

// the four lyric styles to swipe through, each singing on its card as it really would, with the readings and the translation they're drawn with under them
@Composable
internal fun LyricsStyleSection(modifier: Modifier = Modifier) {
    val (style, onStyle) = rememberEnumPreference(LyricsMotionStyleKey, defaultValue = LyricsMotionStyle.MOTION)
    val names = LyricsMotionStyle.entries.associateWith { stringResource(lyricStyleNameRes(it)) }
    Column(modifier.fillMaxWidth()) {
        StylePagerSection(
            category = stringResource(R.string.customise_lyrics_animation),
            styles = LyricsMotionStyle.entries,
            selected = style,
            nameOf = { names.getValue(it) },
            onSelect = onStyle,
        ) { LyricsStylePreview(it) }
        Spacer(Modifier.height(8.dp))
        LyricsReadingToggles(Modifier.fillMaxWidth())
    }
}

// romanisation, the romanisation as the line itself and translation, what every style draws under and over its words, plus the lyrics floating over other apps
@Composable
private fun LyricsReadingToggles(modifier: Modifier = Modifier) {
    val languages = com.mochyy.mochymusic.ui.player.RomanizeLanguageKeys.map { rememberPreference(it, defaultValue = true) }
    val romanize = languages.any { it.value }
    val (asMain, onAsMain) = rememberPreference(com.mochyy.mochymusic.constants.LyricsRomanizeAsMainKey, defaultValue = false)
    val (translate, onTranslate) = rememberPreference(com.mochyy.mochymusic.constants.TranslateLyricsKey, defaultValue = false)
    val (floating, onFloating) = com.mochyy.mochymusic.floating.rememberFloatingLyricsSwitch()
    com.mochyy.mochymusic.ui.screens.audiolab.LabCard(padding = 20.dp, modifier = modifier) {
        com.mochyy.mochymusic.ui.screens.audiolab.LabToggleRow(
            title = stringResource(R.string.customise_lyrics_romanisation),
            subtitle = stringResource(R.string.customise_lyrics_romanisation_desc),
            checked = romanize,
            onCheckedChange = { on -> languages.forEach { it.value = on } },
        )
        com.mochyy.mochymusic.ui.screens.audiolab.LabToggleRow(
            title = stringResource(R.string.settings_romanize_as_main),
            subtitle = stringResource(R.string.settings_romanize_as_main_desc),
            checked = asMain,
            onCheckedChange = onAsMain,
            enabled = romanize,
        )
        com.mochyy.mochymusic.ui.screens.audiolab.LabToggleRow(
            title = stringResource(R.string.customise_lyrics_translation),
            subtitle = stringResource(R.string.customise_lyrics_translation_desc),
            checked = translate,
            onCheckedChange = { on ->
                onTranslate(on)
                // takes effect on the song playing now, not only from the next one
                if (on) com.mochyy.mochymusic.lyrics.LyricsTranslationHelper.triggerManualTranslation() else com.mochyy.mochymusic.lyrics.LyricsTranslationHelper.triggerClearTranslations()
            },
        )
        com.mochyy.mochymusic.ui.screens.audiolab.LabToggleRow(
            title = stringResource(R.string.settings_floating_lyrics),
            subtitle = stringResource(R.string.settings_floating_lyrics_desc),
            checked = floating,
            onCheckedChange = onFloating,
        )
    }
}

// a lyric style's name in the app's language
private fun lyricStyleNameRes(style: LyricsMotionStyle): Int = when (style) {
    LyricsMotionStyle.MOTION -> R.string.appearance_style_1
    LyricsMotionStyle.LEGACY -> R.string.appearance_style_2
    LyricsMotionStyle.BORING -> R.string.customise_style_boring
    LyricsMotionStyle.PLAIN -> R.string.customise_style_plain
}

// Both system bars share the same preview scale in the paired layout.
@Composable
internal fun SystemBarCard(top: Boolean) {
    val (shown, setShown) = if (top) rememberPreference(PlayerStatusBarKey, PlayerStatusBarDefault)
        else rememberPreference(PlayerNavBarKey, PlayerNavBarDefault)
    Column(Modifier.fillMaxWidth().clip(CardShape).background(LabColors.Card).padding(10.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(if (top) R.string.customise_top_bar else R.string.customise_bottom_bar),
                modifier = Modifier.weight(1f), style = CardLabelStyle, color = OpusForeground)
            AppSwitch(checked = shown, onCheckedChange = setShown)
        }
        PreviewFrame(modifier = Modifier.height(108.dp).align(Alignment.CenterHorizontally), top = 4.dp,
            floating = !top, playerPreview = true, parallel = true) {
            if (top) StatusBarPreview(shown) else NavBarPreview(shown)
        }
        Text(stringResource(if (top) R.string.customise_top_bar_desc else R.string.customise_bottom_bar_desc),
            Modifier.padding(top = 6.dp), style = CaptionStyle, color = SettingsInk)
    }
}

// the phone's status bar over the open player
@Composable
internal fun TopBarSection(modifier: Modifier = Modifier) {
    val (shown, onShown) = rememberPreference(PlayerStatusBarKey, defaultValue = PlayerStatusBarDefault)
    Column(modifier.fillMaxWidth()) {
        EffectCard(
            title = stringResource(R.string.customise_top_bar),
            checked = shown,
            onCheckedChange = onShown,
            playerPreview = true,
            preview = { StatusBarPreview(shown) },
        ) {
            Text(
                text = stringResource(R.string.customise_top_bar_desc),
                style = CaptionStyle,
                color = SettingsInk,
            )
        }
    }
}

// the phone's navigation bar under the open player
@Composable
internal fun BottomBarSection(modifier: Modifier = Modifier) {
    val (shown, onShown) = rememberPreference(PlayerNavBarKey, defaultValue = PlayerNavBarDefault)
    EffectCard(
        title = stringResource(R.string.customise_bottom_bar),
        checked = shown,
        onCheckedChange = onShown,
        floatingPreview = true,
        playerPreview = true,
        preview = { NavBarPreview(shown) },
        modifier = modifier,
    ) {
        Text(
            text = stringResource(R.string.customise_bottom_bar_desc),
            style = CaptionStyle,
            color = SettingsInk,
        )
    }
}

// a card with a switch in its corner, what it controls on the left and a live preview peeking up on the right
@Composable
private fun EffectCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    previewWidth: androidx.compose.ui.unit.Dp = PreviewWidth,
    floatingPreview: Boolean = false,
    playerPreview: Boolean = false,
    canReset: Boolean = false,
    onReset: (() -> Unit)? = null,
    preview: @Composable BoxScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth().clip(CardShape)
            .background(LabColors.Card)
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                CardTitle(title = title, canReset = canReset, onReset = onReset)
            }
            AppSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 100.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f).padding(start = CardTextInset, end = 8.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                content()
                if (value != null) BasicText(text = value, style = CardValueStyle)
            }
            PreviewFrame(
                modifier = Modifier.height(100.dp), width = previewWidth, top = 0.dp,
                floating = floatingPreview, playerPreview = playerPreview, content = preview,
            )
        }
    }
}

// a dark pill with a small label and a shrunken switch, for a setting inside a card
@Composable
private fun PillSwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, enabled: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(PillShape)
            .background(LabColors.Row)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
    ) {
        Text(title, style = PillTextStyle, color = OpusForeground, modifier = Modifier.weight(1f))
        Box(Modifier.size(width = 38.dp, height = 24.dp), contentAlignment = Alignment.Center) {
            AppSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                modifier = Modifier.requiredSize(52.dp, 32.dp).scale(0.72f),
            )
        }
    }
}

// a small two-way picker with a white pill sliding to the chosen side
@Composable
private fun MiniSegmented(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, enabled: Boolean) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(LabColors.Card)
            .padding(2.dp),
    ) {
        val segment = maxWidth / options.size
        val offset by animateDpAsState(segment * selectedIndex, spring(dampingRatio = 0.82f, stiffness = 520f), label = "miniSegment")
        Box(
            Modifier
                .offset(x = offset)
                .width(segment)
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .background(OpusForeground),
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { index, label ->
                val color by animateColorAsState(
                    if (index == selectedIndex) OpusBackground else OpusForeground,
                    tween(160),
                    label = "miniSegmentText",
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(remember { MutableInteractionSource() }, null, enabled = enabled) { onSelect(index) },
                ) {
                    Text(label, style = PillTextStyle, color = color)
                }
            }
        }
    }
}
