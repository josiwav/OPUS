// PlayerActionMenu.kt

package com.mochyy.mochymusic.ui.player.menu

import com.mochyy.mochymusic.ui.theme.OpusDestructive
import androidx.compose.foundation.border
import com.mochyy.mochymusic.ui.component.SettingsAppearance
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.component.CollectionMenuCard
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.LocalDownloadUtil
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.CanvasBestQualityKey
import com.mochyy.mochymusic.constants.KeepScreenOn
import com.mochyy.mochymusic.constants.PlayVideoBackgroundKey
import com.mochyy.mochymusic.constants.VideoQuality
import com.mochyy.mochymusic.constants.VideoQualityKey
import com.mochyy.mochymusic.ui.menu.songedit.SongEditSheet
import com.mochyy.mochymusic.ui.menu.songedit.VideoPickerSheet
import com.mochyy.mochymusic.ui.player.PlayerCanvasPlayback
import com.mochyy.mochymusic.ui.player.hasFoundVideo
import com.mochyy.mochymusic.ui.player.video.TrailingValue
import com.mochyy.mochymusic.ui.player.video.VideoQualitySheet
import com.mochyy.mochymusic.ui.player.video.YouTubeVideoSessions
import com.mochyy.mochymusic.ui.player.video.qualityLabel
import com.mochyy.mochymusic.playback.ExoDownloadService
import com.mochyy.mochymusic.ui.component.AppSwitch
import com.mochyy.mochymusic.ui.component.SheetActionCard
import com.mochyy.mochymusic.ui.component.SheetActionCardRow
import com.mochyy.mochymusic.ui.component.opusCardShadow
import com.mochyy.mochymusic.ui.component.SheetIcon
import com.mochyy.mochymusic.ui.menu.AddToPlaylistDialog
import com.mochyy.mochymusic.ui.menu.SongMenuPlaybackControls
import com.mochyy.mochymusic.ui.menu.SongMenuQuickActions
import com.mochyy.mochymusic.ui.menu.SongOptionsHeader
import com.mochyy.mochymusic.ui.player.rememberConfirmedSongVideo
import com.mochyy.mochymusic.ui.utils.resize
import com.mochyy.mochymusic.utils.rememberEnumPreference
import com.mochyy.mochymusic.utils.rememberPreference
import kotlinx.coroutines.flow.flowOf
import com.mochyy.mochymusic.ui.component.RemoteFocus
import com.mochyy.mochymusic.ui.component.sheetHandleRoom
import com.mochyy.mochymusic.ui.theme.OpusDivider
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.theme.OpusAccent
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground

/**
 * @param fromLyrics true when the menu was opened from the lyrics page. The lyrics tools are only
 *   meaningful there — offering "edit lyrics" or "refetch lyrics" from the player, where there may
 *   not even be lyrics on screen, is an action with no visible consequence.
 */
