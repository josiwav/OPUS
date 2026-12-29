package com.mochyy.mochymusic.ui.component

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.db.MusicDatabase
import com.mochyy.mochymusic.db.entities.Playlist
import com.mochyy.mochymusic.playlistcover.CoverChoice
import com.mochyy.mochymusic.playlistcover.PlaylistCoverStore
import com.mochyy.mochymusic.playlistcover.PlaylistCovers
import com.music.innertube.YouTube
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

@Composable
internal fun EditPlaylistDialog(
    playlist: Playlist,
    topSongId: String?,
    topSongArtworkUrl: String?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val database = LocalDatabase.current
    val scope = rememberCoroutineScope()
    val form = rememberSaveable(playlist.id, saver = PlaylistFormState.saver) {
        PlaylistFormState(playlist.playlist.name, playlist.playlist.description.orEmpty())
    }
    PlaylistFormDialog(
        form = form,
        seed = playlist.id,
        artworkUrl = topSongArtworkUrl,
        currentCover = playlist.thumbnailUrl ?: topSongArtworkUrl,
        editing = true,
        onDismiss = onDismiss,
        onSubmit = submit@{
            val name = form.name.trim()
            if (name.isEmpty() || form.busy) return@submit
            form.busy = true
            scope.launch {
                try {
                    savePlaylistEdits(
                        context, database, playlist.id, name, form.description.trim().ifBlank { null },
                        form.choice, topSongId, topSongArtworkUrl,
                    )
                    onSaved()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.tag("EditPlaylistDialog").e(e, "Saving the playlist failed")
                    form.busy = false
                    Toast.makeText(context, R.string.opus_file_save_error, Toast.LENGTH_SHORT).show()
                }
            }
        },
    )
}

/** A null choice keeps the latest cover. Only generated artwork embeds the playlist name. */
internal suspend fun savePlaylistEdits(
    context: Context,
    database: MusicDatabase,
    id: String,
    name: String,
    description: String?,
    choice: CoverChoice?,
    topSongId: String?,
    topSongArtworkUrl: String?,
) = withContext(Dispatchers.IO) {
    val current = checkNotNull(database.playlistEntity(id))
    val redraw = choice ?: PlaylistCoverStore.parse(current.thumbnailUrl)
        ?.takeIf { name != current.name }?.let { CoverChoice.Generated(it.style) }
    val replacement = redraw?.let {
        checkNotNull(PlaylistCovers.create(context, id, name, it, topSongId, topSongArtworkUrl))
    }

    // Keep artwork refreshed by the player and other fields updated while the picker was open.
    database.withTransaction {
        val latest = checkNotNull(playlistEntity(id))
        update(latest.copy(
            name = name,
            description = description,
            thumbnailUrl = replacement ?: latest.thumbnailUrl,
            lastUpdateTime = LocalDateTime.now(),
        ))
    }
    if (replacement != null && replacement != current.thumbnailUrl) {
        PlaylistCoverStore.deleteStale(context, id, replacement)
    }
    if (name != current.name) {
        current.browseId?.let { runCatching { YouTube.renamePlaylist(it, name) } }
    }
    Unit
}
