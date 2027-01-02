// audio lab's quality page: streaming tiers per provider, download quality, and the orders songs play and download in

package com.mochyy.mochymusic.ui.screens.audiolab

import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.widthIn
import com.mochyy.mochymusic.ui.component.SettingsInk
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.constants.DirectStreamKey
import com.mochyy.mochymusic.utils.rememberMobileTransport
import com.mochyy.mochymusic.ui.component.ReadableAccent
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.theme.readableArtworkColor
import com.mochyy.mochymusic.ui.theme.opusColor
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import com.mochyy.mochymusic.constants.MeteredCeilingKey
import com.mochyy.mochymusic.constants.UnmeteredCeilingKey
import com.mochyy.mochymusic.module.applemusic.AppleMusicModule
import com.mochyy.mochymusic.playback.StreamCeiling
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.runtime.collectAsState
import com.mochyy.mochymusic.module.AccountState
import com.mochyy.mochymusic.module.ModuleFeature
import com.mochyy.mochymusic.module.monochrome.MonochromeModule
import com.mochyy.mochymusic.modules.SourceModules
import com.mochyy.mochymusic.viewmodels.ModulesViewModel
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.constants.AudioQuality
import com.mochyy.mochymusic.constants.AudioQualityKey
import com.mochyy.mochymusic.eq.audio.AudioTap
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.utils.rememberEnumPreference
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

private class QualityOption(
    val quality: AudioQuality,
    @StringRes val title: Int,
    @StringRes val description: Int,
    @StringRes val format: Int,
)

private val YouTubeOptions = listOf(
    QualityOption(AudioQuality.AUTO, R.string.aq_quality_auto, R.string.aq_desc_auto, R.string.aq_fmt_adaptive),
    QualityOption(AudioQuality.HIGH, R.string.aq_quality_high, R.string.aq_desc_high, R.string.aq_fmt_high),
    QualityOption(AudioQuality.MEDIUM, R.string.aq_quality_medium, R.string.aq_desc_medium, R.string.aq_fmt_medium),
    QualityOption(AudioQuality.LOW, R.string.aq_quality_low, R.string.aq_desc_low, R.string.aq_fmt_low),
)

