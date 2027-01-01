// LibraryCollectionPages.kt
//
// Entry points for the library’s general collection lists.

package com.mochyy.mochymusic.ui.screens.library

import com.mochyy.mochymusic.ui.theme.LocalOpusDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.extensions.toMediaItem
import com.mochyy.mochymusic.playback.queues.ListQueue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.CreatePlaylistDialog
import com.mochyy.mochymusic.ui.component.LocalMenuState
import com.mochyy.mochymusic.ui.menu.AlbumMenu
import com.mochyy.mochymusic.ui.menu.ArtistMenu
import com.mochyy.mochymusic.ui.menu.PlaylistMenu
import com.mochyy.mochymusic.viewmodels.LibraryHomeViewModel
import com.mochyy.mochymusic.db.entities.Album
import com.mochyy.mochymusic.viewmodels.ShelfAlbum

private data class AlbumEntry(val id: String, val saved: Album?, val device: ShelfAlbum?)

@Composable
internal fun LibraryAlbumsPage(navController: NavController, includeDevice: Boolean = false) {
    val viewModel: LibraryHomeViewModel = hiltViewModel()
    val albums by viewModel.albums.collectAsState()
    val device = if (includeDevice) viewModel.local.albums.collectAsState().value else emptyList()
    val entries = remember(albums, device) {
        val saved = albums.associateBy { it.id }
        val local = device.associateBy { it.key }
        (saved.keys + local.keys).map { AlbumEntry(it, saved[it], local[it]) }
    }
    val menuState = LocalMenuState.current
    val player = LocalPlayerConnection.current

    fun open(entry: AlbumEntry) {
        val id = entry.saved?.id ?: entry.device?.albumId
        if (id != null) navController.navigate("album/$id")
        else entry.device?.let { tag ->
            // Legacy files can be playable before their album has been indexed.
            player?.playQueue(ListQueue(title = tag.title, items = tag.songs.map { it.toMediaItem() }))
        }
    }

    LibraryCollectionPage(
        title = stringResource(R.string.albums),
        pageKey = "albums",
        items = entries,
        addedAt = { it.saved?.album?.run { bookmarkedAt ?: inLibrary } },
        toEntry = { entry ->
            val album = entry.saved
            val deviceAlbum = entry.device
            CollectionEntry(
                id = entry.id,
                title = album?.title ?: deviceAlbum?.title.orEmpty(),
                subtitle = album?.artists?.joinToString { it.name }?.ifBlank { null } ?: deviceAlbum?.artists,
                thumbnailUrl = album?.thumbnailUrl ?: deviceAlbum?.thumbnailUrl,
                sharedElementKey = (album?.id ?: deviceAlbum?.albumId)?.let { "album-$it" },
            )
        },
        countText = { pluralStringResource(R.plurals.n_album, it, it) },
        searchPlaceholder = stringResource(R.string.library_albums_search),
        onOpen = { entry, _ -> open(entry) },
        onMenu = { entry ->
            val album = entry.saved
            if (album == null) open(entry)
            else menuState.show { AlbumMenu(originalAlbum = album, navController = navController, onDismiss = menuState::dismiss) }
        },
        navController = navController,
    )
}

