package com.mochyy.mochymusic.ui.screens.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.screens.settings.storage.TransferSection
import com.mochyy.mochymusic.ui.theme.OpusBackground
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.theme.OpusPanel
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import com.mochyy.mochymusic.ui.utils.stableStatusBars

internal const val VintageInformationRoute = "profile_vintage_information"
internal const val ProfileTransferRoute = "profile_transfer"

@Composable
private fun ProfileDestination(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val page = OpusBackground
    val bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
    Column(Modifier.fillMaxSize().background(page)) {
        Box(Modifier.fillMaxWidth().background(page)
            .windowInsetsPadding(WindowInsets.stableStatusBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top))
            .height(56.dp).padding(horizontal = 12.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                Icon(painterResource(R.drawable.podium_chevron_left), stringResource(R.string.back_button_desc), tint = OpusForeground)
            }
            Text(title, color = OpusForeground, style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 48.dp))
        }
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = bottom + 24.dp, top = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

@Composable
internal fun ProfileTransferScreen(navController: NavController) {
    ProfileDestination(stringResource(R.string.opus_profile_transfer), onBack = { navController.navigateUp() }) {
        Column(Modifier.widthIn(max = 460.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            TransferSection(showProfileExplanation = true)
        }
    }
}

private data class VintageInfo(@StringRes val title: Int, @DrawableRes val icon: Int, @StringRes val description: Int)

private val VintageSections = listOf(
    VintageInfo(R.string.opus_vintage_mode, R.drawable.podium_settings, R.string.opus_vintage_description),
    VintageInfo(R.string.opus_vintage_info_player, R.drawable.podium_play, R.string.opus_vintage_playback_description),
    VintageInfo(R.string.opus_vintage_customization, R.drawable.podium_palette, R.string.opus_vintage_appearance_description),
    VintageInfo(R.string.opus_vintage_info_space, R.drawable.podium_image, R.string.opus_vintage_space_description),
    VintageInfo(R.string.opus_vintage_info_devices, R.drawable.podium_audio_output, R.string.opus_vintage_devices_description),
)

@Composable
internal fun VintageInformationScreen(navController: NavController) {
    val context = LocalContext.current
    val menuCapture = "opus_vintage_menu.webp"
    val hasMenuCapture = remember(context) { runCatching { context.assets.open(menuCapture).use { true } }.getOrDefault(false) }
    var expanded by rememberSaveable { mutableStateOf<Int?>(null) }
    ProfileDestination(stringResource(R.string.opus_vintage_mode), onBack = { navController.navigateUp() }) {
        if (hasMenuCapture) {
            AsyncImage(model = "file:///android_asset/$menuCapture", contentDescription = stringResource(R.string.opus_vintage_mode),
                modifier = Modifier.widthIn(max = 152.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)))
            Spacer(Modifier.height(18.dp))
        }
        Column(Modifier.widthIn(max = 520.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VintageSections.forEach { section ->
                val open = expanded == section.title
                val shape = RoundedCornerShape(16.dp)
                val rotation by animateFloatAsState(if (open) 90f else 0f, tween(170), label = "VintageInfoArrow")
                Column(Modifier.fillMaxWidth().clip(shape).background(OpusPanel)
                    .border(1.dp, OpusForeground.copy(alpha = 0.08f), shape).animateContentSize(tween(190))) {
                    Row(Modifier.fillMaxWidth().clickable { expanded = if (open) null else section.title }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(painterResource(section.icon), null, Modifier.size(22.dp), tint = OpusForeground)
                        Text(stringResource(section.title), color = OpusForeground, style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Icon(painterResource(R.drawable.podium_chevron_right), null, Modifier.size(16.dp).rotate(rotation), tint = OpusSecondaryForeground)
                    }
                    if (open) Text(stringResource(section.description), color = OpusSecondaryForeground,
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp))
                }
            }
        }
    }
}
