// AlbumScreen.kt

package com.mochyy.mochymusic.ui.screens

import com.mochyy.mochymusic.ui.player.share.album.AlbumShare
import com.mochyy.mochymusic.models.artistCreditText
import com.mochyy.mochymusic.models.displayArtists

import com.mochyy.mochymusic.db.matchesCollectionQuery
import com.mochyy.mochymusic.ui.theme.OpusForeground
import app.podium.player.api.collectionTransport
import app.podium.player.api.CollectionTransport
import app.podium.opusAlbumPlaybackId
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.LocalSyncUtils
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.displayReleaseKind
import com.mochyy.mochymusic.constants.HideExplicitKey
import com.mochyy.mochymusic.constants.HideVideoSongsKey
import com.mochyy.mochymusic.db.entities.Album
import com.mochyy.mochymusic.extensions.toEditionMediaItem
import com.mochyy.mochymusic.playback.queues.LocalAlbumRadio
import com.mochyy.mochymusic.ui.component.HomeCardHighlight
import com.mochyy.mochymusic.ui.component.HomeCardSpacing
import com.mochyy.mochymusic.ui.component.HomeCoverCard
import com.mochyy.mochymusic.ui.component.LocalMenuState
import com.mochyy.mochymusic.ui.component.SongSwipeBox
import com.mochyy.mochymusic.ui.component.detail.CreatorUi
import com.mochyy.mochymusic.ui.component.detail.FeaturedArtistsRow
import com.mochyy.mochymusic.ui.component.detail.CollectionPresentation
import com.mochyy.mochymusic.ui.component.detail.PlaylistDetailScaffold
import com.mochyy.mochymusic.ui.component.detail.CollectionEndOfLine
import com.mochyy.mochymusic.ui.component.detail.PlaylistHeader
import com.mochyy.mochymusic.ui.component.detail.PlaylistInset
import com.mochyy.mochymusic.ui.component.detail.PlaylistSectionTitle
import com.mochyy.mochymusic.ui.component.detail.PlaylistStatsStyle
import com.mochyy.mochymusic.ui.component.detail.PlaylistTrackBones
import com.mochyy.mochymusic.ui.component.detail.collectionSearchBar
import com.mochyy.mochymusic.ui.component.detail.PlaylistTrackRow
import com.mochyy.mochymusic.ui.component.detail.rememberFeaturedArtists
import com.mochyy.mochymusic.ui.component.detail.playlistCoverHeight
import com.mochyy.mochymusic.ui.component.librarySwipeAction
import com.mochyy.mochymusic.ui.component.queueSwipeAction
import com.mochyy.mochymusic.ui.component.rememberRevealSeenState
import com.mochyy.mochymusic.ui.component.revealOnAppear
import com.mochyy.mochymusic.ui.menu.AlbumMenu
import com.mochyy.mochymusic.ui.menu.SongMenu
import com.mochyy.mochymusic.ui.menu.YouTubeAlbumMenu
import com.mochyy.mochymusic.utils.makeTimeString
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.viewmodels.AlbumViewModel
import com.music.innertube.models.AlbumItem

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AlbumScreen(
    navController: NavController,
    @Suppress("UNUSED_PARAMETER") scrollBehavior: TopAppBarScrollBehavior,
    viewModel: AlbumViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val database = LocalDatabase.current
    val syncUtils = LocalSyncUtils.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val activeRecordingIds by playerConnection.activeRecordingIds.collectAsState()

    val playlistId by viewModel.playlistId.collectAsState()
    val albumWithSongs by viewModel.albumWithSongs.collectAsState()
    val otherVersions by viewModel.otherVersions.collectAsState()
    val releasesForYou by viewModel.releasesForYou.collectAsState()
    val moreByArtist by viewModel.moreByArtist.collectAsState()
    val description by viewModel.description.collectAsState()
    val localizedDescription = com.mochyy.mochymusic.i18n.localizedMusicDescription(
        entity = "album:${viewModel.albumId}",
        source = description?.source.orEmpty(),
        original = description?.text,
        publicText = albumWithSongs?.album?.isLocal == false,
    )
    val loadFailed by viewModel.loadFailed.collectAsState()
    val hideExplicit by rememberPreference(key = HideExplicitKey, defaultValue = false)
    val hideVideoSongs by rememberPreference(key = HideVideoSongsKey, defaultValue = false)

    val filteredSongs = remember(albumWithSongs, hideExplicit, hideVideoSongs) {
        var songs = albumWithSongs?.songs ?: emptyList()
        if (hideExplicit) songs = songs.filter { !it.song.explicit }
        if (hideVideoSongs) songs = songs.filter { !it.song.isVideo }
        songs
    }

    // the album's own song search, from the round button beside shuffle
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    val albumTitle = albumWithSongs?.album?.title
    val shownSongs = remember(filteredSongs, albumTitle, isSearching, query.text) {
        val typed = query.text.trim()
        if (!isSearching || typed.isEmpty()) {
            filteredSongs
        } else {
            filteredSongs.filter { song ->
                matchesCollectionQuery(typed, song.title, song.artists.asSequence().map { it.name }, song.song.albumName ?: albumTitle)
            }
        }
    }
    val lazyListState = rememberLazyListState()
    val revealSeen = rememberRevealSeenState()
    val album = albumWithSongs
    val totalSeconds = remember(filteredSongs) { filteredSongs.sumOf { it.song.duration } }
    val albumArtistIds = remember(album?.artists) { album?.artists.orEmpty().mapTo(mutableSetOf()) { it.id } }
    val featuredArtists = rememberFeaturedArtists(
        filteredSongs, { filteredSongs.flatMap { it.artists } }, id = { it.id }, name = { it.name },
        excludedIds = albumArtistIds,
    )
    val mainArtistName = album?.artists?.firstOrNull()?.name
    // the shelves are built outside composition, so their titles are read here first
    val moreByArtistTitle = if (mainArtistName != null) {
        stringResource(R.string.album_more_by_artist, mainArtistName)
    } else {
        stringResource(R.string.album_more_by_this_artist)
    }
    val otherVersionsTitle = stringResource(R.string.album_other_versions)
    val releasesForYouTitle = stringResource(R.string.album_releases_for_you)

    fun play(startIndex: Int = 0, shuffled: Boolean? = null) {
        val current = album ?: return
        playerConnection.service.getAutomix(playlistId)
        val firstIndex = if (shuffled == true) current.songs.indices.randomOrNull() ?: 0 else startIndex
        playerConnection.playQueue(
            LocalAlbumRadio(current, startIndex = firstIndex, initialShuffle = shuffled)
        )
    }

    val trackNumbers = remember(album?.songs) {
        album?.songs.orEmpty().mapIndexed { index, song -> song.id to index + 1 }.toMap()
    }

    PlaylistDetailScaffold(
        supportsImmersiveCover = true,
        presentation = CollectionPresentation.Album,
        fadeArtworkToSurface = true,
        sharedElementKey = "album-${viewModel.albumId}",
        coverUrl = album?.album?.thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: album?.songs?.firstOrNull { !it.song.thumbnailUrl.isNullOrBlank() }?.song?.thumbnailUrl,
        collectionTitle = album?.album?.title.orEmpty(),
        isAlbum = true,
        onShareAlbum = album?.album?.let { current ->
            { AlbumShare.open(current.id, current.title, current.thumbnailUrl, current.playlistId, !current.isLocal) }
        },
        lazyListState = lazyListState,
        onBackClick = { navController.navigateUp() },
        contentPadding = LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom).asPaddingValues(),
        onMoreClick = album?.let { current ->
            {
                menuState.show {
                    AlbumMenu(
                        originalAlbum = Album(current.album, current.artists),
                        insideAlbum = true,
                        navController = navController,
                        onDismiss = menuState::dismiss,
                    )
                }
            }
        },
        topBarOverride = collectionSearchBar(isSearching, query, { query = it }, {
            isSearching = false
            query = TextFieldValue()
        }, lazyListState, stringResource(R.string.search_in_album)),
    ) {
        if (album == null || album.songs.isEmpty()) {
            item(key = "loading_header") {
                Spacer(Modifier.height(playlistCoverHeight() * 0.975f))
            }
            item(key = "loading_tracks") {
                if (loadFailed) AlbumRetry(onRetry = viewModel::retry) else PlaylistTrackBones()
            }
            return@PlaylistDetailScaffold
        }

        if (!isSearching) item(key = "album_header", contentType = "header") {
            // read here, not at the top of the screen: a track change then only redraws the header
            val albumId = opusAlbumPlaybackId(album.album.id, album.album.isLocal)
            val queue by playerConnection.queueSnapshot.collectAsState()
            val playbackState by playerConnection.playbackState.collectAsState()
            val playbackIntent by playerConnection.playbackIntent.collectAsState()
            val albumTransport = collectionTransport(
                requested = albumId,
                active = queue.collectionId,
                resumable = queue.currentIndex in queue.items.indices && playbackState != androidx.media3.common.Player.STATE_ENDED,
                playing = playbackIntent,
            )
            PlaylistHeader(
                actionOpacity = 0.88f,
                onSearchClick = if (album.album.displayReleaseKind() == com.music.innertube.models.ReleaseKind.ALBUM) null
                else ({ isSearching = true }),
                title = album.album.title,
                creators = album.artists.map { CreatorUi(name = it.name, avatarUrl = it.thumbnailUrl, artistId = it.id) },
                description = localizedDescription?.takeIf { it.isNotBlank() },
                stats = albumStats(
                    year = album.album.year,
                    songCountText = pluralStringResource(R.plurals.n_song, filteredSongs.size, filteredSongs.size),
                    totalSeconds = totalSeconds,
                    explicit = album.album.explicit,
                    explicitTag = stringResource(R.string.album_explicit_tag),
                ),
                isPlaying = albumTransport == CollectionTransport.PAUSE,
                onPlayClick = {
                    val current = playerConnection.queueSnapshot.value
                    when (collectionTransport(
                        requested = albumId,
                        active = current.collectionId,
                        resumable = current.currentIndex in current.items.indices &&
                            playerConnection.playbackState.value != androidx.media3.common.Player.STATE_ENDED,
                        playing = playerConnection.playbackIntent.value,
                    )) {
                        CollectionTransport.PAUSE -> playerConnection.pause()
                        CollectionTransport.RESUME -> playerConnection.play()
                        CollectionTransport.START -> play(shuffled = playerConnection.shuffleModeEnabled.value)
                    }
                },
                onShuffleClick = { playerConnection.player.shuffleModeEnabled = !playerConnection.player.shuffleModeEnabled },
                isSaved = album.album.bookmarkedAt != null,
                onSaveClick = { database.query { update(album.album.toggleLike()) } },
                onCreatorClick = { creator -> creator.artistId?.let { navController.navigate("artist/$it") } },
            )
        }

        itemsIndexed(
            items = shownSongs,
            key = { _, song -> song.id },
            contentType = { _, _ -> "track" },
        ) { position, song ->
            val openSongMenu: () -> Unit = {
                menuState.show {
                    SongMenu(originalSong = song, navController = navController, onDismiss = menuState::dismiss, albumEdition = album.album)
                }
            }
            SongSwipeBox(
                modifier = Modifier.animateItem(),
                library = { librarySwipeAction(song.song) },
                queue = { queueSwipeAction { song.toEditionMediaItem(album.album) } },
            ) {
                val active = song.id in activeRecordingIds
                PlaylistTrackRow(
                    thumbnailUrl = null,
                    showCover = false,
                    trackNumber = trackNumbers[song.id],
                    songId = song.id,
                    title = song.song.title,
                    explicit = song.song.explicit,
                    subtitle = "${song.artistCreditText()} • ${makeTimeString(song.song.duration * 1000L)}",
                    isActive = active,
                    isPlaying = active && isPlaying,
                    modifier = Modifier.revealOnAppear(
                        key = "track_${song.id}",
                        seenState = revealSeen,
                        delayMillis = minOf(position, 8) * 28,
                    ),
                    onClick = {
                        if (active) {
                            playerConnection.togglePlayPause()
                        } else {
                            // the index in the whole album, which hidden songs may have shifted
                            play(startIndex = album.songs.indexOfFirst { it.id == song.id }.coerceAtLeast(0))
                        }
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        openSongMenu()
                    },
                    onMenuClick = openSongMenu,
                    liked = song.song.liked,
                    onLikeClick = {
                        val updated = song.song.toggleLike()
                        database.query { update(updated) }
                        syncUtils.likeSong(updated)
                    },
                )
            }
        }

        // while searching only the matching songs show, as on a playlist
        if (isSearching) {
            item(key = "bottom_spacer") {
                Spacer(Modifier.height(50.dp))
            }
            return@PlaylistDetailScaffold
        }

        item(key = "end_of_line") {
            CollectionEndOfLine(songCount = filteredSongs.size, totalSeconds = totalSeconds, label = com.mochyy.mochymusic.ui.component.releaseEndLabel(album.album.displayReleaseKind()))
        }

        if (featuredArtists.isNotEmpty()) {
            item(key = "featured_artists") {
                FeaturedArtistsRow(
                    artists = featuredArtists,
                    title = stringResource(R.string.pc_guest_artists),
                    onArtistClick = { navController.navigate("artist/${it.id}") },
                    modifier = Modifier
                        .padding(top = 25.dp)
                        .revealOnAppear(key = "featured_artists", seenState = revealSeen),
                )
            }
        }

        albumShelf(
            key = "more_by_artist",
            title = moreByArtistTitle,
            albums = moreByArtist,
            onTitleClick = album.artists.firstOrNull()?.id?.let { id -> { navController.navigate("artist/$id") } },
            navController = navController,
            onLongClick = { item ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                menuState.show {
                    YouTubeAlbumMenu(albumItem = item, insideAlbum = true, navController = navController, onDismiss = menuState::dismiss)
                }
            },
        )
        albumShelf(
            key = "other_versions",
            title = otherVersionsTitle,
            albums = otherVersions,
            navController = navController,
            onLongClick = { item ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                menuState.show {
                    YouTubeAlbumMenu(albumItem = item, insideAlbum = true, navController = navController, onDismiss = menuState::dismiss)
                }
            },
        )
        albumShelf(
            key = "releases_for_you",
            title = releasesForYouTitle,
            albums = releasesForYou,
            navController = navController,
            onLongClick = { item ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                menuState.show {
                    YouTubeAlbumMenu(albumItem = item, insideAlbum = true, navController = navController, onDismiss = menuState::dismiss)
                }
            },
        )

        item(key = "bottom_spacer") {
            Spacer(Modifier.height(50.dp))
        }
    }
}

