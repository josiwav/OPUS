package com.mochyy.mochymusic.ui.screens.library

import com.mochyy.mochymusic.ui.screens.setup.onboarding.ProviderListPage
import com.mochyy.mochymusic.ui.screens.setup.onboarding.OrDivider
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.importer.PlaylistFileFormat
import com.mochyy.mochymusic.importer.account.AccountService
import com.mochyy.mochymusic.ui.component.opusCardShadow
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
    onFile: (PlaylistFileFormat) -> Unit,
) {
    ProviderListPage(
        onPick = onPick, onBack = onBack, onPasteLink = onPasteLink,
        title = stringResource(R.string.onb_import_title),
        subtitle = stringResource(R.string.onb_import_music_subtitle),
        fileImports = {
            OrDivider()
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlaylistFileFormat.entries.forEach { format ->
                    Row(
                        modifier = Modifier.weight(1f).fillMaxHeight().providerCard { onFile(format) }
                            .padding(horizontal = 8.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(painterResource(R.drawable.playlist_add), null, tint = OpusSecondaryForeground, modifier = Modifier.size(14.dp))
                        Text(
                            text = stringResource(format.buttonText),
                            style = MaterialTheme.typography.labelLarge,
                            color = OpusForeground,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun Modifier.providerCard(onClick: () -> Unit): Modifier {
    val shape = RoundedCornerShape(14.dp)
    return opusCardShadow(shape, radius = 6.dp, offset = 3.dp)
        .clip(shape)
        .background(LibraryCardSurface)
        .border(0.75.dp, LibraryCardBorder, shape)
        .clickable(role = Role.Button, onClick = onClick)
}