@Composable
internal fun LibraryArtistsPage(navController: NavController) {
    val viewModel: LibraryHomeViewModel = hiltViewModel()
    val artists by viewModel.artists.collectAsState()
    val db = com.mochyy.mochymusic.LocalDatabase.current
    val ranking by androidx.compose.runtime.remember(db) {
        db.mostPlayedArtists(0L, limit = 1, toTimeStamp = Long.MAX_VALUE)
    }.collectAsState(initial = emptyList())
    val resources = LocalContext.current.resources
    val menuState = LocalMenuState.current
    val scope = rememberCoroutineScope()
    val title = stringResource(R.string.artists)

    LibraryCollectionPage(
        title = title,
        pageKey = "artists",
        items = artists,
        topArtist = ranking.firstOrNull()?.takeIf { (it.timeListened ?: 0) > 0 && it.title.isNotBlank() },
        addedAt = { it.artist.bookmarkedAt },
        toEntry = { artist ->
            CollectionEntry(
                id = artist.id,
                title = artist.artist.name,
                subtitle = resources.getQuantityString(R.plurals.lib_song_count, artist.songCount, artist.songCount),
                thumbnailUrl = artist.artist.thumbnailUrl,
            )
        },
        countText = { pluralStringResource(R.plurals.n_artist, it, it) },
        searchPlaceholder = stringResource(R.string.lib_artists_search),
        onOpen = { artist, _ -> navController.navigate("artist/${artist.id}") },
        onMenu = { artist ->
            menuState.show { ArtistMenu(originalArtist = artist, coroutineScope = scope, onDismiss = menuState::dismiss) }
        },
        navController = navController,
        roundCovers = true,
    )
}

@Composable
internal fun LibraryPlaylistsPage(navController: NavController) {
    val viewModel: LibraryHomeViewModel = hiltViewModel()
    val playlists by viewModel.playlists.collectAsState()
    val resources = LocalContext.current.resources
    val darkSheet = LocalOpusDarkTheme.current
    val menuState = LocalMenuState.current
    val scope = rememberCoroutineScope()
    val title = stringResource(R.string.playlists)
    var creating by rememberSaveable { mutableStateOf(false) }
    if (creating) {
        CreatePlaylistDialog(onDismiss = { creating = false }, compact = true)
    }

    LibraryCollectionPage(
        title = title,
        pageKey = "playlists",
        items = playlists,
        toEntry = { playlist ->
            CollectionEntry(
                id = playlist.id,
                title = playlist.playlist.name,
                subtitle = resources.getQuantityString(R.plurals.lib_song_count, playlist.songCount, playlist.songCount),
                thumbnailUrl = playlist.thumbnails.firstOrNull(),
                // the same key Home's cards use, so the playlist opens growing out of its cover
                sharedElementKey = "playlist-${playlist.id}",
            )
        },
        countText = { pluralStringResource(R.plurals.n_playlist, it, it) },
        searchPlaceholder = stringResource(R.string.lib_playlists_search),
        onOpen = { playlist, _ -> navController.navigate("local_playlist/${playlist.id}") },
        onMenu = { playlist ->
            menuState.show {
                PlaylistMenu(playlist = playlist, coroutineScope = scope, onDismiss = menuState::dismiss, navController = navController)
            }
        },
        navController = navController,
        initiallyGrid = true,
        playlistTiles = true,
        addedAt = { it.playlist.bookmarkedAt ?: it.playlist.createdAt },
        headerActions = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlaylistAction(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.create_playlist),
                    icon = R.drawable.podium_add,
                    primary = true,
                    onClick = { creating = true },
                )
                PlaylistAction(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.import_playlist),
                    icon = R.drawable.library_music,
                    onClick = { menuState.showLibraryImportSheet(darkSheet) },
                )
            }
        },
    )
}


@Composable
private fun PlaylistAction(
    modifier: Modifier,
    title: String,
    icon: Int,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    val accent = com.mochyy.mochymusic.ui.theme.opusColor(Color.White, Color.Black)
    val shape = RoundedCornerShape(10.dp)
    val fill = if (primary) accent else com.mochyy.mochymusic.ui.theme.opusColor(
        Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.75f),
    )
    val foreground = if (primary) {
        com.mochyy.mochymusic.ui.theme.opusColor(Color.Black, Color.White)
    } else com.mochyy.mochymusic.ui.theme.opusColor(
        com.mochyy.mochymusic.ui.theme.OpusForeground, Color(0xFF0B0F1A),
    )
    Row(
        modifier = modifier.heightIn(min = 44.dp).clip(shape).background(fill)
            .border(1.dp, foreground.copy(alpha = 0.12f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = foreground, modifier = Modifier.size(17.dp))
        Text(title, color = foreground, fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
