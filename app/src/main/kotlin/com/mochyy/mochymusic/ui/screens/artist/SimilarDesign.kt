// SimilarDesign.kt
//
// The artist recommendations open with the profile photo and title, then group the artists,
// the playlists they're on, their songs, their newest records.

package com.mochyy.mochymusic.ui.screens.artist

import kotlinx.coroutines.launch

import com.mochyy.mochymusic.models.artistCreditText
import com.mochyy.mochymusic.db.matchesCollectionQuery
import com.mochyy.mochymusic.ui.component.detail.CircleAction
import com.mochyy.mochymusic.ui.component.detail.clipBehindSelection
import com.mochyy.mochymusic.ui.component.detail.collectionSearchBar
import com.mochyy.mochymusic.ui.component.detail.PlaylistTopBar
import com.mochyy.mochymusic.ui.component.glassRoot
import com.mochyy.mochymusic.ui.component.LocalLiquidMode
import com.mochyy.mochymusic.ui.component.MiniLens
import com.mochyy.mochymusic.ui.component.rememberPageGlass
import com.mochyy.mochymusic.ui.component.captureTopEdge
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import com.mochyy.mochymusic.ui.theme.DarkArtworkSystemBars
import com.mochyy.mochymusic.ui.theme.LocalArtworkForeground
import com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.theme.transitioningArtworkForeground
import androidx.compose.runtime.CompositionLocalProvider
import app.podium.rememberModernPalette
import app.podium.NowPlayingBackdrop
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.OpusDivider
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.ProfilePicUriKey
import com.mochyy.mochymusic.models.toMediaMetadata
import com.mochyy.mochymusic.playback.queues.YouTubeQueue
import com.mochyy.mochymusic.ui.component.BoneColor
import com.mochyy.mochymusic.ui.component.HomeCardHighlight
import com.mochyy.mochymusic.ui.component.HomeCardSpacing
import com.mochyy.mochymusic.ui.component.HomeCoverCard
import com.mochyy.mochymusic.ui.component.homeRowHeight
import com.mochyy.mochymusic.ui.component.HomeTrackRow
import com.mochyy.mochymusic.ui.component.LocalMenuState
import com.mochyy.mochymusic.ui.component.rememberCoverBlurAvailable
import com.mochyy.mochymusic.ui.component.smoothstep
import com.mochyy.mochymusic.ui.component.detail.FeaturedArtistUi
import com.mochyy.mochymusic.ui.component.detail.FeaturedArtistsRow
import com.mochyy.mochymusic.ui.component.detail.PlaylistInset
import com.mochyy.mochymusic.ui.component.detail.PlaylistSectionTitle
import com.mochyy.mochymusic.ui.component.detail.PlaylistTracking
import com.mochyy.mochymusic.ui.component.detail.PlaylistTrackBones
import com.mochyy.mochymusic.ui.component.detail.ReceiptCenterStyle
import com.mochyy.mochymusic.ui.component.detail.TrackSubtitleStyle
import com.mochyy.mochymusic.ui.component.detail.TrackTitleStyle
import com.mochyy.mochymusic.ui.component.containerTransformSource
import com.mochyy.mochymusic.ui.component.navigateToTab
import com.mochyy.mochymusic.ui.component.rememberRevealSeenState
import com.mochyy.mochymusic.ui.component.revealOnAppear
import com.mochyy.mochymusic.ui.menu.YouTubeAlbumMenu
import com.mochyy.mochymusic.ui.menu.YouTubeArtistMenu
import com.mochyy.mochymusic.ui.menu.YouTubePlaylistMenu
import com.mochyy.mochymusic.ui.menu.YouTubeSongMenu
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.ui.utils.SnapLayoutInfoProvider
import com.mochyy.mochymusic.ui.utils.resize
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.viewmodels.SimilarGroups
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.models.YTItem

private val SmallLineStyleCache = com.mochyy.mochymusic.ui.theme.subheadingTextStyle(
    TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 28.sp, letterSpacing = PlaylistTracking),
)
private val SmallLineStyle: TextStyle get() = SmallLineStyleCache.current()