@Composable
fun AudioQualityScreen(navController: NavController, modules: ModulesViewModel = hiltViewModel()) {
    val (stored, onQuality) = rememberEnumPreference(AudioQualityKey, defaultValue = AudioQuality.AUTO)
    val (downloadQuality, onDownloadQuality) = rememberEnumPreference(
        com.mochyy.mochymusic.constants.DownloadQualityKey,
        defaultValue = com.mochyy.mochymusic.constants.DownloadQuality.HIGH,
    )
    // the tiers Monochrome used to serve from here belong to its module now
    val quality = if (stored.usesMonochrome) AudioQuality.HIGH else stored
    val entries by modules.entries.collectAsState()
    val order by modules.order.collectAsState()
    val downloadOrder by modules.downloadOrder.collectAsState()
    val youTubeOn by modules.youTubeEnabled.collectAsState()
    val cellular = rememberMobileTransport()
    val ceiling = activeStreamCeiling(cellular)
    val statusSignIn = stringResource(R.string.aq_status_sign_in)
    val statusSignInAgain = stringResource(R.string.aq_status_sign_in_again)
    val statusOn = stringResource(R.string.aq_status_on)
    val statusOffTap = stringResource(R.string.aq_status_off_tap)
    val statusNotInstalled = stringResource(R.string.aq_status_not_installed)
    val moduleStatus = { entry: com.mochyy.mochymusic.modules.ModuleEntry ->
        when {
            entry.account is AccountState.SignedOut -> statusSignIn
            entry.account is AccountState.Expired -> statusSignInAgain
            entry.enabled -> statusOn
            else -> statusOffTap
        }
    }

    val usable = { id: String ->
        if (id == SourceModules.YouTubeId) youTubeOn
        else entries.any { it.module.info.id == id && it.enabled && it.account is AccountState.SignedIn }
    }
    // a module that's switched off isn't part of this page at all, only youtube and the modules that are on show up
    val shownModules = entries.filter { it.enabled && it.adds(ModuleFeature.AudioSource) }
    val shownOrder = order.filter { id -> id == SourceModules.YouTubeId || shownModules.any { it.id == id } }
    val shownDownloadOrder = downloadOrder.filter { id -> id == SourceModules.YouTubeId || shownModules.any { it.id == id } }
    // the first provider in the order that's on plays everything it has
    val first = order.firstOrNull { ceiling.permits(it) && usable(it) }
    AudioLabPage(
        redesigned = true,
        title = LabTitle(stringResource(R.string.aq_title_first), stringResource(R.string.aq_title_second), firstSize = 40.sp, secondSize = 64.sp),
        onBack = { navController.navigateUp() },
        pageTitle = stringResource(R.string.lab_audio_quality),
    ) {
        AudioSummary(
            label = stringResource(R.string.ceiling_preference),
            value = ceilingTitle(ceiling),
            description = stringResource(if (cellular) R.string.stream_mobile else R.string.stream_wifi) +
                " · " + (first?.let { modules.nameOf(it) } ?: stringResource(R.string.aq_nothing_on)),
            icon = R.drawable.podium_volume_up,
        )
        Spacer(Modifier.height(13.dp))
        LabSheetTitle(stringResource(R.string.ceiling_title))
        val (direct, setDirect) = rememberPreference(DirectStreamKey, false)
        LabGroup {
            LabToggleRow(title = stringResource(R.string.stream_direct), subtitle = stringResource(R.string.stream_direct_note),
                checked = direct, onCheckedChange = setDirect)
            HorizontalDivider(Modifier.padding(horizontal = 12.dp), color = SettingsAppearance.divider)
            NetworkQualityRows(order.filter(usable))
        }
        Text(stringResource(R.string.ceiling_help), fontSize = 13.sp,
            color = LabColors.Secondary, modifier = Modifier.padding(12.dp))

        LabSheetTitle(stringResource(R.string.aq_section_provider))
        LabGroup {
            ProviderCaption(
                logo = R.drawable.provider_youtube_music,
                name = "YouTube Music",
                status = when {
                    youTubeOn -> stringResource(R.string.aq_youtube_status_on)
                    order.none(usable) -> stringResource(R.string.aq_youtube_status_off_none)
                    else -> stringResource(R.string.aq_youtube_status_off)
                },
                on = youTubeOn,
            )
            YouTubeOptions.forEach { option ->
                HorizontalDivider(Modifier.padding(horizontal = 12.dp), color = SettingsAppearance.divider)
                QualityRow(stringResource(option.title), stringResource(option.description), selected = quality == option.quality, enabled = youTubeOn) { onQuality(option.quality) }
            }

            // each module's own qualities, under its name
            shownModules.forEach { entry ->
                val id = entry.module.info.id
                val active = entry.enabled && entry.account is AccountState.SignedIn
                Spacer(Modifier.height(6.dp))
                ProviderCaption(logo = providerLogo(id), name = entry.module.info.name, status = moduleStatus(entry), on = active)
                val qualityChoice = entry.module.choices.firstOrNull { it.id == "quality" }
                if (qualityChoice != null) {
                    val picked = entry.picks[qualityChoice.id]?.takeIf { p -> qualityChoice.options.any { it.id == p } }
                        ?: qualityChoice.options.first().id
                    qualityChoice.options.forEach { option ->
                        QualityRow(option.label, option.description, selected = picked == option.id, enabled = active) {
                            modules.setPick(id, qualityChoice.id, option.id)
                        }
                    }
                } else if (id == MonochromeModule.Id) {
                    QualityRow(stringResource(R.string.aq_quality_lossless), stringResource(R.string.aq_desc_monochrome_lossless), selected = true, enabled = active) {}
                }
                entry.module.choices.firstOrNull { it.id == "mix" && quickAudioChoice(it.id, it.options.map { o -> o.id }) }
                    ?.let { mix ->
                        AtmosChoice(entry.picks[mix.id], active) { modules.setPick(id, mix.id, it) }
                    }
                LabTextAction(stringResource(R.string.aq_module_settings, entry.module.info.name), R.drawable.podium_chevron_right) {
                    navController.navigate(com.mochyy.mochymusic.ui.screens.settings.modules.moduleRoute(id))
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        // what a download from youtube is saved as; the download order below picks where each download comes from
        Spacer(Modifier.height(24.dp))
        LabSheetTitle(stringResource(R.string.aq_section_download))
        LabGroup {
            com.mochyy.mochymusic.constants.DownloadQuality.entries.forEachIndexed { index, option ->
                if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 12.dp), color = SettingsAppearance.divider)
                val (titleRes, descRes) = when (option) {
                    com.mochyy.mochymusic.constants.DownloadQuality.HIGH -> R.string.aq_quality_high to R.string.aq_dl_desc_high
                    com.mochyy.mochymusic.constants.DownloadQuality.MEDIUM -> R.string.aq_quality_medium to R.string.aq_dl_desc_medium
                    com.mochyy.mochymusic.constants.DownloadQuality.LOW -> R.string.aq_quality_low to R.string.aq_dl_desc_low
                }
                QualityRow(stringResource(titleRes), stringResource(descRes), selected = downloadQuality == option, enabled = true) {
                    onDownloadQuality(option)
                }
            }
        }
        Footnote(stringResource(R.string.quality_download_footnote))

        Spacer(Modifier.height(24.dp))
        LabSheetTitle(stringResource(R.string.aq_section_provider))
        ProviderOrder(
            order = shownOrder,
            name = modules::nameOf,
            logo = ::providerLogo,
            usable = usable,
            status = { id ->
                if (id == SourceModules.YouTubeId) {
                    if (youTubeOn) statusOn else statusOffTap
                } else {
                    entries.firstOrNull { it.module.info.id == id }?.let(moduleStatus) ?: statusNotInstalled
                }
            },
            onTap = { id ->
                // youtube switches right here; a module's switch is on its own page, switching it off here would make it vanish under the finger
                if (id == SourceModules.YouTubeId) {
                    modules.setEnabled(id, !youTubeOn)
                } else {
                    navController.navigate(com.mochyy.mochymusic.ui.screens.settings.modules.moduleRoute(id))
                }
            },
            onReorder = modules::setVisibleOrder,
        )
        Footnote(stringResource(R.string.quality_provider_footnote))

        Spacer(Modifier.height(24.dp))
        LabSheetTitle(stringResource(R.string.quality_download_order))
        val youTubeForDownloads = stringResource(R.string.quality_download_order_youtube)
        ProviderOrder(
            order = shownDownloadOrder,
            name = modules::nameOf,
            logo = ::providerLogo,
            usable = { id -> id == SourceModules.YouTubeId || usable(id) },
            status = { id ->
                if (id == SourceModules.YouTubeId) {
                    youTubeForDownloads
                } else {
                    entries.firstOrNull { it.module.info.id == id }?.let(moduleStatus) ?: statusNotInstalled
                }
            },
            // youtube is always there for downloads, so only a module's row has somewhere to go
            onTap = { id ->
                if (id != SourceModules.YouTubeId) navController.navigate(com.mochyy.mochymusic.ui.screens.settings.modules.moduleRoute(id))
            },
            onReorder = modules::setVisibleDownloadOrder,
        )
        Footnote(stringResource(R.string.quality_download_order_footnote))
    }
}

@Composable
private fun Footnote(text: String) {
    Text(
        text,
        fontFamily = InterFontFamily, fontSize = 12.sp, lineHeight = 16.sp, color = LabColors.Secondary,
        modifier = Modifier.padding(top = 10.dp, start = 6.dp, end = 6.dp),
    )
}

internal fun providerLogo(id: String): Int? = when (id) {
    AppleMusicModule.Id -> R.drawable.provider_apple_music
    MonochromeModule.Id -> R.drawable.provider_monochrome
    SourceModules.YouTubeId -> R.drawable.provider_youtube_music
    else -> null
}

/** a provider's name over its qualities in the streaming group, dimmed while it's off */
@Composable
private fun ProviderCaption(logo: Int?, name: String, status: String, on: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.graphicsLayer { alpha = if (on) 1f else 0.45f }) { ProviderLogo(logo, size = 24, name = name) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(name, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = OpusForeground)
            Text(status, fontFamily = InterFontFamily, fontSize = 11.sp, lineHeight = 14.sp, color = LabColors.Secondary)
        }
    }
}

