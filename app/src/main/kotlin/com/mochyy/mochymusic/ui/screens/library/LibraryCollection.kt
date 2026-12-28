// LibraryCollection.kt
//
// The page behind All Songs, Albums, Artists and Playlists: the title with how much is there and how
// long it runs, Play / shuffle / search, a list or grid switch, and the A-Z rail down the side. Everything the list needs (sorting thousands of
// titles into letters, Japanese and all) is worked out off the main thread.

package com.mochyy.mochymusic.ui.screens.library

import com.mochyy.mochymusic.utils.rememberArtistPortrait

import androidx.compose.ui.platform.LocalConfiguration
import java.text.Collator
import java.time.LocalDateTime
import java.util.Locale
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.component.detail.LocalCollectionText
import com.mochyy.mochymusic.ui.theme.OpusForeground
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.BoneColor
import com.mochyy.mochymusic.ui.component.HomeCardHighlight
import com.mochyy.mochymusic.ui.component.containerTransformSource
import com.mochyy.mochymusic.ui.component.detail.CollectionBackStyle
import com.mochyy.mochymusic.ui.component.detail.PlaylistDetailScaffold
import com.mochyy.mochymusic.ui.component.detail.PlaylistHeader
import com.mochyy.mochymusic.ui.component.detail.PlaylistTrackBones
import com.mochyy.mochymusic.ui.component.detail.PlaylistTrackRow
import com.mochyy.mochymusic.ui.component.detail.TrackShape
import com.mochyy.mochymusic.ui.component.detail.playlistCompactHeaderHeight
import com.mochyy.mochymusic.ui.screens.playlist.GeneratedGroupHeader
import com.mochyy.mochymusic.ui.screens.playlist.GeneratedNoResults
import com.mochyy.mochymusic.ui.component.detail.collectionSearchBar
import com.mochyy.mochymusic.ui.utils.resize
import com.mochyy.mochymusic.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** one entry on a library page, as both the list and the grid draw it */
@Immutable
data class CollectionEntry(
    val id: String,
    val title: String,
    val subtitle: String?,
    val thumbnailUrl: String?,
    // songs only: marks the row while it plays and when it's on the phone
    val songId: String? = null,
    // albums and playlists open growing out of their cover
    val sharedElementKey: String? = null,
)

internal sealed interface CollectionRow<out T> {
    val key: String

    class Letter(val section: IndexSection) : CollectionRow<Nothing> {
        override val key = "h_${section.key}"
    }

    class Single<T>(val item: T, val entry: CollectionEntry) : CollectionRow<T> {
        override val key = "i_${entry.id}"
    }

    class Featured<T>(val item: T, val entry: CollectionEntry) : CollectionRow<T> {
        override val key = "f_${entry.id}"
    }

    class Tiles<T>(override val key: String, val tiles: List<Pair<T, CollectionEntry>>) : CollectionRow<T>
}

// what the page shows, worked out off the main thread: rows in index order, the letters on the rail and where each starts
internal class CollectionLayout<T>(
    val rows: List<CollectionRow<T>>,
    val ordered: List<T>,
    val sections: List<IndexSection>,
    val firstRowOf: Map<String, Int>,
    val count: Int,
    val totalSeconds: Int,
    val coverUrl: String?,
)