@Composable
fun PlayerActionMenu(
    onDismiss: () -> Unit,
    onEditPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    fromLyrics: Boolean = false,

    onReveal: ((Float) -> Unit)? = null,
    // turns the player into the full video mode; no row without it
    onFullVideo: (() -> Unit)? = null,
    // opens the equalizer page; no row without it
    onEqualizer: (() -> Unit)? = null,
    // opens a page of the app for a module's row (its own page, a search)
    onOpenRoute: ((String) -> Unit)? = null,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val trackInfo by playerConnection.uiState.trackInfo.collectAsState()
    val context = LocalContext.current

    val database = LocalDatabase.current
    val downloadUtil = LocalDownloadUtil.current

    // The song playing right now - what add to playlist, library and download act on.
    val playingMetadata by playerConnection.mediaMetadata.collectAsState()
    val currentMetadata = playingMetadata?.let { com.mochyy.mochymusic.models.rememberRecordingPresentation(it) }
    val songId = currentMetadata?.id
    val confirmedVideo = rememberConfirmedSongVideo(currentMetadata)
    val download by remember(downloadUtil, songId) {
        if (songId != null) downloadUtil.getDownload(songId) else flowOf(null)
    }.collectAsState(initial = null)
    val librarySong by remember(database, songId) { database.song(songId) }.collectAsState(initial = null)
    // only a song autoplay picked is ours to stop recommending, a song you chose yourself stays as it is
    val queue by playerConnection.queueSnapshot.collectAsState()
    val isAutoplaySong = queue.items.getOrNull(queue.currentIndex)?.isAutoplay == true

    var showChoosePlaylistDialog by remember { mutableStateOf(false) }
    var showLyricsEditor by remember { mutableStateOf(false) }
    var showLyricsProvider by remember { mutableStateOf(false) }
    var showLyricsTranslation by remember { mutableStateOf(false) }
    var showLyricsOffset by remember { mutableStateOf(false) }
    var showSkinCustomise by remember { mutableStateOf(false) }
    var showVideoQuality by remember { mutableStateOf(false) }
    var showCanvasQuality by remember { mutableStateOf(false) }
    // the song as it was when the row was tapped, so a skip doesn't swap the sheet's song under you
    var songToEdit by remember { mutableStateOf<com.mochyy.mochymusic.models.MediaMetadata?>(null) }
    var songForVideo by remember { mutableStateOf<com.mochyy.mochymusic.models.MediaMetadata?>(null) }
    val videoBackgroundOn by rememberPreference(PlayVideoBackgroundKey, defaultValue = false)

    // Shared by this menu and every sheet it opens, so they stack: the menu shrinks back and
    // peeks above "Change device output", a lyrics tool, etc. instead of being dimmed under it.
    val sheetStack = rememberMenuSheetStack()
    // This menu is a standalone surface, outside the library popup stack.
    var playbackSheet by remember { mutableStateOf<(@Composable (() -> Unit) -> Unit)?>(null) }

    CompositionLocalProvider(LocalMenuSheetStack provides sheetStack) {
    MenuSheetSurface(
        onDismiss = onDismiss,
        modifier = modifier,
        halfDetent = 0.50f,
        revealProvider = onReveal,
    ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = sheetHandleRoom())
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp)
                    .padding(top = 8.dp, bottom = 24.dp)
            ) {

                currentMetadata?.let { SongOptionsHeader(it) }

                Spacer(modifier = Modifier.height(10.dp))

                // Opened from the lyrics page, the lyrics tools are what the menu is for, so they
                // come first and take the two big cards.
                if (fromLyrics) {
                    SheetActionCardRow {
                        SheetActionCard(
                            icon = R.drawable.translate,
                            title = stringResource(R.string.menu_ai_translation),
                            // Greyed out until the AI translation settings are filled in — an
                            // enabled button that silently does nothing is worse than a disabled
                            // one that says so.
                            enabled = false,
                            onClick = {},
                            modifier = Modifier.weight(1f),
                        )
                        SheetActionCard(
                            icon = R.drawable.edit,
                            title = stringResource(R.string.edit_lyrics),
                            onClick = { showLyricsEditor = true },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Refetch removed — picking a provider already re-fetches, so a separate
                    // button that re-ran the same query with unchanged settings had no visible
                    // outcome.
                    MenuRow(
                        icon = R.drawable.podium_lyrics,
                        title = stringResource(R.string.video_mode_lyrics_provider),
                        onClick = { showLyricsProvider = true },
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    MenuRow(
                        icon = R.drawable.podium_fast_forward,
                        title = stringResource(R.string.video_mode_lyrics_offset),
                        onClick = { showLyricsOffset = true },
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    MenuRow(
                        icon = R.drawable.translate,
                        title = stringResource(R.string.video_mode_lyrics_translation),
                        onClick = { showLyricsTranslation = true },
                    )

                    Spacer(modifier = Modifier.height(SectionGap))
                }

                SongMenuQuickActions(
                    metadata = currentMetadata,
                    liked = trackInfo.liked,
                    download = download,
                    onLike = { playerConnection.toggleLike() },
                    onAddToPlaylist = { showChoosePlaylistDialog = true },
                )
                Spacer(Modifier.height(8.dp))
                PlayerMenuGroup {
                    MenuRow(
                        icon = R.drawable.podium_share,
                        title = stringResource(R.string.share),
                        enabled = currentMetadata != null,
                        onClick = {
                            currentMetadata?.let { metadata ->
                                onDismiss()
                                com.mochyy.mochymusic.ui.player.share.song.SongShare.open(metadata)
                            }
                        },
                    )
                    PlayerMenuDivider()
                    val inLibrary = librarySong?.song?.inLibrary != null
                    MenuRow(
                        icon = if (inLibrary) R.drawable.library_add_check else R.drawable.library_add,
                        destructive = inLibrary,
                        title = stringResource(if (inLibrary) R.string.remove_from_library else R.string.add_to_library),
                        enabled = currentMetadata != null,
                        onClick = { playerConnection.toggleLibrary() },
                    )
                }
                Spacer(Modifier.height(8.dp))
                PlayerMenuGroup {
                    MenuRow(R.drawable.podium_radio, stringResource(R.string.start_radio),
                        enabled = currentMetadata != null && currentMetadata?.localUri == null,
                        onClick = {
                            playerConnection.startRadioSeamlessly()
                            onDismiss()
                        })
                    PlayerMenuDivider()
                    MenuRow(R.drawable.podium_fast_forward, stringResource(R.string.play_next),
                        enabled = currentMetadata != null, onClick = {
                            playerConnection.player.currentMediaItem?.let { playerConnection.playNext(it) }
                            onDismiss()
                        })
                    PlayerMenuDivider()
                    MenuRow(R.drawable.podium_queue, stringResource(R.string.add_to_queue),
                        enabled = currentMetadata != null, onClick = {
                            playerConnection.player.currentMediaItem?.let { playerConnection.addToQueue(it) }
                            onDismiss()
                        })
                    val albumId = currentMetadata?.album?.id
                    if (albumId != null && onOpenRoute != null) {
                        PlayerMenuDivider()
                        MenuRow(R.drawable.podium_album, stringResource(R.string.view_album), onClick = {
                            onDismiss()
                            onOpenRoute("album/$albumId")
                        })
                    }
                    val artistId = currentMetadata?.artists?.firstOrNull()?.id
                    if (artistId != null && onOpenRoute != null) {
                        PlayerMenuDivider()
                        MenuRow(R.drawable.artist_vocal, stringResource(R.string.view_artist), onClick = {
                            onDismiss()
                            onOpenRoute("artist/$artistId")
                        })
                    }
                }
                Spacer(Modifier.height(8.dp))
                SongMenuPlaybackControls(
                    onDismiss, open = { playbackSheet = it }, openPanel = { playbackSheet = it },
                    onEqualizer = onEqualizer,
                )

                Spacer(Modifier.height(8.dp))
                PlayerMenuGroup {
                    MenuRow(
                        icon = R.drawable.fullscreen,
                        title = stringResource(R.string.video_mode),
                        enabled = onFullVideo != null && confirmedVideo.video != null,
                        onClick = {
                            onDismiss()
                            onFullVideo?.invoke()
                        },
                    )
                    PlayerMenuDivider()
                    FloatingLyricsRow()
                    PlayerMenuDivider()
                    KeepScreenOnRow()
                }

                Spacer(Modifier.height(8.dp))
                PlayerMenuGroup {
                    MenuRow(
                        icon = R.drawable.edit,
                        title = stringResource(R.string.song_edit_menu),
                        enabled = currentMetadata != null,
                        onClick = { songToEdit = currentMetadata },
                    )
                    PlayerMenuDivider()
                    MenuRow(
                        icon = R.drawable.edit,
                        title = stringResource(R.string.menu_edit_player),
                        onClick = {
                            onDismiss()
                            onEditPlayer()
                        },
                    )
                }

                val videoSong = currentMetadata
                val coverVideo = YouTubeVideoSessions.showing?.takeIf { it.hasFrame }
                val canvasSide = PlayerCanvasPlayback.playingSide
                val showVideoFinder = videoSong != null && (videoBackgroundOn || videoSong.isVideoSong)
                if (showVideoFinder || coverVideo != null || canvasSide > 0 || isAutoplaySong) {
                    Spacer(Modifier.height(8.dp))
                    PlayerMenuGroup {
                        if (showVideoFinder && videoSong != null) {
                            val found = remember(videoSong.id) { hasFoundVideo(videoSong.id, videoSong.isVideoSong) }
                            MenuRow(
                                icon = R.drawable.slow_motion_video,
                                title = stringResource(if (found) R.string.video_wrong else R.string.video_find),
                                onClick = { songForVideo = videoSong },
                            )
                            if (coverVideo != null || canvasSide > 0 || isAutoplaySong) PlayerMenuDivider()
                        }
                        if (coverVideo != null) {
                            val (videoQuality) = rememberEnumPreference(VideoQualityKey, VideoQuality.AUTO)
                            MenuRow(
                                icon = R.drawable.tune,
                                title = stringResource(R.string.video_quality),
                                onClick = { showVideoQuality = true },
                                trailing = { TrailingValue(qualityLabel(videoQuality, coverVideo)) },
                            )
                        } else if (canvasSide > 0) {
                            val (canvasBest) = rememberPreference(CanvasBestQualityKey, defaultValue = true)
                            MenuRow(
                                icon = R.drawable.tune,
                                title = stringResource(R.string.canvas_quality),
                                onClick = { showCanvasQuality = true },
                                trailing = { TrailingValue(canvasQualityLabel(canvasBest, canvasSide)) },
                            )
                        }
                        if (isAutoplaySong) {
                            if (coverVideo != null || canvasSide > 0) PlayerMenuDivider()
                            MenuRow(
                                icon = R.drawable.thumb_down,
                                title = stringResource(R.string.not_recommended_menu),
                                onClick = {
                                    onDismiss()
                                    playerConnection.stopRecommendingCurrent()
                                },
                            )
                        }
                    }
                }

                ModuleMenuRows(currentMetadata, onDismiss, onOpenRoute, onCustomise = { showSkinCustomise = true })
            }
    }

    playbackSheet?.invoke { playbackSheet = null }

    // Outside the menu surface, like the sheets below: the picker is a sheet of its own.
    currentMetadata?.let { metadata ->
        AddToPlaylistDialog(
            isVisible = showChoosePlaylistDialog,
            onGetSong = {
                // The playlist stores the song by id; it has to exist in the database first.
                database.transaction { insert(metadata) }
                listOf(metadata.id)
            },
            onDismiss = { showChoosePlaylistDialog = false },
            // A playlist made from here starts with this song, so its cover takes the song's colours.
            topSongId = metadata.id,
            topSongArtworkUrl = metadata.thumbnailUrl,
        )
    }
    if (showLyricsEditor) {
        LyricsEditorSheet(onDismiss = { showLyricsEditor = false })
    }
    if (showLyricsProvider) {
        LyricsProviderSheet(onDismiss = { showLyricsProvider = false })
    }
    if (showSkinCustomise) {
        SkinCustomiseSheet(onDismiss = { showSkinCustomise = false })
    }
    if (showVideoQuality) {
        VideoQualitySheet(session = YouTubeVideoSessions.showing, onDismiss = { showVideoQuality = false })
    }
    if (showCanvasQuality) {
        CanvasQualitySheet(onDismiss = { showCanvasQuality = false })
    }
    if (showLyricsOffset) {
        LyricsOffsetSheet(onDismiss = { showLyricsOffset = false })
    }
    if (showLyricsTranslation) {
        LyricsTranslationSheet(onDismiss = { showLyricsTranslation = false })
    }
    songToEdit?.let { song ->
        SongEditSheet(metadata = song, onDismiss = { songToEdit = null })
    }
    songForVideo?.let { song ->
        VideoPickerSheet(
            songId = song.id,
            title = song.title,
            artist = song.artists.joinToString { it.name },
            onDismiss = { songForVideo = null },
        )
    }
    }
}

private val LocalPlayerMenuGroup = compositionLocalOf { false }

@Composable
internal fun PlayerMenuGroup(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .opusCardShadow(RoundedCornerShape(19.dp), opacity = 0.05f)
            .clip(RoundedCornerShape(19.dp))
            .background(CollectionMenuCard)
            .border(.8.dp, SettingsAppearance.edge, RoundedCornerShape(19.dp)),
    ) {
        CompositionLocalProvider(LocalPlayerMenuGroup provides true, content = content)
    }
}