// a provider with no logo of its own (jiosaavn, a module from a link) shows its first letter instead of a blank tile
@Composable
internal fun ProviderLogo(logo: Int?, size: Int, name: String? = null) {
    Box(
        modifier = Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.26f).dp)).background(Color(0xFFD9D9D9)),
        contentAlignment = Alignment.Center,
    ) {
        if (logo != null) {
            androidx.compose.foundation.Image(
                painterResource(logo), null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.size(size.dp),
            )
        } else if (name != null) {
            Text(name.take(1).uppercase(), fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = (size * 0.44f).sp, color = Color.Black.copy(alpha = 0.7f))
        }
    }
}

@Composable
internal fun QualityRow(title: String, description: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val selectedBg = opusColor(Color(0xFF282D3C), Color(0xFFEEF2FE))
    val checkColor = opusColor(Color(0xFFAFCAFF), Color(0xFF2A62B5))
    val bg by animateColorAsState(if (selected) selectedBg else SettingsAppearance.card, tween(200), label = "row")
    val alpha by animateFloatAsState(if (enabled) 1f else 0.35f, tween(250), label = "enabled")
    val check by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "check")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { this.alpha = alpha }
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = OpusForeground)
            Text(
                description, fontFamily = InterFontFamily, fontSize = 11.sp, lineHeight = 14.sp,
                color = readableArtworkColor(LabColors.Secondary, OpusForeground, bg, 4.56f),
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier.size(22.dp).graphicsLayer { scaleX = check; scaleY = check; this.alpha = check },
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.podium_check), null, tint = checkColor, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
internal fun AtmosChoice(selected: String?, enabled: Boolean, select: (String) -> Unit) {
    var supported by remember { mutableStateOf<Boolean?>(null) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        supported = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            com.mochyy.mochymusic.modules.DeviceDecoders.supportsJoc
        }
    }
    val requested = selected == "atmos"
    QualityRow(stringResource(R.string.web_mix_stereo), stringResource(R.string.web_mix_stereo_detail),
        selected = !requested, enabled = enabled) { select("stereo") }
    QualityRow(stringResource(R.string.web_mix),
        stringResource(if (supported == false) R.string.fx_atmos_not_on_phone else R.string.web_mix_atmos_detail),
        selected = requested, enabled = enabled && supported == true) { select("atmos") }
}