internal fun <T> layoutOf(
    items: List<T>,
    toEntry: (T) -> CollectionEntry,
    query: String,
    gridColumns: Int?,
    addedAt: (T) -> LocalDateTime?,
    locale: Locale,
    featured: Boolean,
    topArtist: T?,
    secondsOf: ((T) -> Int)?,
): CollectionLayout<T> {
    val pairs = items.map { it to toEntry(it) }
    val q = query.trim()
    val visible = if (q.isEmpty()) {
        pairs
    } else {
        pairs.filter { (_, e) -> e.title.contains(q, ignoreCase = true) || e.subtitle?.contains(q, ignoreCase = true) == true }
    }
    val collator = Collator.getInstance(locale)
    val sections = if (gridColumns == null) indexSections(visible) { it.second.title }
        .map { (section, entries) -> section to entries.sortedWith { a, b ->
            collator.compare(a.second.title, b.second.title)
        } }
    else emptyList()
    val rows = ArrayList<CollectionRow<T>>(visible.size + sections.size)
    val firstRowOf = HashMap<String, Int>()
    val ordered = if (gridColumns != null) {
        visible.sortedWith(compareByDescending<Pair<T, CollectionEntry>> { addedAt(it.first) }.thenBy { it.second.id })
            .also { entries ->
                val leader = topArtist?.takeIf { q.isEmpty() }?.let { it to toEntry(it) }
                if (leader != null) rows += CollectionRow.Featured(leader.first, leader.second)
                if (featured) {
                    entries.firstOrNull()?.let { (item, entry) -> rows += CollectionRow.Featured(item, entry) }
                }
                entries.drop(if (featured) 1 else 0).filterNot { it.second.id == leader?.second?.id }.chunked(gridColumns).forEach { chunk ->
                    rows += CollectionRow.Tiles("t_${chunk.first().second.id}", chunk)
                }
            }
    } else {
        sections.flatMap { (section, entries) ->
            firstRowOf[section.key] = rows.size
            rows += CollectionRow.Letter(section)
            entries.forEach { (item, entry) -> rows += CollectionRow.Single(item, entry) }
            entries
        }
    }
    return CollectionLayout(
        rows = rows,
        ordered = ordered.map { it.first },
        sections = sections.map { it.first },
        firstRowOf = firstRowOf,
        count = items.size,
        totalSeconds = secondsOf?.let { seconds -> items.sumOf(seconds) } ?: 0,
        coverUrl = pairs.firstNotNullOfOrNull { it.second.thumbnailUrl?.takeIf(String::isNotEmpty) },
    )
}

/**
 * [onOpen] receives items in display order. [pageKey] remembers the layout for pages with a grid.
 */
