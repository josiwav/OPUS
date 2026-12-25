// Each service opens its own settings page.

package com.mochyy.mochymusic.ui.screens.settings.integrations

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.scrobble.ScrobbleSite
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.ui.component.SubSettingsScaffold
import com.mochyy.mochymusic.ui.component.opusCardShadow
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.screens.settings.importsync.YouTubeSyncRoute
import com.mochyy.mochymusic.ui.screens.settings.integrations.backup.BackupRoute
import com.mochyy.mochymusic.ui.screens.settings.integrations.discord.DiscordRoute

const val IntegrationsRoute = "integrations_settings"

// the youtube music logo is a red disc, this fills its corners so it sits as a tile like the others
private val YouTubeMusicRed = Color(0xFFFF0000)

// backup has no brand of its own, so its white cloud sits on a plain blue tile
private val BackupBlue = Color(0xFF2F7CF6)

@Composable
fun IntegrationsScreen(navController: NavController) {
    SubSettingsScaffold(
        redesigned = true,
        backLabel = stringResource(R.string.profile_settings_title),
        title = stringResource(R.string.integrations),
        onBack = { navController.navigateUp() },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            IntegrationGroup(
                tint = opusColor(Color(0xFF28233A), Color(0xFFEFECFC)),
            ) {
                IntegrationRow(
                    name = "Discord",
                    description = stringResource(R.string.integration_discord_desc),
                    icon = R.drawable.integration_discord,
                    featured = true,
                    onClick = { navController.navigate(DiscordRoute) },
                )
            }
            IntegrationGroup {
                ScrobbleRow(ScrobbleSite.LASTFM, R.drawable.integration_lastfm, navController)
                IntegrationDivider()
                ScrobbleRow(ScrobbleSite.LIBREFM, R.drawable.integration_librefm, navController)
                IntegrationDivider()
                ScrobbleRow(ScrobbleSite.LISTENBRAINZ, R.drawable.integration_listenbrainz, navController)
            }
            IntegrationGroup {
                IntegrationRow(
                    name = stringResource(R.string.module_youtube_name),
                    description = stringResource(R.string.module_youtube_desc),
                    icon = R.drawable.provider_youtube_music,
                    iconBackground = YouTubeMusicRed,
                    onClick = { navController.navigate(YouTubeSyncRoute) },
                )
                IntegrationDivider()
                IntegrationRow(
                    name = stringResource(R.string.integration_backup_name),
                    description = stringResource(R.string.integration_backup_desc),
                    icon = R.drawable.backup,
                    iconBackground = BackupBlue,
                    iconPadding = 7.dp,
                    onClick = { navController.navigate(BackupRoute) },
                )
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun IntegrationGroup(
    tint: Color = SettingsAppearance.card,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth()
            .opusCardShadow(shape)
            .clip(shape)
            .background(Brush.linearGradient(listOf(tint, SettingsAppearance.card)))
            .border(1.dp, SettingsAppearance.edge, shape),
    ) { content() }
}

@Composable
private fun IntegrationDivider() {
    HorizontalDivider(Modifier.padding(start = 61.dp, end = 14.dp), color = SettingsAppearance.divider)
}

@Composable
private fun ScrobbleRow(site: ScrobbleSite, icon: Int, navController: NavController) {
    IntegrationRow(
        name = site.label,
        description = stringResource(R.string.integration_scrobbling_desc, site.label),
        icon = icon,
        onClick = { navController.navigate(scrobbleServiceRoute(site)) },
    )
}