/** "2016 · 14 songs · 52m · Explicit" */
private fun albumStats(year: Int?, songCountText: String, totalSeconds: Int, explicit: Boolean, explicitTag: String): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    return listOfNotNull(
        year?.toString(),
        songCountText,
        (if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m").takeIf { totalSeconds > 0 },
        explicitTag.takeIf { explicit },
    ).joinToString(" · ")
}

/** a titled row of Home's square cards: more by the artist, other versions, releases for you */
private fun LazyListScope.albumShelf(
    key: String,
    title: String,
    albums: List<AlbumItem>,
    navController: NavController,
    onLongClick: (AlbumItem) -> Unit,
    onTitleClick: (() -> Unit)? = null,
) {
    val distinct = albums.distinctBy { it.id }
    if (distinct.isEmpty()) return
    item(key = "${key}_title") {
        PlaylistSectionTitle(
            title = title,
            onClick = onTitleClick,
            modifier = Modifier.padding(top = 28.dp, bottom = 8.dp),
        )
    }
    item(key = "${key}_row") {
        LazyRow(
            contentPadding = PaddingValues(horizontal = PlaylistInset),
            horizontalArrangement = Arrangement.spacedBy(HomeCardSpacing),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(items = distinct, key = { it.id }) { item ->
                HomeCoverCard(
                    title = item.title,
                    subtitle = listOfNotNull(
                        item.artists?.joinToString { it.name }?.ifBlank { null },
                        item.year?.toString(),
                    ).joinToString(" · ").ifBlank { null },
                    thumbnailUrl = item.thumbnail,
                    sharedElementKey = "album-${item.id}",
                    modifier = Modifier.combinedClickable(
                        interactionSource = null,
                        indication = HomeCardHighlight,
                        onClick = { navController.navigate("album/${item.id}") },
                        onLongClick = { onLongClick(item) },
                    ),
                )
            }
        }
    }
}

@Composable
private fun AlbumRetry(onRetry: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
    ) {
        Text(
            text = stringResource(R.string.album_load_failed),
            style = PlaylistStatsStyle,
            color = OpusForeground.copy(alpha = 0.7f),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onRetry)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}