private val ceilingLabels = linkedMapOf(
    StreamCeiling.LOSSLESS to R.string.web_quality_lossless,
    StreamCeiling.HIGH to R.string.aq_quality_high,
    StreamCeiling.MEDIUM to R.string.aq_quality_medium,
    StreamCeiling.LOW to R.string.aq_quality_low,
    StreamCeiling.OPUS to R.string.ps_ipod_classic,
)

@Composable
internal fun ceilingTitle(tier: StreamCeiling): String {
    val label = stringResource(ceilingLabels.getValue(tier))
    return if (tier == StreamCeiling.OPUS) "OPUS · $label" else label
}

@Composable
internal fun activeStreamCeiling(cellular: Boolean = rememberMobileTransport()): StreamCeiling {
    val (wifi) = rememberEnumPreference(UnmeteredCeilingKey, StreamCeiling.Default)
    val (mobile) = rememberEnumPreference(MeteredCeilingKey, StreamCeiling.Default)
    return StreamCeiling.ceilingFor(wifi, mobile, cellular)
}

@Composable
internal fun NetworkQualityRows(available: List<String>, compact: Boolean = false) {
    val (wifi, setWifi) = rememberEnumPreference(UnmeteredCeilingKey, StreamCeiling.Default)
    val (cellular, setCellular) = rememberEnumPreference(MeteredCeilingKey, StreamCeiling.Default)
    CeilingPicker(R.string.stream_wifi, wifi, setWifi, available, compact)
    if (compact) com.mochyy.mochymusic.ui.screens.settings.SettingsCategoryDivider()
    else HorizontalDivider(Modifier.padding(horizontal = 12.dp), color = SettingsAppearance.divider)
    CeilingPicker(R.string.stream_mobile, cellular, setCellular, available, compact)
}

