package com.mochyy.mochymusic.ui.screens.library

import com.mochyy.mochymusic.ui.component.ReadableAccent
import com.mochyy.mochymusic.ui.component.SettingsInk
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.ui.screens.setup.onboarding.Onb
import com.mochyy.mochymusic.ui.screens.setup.onboarding.OnbButton
import com.mochyy.mochymusic.ui.screens.setup.onboarding.OnbError
import com.mochyy.mochymusic.ui.screens.setup.onboarding.setupSky
import com.mochyy.mochymusic.ui.screens.setup.onboarding.OnbTitleTracking
import com.mochyy.mochymusic.ui.screens.setup.onboarding.PageBadge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.importer.PlaylistFileFormat
import com.mochyy.mochymusic.importer.account.AccountService
import com.mochyy.mochymusic.ui.component.opusCardShadow
import com.mochyy.mochymusic.ui.screens.setup.onboarding.ProviderSquircle
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import com.mochyy.mochymusic.ui.theme.opusColor

internal val LibraryImportSurface: Color
    @Composable get() = opusColor(Color(0xFF19191C), Color(0xFFF1F2F7))

@Composable
internal fun LibraryImportProviders(
    onPick: (AccountService) -> Unit,
    onBack: () -> Unit,
    onPasteLink: () -> Unit,
    setup: Boolean = false,
    error: String? = null,
    onFile: (PlaylistFileFormat) -> Unit,
) {
    val providers = listOf(
        AccountService.SPOTIFY to R.string.onb_provider_spotify_desc,
        AccountService.APPLE_MUSIC to R.string.onb_provider_apple_desc,
        AccountService.YOUTUBE_MUSIC to R.string.onb_provider_youtube_desc,
        AccountService.TIDAL to R.string.onb_provider_tidal_desc,
    )
    val surface = Modifier.fillMaxSize().setupSky()
    Box(if (setup) surface.statusBarsPadding() else surface, contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxSize().padding(horizontal = 20.dp)) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val columns = if (maxWidth < 320.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.2f) 1 else 2
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                        .padding(top = 28.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                        PageBadge(painterResource(R.drawable.podium_library), size = 52.dp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.onb_select_provider),
                        color = Onb.Title,
                        fontSize = 34.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = OnbTitleTracking,
                    )
                    Spacer(Modifier.height(6.dp))
                    if (setup) {
                        providers.chunked(columns).forEach { pair ->
                            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { (service, description) ->
                                    Column(
                                        modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 140.dp)
                                            .providerCard(setup) { onPick(service) }.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        ProviderSquircle(service, size = 42.dp)
                                        ImportProviderLabel(service.label, stringResource(description))
                                    }
                                }
                            }
                        }
                    } else {
                        Column(Modifier.fillMaxWidth().clip(SettingsAppearance.groupShape).background(SettingsAppearance.card)) {
                            providers.forEachIndexed { index, (service, description) ->
                                if (index > 0) Box(Modifier.fillMaxWidth().padding(start = 72.dp).height(.5.dp).background(SettingsAppearance.rule))
                                Row(
                                    Modifier.fillMaxWidth().clickable(role = Role.Button) { onPick(service) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ProviderSquircle(service, size = 42.dp)
                                    Column(Modifier.weight(1f)) {
                                        ImportProviderLabel(service.label, stringResource(description))
                                    }
                                }
                            }
                        }
                    }
                    if (error != null) Text(error, color = OnbError, fontSize = 13.sp)
                    if (setup) {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            HorizontalDivider(Modifier.weight(1f), color = LibraryCardBorder)
                            Text(stringResource(R.string.onb_or), color = SettingsInk, fontWeight = FontWeight.SemiBold)
                            HorizontalDivider(Modifier.weight(1f), color = LibraryCardBorder)
                        }
                    } else Text(
                        text = stringResource(R.string.module_items_add),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = OpusForeground,
                        modifier = Modifier.padding(start = 2.dp, top = 6.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().providerCard(setup, onPasteLink).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ImportBadge(painterResource(R.drawable.link), size = 32.dp)
                        Column(Modifier.weight(1f)) {
                            ImportProviderLabel(
                                stringResource(R.string.onb_import_from_link),
                                stringResource(R.string.onb_import_from_link_desc),
                            )
                        }
                        Icon(
                            painterResource(R.drawable.podium_chevron_right),
                            contentDescription = null,
                            tint = SettingsInk,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PlaylistFileFormat.entries.forEach { format ->
                            Row(
                                modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 50.dp).providerCard(setup) { onFile(format) }
                                    .padding(horizontal = 8.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(painterResource(R.drawable.playlist_add), null, tint = SettingsInk, modifier = Modifier.size(14.dp))
                                Text(
                                    text = stringResource(format.buttonText),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = OpusForeground,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = LibraryCardBorder)
            if (setup) {
                OnbButton(
                    stringResource(R.string.cd_back),
                    onClick = onBack,
                    modifier = Modifier.navigationBarsPadding().padding(vertical = 10.dp),
                )
            } else {
                val footerShape = RoundedCornerShape(50)
                Box(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 10.dp)
                        .clip(footerShape).background(Onb.ButtonSecondary)
                        .clickable(onClick = onBack).heightIn(min = 56.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.cd_back), color = OpusForeground, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun Modifier.providerCard(setup: Boolean, onClick: () -> Unit): Modifier {
    val shape = SettingsAppearance.groupShape
    // The light setup gradient ends in the same gray as the library cards.
    return clip(shape)
        .background(if (setup) opusColor(SettingsAppearance.card, Color.White) else SettingsAppearance.card)
        .then(if (setup) Modifier.border(.75.dp, SettingsAppearance.edge, shape) else Modifier)
        .clickable(role = Role.Button, onClick = onClick)
}

@Composable
private fun ImportBadge(icon: Painter, size: Dp) {
    Box(
        modifier = Modifier.size(size)
            .background(
                color = SettingsAppearance.field,
                shape = RoundedCornerShape(10.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            tint = ReadableAccent,
            modifier = Modifier.size(size * 0.53f),
        )
    }
}

@Composable
private fun ImportProviderLabel(title: String, description: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = OpusForeground)
    Text(description, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 18.sp), color = SettingsInk)
}
