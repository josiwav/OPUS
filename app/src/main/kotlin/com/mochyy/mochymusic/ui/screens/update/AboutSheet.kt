// OPUS product information, upstream attribution and license sheets

package com.mochyy.mochymusic.ui.screens.update

import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme
import androidx.compose.material3.MaterialTheme
import app.podium.ORIGINAL_PROJECT_URL
import com.mochyy.mochymusic.ui.theme.OpusForeground
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.border
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.BuildConfig
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.core.updater.OpusRepository
import com.mochyy.mochymusic.ui.component.PopupSheetState
import com.mochyy.mochymusic.ui.component.RemoteFocus
import com.mochyy.mochymusic.ui.component.pressBounce
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.ui.component.opusCardShadow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.mochyy.mochymusic.ui.component.sheetHandleRoom

@Immutable
private data class LicenseEntry(
    val tag: String,
    val title: String,
    val subtitle: String,
    val url: String,
    val assetPath: String? = null,
)

private const val OpusRepositoryUrl = "https://github.com/$OpusRepository"
private const val Gpl3Asset = "licenses/gpl-3.0.txt"
private const val Gpl2Asset = "licenses/gpl-2.0.txt"
private const val Lgpl21Asset = "licenses/lgpl-2.1.txt"
private const val Ofl11Asset = "licenses/ofl-1.1.txt"
private const val ThirdPartyNoticesAsset = "licenses/third_party_notices.txt"
private val LicenseParagraphSplit = Regex("\\r?\\n\\r?\\n")