@Composable
internal fun PlayerMenuDivider() {
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = SettingsAppearance.optionDivider)
}

@Composable
internal fun PlayerQuickAction(
    icon: Int,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    selected: Boolean = false,
    destructive: Boolean = false,
) {
    val accent = com.mochyy.mochymusic.ui.theme.rememberOpusAccent()
    val surface = if (selected) {
        val base = com.mochyy.mochymusic.ui.theme.artworkForeground(accent)
        com.mochyy.mochymusic.ui.theme.readableArtworkColor(
            androidx.compose.ui.graphics.lerp(base, accent, 0.17f), base, accent,
        )
    } else {
        CollectionMenuCard
    }
    val ink = when {
        !enabled -> OpusSecondaryForeground.copy(alpha = 0.65f)
        destructive -> OpusDestructive
        selected -> accent
        else -> OpusForeground
    }
    Column(
        modifier = modifier.fillMaxHeight().heightIn(min = 78.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(surface)
            .border(.8.dp, SettingsAppearance.edge, RoundedCornerShape(19.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SheetIcon(icon, tint = ink, size = 23.dp)
        Text(title, color = ink, fontSize = 12.sp, lineHeight = 14.sp, textAlign = TextAlign.Center)
    }
}


private val SectionGap = 16.dp

@Composable
internal fun MenuRow(
    icon: Int,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = icon == R.drawable.delete || icon == R.drawable.remove,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val grouped = LocalPlayerMenuGroup.current
    val ink = when {
        !enabled -> OpusSecondaryForeground.copy(alpha = 0.65f)
        destructive -> OpusDestructive
        else -> OpusForeground
    }
    val rowSurface = if (grouped) Modifier else Modifier
        .clip(RoundedCornerShape(resolvedSheetRowCorner()))
        .background(resolvedSheetRowSurface())
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(rowSurface)
            .heightIn(min = 48.dp)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = RemoteFocus,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = if (grouped) 8.dp else 14.dp)
    ) {
        if (leading != null) CompositionLocalProvider(LocalContentColor provides ink, content = leading)
        else SheetIcon(icon, tint = ink)
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            color = ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
            maxLines = if (grouped) Int.MAX_VALUE else 1,
            overflow = TextOverflow.Ellipsis,
        )
        trailing?.invoke()
    }
}

