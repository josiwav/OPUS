// LibraryLocalTab.kt
//
// The Library's Local tab: everything that plays from this phone, songs downloaded for offline and
// audio files imported from storage. At the top, the ways to bring files in; under them the same
// cards as All, counting only what is local; at the bottom, Manage local.

package com.mochyy.mochymusic.ui.screens.library

import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.opusCardShadow
import com.mochyy.mochymusic.ui.screens.search.SearchColors
import com.mochyy.mochymusic.ui.screens.search.SearchHorizontalPadding
import com.mochyy.mochymusic.ui.theme.opusColor
import androidx.compose.ui.graphics.Color

internal fun LazyListScope.libraryLocalTab(
    data: ShelfTabData,
    hasStorageAccess: Boolean,
    onImport: () -> Unit,
    onScan: () -> Unit,
    onManage: () -> Unit,
    navController: NavController,
) {
    item(key = "local_import") {
        LocalImportCard(
            count = data.files.size,
            onClick = onImport,
            modifier = Modifier.padding(horizontal = SearchHorizontalPadding),
        )
    }

    // once Mochy may read the storage, the import card itself lists the phone's songs
    if (!hasStorageAccess) {
        item(key = "local_storage") {
            Text(
                text = stringResource(R.string.lib_local_or),
                color = SearchColors.Primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            )
            LocalCard(onClick = onScan, modifier = Modifier.padding(horizontal = SearchHorizontalPadding)) {
                LocalCardTitle(stringResource(R.string.lib_local_let_read))
            }
        }
    }

    // Nothing downloaded and nothing imported: every card below would be an empty shell linking to
    // an empty page, and the import card above already says what to do.
    if (data.songs.isNotEmpty()) {
        libraryShelfCards(data, navController, spaceAbove = 16.dp)
    }

    item(key = "local_manage") {
        Spacer(modifier = Modifier.height(12.dp))
        LocalCard(onClick = onManage, modifier = Modifier.padding(horizontal = SearchHorizontalPadding)) {
            LocalCardTitle(stringResource(R.string.lib_manage_local_pill))
        }
    }
}

/** Keeps the local-file count beside the entry point for the file picker. */
@Composable
private fun LocalImportCard(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    LocalCard(onClick = onClick, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 70.dp)) {
            Column(Modifier.weight(1f)) {
                LocalCardTitle(stringResource(R.string.lib_local_import_here))
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.lib_local_imported_from_local),
                    color = SearchColors.Secondary,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = count.toString(),
                color = SearchColors.Primary,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                modifier = Modifier.background(
                    opusColor(Color(0xFF2C2C30), Color(0xFFE7E7ED)),
                    RoundedCornerShape(12.dp),
                ).padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun LocalCard(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .opusCardShadow(shape)
            .clip(shape)
            .background(LibraryCardSurface)
            .border(1.dp, LibraryActionInk.copy(alpha = 0.35f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { content() }
            Spacer(Modifier.width(10.dp))
            Icon(painterResource(R.drawable.podium_chevron_right), null, Modifier.size(18.dp), tint = LibraryActionInk)
        }
    }
}

@Composable
private fun LocalCardTitle(text: String) {
    Text(
        text = text,
        color = SearchColors.Primary,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.3).sp,
        fontWeight = FontWeight.Bold,
    )
}
