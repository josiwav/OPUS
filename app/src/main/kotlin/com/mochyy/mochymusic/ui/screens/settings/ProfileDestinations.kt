package com.mochyy.mochymusic.ui.screens.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import app.podium.LocalVintageLaunch
import app.podium.guide.GuideStore
import app.podium.guide.VintageStudioPreview
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.SubSettingsScaffold
import com.mochyy.mochymusic.ui.screens.settings.storage.TransferSection

internal const val VintageInformationRoute = "profile_vintage_information"
internal const val ProfileTransferRoute = "profile_transfer"

@Composable
internal fun ProfileTransferScreen(navController: NavController) {
    SubSettingsScaffold(stringResource(R.string.opus_profile_transfer), onBack = { navController.navigateUp() }) {
        TransferSection(showProfileExplanation = true)
    }
}

@Composable
internal fun VintageInformationScreen(navController: NavController) {
    val context = LocalContext.current
    val openVintage = LocalVintageLaunch.current
    var expanded by rememberSaveable { mutableStateOf<Int?>(R.string.opus_vintage_info_tutorial) }
    val sections = listOf(
        Triple(R.string.opus_vintage_info_tutorial, R.drawable.podium_settings, listOf(
            R.string.opus_guide_wheel_help, R.string.opus_guide_center_help,
        )),
        Triple(R.string.opus_vintage_info_player, R.drawable.podium_play, listOf(
            R.string.opus_guide_menu_help, R.string.opus_guide_play_help, R.string.opus_guide_shortcuts_help,
        )),
        Triple(R.string.opus_vintage_customization, R.drawable.podium_palette, listOf(R.string.opus_guide_design_help)),
        Triple(R.string.opus_vintage_info_space, R.drawable.podium_image, listOf(
            R.string.opus_guide_space_help, R.string.opus_vintage_sticker_controls,
        )),
        Triple(R.string.opus_vintage_info_devices, R.drawable.podium_audio_output, listOf(
            R.string.opus_guide_volume_help, R.string.opus_guide_display_help, R.string.opus_guide_modes_help,
        )),
    )

    SubSettingsScaffold(stringResource(R.string.opus_vintage_mode), onBack = { navController.navigateUp() }) {
        VintageStudioPreview(Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(18.dp)))
        Spacer(Modifier.height(18.dp))
        sections.forEach { (title, icon, paragraphs) ->
            OpenSettingsRow(
                onClick = { expanded = if (expanded == title) null else title },
                title = title,
                icon = icon,
            )
            if (expanded == title) {
                paragraphs.forEach { paragraph ->
                    val content = if (paragraph == R.string.opus_guide_modes_help) {
                        stringResource(paragraph, stringResource(R.string.opus_vintage_mode))
                    } else {
                        stringResource(paragraph)
                    }
                    Text(content, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                }
                if (title == R.string.opus_vintage_info_tutorial && openVintage != null) {
                    OpenSettingsRow(
                        onClick = {
                            GuideStore(context).startReplay()
                            openVintage()
                        },
                        title = R.string.opus_vintage_restart_tutorial,
                        icon = R.drawable.podium_retry,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