/** The phone doesn't sleep while Mochy is open: for following lyrics, or a phone on a car mount. */
@Composable
private fun KeepScreenOnRow() {
    val (keepScreenOn, setKeepScreenOn) = rememberPreference(KeepScreenOn, defaultValue = false)
    MenuRow(
        icon = R.drawable.lock_open,
        title = stringResource(R.string.menu_keep_screen_on),
        onClick = { setKeepScreenOn(!keepScreenOn) },
        trailing = { AppSwitch(checked = keepScreenOn, onCheckedChange = setKeepScreenOn) },
    )
}

// the line being sung floating over other apps once mochy is out of sight
@Composable
private fun FloatingLyricsRow() {
    val (floating, setFloating) = com.mochyy.mochymusic.floating.rememberFloatingLyricsSwitch()
    MenuRow(
        icon = R.drawable.podium_lyrics,
        title = androidx.compose.ui.res.stringResource(R.string.settings_floating_lyrics),
        onClick = { setFloating(!floating) },
        trailing = { AppSwitch(checked = floating, onCheckedChange = setFloating) },
    )
}

@Composable
internal fun SleepTimerRow(onClick: () -> Unit) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val sleepTimer = playerConnection.service.sleepTimer

    val endsWithSongLabel = stringResource(R.string.ps_menu_ends_with_song)
    var remainingLabel by remember { mutableStateOf("") }
    LaunchedEffect(sleepTimer.triggerTime, sleepTimer.pauseWhenSongEnd, endsWithSongLabel) {
        while (true) {
            remainingLabel = when {
                sleepTimer.pauseWhenSongEnd -> endsWithSongLabel
                sleepTimer.triggerTime > 0L -> {
                    val left = sleepTimer.triggerTime - System.currentTimeMillis()
                    if (left <= 0L) "" else formatRemaining(left)
                }
                else -> ""
            }
            if (remainingLabel.isEmpty() || sleepTimer.pauseWhenSongEnd) break
            kotlinx.coroutines.delay(1000)
        }
    }
    // a paused timer doesn't count down, so it needs no ticking label
    val pausedLabel = if (sleepTimer.isPaused) {
        stringResource(R.string.sleep_timer_paused_left, formatRemaining(sleepTimer.remainingMillisWhenPaused))
    } else null

    MenuRow(
        icon = R.drawable.podium_sleep,
        title = stringResource(R.string.sleep_timer),
        onClick = onClick,
        trailing = {
            val label = pausedLabel ?: when {
                remainingLabel.isEmpty() -> null
                sleepTimer.pauseWhenSongEnd -> remainingLabel
                else -> stringResource(R.string.ps_menu_remaining, remainingLabel)
            }
            if (label != null) {
                Text(
                    text = label,
                    color = OpusSecondaryForeground,
                    fontSize = 12.sp,
                )
            }
        },
    )
}

