// LibraryTabs.kt
//
// The All / Local / Cached / Imported switch at the top of the Library, and the small pieces the
// tabs share: the two-wide card grid, the caps section label and the "Manage" pill of a tab.

package com.mochyy.mochymusic.ui.screens.library

import com.mochyy.mochymusic.ui.theme.opusColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.screens.search.SearchColors
import com.mochyy.mochymusic.ui.screens.search.SearchHorizontalPadding
import com.mochyy.mochymusic.viewmodels.LibraryShelfKind
import com.mochyy.mochymusic.ui.component.RemoteFocus
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import com.mochyy.mochymusic.ui.component.opusCardShadow
import com.mochyy.mochymusic.ui.theme.InterFontFamily

/**
 * What the Library shows: everything, what plays from the phone, what the player has cached, or
 * what was imported. [shelf] is the slice of the library a tab is built from, if it is one.
 */
enum class LibraryTab(val labelRes: Int, val shelf: LibraryShelfKind? = null) {
    All(R.string.library_tab_all),
    Local(R.string.opus_source_local, LibraryShelfKind.Local),
    Cached(R.string.cached_playlist, LibraryShelfKind.Cached),
    History(R.string.history),
    Genres(R.string.library_tab_genres),
    Imported(R.string.library_tab_imported),
}

internal val LibraryActionInk: Color
    @Composable get() = opusColor(Color(0xFF9DC8FF), Color(0xFF2254AB))

internal val libraryFilters = listOf(LibraryTab.All, LibraryTab.Local, LibraryTab.History, LibraryTab.Genres)

@Composable
fun LibraryTabChips(
    selected: LibraryTab,
    onSelect: (LibraryTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    com.mochyy.mochymusic.ui.screens.search.SearchCategoryRow(
        categories = libraryFilters.map { stringResource(it.labelRes) },
        selectedIndex = libraryFilters.indexOf(selected),
        onSelect = { onSelect(libraryFilters[it]) },
        modifier = modifier,
        segmented = true,
    )
}

/** "ALL MUSIC", "PLAYLISTS": a small caps label over a group of cards. */
@Composable
fun LibraryCapsLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = SearchColors.Primary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(horizontal = SearchHorizontalPadding),
    )
}

/** The small centred pill at the bottom of a tab that opens its Manage sheet. */
@Composable
fun LibraryManagePill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxWidth().padding(horizontal = SearchHorizontalPadding)
            .clip(RoundedCornerShape(12.dp))
            .background(LibraryCardSurface)
            .border(1.dp, LibraryCardBorder, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 38.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(text, color = LibraryActionInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}

/** One card in a [LibraryCardGrid]. */
@Immutable
class LibraryCardEntry(
    val title: String,
    val count: Int,
    val covers: List<String?>,
    val onClick: () -> Unit,
    val roundCovers: Boolean = false,
    val icon: (@Composable () -> Unit)? = null,
)

/** Cards two to a row, the last one keeping its half width when it is alone. */
@Composable
fun LibraryCardGrid(entries: List<LibraryCardEntry>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = SearchHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { entry ->
                    LibraryCategoryCard(
                        title = entry.title,
                        count = entry.count,
                        covers = entry.covers,
                        onClick = entry.onClick,
                        icon = entry.icon,
                        roundCovers = entry.roundCovers,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Library shelves lead with songs and keep the three collection counters together. */
@Composable
internal fun LibraryShelfSummary(songs: LibraryCardEntry, collections: List<LibraryCardEntry>) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = SearchHorizontalPadding).height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LibraryCategoryCard(
            title = songs.title,
            count = songs.count,
            covers = songs.covers,
            onClick = songs.onClick,
            icon = songs.icon,
            featured = true,
            modifier = Modifier.weight(0.45f).fillMaxHeight(),
        )
        Column(
            modifier = Modifier.weight(0.55f).fillMaxHeight()
                .opusCardShadow(shape).clip(shape).background(LibraryCardSurface).border(0.5.dp, LibraryCardBorder, shape),
            verticalArrangement = Arrangement.Center,
        ) {
            collections.forEachIndexed { index, entry ->
                if (index > 0) {
                    HorizontalDivider(Modifier.padding(horizontal = 10.dp), color = SettingsAppearance.divider)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
                        .clickable(role = Role.Button, onClick = entry.onClick).padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    entry.icon?.let { icon ->
                        icon()
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = entry.title,
                        color = SearchColors.Primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(entry.count.toString(), color = SearchColors.Primary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