private val Licenses =
    listOf(
        LicenseEntry(
            tag = "GPL-3.0 · Offline",
            title = "OPUS · GNU General Public License v3.0",
            subtitle = "Free and open source software, full license bundled offline",
            url = "$OpusRepositoryUrl/blob/main/LICENSE",
            assetPath = Gpl3Asset,
        ),
        LicenseEntry(
            tag = "Offline",
            title = "Third-party notices & source links",
            subtitle = "Bundled copyrights, MIT/ISC/BSD notices and upstream repos",
            url = "$OpusRepositoryUrl/blob/main/app/src/main/assets/licenses/third_party_notices.txt",
            assetPath = ThirdPartyNoticesAsset,
        ),
        LicenseEntry(
            tag = "GPL-3.0",
            title = "ViviMusic · GNU General Public License v3.0",
            subtitle = "by vivizzz007 · base project this app was forked from",
            url = "https://github.com/vivizzz007/vivi-music/blob/main/LICENSE",
            assetPath = Gpl3Asset,
        ),
        LicenseEntry(
            tag = "GPL-3.0",
            title = "Metrolist · GNU General Public License v3.0",
            subtitle = "by Mostafa Alagamy · base framework",
            url = "https://github.com/mostafaalagamy/Metrolist/blob/main/LICENSE",
            assetPath = Gpl3Asset,
        ),
        LicenseEntry(
            tag = "GPL-3.0",
            title = "SimpMusic · GNU General Public License v3.0",
            subtitle = "by maxrave-dev · lyrics provider integration",
            url = "https://github.com/maxrave-dev/SimpMusic/blob/dev/LICENSE",
            assetPath = Gpl3Asset,
        ),
        LicenseEntry(
            tag = "GPL-3.0",
            title = "ArchiveTune · GNU General Public License v3.0",
            subtitle = "by Rukamori · design and architectural inspiration",
            url = "https://github.com/rukamori/ArchiveTune/blob/main/LICENSE",
            assetPath = Gpl3Asset,
        ),
        LicenseEntry(
            tag = "GPL-3.0",
            title = "RiMusic · GNU General Public License v3.0",
            subtitle = "by fast4x · InnerTube API wrapper",
            url = "https://github.com/fast4x/RiMusic/blob/master/LICENSE",
            assetPath = Gpl3Asset,
        ),
        LicenseEntry(
            tag = "GPL-3.0+",
            title = "NewPipeExtractor · GNU General Public License v3.0",
            subtitle = "by TeamNewPipe · stream extraction library",
            url = "https://github.com/TeamNewPipe/NewPipeExtractor/blob/dev/LICENSE",
            assetPath = Gpl3Asset,
        ),
        LicenseEntry(
            tag = "GPL-3.0",
            title = "InnertubeX · GNU General Public License v3.0",
            subtitle = "by MetrolistGroup · YouTube stream extraction library",
            url = "https://github.com/MetrolistGroup/innertubex",
            assetPath = Gpl3Asset,
        ),
        LicenseEntry(
            tag = "GPL-3.0",
            title = "Jellyfin Media3 FFmpeg · GNU General Public License v3.0",
            subtitle = "by Jellyfin · prebuilt FFmpeg audio decoder and source scripts",
            url = "https://github.com/jellyfin/jellyfin-androidx-media",
            assetPath = Gpl3Asset,
        ),
        LicenseEntry(
            tag = "GPL-3.0",
            title = "JDSP4Linux · GNU General Public License v3.0",
            subtitle = "by Tim Schneeberger · the libjamesdsp Liveprog runs from",
            url = "https://github.com/Audio4Linux/JDSP4Linux/blob/master/LICENSE",
            assetPath = Gpl3Asset,
        ),
        LicenseEntry(
            tag = "GPL-2.0",
            title = "libjamesdsp · GNU General Public License v2.0",
            subtitle = "by James Fung · EEL2 extensions from JDSP4Linux subtree",
            url = "https://github.com/james34602/JamesDSPManager",
            assetPath = Gpl2Asset,
        ),
        LicenseEntry(
            tag = "zlib",
            title = "EEL2 · zlib-style license",
            subtitle = "by Cockos & Nullsoft · the script language Liveprog runs",
            url = "https://github.com/justinfrankel/WDL",
            assetPath = ThirdPartyNoticesAsset,
        ),
        LicenseEntry(
            tag = "MIT",
            title = "sndfilter · MIT License",
            subtitle = "by Sean Connelly · Progenitor 2 reverb",
            url = "https://github.com/voidqk/sndfilter/blob/master/LICENSE",
            assetPath = ThirdPartyNoticesAsset,
        ),
        LicenseEntry(
            tag = "MIT",
            title = "LRCLIB · MIT License",
            subtitle = "by tranxuanthang · synchronized lyrics database",
            url = "https://github.com/tranxuanthang/lrclib/blob/main/LICENSE",
        ),
        LicenseEntry(
            tag = "GPL-3.0",
            title = "Tryptify · GNU General Public License v3.0",
            subtitle = "by tryptz · mixer, FX chain, decay graph & USB DAC inspiration",
            url = "https://github.com/tryptz/Tryptify/blob/main/LICENSE",
            assetPath = Gpl3Asset,
        ),
        LicenseEntry(
            tag = "LGPL-2.1+",
            title = "libusb · GNU Lesser General Public License v2.1",
            subtitle = "by libusb · optional USB DAC transport (conveyed under GPL-3.0)",
            url = "https://github.com/libusb/libusb/blob/master/COPYING",
            assetPath = Lgpl21Asset,
        ),
        LicenseEntry(
            tag = "Unlicense / MIT / ISC",
            title = "yt-dlp/ejs, astring & meriyah",
            subtitle = "bundled YouTube JS challenge solver libraries",
            url = "https://github.com/yt-dlp/ejs",
            assetPath = ThirdPartyNoticesAsset,
        ),
        LicenseEntry(
            tag = "OFL-1.1",
            title = "Inter & BBH Bartle · SIL Open Font License 1.1",
            subtitle = "bundled app fonts by The Inter Project & Studio DRAMA",
            url = "https://openfontlicense.org",
            assetPath = Ofl11Asset,
        ),
        LicenseEntry(
            tag = "Attribution",
            title = "MIT KEMAR HRTF · MIT Media Laboratory",
            subtitle = "by Bill Gardner & Keith Martin · 3D Sims ear measurements",
            url = "https://sound.media.mit.edu/resources/KEMAR.html",
            assetPath = ThirdPartyNoticesAsset,
        ),
        LicenseEntry(
            tag = "MIT",
            title = "AutoEq · MIT License",
            subtitle = "by Jaakko Pasanen · headphone correction profiles",
            url = "https://github.com/jaakkopasanen/AutoEq/blob/master/LICENSE",
        ),
    )

