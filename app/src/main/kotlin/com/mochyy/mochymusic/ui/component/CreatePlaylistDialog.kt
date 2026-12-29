// CreatePlaylistDialog.kt

package com.mochyy.mochymusic.ui.component

import android.widget.Toast
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.InnerTubeCookieKey
import com.mochyy.mochymusic.constants.YtSyncNewPlaylistsKey
import com.mochyy.mochymusic.db.entities.PlaylistEntity
import com.mochyy.mochymusic.db.insertSelectedTracks
import com.mochyy.mochymusic.extensions.isSyncEnabled
import com.mochyy.mochymusic.playlistcover.CoverChoice
import com.mochyy.mochymusic.playlistcover.PlaylistCovers
import com.mochyy.mochymusic.ui.theme.LocalArtworkForeground
import com.mochyy.mochymusic.utils.rememberPreference
import com.music.innertube.YouTube
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

/** Shared creation flow for the library, multi-selection, imports and player menus. */
@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    initialTextFieldValue: String? = null,
    allowSyncing: Boolean = true,
    onPlaylistCreated: ((String) -> Unit)? = null,
    topSongId: String? = null,
    topSongArtworkUrl: String? = null,
    compact: Boolean = false,
    initialSongIds: List<String> = emptyList(),
) {
    val database = LocalDatabase.current
    val context = LocalContext.current
    val appContext = context.applicationContext

    val innerTubeCookie by rememberPreference(InnerTubeCookieKey, "")
    val isSignedIn = innerTubeCookie.isNotEmpty()
    val syncNewPlaylists by rememberPreference(YtSyncNewPlaylistsKey, false)

    // Decided up front so the cover's file, its seeded colours and the playlist all agree on it.
    val playlistId = rememberSaveable { PlaylistEntity.generatePlaylistId() }
    val form = rememberSaveable(saver = PlaylistFormState.creationSaver) {
        PlaylistFormState(initialTextFieldValue.orEmpty(), "").apply { choice = CoverChoice.Disc() }
    }
    LaunchedEffect(allowSyncing, syncNewPlaylists, isSignedIn) {
        form.sync = allowSyncing && syncNewPlaylists && isSignedIn
    }

    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnCreated by rememberUpdatedState(onPlaylistCreated)
    val scope = rememberCoroutineScope()
    val create: () -> Unit = create@{
        val name = form.name.trim()
        if (form.busy || name.isEmpty()) return@create
        form.busy = true
        scope.launch(Dispatchers.IO) {
            try {
                val browseId = when {
                    form.sync && isSignedIn ->
                        // a failed YouTube create still leaves the user a local playlist
                        runCatching { YouTube.createPlaylist(name) }.getOrNull()
                    form.sync -> {
                        Timber.tag("CreatePlaylistDialog").w("Not signed in")
                        form.busy = false
                        return@launch
                    }
                    else -> null
                }

                val choice = form.choice ?: CoverChoice.Disc()
                val cover = PlaylistCovers.create(
                    context = appContext,
                    playlistId = playlistId,
                    title = name,
                    choice = choice,
                    topSongId = topSongId,
                    artworkUrl = topSongArtworkUrl,
                )

                val playlist = PlaylistEntity(
                    id = playlistId,
                    name = name,
                    browseId = browseId,
                    bookmarkedAt = LocalDateTime.now(),
                    isEditable = true,
                    thumbnailUrl = cover,
                    description = form.description.trim().ifBlank { null },
                )
                database.withTransaction {
                    insert(playlist)
                    if (initialSongIds.isNotEmpty()) insertSelectedTracks(playlistId, initialSongIds)
                }

                withContext(Dispatchers.Main) {
                    currentOnCreated?.invoke(playlistId)
                    currentOnDismiss()
                    TopToaster.show(context.getString(R.string.pc_playlist_created), thumbnail = cover, iconRes = R.drawable.playlist_add)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag("CreatePlaylistDialog").e(e, "Creating the playlist failed")
                withContext(Dispatchers.Main) {
                    form.busy = false
                    Toast.makeText(context, R.string.error_title, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    var page by rememberSaveable { mutableStateOf(CreationPage.Name) }
    val back: () -> Unit = {
        if (!form.busy) when (page) {
            CreationPage.Name -> onDismiss()
            CreationPage.Discs -> page = CreationPage.Name
            CreationPage.Custom -> page = CreationPage.Discs
        }
    }
    Dialog(
        onDismissRequest = back,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        CompositionLocalProvider(LocalArtworkForeground provides null) {
            val syncOption: (@Composable ColumnScope.() -> Unit)? = if (allowSyncing && (!compact || isSignedIn)) {
                {
                    val ctx = LocalContext.current
                    SheetOptionRow(
                        title = stringResource(R.string.sync_playlist),
                        subtitle = stringResource(R.string.allows_for_sync_witch_youtube),
                        leading = { SheetIcon(R.drawable.sync) },
                        trailing = { AppSwitch(checked = form.sync, onCheckedChange = null) },
                        enabled = !form.busy,
                        onClick = {
                            if (form.sync) {
                                form.sync = false
                            } else if (!isSignedIn) {
                                Toast.makeText(ctx, ctx.getString(R.string.not_logged_in_youtube), Toast.LENGTH_SHORT).show()
                            } else if (!ctx.isSyncEnabled()) {
                                Toast.makeText(ctx, ctx.getString(R.string.sync_disabled), Toast.LENGTH_SHORT).show()
                            } else {
                                form.sync = true
                            }
                        },
                    )
                }
            } else {
                null
            }
            PlaylistCreation(
                form, playlistId, topSongArtworkUrl, page,
                navigate = { page = it }, onBack = back, onCreate = create, extra = syncOption,
            )
        }
    }
}
