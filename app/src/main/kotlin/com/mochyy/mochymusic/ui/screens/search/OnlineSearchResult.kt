// OnlineSearchResult.kt

package com.mochyy.mochymusic.ui.screens.search

import com.mochyy.mochymusic.ui.component.headerTop
import com.mochyy.mochymusic.ui.component.TopFadeBlur
import com.mochyy.mochymusic.ui.component.HomeHeaderHeight
import com.mochyy.mochymusic.ui.component.rememberEdgeOpacity
import com.music.innertube.pages.SearchAudience
import com.music.innertube.pages.SearchSummary
import com.mochyy.mochymusic.ui.component.captureControlBackdrop
import com.mochyy.mochymusic.ui.component.rememberControlBackdrop
import com.mochyy.mochymusic.ui.component.releaseKindLabel
import com.mochyy.mochymusic.utils.displayArtwork

import com.mochyy.mochymusic.models.artistCreditText
import com.mochyy.mochymusic.ui.theme.OpusAccentForeground
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.component.opusCardShadow
import com.mochyy.mochymusic.ui.theme.rememberCoverThemeColor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import com.mochyy.mochymusic.ui.utils.stableStatusBars
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.Dp
import com.mochyy.mochymusic.ui.utils.isWideLayout
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import android.os.Build
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.music.innertube.YouTube
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_ALBUM
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_ARTIST
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_COMMUNITY_PLAYLIST
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_FEATURED_PLAYLIST
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_SONG
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_VIDEO
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.YTItem
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.PauseSearchHistoryKey
import com.mochyy.mochymusic.db.entities.SearchHistory
import com.mochyy.mochymusic.extensions.toMediaItem
import app.podium.opusAlbumPlaybackId
import app.podium.player.api.CollectionPlaybackId
import com.mochyy.mochymusic.ui.player.models.QueueState
import com.mochyy.mochymusic.ui.component.songTitleColor
import com.mochyy.mochymusic.models.toMediaMetadata
import com.mochyy.mochymusic.playback.queues.YouTubeQueue
import com.mochyy.mochymusic.playback.queues.YouTubeAlbumRadio
import com.mochyy.mochymusic.playback.queues.YouTubePlaylistQueue
import com.mochyy.mochymusic.ui.component.LocalMenuState
import com.mochyy.mochymusic.ui.component.RoundedHighlight
import com.mochyy.mochymusic.ui.component.SongSwipeBox
import com.mochyy.mochymusic.ui.component.librarySwipeAction
import com.mochyy.mochymusic.ui.component.queueSwipeAction
import com.mochyy.mochymusic.ui.menu.YouTubeAlbumMenu
import com.mochyy.mochymusic.ui.menu.YouTubeArtistMenu
import com.mochyy.mochymusic.ui.menu.YouTubePlaylistMenu
import com.mochyy.mochymusic.ui.menu.YouTubeSongMenu
import com.mochyy.mochymusic.ui.utils.resize
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.viewmodels.OnlineSearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.mochyy.mochymusic.ui.component.navigateToTab
import com.mochyy.mochymusic.ui.component.RemoteFocus

internal fun topResultQueue(item: YTItem): com.mochyy.mochymusic.playback.queues.Queue? = when (item) {
    is SongItem -> YouTubeQueue.radio(item.toMediaMetadata())
    is AlbumItem -> YouTubeAlbumRadio(item)
    is PlaylistItem -> YouTubePlaylistQueue(item.id, item.title)
    is ArtistItem -> null
}

internal fun topResultActive(item: YTItem, ids: Set<String>, queue: QueueState, ended: Boolean): Boolean {
    if (ended) return false
    if (item is SongItem) return item.id in ids
    val current = queue.items.getOrNull(queue.currentIndex) ?: return false
    if (current.isManual || current.isAutoplay) return false
    return when (item) {
        is AlbumItem -> queue.collectionId == opusAlbumPlaybackId(item.browseId)
        is PlaylistItem -> queue.collectionId == CollectionPlaybackId.of("online-playlist", item.id)
        else -> false
    }
}

internal fun repeatsTopHeading(hasCard: Boolean, hasPreviousSection: Boolean, label: Int): Boolean =
    hasCard && !hasPreviousSection && label == R.string.search_top_results