//  this guy promote the app
fun PopupSheetState.showAboutSheet() {
    val popup = this
    showWithHandle(
        themedSurface = { SettingsAppearance.page },
        buttonBar = { SheetPrimaryButton(stringResource(R.string.done), popup::dismiss, blue = true) },
    ) {
        AboutSheetContent(popup)
    }
}

private fun PopupSheetState.showTermsSheet() {
    val popup = this
    show(buttonBar = { SheetPrimaryButton(stringResource(R.string.done), onClick = popup::dismiss) }) {
        Column(
            Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = sheetHandleRoom() + 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.terms_of_use_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                com.mochyy.mochymusic.ui.screens.setup.onboarding.styledTermsOfUse(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private fun PopupSheetState.showLicenseSheet() {
    val popup = this
    showWithHandle(
        themedSurface = { SettingsAppearance.page },
        buttonBar = { SheetPrimaryButton(stringResource(R.string.done), popup::dismiss, blue = true) },
    ) {
        LicenseSheetContent(popup = popup)
    }
}

private fun PopupSheetState.showLicenseTextSheet(
    tag: String,
    title: String,
    assetPath: String,
    url: String? = null,
) {
    val popup = this
    show(buttonBar = { SheetPrimaryButton(text = stringResource(R.string.done), onClick = popup::dismiss) }) {
        LicenseTextSheetContent(tag = tag, title = title, assetPath = assetPath, url = url)
    }
}

@Composable
private fun ColumnScope.AboutSheetContent(popup: PopupSheetState) {
    val context = LocalContext.current
    val installed = shortVersion(BuildConfig.VERSION_NAME)
    val scrollState = rememberScrollState()
    val ringScrollRangePx = with(LocalDensity.current) { 180.dp.toPx() }
    // the page starts under the sheet's handle now, so the ring and the first row sit that much lower
    val room = sheetHandleRoom()
    Box(Modifier.fillMaxWidth()) {
        // zero-size layout places the spinning ring behind the top icon without pushing the column down
        VersionRing(
            text = "${stringResource(R.string.app_name)} $installed",
            scrollProgress = { scrollState.value / ringScrollRangePx },
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .layout { measurable, constraints ->
                        val placeable =
                            measurable.measure(
                                constraints.copy(
                                    minWidth = 0,
                                    minHeight = 0,
                                    maxWidth = Constraints.Infinity,
                                    maxHeight = Constraints.Infinity,
                                ),
                            )
                        layout(0, 0) {
                            placeable.place(x = -placeable.width / 2, y = (room - 166.dp).roundToPx())
                        }
                    },
        )

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(top = room),
        ) {
            Spacer(Modifier.height(18.dp))
            val heroShape = RoundedCornerShape(21.dp)
            val dark = LocalOpusDarkTheme.current
            val highlight = opusColor(Color(0xFF4C4C50), Color(0xFFE6E6EA))
            val mid = opusColor(Color(0xFF1B1B1D), Color(0xFFE6E6EA))
            val rim = opusColor(Color(0xFF626265), Color.White)
            val insetShape = RoundedCornerShape(16.dp)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
                    .opusCardShadow(heroShape, radius = 9.dp, offset = 4.dp, opacity = 0.10f)
                    .clip(heroShape)
                    .background(Brush.linearGradient(listOf(highlight, mid, highlight, mid)))
                    .border(1.dp, rim, heroShape)
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val ribbons = listOf(
                            Path().apply {
                                moveTo(0f, 0f)
                                lineTo(w * 0.44f, 0f)
                                quadraticTo(w * 0.28f, h * 0.34f, 0f, h * 0.58f)
                                close()
                            },
                            Path().apply {
                                moveTo(w, h * 0.43f)
                                lineTo(w, h)
                                lineTo(w * 0.50f, h)
                                quadraticTo(w * 0.64f, h * 0.75f, w, h * 0.43f)
                                close()
                            },
                        )
                        val sheen = Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.17f), Color.Transparent, Color.White.copy(alpha = 0.10f)),
                            end = Offset(w, h),
                        )
                        onDrawBehind {
                            if (dark) ribbons.forEach { ribbon ->
                                drawPath(ribbon, sheen)
                                drawPath(ribbon, rim.copy(alpha = 0.4f), style = Stroke(1.dp.toPx()))
                            }
                        }
                    }
                    .padding(5.dp)
                    .border(1.dp, rim.copy(alpha = 0.68f), insetShape)
                    .padding(horizontal = 15.dp, vertical = 22.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(65.dp)
                            .opusCardShadow(RoundedCornerShape(15.dp), opacity = 0.14f)
                            .clip(RoundedCornerShape(15.dp))
                            .background(SettingsAppearance.card),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(
                            if (LocalOpusDarkTheme.current) R.drawable.opus_logo_vertical_light else R.drawable.opus_logo_vertical,
                        ),
                        contentDescription = stringResource(R.string.app_name),
                        tint = Color.Unspecified,
                        modifier = Modifier.size(47.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.about_app),
                    fontSize = 29.sp,
                    lineHeight = 33.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.4).sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.opus_version_brand, stringResource(R.string.app_name), installed),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    color = com.mochyy.mochymusic.ui.theme.OpusForeground.copy(alpha = 0.9f),
                )
                Spacer(Modifier.height(11.dp))
                Text(
                    text = stringResource(R.string.about_app_description),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    color = OpusSecondaryForeground,
                )
            }

            Spacer(Modifier.height(15.dp))
            SectionHeader(stringResource(R.string.about_actions))
            Spacer(Modifier.height(8.dp))
            AboutActionGroup {
                AboutPillRow(
                    text = stringResource(R.string.opus_about_github),
                    onClick = { context.openUrl(OpusRepositoryUrl) },
                )
                AboutActionDivider()
                AboutPillRow(
                    text = stringResource(R.string.terms_of_use_title),
                    onClick = { popup.showTermsSheet() },
                )
            }
            Spacer(Modifier.height(18.dp))
            SectionHeader(stringResource(R.string.opus_origin_credits))
            Spacer(Modifier.height(8.dp))
            AboutActionGroup {
                AboutPillRow(
                    text = "Mochy Music — realidkroo",
                    onClick = { context.openUrl("https://github.com/realidkroo/mochy-music") },
                )
                AboutActionDivider()
                AboutPillRow(
                    text = "PODIUM — GHOSTxASR",
                    onClick = { context.openUrl(ORIGINAL_PROJECT_URL) },
                )
            }
            Spacer(Modifier.height(18.dp))
            SectionHeader(stringResource(R.string.about_license))
            Spacer(Modifier.height(8.dp))
            val offlineGplTitle = stringResource(R.string.about_license_offline_title)
            val offlineGplEntry =
                LicenseEntry(
                    tag = "GPL-3.0",
                    title = offlineGplTitle,
                    subtitle = stringResource(R.string.about_license_offline_subtitle),
                    url = "$OpusRepositoryUrl/blob/main/LICENSE",
                    assetPath = Gpl3Asset,
                )
            AboutActionGroup {
                LicenseCard(
                    entry = offlineGplEntry,
                    grouped = true,
                    onClick = {
                        popup.showLicenseTextSheet(
                            tag = offlineGplEntry.tag,
                            title = offlineGplTitle,
                            assetPath = Gpl3Asset,
                            url = offlineGplEntry.url,
                        )
                    },
                )
                AboutActionDivider()
                AboutPillRow(
                    text = stringResource(R.string.about_more_license),
                    accent = opusColor(Color(0xFFAAC7FF), Color(0xFF1757C9)),
                    onClick = { popup.showLicenseSheet() },
                )
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ColumnScope.LicenseSheetContent(popup: PopupSheetState) {
    val context = LocalContext.current
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = sheetHandleRoom()),
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.about_license),
            fontSize = 36.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-1.4).sp,
        )
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Licenses.forEach { entry ->
                LicenseCard(
                    entry = entry,
                    onClick = {
                        val asset = entry.assetPath
                        if (asset != null) {
                            popup.showLicenseTextSheet(
                                tag = entry.tag,
                                title = entry.title,
                                assetPath = asset,
                                url = entry.url,
                            )
                        } else {
                            context.openUrl(entry.url)
                        }
                    },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

// reads a bundled license from assets off the main thread and splits paragraphs so long texts scroll smoothly
@Composable
private fun ColumnScope.LicenseTextSheetContent(
    tag: String,
    title: String,
    assetPath: String,
    url: String?,
) {
    val context = LocalContext.current
    var paragraphs by remember(assetPath) { mutableStateOf<List<String>?>(null) }
    var failed by remember(assetPath) { mutableStateOf(false) }

    LaunchedEffect(assetPath) {
        failed = false
        val loaded =
            withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open(assetPath).bufferedReader().use { it.readText() }
                        .trim()
                        .split(LicenseParagraphSplit)
                        .filter { it.isNotBlank() }
                }.getOrNull()
            }
        if (loaded != null) {
            paragraphs = loaded
        } else {
            failed = true
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
        contentPadding = PaddingValues(top = sheetHandleRoom(), bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tag,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp,
                    color = opusColor(Color.White.copy(alpha = 0.55f), OpusSecondaryForeground),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = title,
                    fontSize = 24.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                )
                if (!url.isNullOrBlank()) {
                    Spacer(Modifier.height(14.dp))
                    AboutPillRow(
                        text = stringResource(R.string.about_license_open_online),
                        onClick = { context.openUrl(url) },
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        val itemsList = paragraphs
        when {
            failed -> {
                item(key = "failed") {
                    Text(
                        text = stringResource(R.string.about_license_failed),
                        fontSize = 13.sp,
                        color = OpusForeground.copy(alpha = 0.65f),
                    )
                }
            }
            itemsList == null -> {
                item(key = "loading") {
                    Text(
                        text = stringResource(R.string.about_license_loading),
                        fontSize = 13.sp,
                        color = OpusForeground.copy(alpha = 0.65f),
                    )
                }
            }
            else -> {
                itemsIndexed(itemsList, key = { index, _ -> index }) { _, paragraph ->
                    Text(
                        text = paragraph,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = OpusForeground.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
        color = opusColor(Color.White.copy(alpha = 0.55f), OpusSecondaryForeground),
    )
}

@Composable
private fun AboutActionGroup(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    Column(
        Modifier.fillMaxWidth().opusCardShadow(shape, radius = 9.dp, offset = 4.dp, opacity = 0.10f)
            .clip(shape).background(SettingsAppearance.card).border(1.dp, SettingsAppearance.edge, shape),
        content = content,
    )
}

@Composable
private fun AboutActionDivider() {
    HorizontalDivider(Modifier.padding(start = 12.dp), color = SettingsAppearance.divider)
}

@Composable
private fun AboutPillRow(
    text: String,
    onClick: () -> Unit,
    accent: Color = OpusForeground,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.pressBounce(interaction, pressedScale = 0.97f)
            .fillMaxWidth().heightIn(min = 43.dp)
            .background(SettingsAppearance.card)
            .clickable(interactionSource = interaction, indication = RemoteFocus, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = accent,
            modifier = Modifier.weight(1f),
        )
        Icon(painterResource(R.drawable.podium_chevron_right), null, tint = OpusSecondaryForeground, modifier = Modifier.size(12.dp))
    }
}

@Composable
private fun LicenseCard(
    entry: LicenseEntry,
    grouped: Boolean = false,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)
    val surface = if (grouped) Modifier else Modifier
        .opusCardShadow(shape, radius = 9.dp, offset = 4.dp, opacity = 0.11f)
        .clip(shape).background(SettingsAppearance.card).border(1.dp, SettingsAppearance.edge, shape)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .pressBounce(interaction, pressedScale = 0.98f)
                .fillMaxWidth()
                .then(surface)
                .clickable(interactionSource = interaction, indication = RemoteFocus, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 13.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.tag,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                color = OpusSecondaryForeground,
                modifier = Modifier.background(SettingsAppearance.field, RoundedCornerShape(5.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = entry.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = entry.subtitle,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.2).sp,
                color = opusColor(Color.White.copy(alpha = 0.55f), OpusSecondaryForeground),
            )
        }
        Spacer(Modifier.width(12.dp))
        ArrowBadge()
    }
}

@Composable
private fun ArrowBadge() {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(opusColor(Color(0xFF222E45), Color(0xFFE7EFFE))),
    ) {
        Icon(
            painter = painterResource(R.drawable.arrow_forward),
            contentDescription = null,
            tint = opusColor(Color(0xFF9CC3FF), Color(0xFF2058B4)),
            modifier = Modifier.size(12.dp),
        )
    }
}