@Composable
private fun ceilingDetail(option: StreamCeiling): String = when (option) {
    // Reference tiers, never a measurement of the current stream.
    StreamCeiling.LOW -> "YouTube Music · " + stringResource(R.string.aq_fmt_low)
    StreamCeiling.MEDIUM -> "YouTube Music · " + stringResource(R.string.aq_fmt_medium)
    StreamCeiling.HIGH -> "YouTube Music · " + stringResource(R.string.aq_fmt_high) +
        "\nApple Music · AAC 256 kbps\nJioSaavn · ≤320 kbps"
    StreamCeiling.LOSSLESS -> stringResource(R.string.web_quality_lossless_detail) +
        "\nCD · 44.1 kHz · 16 bit"
    StreamCeiling.OPUS -> stringResource(R.string.aq_fmt_adaptive) + " · " + stringResource(R.string.aq_section_provider)
}

@Composable
internal fun CeilingPicker(
    @StringRes network: Int,
    current: StreamCeiling,
    select: (StreamCeiling) -> Unit,
    available: List<String>,
    compact: Boolean = false,
) {
    var expanded by remember { mutableStateOf(false) }
    val title = stringResource(network)
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { expanded = true }
        .heightIn(min = 48.dp).padding(horizontal = if (compact) SettingsAppearance.rowInset else 12.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), color = OpusForeground, fontWeight = FontWeight.Medium)
            Text(ceilingTitle(current), color = LabColors.Secondary, fontSize = 13.sp)
        }
        if (current != StreamCeiling.OPUS && available.none(current::permits)) {
            Text(stringResource(R.string.ceiling_empty), color = OpusForeground, fontSize = 13.sp)
        }
    }
    if (expanded) Dialog(
        onDismissRequest = { expanded = false },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CeilingOptions(title, current, available, select) { expanded = false }
    }
}

@Composable
internal fun CeilingOptions(
    title: String, current: StreamCeiling, available: List<String>,
    select: (StreamCeiling) -> Unit, close: () -> Unit,
) {
    val labels = ceilingLabels
    Column(
        Modifier.padding(horizontal = 24.dp, vertical = 20.dp).widthIn(max = 390.dp)
            .fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(SettingsAppearance.page)
            .verticalScroll(rememberScrollState()).padding(18.dp),
    ) {
        Text(title, color = OpusForeground, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.ceiling_help), Modifier.padding(top = 6.dp, bottom = 16.dp),
            color = SettingsInk, fontSize = 13.sp, lineHeight = 18.sp)
        Column(Modifier.fillMaxWidth().clip(SettingsAppearance.groupShape)
            .background(SettingsAppearance.card).selectableGroup()) {
            labels.keys.forEach { option ->
                val enabled = option == StreamCeiling.OPUS || available.any(option::permits)
                val checked = option == current
                if (option != labels.keys.first()) HorizontalDivider(
                    Modifier.padding(horizontal = 14.dp), thickness = .5.dp, color = SettingsAppearance.rule)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 50.dp)
                        .selectable(checked, enabled, Role.RadioButton) {
                            select(option)
                            close()
                        }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(ceilingTitle(option),
                            fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                            color = if (enabled) OpusForeground else SettingsInk)
                        Text(ceilingDetail(option), color = SettingsInk, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                    RadioButton(
                        selected = checked, onClick = null, enabled = enabled,
                        colors = androidx.compose.material3.RadioButtonDefaults.colors(selectedColor = ReadableAccent),
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().clip(SettingsAppearance.groupShape).background(SettingsAppearance.card)
            .clickable(role = Role.Button) { close() }.heightIn(min = 48.dp).padding(10.dp),
            contentAlignment = Alignment.Center) {
            Text(stringResource(android.R.string.cancel), color = ReadableAccent, fontWeight = FontWeight.SemiBold)
        }
    }
}