// Provider section titles can use the service language, independently of the OPUS locale.
@androidx.annotation.StringRes
internal fun resultSectionLabel(title: String, items: List<YTItem>): Int = when (title.trim().lowercase()) {
    "top result", "top results", "resultados principales" -> R.string.search_top_results
    "songs", "canciones" -> R.string.filter_songs
    "videos", "vídeos", "music videos" -> R.string.filter_videos
    "artists", "artistas" -> R.string.filter_artists
    "albums", "álbumes" -> R.string.filter_albums
    "community playlists", "listas de la comunidad" -> R.string.filter_community_playlists
    "featured playlists", "listas destacadas" -> R.string.filter_featured_playlists
    "playlists", "listas de reproducción" -> R.string.filter_playlists
    else -> when {
        items.all { it is ArtistItem } -> R.string.filter_artists
        items.all { it is AlbumItem } -> R.string.filter_albums
        items.all { it is PlaylistItem } -> R.string.filter_playlists
        items.all { it is SongItem && it.isVideoSong } -> R.string.filter_videos
        items.all { it is SongItem } -> R.string.filter_songs
        else -> R.string.search_top_results
    }
}

private val SearchCategories = listOf(
    R.string.search_category_all to null,
    R.string.search_category_music to FILTER_SONG,
    R.string.search_category_artist to FILTER_ARTIST,
    R.string.search_category_video to FILTER_VIDEO,
    R.string.search_category_album to FILTER_ALBUM,
    R.string.search_category_playlist to FILTER_COMMUNITY_PLAYLIST,
    R.string.search_category_featured to FILTER_FEATURED_PLAYLIST,
)