internal fun formatRemaining(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return when {
        h > 0 -> "${h}h ${m}m"
        m > 0 -> "${m}m ${s}s"
        else -> "${s}s"
    }
}

@Composable
internal fun DeviceVolumeRow() {
    val context = LocalContext.current
    val service = LocalPlayerConnection.current?.service
    val outputs = service?.audioOutputs
    val devices by remember(outputs) {
        outputs?.devices ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())
    }.collectAsState()
    val cast = service?.castConnectionHandler
    val isCasting by remember(cast) {
        cast?.isCasting ?: kotlinx.coroutines.flow.MutableStateFlow(false)
    }.collectAsState()
    val castName by remember(cast) {
        cast?.castDeviceName ?: kotlinx.coroutines.flow.MutableStateFlow(null)
    }.collectAsState()
    val routedId = com.mochyy.mochymusic.ui.player.info.observedRoute(service, isCasting)
    val outputName = castName?.takeIf { isCasting && it.isNotBlank() }
        ?: devices.firstOrNull { it.id == routedId }?.name?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.signal_unknown)
    val audioManager = remember {
        context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
    }
    val maxVolume = remember {
        audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    var volume by remember {
        mutableStateOf(
            audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC).toFloat() / maxVolume
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SheetIcon(R.drawable.podium_volume_up)
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = outputName,
                color = OpusForeground,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.podium_volume_down),
                contentDescription = null,
                tint = OpusSecondaryForeground,
                modifier = Modifier.size(16.dp),
            )
            LineSlider(
                value = volume,
                onValueChange = { next ->
                    volume = next
                    audioManager.setStreamVolume(
                        android.media.AudioManager.STREAM_MUSIC,
                        (next * maxVolume).toInt(),
                        0,
                    )
                },
                modifier = Modifier.weight(1f),
                trackHeight = 4.dp,
                thumbVisible = true,
            )
            Icon(
                painter = painterResource(R.drawable.podium_volume_up),
                contentDescription = null,
                tint = OpusSecondaryForeground,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
