package com.mochyy.mochymusic.ui.menu

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.models.MediaMetadata
import com.mochyy.mochymusic.extensions.metadata
import com.mochyy.mochymusic.playback.ExoDownloadService
import com.mochyy.mochymusic.playback.albumAudioCacheKey
import com.mochyy.mochymusic.ui.component.Material3MenuItemData
import com.mochyy.mochymusic.ui.component.SheetActionCardRow
import com.mochyy.mochymusic.ui.player.menu.PlayerMenuDivider
import com.mochyy.mochymusic.ui.player.menu.PlayerMenuGroup
import com.mochyy.mochymusic.ui.player.menu.PlayerQuickAction
import com.mochyy.mochymusic.ui.player.menu.DeviceMenuRows
import com.mochyy.mochymusic.ui.player.menu.DeviceOutputSheet
import com.mochyy.mochymusic.ui.player.menu.DeviceVolumeRow
import com.mochyy.mochymusic.ui.player.menu.MenuRow
import com.mochyy.mochymusic.ui.player.menu.PlaybackSpeedSheet
import com.mochyy.mochymusic.ui.player.menu.SleepTimerRow
import com.mochyy.mochymusic.ui.player.menu.SleepTimerSheet
import com.mochyy.mochymusic.ui.player.rememberConfirmedSongVideo
import kotlinx.coroutines.flow.MutableSharedFlow

internal val explicitSongVideoRequests = MutableSharedFlow<MediaItem>(extraBufferCapacity = 1)

@Composable
internal fun SongMenuVideoRow(item: MediaItem, onDismiss: () -> Unit) {
    val video = rememberConfirmedSongVideo(item.metadata)
    MenuRow(R.drawable.fullscreen, stringResource(R.string.video_mode), enabled = video.video != null, onClick = {
        if (explicitSongVideoRequests.tryEmit(item)) onDismiss()
    })
}

@Composable
internal fun SongMenuQuickActions(
    metadata: MediaMetadata?,
    liked: Boolean,
    download: Download?,
    onLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val state = download?.state
    val saved = state == Download.STATE_COMPLETED
    val downloading = state == Download.STATE_QUEUED || state == Download.STATE_DOWNLOADING
    SheetActionCardRow {
        PlayerQuickAction(
            icon = if (liked) R.drawable.podium_favorite_filled else R.drawable.podium_favorite,
            title = stringResource(if (liked) R.string.menu_remove_from_liked else R.string.menu_add_to_liked),
            enabled = metadata != null,
            selected = liked,
            onClick = onLike,
            modifier = Modifier.weight(1f),
        )
        PlayerQuickAction(
            icon = R.drawable.playlist_add,
            title = stringResource(R.string.add_to_playlist),
            enabled = metadata != null,
            onClick = onAddToPlaylist,
            modifier = Modifier.weight(1f),
        )
        PlayerQuickAction(
            destructive = saved && !downloading,
            icon = if (saved) R.drawable.offline else R.drawable.download,
            title = stringResource(when {
                downloading -> R.string.downloading
                saved -> R.string.remove_download
                else -> R.string.action_download
            }),
            enabled = metadata != null && metadata.localUri == null && !metadata.id.startsWith("LOCAL_"),
            onClick = {
                if (metadata != null) {
                    if (downloading || saved) {
                        DownloadService.sendRemoveDownload(context, ExoDownloadService::class.java, download.request.id, false)
                    } else {
                        database.transaction { insert(metadata) }
                        val request = DownloadRequest.Builder(metadata.id, metadata.id.toUri())
                            .setCustomCacheKey(if (metadata.exactAlbumAudio) albumAudioCacheKey(metadata.id, metadata.album?.id) else metadata.id)
                            .setData(metadata.title.toByteArray())
                            .build()
                        DownloadService.sendAddDownload(context, ExoDownloadService::class.java, request, false)
                    }
                }
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun SongMenuGroup(items: List<Material3MenuItemData>) {
    if (items.isEmpty()) return
    PlayerMenuGroup {
        items.forEachIndexed { index, item ->
            if (index > 0) PlayerMenuDivider()
            com.mochyy.mochymusic.ui.component.MenuItemRow(
                icon = item.icon,
                enabled = item.onClick != null,
                onClick = { item.onClick?.invoke() },
                trailing = item.trailingContent,
                grouped = true,
                songOption = true,
                destructive = item.destructive,
                title = item.title,
            )
        }
    }
}

@Composable
internal fun SongMenuPlaybackControls(
    onDismiss: () -> Unit,
    open: (@Composable (() -> Unit) -> Unit) -> Unit = com.mochyy.mochymusic.ui.component.rememberMenuOverlay(),
    openPanel: (@Composable (() -> Unit) -> Unit) -> Unit =
        com.mochyy.mochymusic.ui.component.rememberMenuOverlay(exclusive = true),
    onEqualizer: (() -> Unit)?,
) {
    PlayerMenuGroup {
        DeviceVolumeRow()
        PlayerMenuDivider()
        MenuRow(R.drawable.cast, stringResource(R.string.menu_change_output), onClick = { open { close -> DeviceOutputSheet(onDismiss = close) } })
    }
    DeviceMenuRows(onDismiss = onDismiss)
    Spacer(Modifier.height(8.dp))
    PlayerMenuGroup {
        SleepTimerRow(onClick = { openPanel { close -> SleepTimerSheet(onDismiss = close) } })
        if (onEqualizer != null) {
            PlayerMenuDivider()
            MenuRow(R.drawable.podium_equalizer, stringResource(R.string.player_menu_equalizer), onClick = {
                onDismiss()
                onEqualizer()
            })
        }
        PlayerMenuDivider()
        MenuRow(R.drawable.speed, stringResource(R.string.video_mode_speed), onClick = { openPanel { close -> PlaybackSpeedSheet(onDismiss = close) } })
    }
}