@Composable
fun OnlineSearchResult(
    navController: NavController,
    viewModel: OnlineSearchViewModel = hiltViewModel(),
    pureBlack: Boolean = false,
) {
    val database = LocalDatabase.current
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val pauseSearchHistory by rememberPreference(PauseSearchHistoryKey, defaultValue = false)

    val activeRecordingIds by playerConnection.activeRecordingIds.collectAsState()

    val searchFilter by viewModel.filter.collectAsState()
    val summary = viewModel.summaryPage
    val itemsPage by remember(searchFilter) {
        derivedStateOf { searchFilter?.value?.let { viewModel.viewStateMap[it] } }
    }

    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(viewModel.query, TextRange(viewModel.query.length)))
    }

    val listState = rememberLazyListState()
    val collapse = rememberCollapseProgress(listState)
    val progressProvider = remember(collapse) { { collapse.value } }

    val selectedIndex = remember(searchFilter) {
        SearchCategories.indexOfFirst { it.second?.value == searchFilter?.value }.coerceAtLeast(0)
    }

    LaunchedEffect(searchFilter) { listState.scrollToItem(0) }

    LaunchedEffect(listState, itemsPage) {
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= info.totalItemsCount - 4
        }.collect { nearEnd ->
            if (nearEnd && itemsPage?.continuation != null) viewModel.loadMore()
        }
    }

    BackHandler { navController.navigateUp() }

    val submit: (String) -> Unit = remember(navController, pauseSearchHistory) {
        { raw ->
            val text = raw.trim()
            if (text.isNotEmpty() && text != viewModel.query) {
                focusManager.clearFocus()
                navController.navigate(searchRoute(text)) {
                    popUpTo(searchRoute(viewModel.query)) {
                        inclusive = true
                    }
                }
                if (!pauseSearchHistory) {
                    coroutineScope.launch(Dispatchers.IO) {
                        database.query { insert(SearchHistory(query = text)) }
                    }
                }
            }
        }
    }

    val recentContext = androidx.compose.ui.platform.LocalContext.current
    val onItemClick: (YTItem) -> Unit = { item ->
        // kept for the search page's recent searches
        RecentSearches.add(recentContext, item)
        when (item) {
            is SongItem -> {
                if (item.id in activeRecordingIds) {
                    playerConnection.togglePlayPause()
                } else {
                    playerConnection.playQueue(YouTubeQueue.radio(item.toMediaMetadata()))
                }
            }

            is AlbumItem -> navController.navigate("album/${item.id}")
            is ArtistItem -> navController.navigate("artist/${item.id}")
            is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
        }
    }

    val onItemLongClick: (YTItem) -> Unit = { item ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        menuState.show {
            when (item) {
                is SongItem -> YouTubeSongMenu(item, navController, menuState::dismiss)
                is AlbumItem -> YouTubeAlbumMenu(item, navController, menuState::dismiss)
                is ArtistItem -> YouTubeArtistMenu(item, menuState::dismiss)
                is PlaylistItem -> YouTubePlaylistMenu(
                    playlist = item,
                    coroutineScope = coroutineScope,
                    onDismiss = menuState::dismiss,
                )
            }
        }
    }

    val bottomInset = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
    // on its side the field is in the pane at the left (SearchSidePane): only the kinds of result sit over the list
    val landscape = com.mochyy.mochymusic.ui.utils.isLandscapeLayout()
    val statusTop = WindowInsets.stableStatusBars.asPaddingValues().calculateTopPadding()

    val top = remember(summary, viewModel.query) {
        summary?.let { pickTopResult(it.summaries.flatMap { section -> section.items }, viewModel.query, it.audiences) }
    }

    val controlGlass = rememberControlBackdrop()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SearchColors.page(pureBlack))
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .captureControlBackdrop(controlGlass)
        ) {
            // wide screens show the results two to a row, so the rows aren't mostly empty space
            val columns = if (maxWidth >= 600.dp) 2 else 1
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = if (landscape) statusTop + HomeHeaderHeight else searchTopBarHeight(withTitle = true, extra = 46.dp),
                    bottom = bottomInset + 24.dp,
                ),
            ) {
                if (searchFilter == null) {

                    val page = summary
                    if (page == null) {
                        item(key = "loading") {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(220.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                SearchLoadingDots()
                            }
                        }
                    } else {
                        if (top != null) {
                            item(key = "top_header") {
                                SearchSectionHeader(title = stringResource(R.string.search_top_results), ruleAbove = false)
                            }
                            item(key = "top_card") {
                                val queue by playerConnection.queueSnapshot.collectAsState()
                                val playbackState by playerConnection.effectivePlaybackState.collectAsState()
                                val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
                                val active = topResultActive(top, activeRecordingIds, queue,
                                    playbackState == androidx.media3.common.Player.STATE_ENDED)
                                TopResultCard(
                                    item = top,
                                    isActive = active,
                                    isPlaying = active && isPlaying,
                                    onClick = { onItemClick(top) },
                                    onPlay = {
                                        RecentSearches.add(recentContext, top)
                                        if (topResultActive(top, playerConnection.activeRecordingIds.value,
                                                playerConnection.queueSnapshot.value,
                                                playerConnection.effectivePlaybackState.value == androidx.media3.common.Player.STATE_ENDED)
                                        ) {
                                            playerConnection.togglePlayPause()
                                        } else {
                                            topResultQueue(top)?.let { playerConnection.playQueue(it) }
                                        }
                                    },
                                    onLongClick = { onItemLongClick(top) },
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }

                        var renderedSection = false
                        page.summaries.forEachIndexed { index, section ->
                            val rows = summaryRows(section, top, page.audiences)
                            if (rows.isNotEmpty()) {
                                // a row's own rule already closes the previous section
                                val ruleAbove = !renderedSection && top == null
                                val label = resultSectionLabel(section.title, section.items)
                                val repeated = repeatsTopHeading(top != null, renderedSection, label)
                                renderedSection = true
                                if (!repeated) item(key = "summary_header_${index}_${section.title}") {
                                    SearchSectionHeader(
                                        title = stringResource(label),
                                        ruleAbove = ruleAbove,
                                    )
                                }
                                val chunked = rows.chunked(columns)
                                items(
                                    items = chunked,
                                    key = { chunk -> "c${columns}_summary_${index}_${chunk.first().id}" },
                                    contentType = { "resultRow" },
                                ) { rowItems ->
                                    ResultRowChunk(
                                        items = rowItems,
                                        columns = columns,
                                        activeRecordingIds = activeRecordingIds,
                                        onItemClick = onItemClick,
                                        onItemLongClick = onItemLongClick,
                                    )
                                }
                                item(key = "summary_gap_$index") {
                                    Spacer(modifier = Modifier.height(18.dp))
                                }
                            }
                        }
                    }
                } else {
                    val page = itemsPage
                    if (page == null) {
                        item(key = "filter_loading") {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(220.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                SearchLoadingDots()
                            }
                        }
                    } else if (page.items.isEmpty()) {
                        item(key = "filter_empty") {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(220.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.search_no_results),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                                    color = SearchColors.Secondary,
                                )
                            }
                        }
                    } else {
                        val chunked = page.items.chunked(columns)
                        items(
                            items = chunked,
                            key = { chunk -> "c${columns}_${chunk.first().id}" },
                            contentType = { "resultRow" },
                        ) { rowItems ->
                            ResultRowChunk(
                                items = rowItems,
                                columns = columns,
                                activeRecordingIds = activeRecordingIds,
                                onItemClick = onItemClick,
                                onItemLongClick = onItemLongClick,
                            )
                        }
                    }
                }
            }
        }

        if (landscape) {
            val edge = controlGlass?.topEdge
            if (edge != null) {
                TopFadeBlur(edge, SearchColors.page(pureBlack), Modifier.height(statusTop + HomeHeaderHeight),
                    opacity = rememberEdgeOpacity(listState))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (edge != null) Modifier else Modifier.background(
                        Brush.verticalGradient(
                            0f to SearchColors.page(pureBlack),
                            0.7f to SearchColors.page(pureBlack).copy(alpha = 0.9f),
                            1f to Color.Transparent,
                        )
                    ))
                    .padding(top = statusTop + headerTop(42.dp), bottom = 14.dp),
            ) {
                SearchCategoryRow(
                    categories = SearchCategories.map { stringResource(it.first) },
                    selectedIndex = selectedIndex,
                    segmented = true,
                    onSelect = { index -> viewModel.filter.value = SearchCategories[index].second },
                )
            }
        } else SearchGlassTopBar(
            edgeOpacity = rememberEdgeOpacity(listState),
            controlGlass = controlGlass,
            progressProvider = progressProvider,
            pureBlack = pureBlack,
            title = stringResource(R.string.search),
            trailingWidth = 88.dp,
            trailing = {
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    SearchAvatar(onClick = { navController.navigateToTab("settings") })
                    com.mochyy.mochymusic.ui.screens.HomeSettingsButton(
                        { navController.navigate(com.mochyy.mochymusic.ui.screens.settings.SettingsListRoute) },
                    )
                }
            },
            below = {
                SearchCategoryRow(
                    categories = SearchCategories.map { stringResource(it.first) },
                    selectedIndex = selectedIndex,
                    segmented = true,
                    onSelect = { index -> viewModel.filter.value = SearchCategories[index].second },
                )
            },
        ) {
            SearchField(
                fieldShape = SearchCardShape,
                value = query,
                onValueChange = { query = it },
                onSearch = submit,
                placeholder = stringResource(R.string.search_placeholder_tracks_albums),
                leading = {
                    Icon(
                        painter = painterResource(R.drawable.arrow_back),
                        contentDescription = null,
                        tint = SearchColors.Secondary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = RemoteFocus,
                            ) { navController.navigateUp() },
                    )
                },
            )
        }
    }
}

