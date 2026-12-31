package com.mochyy.mochymusic.ui.screens

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.exoplayer.offline.Download
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.HideExplicitKey
import com.mochyy.mochymusic.constants.HideVideoSongsKey
import com.mochyy.mochymusic.constants.LikedSongSortDescendingKey
import com.mochyy.mochymusic.constants.LikedSongSortType
import com.mochyy.mochymusic.constants.LikedSongSortTypeKey
import com.mochyy.mochymusic.db.entities.Song
import com.mochyy.mochymusic.extensions.filterExplicit
import com.mochyy.mochymusic.extensions.filterVideoSongs
import com.mochyy.mochymusic.extensions.toMediaItem
import com.mochyy.mochymusic.playback.AutoDownloads
import com.mochyy.mochymusic.ui.component.DefaultDialog
import com.mochyy.mochymusic.ui.component.LocalMenuState
import com.mochyy.mochymusic.ui.component.SheetIcon
import com.mochyy.mochymusic.ui.component.SheetOptionRow
import com.mochyy.mochymusic.ui.menu.AutoPlaylistMenu
import com.mochyy.mochymusic.ui.menu.AutoDownloadRow
import com.mochyy.mochymusic.ui.screens.playlist.rememberSongsDownloadState
import com.mochyy.mochymusic.ui.screens.playlist.toggleSongsDownload
import com.mochyy.mochymusic.utils.rememberEnumPreference
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.viewmodels.likedCollection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn

@Composable
internal fun rememberHomeLikedMenu(open: () -> Unit): () -> Unit {
    val menu = LocalMenuState.current
    val context = LocalContext.current
    var removal by remember { mutableStateOf<List<Song>?>(null) }
    removal?.let { songs ->
        DefaultDialog(
            onDismiss = { removal = null },
            content = { Text(stringResource(R.string.remove_download_playlist_confirm, stringResource(R.string.pc_liked_collection_title))) },
            buttons = {
                TextButton(onClick = { removal = null }) { Text(stringResource(android.R.string.cancel)) }
                TextButton(onClick = {
                    removal = null
                    toggleSongsDownload(context, songs, Download.STATE_COMPLETED)
                }) { Text(stringResource(android.R.string.ok)) }
            },
        )
    }
    return {
        menu.show {
            val database = LocalDatabase.current
            val player = LocalPlayerConnection.current
            val sort by rememberEnumPreference(LikedSongSortTypeKey, LikedSongSortType.CREATE_DATE)
            val (descending) = rememberPreference(LikedSongSortDescendingKey, true)
            val (explicit) = rememberPreference(HideExplicitKey, false)
            val (videos) = rememberPreference(HideVideoSongsKey, false)
            // Subscribe to full rows only while the menu is open.
            val collection by remember(database, sort, descending, explicit, videos) {
                database.likedCollection(sort, descending) { it.filterExplicit(explicit).filterVideoSongs(videos) }
                    .flowOn(Dispatchers.Default)
            }.collectAsStateWithLifecycle(initialValue = null)
            val songs = collection?.songs.orEmpty()
            SheetOptionRow(
                title = stringResource(R.string.pc_liked_collection_title),
                leading = { SheetIcon(R.drawable.podium_favorite) },
                onClick = { menu.dismiss(); open() },
            )
            if (songs.isEmpty() || player == null) {
                AutoDownloadRow(AutoDownloads.LikedId)
            } else {
                val remote = remember(songs) { songs.filterNot { it.song.isLocal } }
                val state = rememberSongsDownloadState(remember(remote) { remote.map { it.id } })
                AutoPlaylistMenu(
                    downloadState = state,
                    onQueue = { player.addToQueue(songs.map { it.toMediaItem() }) },
                    onDownload = {
                        if (state == Download.STATE_COMPLETED) removal = remote
                        else toggleSongsDownload(context, remote, state)
                    },
                    onDismiss = { menu.dismiss() },
                    autoDownloadId = AutoDownloads.LikedId,
                )
            }
        }
    }
}