private val BigLineStyleCache = com.mochyy.mochymusic.ui.theme.headingTextStyle(
    TextStyle(fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 46.sp, letterSpacing = (-0.07).em),
)
private val BigLineStyle: TextStyle get() = BigLineStyleCache.current()

private val TallCardShape = RoundedCornerShape(20.dp)

/**
 * the page both screens are. [groups] is null while the first answer is on its way, and
 * [deepLoading] holds bones where the songs and records will land.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SimilarPage(
    navController: NavController,
    bandImageUrl: String?,
    onBandImageError: (String) -> Unit,
    smallLine: String,
    bigLine: String,
    groups: SimilarGroups?,
    deepLoading: Boolean,
    artistsTitle: String,
    playlistsTitle: String = stringResource(R.string.supplemental_featured_playlist),
    songsTitle: String = stringResource(R.string.supplemental_featured_songs),
    albumsTitle: String = stringResource(R.string.supplemental_artist_new_releases),
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val activeRecordingIds by playerConnection.activeRecordingIds.collectAsState()
    val profilePic by rememberPreference(ProfilePicUriKey, defaultValue = "")

    val surface = MaterialTheme.colorScheme.background
    val hasArtwork = bandImageUrl != null
    val color = if (hasArtwork) rememberModernPalette(bandImageUrl).top else surface

    val bandHeight = (LocalConfiguration.current.screenHeightDp * 0.42f).dp
    val bandHeightPx = with(LocalDensity.current) { bandHeight.toPx().coerceAtLeast(1f) }
    val listState = rememberLazyListState()
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    val searchBar = collectionSearchBar(searching, query, { query = it }, {
        searching = false
        query = TextFieldValue()
    }, listState, stringResource(R.string.opus_search_collection))
    var searchBarHeight by remember { mutableIntStateOf(0) }
    val searchPadding = with(LocalDensity.current) { searchBarHeight.toDp() }
    val bottom = maxOf(LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding(),
        WindowInsets.ime.asPaddingValues().calculateBottomPadding())
    val visible = remember(groups, query.text) {
        val text = query.text.trim()
        if (text.isBlank()) groups else groups?.copy(
            artists = groups.artists.filter { it.title.contains(text, true) },
            playlists = groups.playlists.filter { it.title.contains(text, true) || it.author?.name?.contains(text, true) == true },
            songs = groups.songs.filter { matchesCollectionQuery(text, it.title, it.artists.asSequence().map { artist -> artist.name }, it.album?.name) },
            albums = groups.albums.filter { matchesCollectionQuery(text, it.title, it.artists.orEmpty().asSequence().map { artist -> artist.name }) },
        )
    }
    val liquid = LocalLiquidMode.current != MiniLens.Frost
    val glassState = rememberPageGlass()

    val revealSeen = rememberRevealSeenState()
    val scrollProgress = remember(listState, bandHeightPx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / bandHeightPx).coerceIn(0f, 1f)
        }
    }
    val fade = remember(scrollProgress) { derivedStateOf { smoothstep(0.18f, 1f, scrollProgress.value) } }
    val background = remember(color, surface, fade) { derivedStateOf { lerp(color, surface, fade.value) } }
    val ink by remember(hasArtwork, background) {
        derivedStateOf { if (hasArtwork) transitioningArtworkForeground(background.value) else null }
    }
    val keepLightSystemIcons by remember(hasArtwork, scrollProgress, background) {
        derivedStateOf { hasArtwork && (scrollProgress.value < 0.45f || ink == Color.White) }
    }
    DarkArtworkSystemBars(keepLightSystemIcons)
    val edgeBlur = rememberCoverBlurAvailable()
    val collapsed by remember(scrollProgress) { derivedStateOf { scrollProgress.value > 0.62f } }
    val morph = remember { Animatable(0f) }
    LaunchedEffect(collapsed) {
        morph.animateTo(
            targetValue = if (collapsed) 1f else 0f,
            animationSpec = spring(dampingRatio = if (collapsed) 0.62f else 0.9f, stiffness = 360f),
        )
    }

    fun open(item: YTItem) {
        when (item) {
            is SongItem -> if (item.id in activeRecordingIds) {
                playerConnection.togglePlayPause()
            } else {
                playerConnection.playQueue(YouTubeQueue(item.endpoint ?: WatchEndpoint(videoId = item.id), item.toMediaMetadata()))
            }
            is AlbumItem -> navController.navigate("album/${item.id}")
            is ArtistItem -> navController.navigate("artist/${item.id}")
            is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
        }
    }

    fun showMenu(item: YTItem) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        menuState.show {
            when (item) {
                is SongItem -> YouTubeSongMenu(song = item, navController = navController, onDismiss = menuState::dismiss)
                is AlbumItem -> YouTubeAlbumMenu(albumItem = item, navController = navController, onDismiss = menuState::dismiss)
                is ArtistItem -> YouTubeArtistMenu(artist = item, onDismiss = menuState::dismiss)
                is PlaylistItem -> YouTubePlaylistMenu(
                    playlist = item,
                    coroutineScope = coroutineScope,
                    onDismiss = menuState::dismiss,
                    onImportedPlaylist = { navController.navigate("local_playlist/$it") },
                )
            }
        }
    }

    CompositionLocalProvider(LocalArtworkForeground provides ink) {
    Box(Modifier.fillMaxSize().background(surface)) {
        Box(Modifier.fillMaxSize().glassRoot(glassState, isActive = { liquid || morph.value > 0.01f }).captureTopEdge(glassState)) {
        if (hasArtwork) {
            NowPlayingBackdrop(bandImageUrl, Modifier.matchParentSize().graphicsLayer { alpha = 1f - fade.value })
            ArtistBanner(
                photoUrl = bandImageUrl,
                onPhotoError = onBandImageError,
                stillUrl = null,
                motionUrl = null,
                playMotion = { false },
                edgeBlur = edgeBlur,
                height = bandHeight,
                scrollProgress = { scrollProgress.value },
                background = background,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val screenWidth = maxWidth
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(top = if (searching) searchPadding else 0.dp, bottom = bottom),
                    modifier = Modifier.fillMaxSize().clipBehindSelection(searching) { searchBarHeight },
                ) {
                    if (!searching) item(key = "band", contentType = "band") {
                        SimilarTitleBand(
                            smallLine = smallLine,
                            bigLine = bigLine,
                            height = bandHeight,
                        )
                    }
                    if (!searching) item(key = "start_of_line") {
                        StartOfTheLine(modifier = Modifier.padding(top = 6.dp))
                    }

                    if (visible == null) {
                        item(key = "loading") {
                            Column(modifier = Modifier.padding(top = 20.dp)) { PlaylistTrackBones(rows = 6) }
                        }
                        return@LazyColumn
                    }

                    if (visible.artists.isNotEmpty()) {
                        item(key = "artists") {
                            FeaturedArtistsRow(
                                artists = visible.artists.map {
                                    FeaturedArtistUi(id = it.id, name = it.title, thumbnailUrl = it.thumbnail?.resize(300, 300))
                                },
                                onArtistClick = { artist -> navController.navigate("artist/${artist.id}") },
                                title = artistsTitle,
                                showChevron = false,
                                modifier = Modifier
                                    .padding(top = 22.dp)
                                    .revealOnAppear(key = "artists", seenState = revealSeen),
                            )
                        }
                    }

                    if (visible.playlists.isNotEmpty()) {
                        item(key = "playlists_title") {
                            PlaylistSectionTitle(
                                title = playlistsTitle,
                                showChevron = false,
                                modifier = Modifier.padding(top = 30.dp, bottom = 9.dp),
                            )
                        }
                        item(key = "playlists") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = PlaylistInset),
                                horizontalArrangement = Arrangement.spacedBy(HomeCardSpacing),
                                modifier = Modifier.revealOnAppear(key = "playlists", seenState = revealSeen),
                            ) {
                                items(visible.playlists, key = { it.id }) { playlist ->
                                    TallPlaylistCard(
                                        playlist = playlist,
                                        onClick = { open(playlist) },
                                        onLongClick = { showMenu(playlist) },
                                    )
                                }
                            }
                        }
                    }

                    if (visible.songs.isNotEmpty() || deepLoading) {
                        item(key = "songs_title") {
                            PlaylistSectionTitle(
                                title = songsTitle,
                                showChevron = false,
                                modifier = Modifier.padding(top = 30.dp, bottom = 8.dp),
                            )
                        }
                        item(key = "songs") {
                            if (visible.songs.isEmpty()) {
                                PlaylistTrackBones(rows = 3)
                            } else {
                                PagedSongGrid(
                                    songs = visible.songs,
                                    screenWidth = screenWidth,
                                    activeIds = activeRecordingIds,
                                    isPlaying = isPlaying,
                                    onClick = ::open,
                                    onMenu = ::showMenu,
                                    modifier = Modifier.revealOnAppear(key = "songs", seenState = revealSeen),
                                )
                            }
                        }
                    }

                    if (visible.albums.isNotEmpty()) {
                        item(key = "albums_title") {
                            PlaylistSectionTitle(
                                title = albumsTitle,
                                showChevron = false,
                                modifier = Modifier.padding(top = 30.dp, bottom = 8.dp),
                            )
                        }
                        item(key = "albums") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = PlaylistInset),
                                horizontalArrangement = Arrangement.spacedBy(HomeCardSpacing),
                                modifier = Modifier.revealOnAppear(key = "albums", seenState = revealSeen),
                            ) {
                                items(visible.albums, key = { it.id }) { album ->
                                    val active = album.id == mediaMetadata?.album?.id
                                    HomeCoverCard(
                                        title = album.title,
                                        subtitle = listOfNotNull(
                                            album.artists?.joinToString { it.name }?.ifBlank { null },
                                            album.year?.toString(),
                                        ).joinToString(" · ").ifBlank { null },
                                        thumbnailUrl = album.thumbnail,
                                        sharedElementKey = "album-${album.id}",
                                        isActive = active,
                                        isPlaying = active && isPlaying,
                                        modifier = Modifier.combinedClickable(
                                            interactionSource = null,
                                            indication = HomeCardHighlight,
                                            onClick = { open(album) },
                                            onLongClick = { showMenu(album) },
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    if (!deepLoading && visible.artists.isEmpty() && visible.playlists.isEmpty() &&
                        visible.songs.isEmpty() && visible.albums.isEmpty()
                    ) {
                        item(key = "empty") {
                            Text(
                                text = stringResource(R.string.supplemental_nothing_here),
                                style = TrackSubtitleStyle.copy(fontSize = 13.sp),
                                color = OpusSecondaryForeground,
                                modifier = Modifier.padding(horizontal = PlaylistInset, vertical = 28.dp),
                            )
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(Modifier.height(50.dp))
                    }
                }
            }
        }

        }
        if (searchBar != null) {
            Box(Modifier.fillMaxWidth().onSizeChanged { searchBarHeight = it.height }) { searchBar() }
        } else {
            PlaylistTopBar(
                glassState = glassState, morph = { morph.value }, coverUrl = bandImageUrl, cover = null,
                background = background, onBackClick = { navController.navigateUp() }, onMoreClick = null,
                onMiniCoverClick = { coroutineScope.launch { listState.animateScrollToItem(0) } },
                title = bigLine, artworkBehindBar = hasArtwork, pageSurface = surface,
                artworkFade = { fade.value }, trailingWidth = 132.dp,
                trailing = {
                    CircleAction(R.drawable.podium_search, stringResource(R.string.opus_search_collection), onClick = { searching = true })
                    com.mochyy.mochymusic.ui.screens.HomeProfileButton(profilePic.ifBlank { null }) { navController.navigateToTab("settings") }
                    com.mochyy.mochymusic.ui.screens.HomeSettingsButton(onClick = { navController.navigate(com.mochyy.mochymusic.ui.screens.settings.SettingsListRoute) })
                },
            )
        }
    }
    }
}

@Composable
private fun SimilarTitleBand(
    smallLine: String,
    bigLine: String,
    height: Dp,
) {
    Box(Modifier.fillMaxWidth().height(height)) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = PlaylistInset - 3.dp, end = PlaylistInset, bottom = 14.dp)
        ) {
            Text(text = smallLine, style = SmallLineStyle, color = OpusForeground, maxLines = 1)
            Text(
                text = bigLine,
                style = BigLineStyle,
                color = OpusForeground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** the receipt rule at the top: the page's END OF LINE, the other way round */