internal fun summaryRows(
    section: SearchSummary,
    top: YTItem?,
    audiences: Map<YTItem, SearchAudience>,
): List<YTItem> {
    val featured = section.topShelf || section.title.trim().lowercase() in
        setOf("top result", "top results", "resultados principales", "resultado principal")
    return section.items.filter { item ->
        item.id != top?.id && (!featured || (audiences[item]?.count ?: 0L) >= 100_000L)
    }
}

internal fun pickTopResult(items: List<YTItem>, query: String, audiences: Map<YTItem, SearchAudience>): YTItem? {
    val words = searchWords(query)
    if (words.isEmpty()) return items.firstOrNull()
    val typed = words.joinToString(" ")
    var best: YTItem? = null
    var bestScore = 0
    for (item in items) {
        val score = matchScore(item, words, typed)
        // Retain the provider order for missing metrics. Popularity cannot override a better match.
        val stronger = score > 0 && score == bestScore && best?.let(audiences::get)?.let { prior ->
            audiences[item]?.outranks(prior)
        } == true
        if (score > bestScore || stronger) {
            best = item
            bestScore = score
        }
    }
    return best ?: items.firstOrNull()
}

// how well an item's title and credits cover the typed words: all of them beats some, the exact title beats both, and a music video gives way to the song
private fun matchScore(item: YTItem, words: List<String>, typed: String): Int {
    val title = searchWords(item.title)
    val credits = when (item) {
        is SongItem -> item.artists.flatMap { searchWords(it.name) }
        is AlbumItem -> item.artists.orEmpty().flatMap { searchWords(it.name) }
        is PlaylistItem -> item.author?.name?.let(::searchWords).orEmpty()
        else -> emptyList()
    }
    val known = (title + credits).toHashSet()
    val found = words.count { it in known }
    if (found == 0) return 0
    var score = found * 100 / words.size
    if (title.joinToString(" ") == typed) score += 100 else if (found == words.size) score += 40
    if (item is SongItem && item.isVideoSong) score -= 5
    return score.coerceAtLeast(1)
}