@Composable
fun <T> LibraryCollectionPage(
    title: String,
    pageKey: String,
    items: List<T>,
    toEntry: (T) -> CollectionEntry,
    countText: @Composable (Int) -> String,
    searchPlaceholder: String,
    onOpen: (item: T, ordered: List<T>) -> Unit,
    onMenu: (T) -> Unit,
    navController: NavController,
    addedAt: (T) -> LocalDateTime?,
    topArtist: T? = null,
    initiallyGrid: Boolean = true,
    tileMenu: Boolean = false,
    headerActions: (@Composable () -> Unit)? = null,
    roundCovers: Boolean = false,
    secondsOf: ((T) -> Int)? = null,
    rowWrapper: @Composable (item: T, row: @Composable () -> Unit) -> Unit = { _, row -> row() },
) {
    val playerConnection = LocalPlayerConnection.current
    val idle = remember { MutableStateFlow(emptySet<String>()) }
    // states, read inside the rows and the header only, so a play or pause never recomposes the page
    val activeRecordings = (playerConnection?.activeRecordingIds ?: idle).collectAsState()
    val isPlaying = (playerConnection?.isEffectivelyPlaying ?: remember { MutableStateFlow(false) }).collectAsState()
    val (savedGrid, setGrid) = rememberPreference(booleanPreferencesKey("libraryGrid_$pageKey"), defaultValue = initiallyGrid)
    val design = when (pageKey) {
        "albums" -> LibraryCollectionDesign.Albums
        "artists" -> LibraryCollectionDesign.Artists
        else -> LibraryCollectionDesign.Playlists
    }
    val gridColumns = when {
        !savedGrid -> null
        design == LibraryCollectionDesign.Albums -> 1
        LocalConfiguration.current.screenWidthDp < 330 -> 2
        else -> 3
    }
    val locale = LocalConfiguration.current.locales[0] ?: Locale.ROOT
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    val listState = rememberLazyListState()
    val searchBar = collectionSearchBar(searching, query, { query = it }, {
        searching = false
        query = TextFieldValue()
    }, listState, searchPlaceholder)
    // a letter picked on the rail glides in just under the collapsed bar instead of hiding behind it
    val glide = rememberIndexGlide(listState, landing = indexLandingUnderBar())

    val layout by produceState<CollectionLayout<T>?>(null, items, query.text, gridColumns, locale, design, topArtist) {
        value = withContext(Dispatchers.Default) {
            layoutOf(items, toEntry, query.text, gridColumns, addedAt, locale, topArtist = topArtist, featured = design == LibraryCollectionDesign.Playlists, secondsOf = secondsOf)
        }
    }

    val shown = layout
    val stats = shown?.let {
        val count = countText(it.count)
        if (it.totalSeconds > 0) {
            stringResource(R.string.lib_stats_in_library_time, count, listeningTime(it.totalSeconds))
        } else {
            stringResource(R.string.lib_stats_in_library, count)
        }
    }.orEmpty()

    PlaylistDetailScaffold(
        sideBySide = false,
        headerBackStyle = CollectionBackStyle.Plain,
        sharedElementKey = null,
        coverUrl = null,
        headerArtworkUrl = shown?.coverUrl,
        indexBackdrop = libraryCollectionBackdrop(design, shown?.coverUrl),
        lazyListState = listState,
        onBackClick = { navController.navigateUp() },
        contentPadding = LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom)
            .union(WindowInsets.ime).asPaddingValues(),
        showCover = false,
        barTitle = title,
        topBarOverride = searchBar,
        roundCapsule = true,
        headerHeight = playlistCompactHeaderHeight(),
        topBarTrailingWidth = 108.dp,
        topBarTrailing = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                LibraryCollectionSearchButton(onClick = { searching = true })
                ViewSwitch(grid = savedGrid, onChange = setGrid, accent = libraryCollectionAccent(design))
            }
        },
        overlay = {
            if (shown != null && shown.sections.size > 1 && !searching) {
                LibraryIndexRail(
                    sections = shown.sections,
                    onSectionSelected = { key ->
                        // +1 for the header above the rows
                        shown.firstRowOf[key]?.let { row -> glide.glideTo(row + 1) }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        },
    ) {
        if (!searching) item(key = "collection_header", contentType = "header") {
            PlaylistHeader(
                title = title,
                creators = emptyList(),
                stats = stats,
                isPlaying = false,
                compact = true,
                aboveActions = headerActions,
            )
        }

        if (shown == null) {
            item(key = "loading", contentType = "loading") { PlaylistTrackBones() }
            return@PlaylistDetailScaffold
        }
        if (shown.rows.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                if (query.text.isNotBlank()) GeneratedNoResults(query.text) else LibraryEmptyState()
            }
        }

        itemsIndexed(
            items = shown.rows,
            key = { _, row -> row.key },
            contentType = { _, row ->
                when (row) {
                    is CollectionRow.Letter -> "letter"
                    is CollectionRow.Single -> "row"
                    is CollectionRow.Featured -> "feature"
                    is CollectionRow.Tiles -> "tiles"
                }
            },
        ) { index, row ->
            when (row) {
                is CollectionRow.Letter -> GeneratedGroupHeader(row.section.label)
                is CollectionRow.Single -> rowWrapper(row.item) {
                    val entry = row.entry
                    val active = entry.songId != null && entry.songId in activeRecordings.value
                    PlaylistTrackRow(
                        thumbnailUrl = if (roundCovers) rememberArtistPortrait(entry.id, entry.title, entry.thumbnailUrl) else entry.thumbnailUrl,
                        title = entry.title,
                        subtitle = entry.subtitle.orEmpty(),
                        isActive = active,
                        isPlaying = active && isPlaying.value,
                        onClick = { onOpen(row.item, shown.ordered) },
                        onLongClick = { onMenu(row.item) },
                        onMenuClick = { onMenu(row.item) },
                        coverShape = if (roundCovers) CircleShape else TrackShape,
                        coverModifier = entry.sharedElementKey?.let { Modifier.containerTransformSource(it, cornerRadius = 9.dp) } ?: Modifier,
                        songId = entry.songId,
                    )
                }
                is CollectionRow.Featured -> LibraryFeaturedCollection(
                    entry = row.entry,
                    design = design,
                    onOpen = { onOpen(row.item, shown.ordered) },
                    onMenu = { onMenu(row.item) },
                )
                is CollectionRow.Tiles -> if (design == LibraryCollectionDesign.Albums) {
                    val (item, entry) = row.tiles.single()
                    LibraryAlbumFeature(
                        entry = entry,
                        artOnStart = index % 2 == 0,
                        onOpen = { onOpen(item, shown.ordered) },
                        onMenu = { onMenu(item) },
                    )
                } else Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 16.dp),
                ) {
                    row.tiles.forEach { (item, entry) ->
                        CollectionTile(
                            entry = entry,
                            round = roundCovers,
                            onClick = { onOpen(item, shown.ordered) },
                            onLongClick = { onMenu(item) },
                            showMenuButton = tileMenu,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    // the last row's tiles stay the size of a full row's
                    repeat((gridColumns ?: row.tiles.size) - row.tiles.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        item(key = "bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(60.dp)) }
    }
}

/** "152h 42m" or "42m" */
@Composable
internal fun listeningTime(totalSeconds: Int): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    return if (hours > 0) {
        stringResource(R.string.lib_time_hours_minutes, hours, minutes)
    } else {
        stringResource(R.string.lib_time_minutes, minutes)
    }
}

// the grid and list switch at the end of the buttons, the one showing a step brighter
@Composable
private fun ViewSwitch(grid: Boolean, onChange: (Boolean) -> Unit, accent: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(OpusForeground.copy(alpha = 0.06f)).padding(3.dp),
    ) {
        ViewSwitchButton(R.drawable.grid_view, stringResource(R.string.lib_view_grid), selected = grid, accent = accent) { onChange(true) }
        ViewSwitchButton(R.drawable.list, stringResource(R.string.lib_view_list), selected = !grid, accent = accent) { onChange(false) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ViewSwitchButton(icon: Int, description: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 28.dp, height = 26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(accent.copy(alpha = if (selected) 0.16f else 0f))
            .combinedClickable(onClick = onClick),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            tint = OpusForeground.copy(alpha = if (selected) 1f else 0.55f),
            modifier = Modifier.size(15.dp),
        )
    }
}

// A square title card, with the options button when shown in the playlists grid.
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CollectionTile(
    entry: CollectionEntry,
    round: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    showMenuButton: Boolean = false,
) {
    val playback = com.mochyy.mochymusic.ui.component.rowPlayback(entry.songId, false, false)
    val shape = if (round) CircleShape else RoundedCornerShape(com.mochyy.mochymusic.constants.GridThumbnailCornerRadius)
    Column(
        horizontalAlignment = if (round) Alignment.CenterHorizontally else Alignment.Start,
        modifier = modifier.combinedClickable(
            interactionSource = null,
            indication = HomeCardHighlight,
            onClick = onClick,
            onLongClick = onLongClick,
        ),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .then(entry.sharedElementKey?.let { Modifier.containerTransformSource(it, cornerRadius = 14.dp) } ?: Modifier)
                .clip(shape)
                .background(BoneColor),
        ) {
            if (entry.thumbnailUrl == null && showMenuButton) {
                Icon(
                    painterResource(R.drawable.podium_playlist_play),
                    contentDescription = null,
                    tint = OpusSecondaryForeground,
                    modifier = Modifier.align(Alignment.Center).size(38.dp),
                )
            } else {
                AsyncImage(
                    model = entry.thumbnailUrl?.resize(if (showMenuButton) 480 else 300, if (showMenuButton) 480 else 300),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (entry.songId != null) {
                com.mochyy.mochymusic.ui.component.PlayingIndicatorBox(
                    modifier = Modifier.matchParentSize(), isActive = playback.active, playWhenReady = playback.playing,
                )
            }
            if (showMenuButton) {
                IconButton(onClick = onLongClick, modifier = Modifier.align(Alignment.TopEnd)) {
                    Box(
                        modifier = Modifier.size(32.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(R.drawable.podium_more),
                            contentDescription = stringResource(R.string.more_options),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = entry.title,
            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = com.mochyy.mochymusic.ui.component.songTitleColor(playback.active, LocalCollectionText.current?.primary ?: OpusForeground.copy(alpha = 0.94f)),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        entry.subtitle?.let {
            Text(
                text = it,
                style = TextStyle(fontSize = 11.sp),
                color = LocalCollectionText.current?.secondary ?: opusColor(Color.White.copy(alpha = 0.55f), OpusSecondaryForeground),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