@Composable
internal fun StartOfTheLine(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PlaylistInset)
    ) {
        ReceiptLine()
        Text(
            text = stringResource(R.string.supplemental_start_of_line),
            style = ReceiptCenterStyle,
            color = opusColor(Color.White.copy(alpha = 0.78f), OpusSecondaryForeground),
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
        )
        ReceiptLine()
    }
}

@Composable
private fun ReceiptLine() {
    val lineColor = opusColor(Color.White.copy(alpha = 0.24f), OpusDivider)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .drawBehind {
                drawLine(
                    color = lineColor,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 0.75.dp.toPx(),
                )
            }
    )
}

/** a tall card: the cover fills it, and the name sits in a dark fade at the foot with a chevron */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TallPlaylistCard(
    playlist: PlaylistItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(width = 200.dp, height = 245.dp)
            .containerTransformSource(key = "playlist-${playlist.id}", cornerRadius = 20.dp, coverUrl = playlist.thumbnail)
            .clip(TallCardShape)
            .background(BoneColor)
            .combinedClickable(
                interactionSource = null,
                indication = HomeCardHighlight,
                onClick = onClick,
                onLongClick = onLongClick,
            )
    ) {
        AsyncImage(
            model = playlist.thumbnail?.resize(544, 544),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        0.78f to Color.Black.copy(alpha = 0.55f),
                        1f to Color.Black.copy(alpha = 0.82f),
                    )
                )
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, bottom = 14.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.title,
                    style = TrackTitleStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = listOfNotNull(playlist.author?.name, playlist.songCountText).joinToString(" · ")
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        style = TrackSubtitleStyle,
                        color = Color.White.copy(alpha = 0.66f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                painter = painterResource(R.drawable.podium_chevron_right),
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Home's paged rows: columns of three songs, the next column peeking in at the edge */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PagedSongGrid(
    songs: List<SongItem>,
    screenWidth: Dp,
    activeIds: Set<String>,
    isPlaying: Boolean,
    onClick: (SongItem) -> Unit,
    onMenu: (SongItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = minOf(3, songs.size).coerceAtLeast(1)
    val gridState = rememberLazyGridState()
    val snap = remember(gridState) {
        SnapLayoutInfoProvider(lazyGridState = gridState, positionInLayout = { _, _ -> 0f })
    }
    val columnWidth = if (screenWidth * 0.475f >= 320.dp) screenWidth * 0.475f else screenWidth * 0.76f
    LazyHorizontalGrid(
        state = gridState,
        rows = GridCells.Fixed(rows),
        flingBehavior = rememberSnapFlingBehavior(snap),
        contentPadding = PaddingValues(horizontal = PlaylistInset),
        horizontalArrangement = Arrangement.spacedBy(39.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(homeRowHeight() * rows + 6.dp * (rows - 1)),
    ) {
        items(items = songs, key = { it.id }) { song ->
            Box(modifier = Modifier.width(columnWidth)) {
                val active = song.id in activeIds
                HomeTrackRow(
                    thumbnailUrl = song.thumbnail,
                    songId = song.id,
                    title = song.title,
                    subtitle = song.artistCreditText(),
                    isActive = active,
                    isPlaying = active && isPlaying,
                    onClick = { onClick(song) },
                    onLongClick = { onMenu(song) },
                    onMoreClick = { onMenu(song) },
                )
            }
        }
    }
}