// lowercase words without accents, so "Beyoncé" and "beyonce" match
private fun searchWords(text: String): List<String> =
    AccentMarks.replace(java.text.Normalizer.normalize(text.lowercase(), java.text.Normalizer.Form.NFD), "")
        .split(WordBreaks)
        .filter { it.isNotEmpty() }

private val AccentMarks = Regex("\\p{M}+")
private val WordBreaks = Regex("[^\\p{L}\\p{N}]+")

internal val TopResultCardRadius = 17.dp

@Composable
private fun TopResultCard(
    item: YTItem,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val kind = when (item) {
        is SongItem -> if (item.isVideoSong) stringResource(R.string.item_kind_video) else stringResource(R.string.item_kind_song)
        is AlbumItem -> stringResource(releaseKindLabel(item.releaseKind))
        is ArtistItem -> stringResource(R.string.item_kind_artist)
        is PlaylistItem -> stringResource(R.string.item_kind_playlist)
    }
    val detail = when (item) {
        is SongItem -> listOfNotNull(
            kind,
            item.artistCreditText().takeIf { it.isNotBlank() }?.let { stringResource(R.string.search_by_artist, it) },
            item.duration?.let { formatDuration(it) },
        ).joinToString("  •  ")

        is AlbumItem -> listOfNotNull(
            kind,
            item.artists?.joinToString { it.name }?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.search_by_artist, it) },
            item.year?.toString(),
        ).joinToString("  •  ")

        is ArtistItem -> kind
        is PlaylistItem -> listOfNotNull(kind, item.author?.name?.let { stringResource(R.string.search_by_artist, it) }, item.songCountText)
            .joinToString("  •  ")
    }

    val artwork = item.displayArtwork()
    val color by rememberCoverThemeColor(artwork)
    val tint = color ?: Color(0xFF653F52)
    val shape = RoundedCornerShape(TopResultCardRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SearchHorizontalPadding)
            .opusCardShadow(shape, radius = 6.dp, offset = 3.dp, opacity = 0.11f)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(tint, Color(0xFF251C24))))
            .border(1.dp, Color.White.copy(alpha = 0.19f), shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        if (artwork != null) {
            AsyncImage(
                model = artwork.resize(256, 256),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = 0.5f
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            renderEffect = com.mochyy.mochymusic.ui.component.BlurEffectCache.get(
                                70f,
                                android.graphics.Shader.TileMode.CLAMP
                            )
                        }
                    },
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = 0.16f),
                            0.55f to Color.Black.copy(alpha = 0.40f),
                            1f to Color.Black.copy(alpha = 0.55f),
                        )
                    )
            )
        }

        val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 360 ||
            androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f
        Row(
            modifier = Modifier.padding(if (narrow) 10.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchArtwork(
                url = artwork,
                songId = (item as? SongItem)?.id,
                size = if (narrow) 60.dp else 104.dp,
                circle = item is ArtistItem,
                corner = TopResultCardRadius,
                sharedElementKey = com.mochyy.mochymusic.ui.component.coverTransitionKey(item),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = songTitleColor(item is SongItem && isActive, Color.White),
                    maxLines = if (narrow) 3 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = Color.White.copy(alpha = 0.77f),
                    maxLines = if (narrow) 3 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (item !is ArtistItem) {
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onPlay),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(
                            if (isActive && isPlaying) R.drawable.podium_pause else R.drawable.podium_play
                        ),
                        contentDescription = stringResource(if (isActive && isPlaying) R.string.pause else R.string.play),
                        tint = Color.Black,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultRowChunk(
    items: List<YTItem>,
    columns: Int,
    activeRecordingIds: Set<String>,
    onItemClick: (YTItem) -> Unit,
    onItemLongClick: (YTItem) -> Unit,
) {
    if (columns > 1) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SearchHorizontalPadding - 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items.forEach { item ->
                ResultRow(
                    item = item,
                    isActive = item is SongItem && item.id in activeRecordingIds,
                    onClick = { onItemClick(item) },
                    onLongClick = { onItemLongClick(item) },
                    onMenu = { onItemLongClick(item) },
                    horizontalPadding = 8.dp,
                    modifier = Modifier.weight(1f),
                )
            }
            repeat(columns - items.size) {
                Spacer(Modifier.weight(1f))
            }
        }
    } else {
        val item = items.first()
        ResultRow(
            item = item,
            isActive = item is SongItem && item.id in activeRecordingIds,
            onClick = { onItemClick(item) },
            onLongClick = { onItemLongClick(item) },
            onMenu = { onItemLongClick(item) },
        )
    }
}

@Composable
private fun ResultRow(
    item: YTItem,
    isActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = SearchHorizontalPadding,
) {
    val artistLabel = stringResource(R.string.item_kind_artist)
    val playlistLabel = stringResource(R.string.item_kind_playlist)
    val subtitle = when (item) {
        is SongItem -> listOfNotNull(
            item.artistCreditText().takeIf { it.isNotBlank() },
        ).joinToString("  •  ")

        is AlbumItem -> listOfNotNull(
            stringResource(releaseKindLabel(item.releaseKind)),
            item.artists?.joinToString { it.name }?.takeIf { it.isNotBlank() },
        ).joinToString("  •  ")

        is ArtistItem -> artistLabel
        is PlaylistItem -> listOfNotNull(playlistLabel, item.author?.name).joinToString("  •  ")
    }

    val row: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    interactionSource = null,
                    indication = ResultRowHighlight,
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                .padding(horizontal = horizontalPadding, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchArtwork(
                url = item.displayArtwork(),
                songId = (item as? SongItem)?.id,
                size = 43.dp,
                circle = item is ArtistItem,
                sharedElementKey = com.mochyy.mochymusic.ui.component.coverTransitionKey(item),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                com.mochyy.mochymusic.ui.component.TitleWithMarks(
                    text = item.title,
                    songId = null,
                    explicit = item.explicit,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = songTitleColor(isActive, SearchColors.Primary),
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = SearchColors.Secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (item is SongItem) {
                item.duration?.let { seconds ->
                    Text(
                        text = formatDuration(seconds),
                        modifier = Modifier.padding(start = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = SearchColors.Primary,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            SearchOverflowDots(onClick = onMenu)
        }
    }

    Column(modifier = modifier) {
        // songs slide to queue or save to the library; Settings > Gesture sets which side does which
        if (item is SongItem) {
            SongSwipeBox(
                library = { librarySwipeAction(item) },
                queue = { queueSwipeAction { item.toMediaItem() } },
            ) {
                row()
            }
        } else {
            row()
        }
        SearchRule(horizontalPadding = horizontalPadding, song = item is SongItem)
    }
}

// pressing a result lights a pill from one side of the screen to the other
private val ResultRowHighlight = RoundedHighlight(cornerRadius = 100.dp, spillX = (-10).dp)

private fun formatDuration(seconds: Int): String {
    val minutes = seconds / 60
    val remainder = seconds % 60
    return "$minutes:${remainder.toString().padStart(2, '0')}"
}
