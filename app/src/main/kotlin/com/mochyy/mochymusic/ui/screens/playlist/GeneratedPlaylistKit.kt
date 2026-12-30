// GeneratedPlaylistKit.kt
//
// The pages the app puts together itself (Recently played, Most played, History, My Top, the
// cache, Home's section pages). They have no cover of their own, so they're the playlist page with
// the cover taken out: the title block sits at the top, the theme colour from the first song sinks
// into black down the screen, the collapsed pill is a full capsule with a round cover, and search
// is the Library's capsule under the buttons instead of a toolbar.

package com.mochyy.mochymusic.ui.screens.playlist

import com.mochyy.mochymusic.ui.component.detail.CollectionBackdrop
import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.OpusPanel
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import com.mochyy.mochymusic.ui.component.detail.LocalCollectionText
import com.mochyy.mochymusic.ui.theme.OpusForeground
import com.mochyy.mochymusic.ui.theme.artworkForeground
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import com.mochyy.mochymusic.ui.component.detail.collectionSearchBar
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.detail.CreatorUi
import com.mochyy.mochymusic.ui.component.detail.CollectionBackStyle
import com.mochyy.mochymusic.ui.component.detail.CollectionPresentation
import com.mochyy.mochymusic.ui.component.detail.PlaylistDetailScaffold
import com.mochyy.mochymusic.ui.component.detail.PlaylistHeader
import com.mochyy.mochymusic.ui.component.detail.PlaylistInset
import com.mochyy.mochymusic.ui.component.detail.PlaylistModeBar
import com.mochyy.mochymusic.ui.component.detail.PlaylistStatsStyle
import com.mochyy.mochymusic.ui.component.detail.SectionTitleStyle
import com.mochyy.mochymusic.ui.component.detail.playlistCompactHeaderHeight
import com.mochyy.mochymusic.ui.screens.search.SearchFieldHeight
import com.mochyy.mochymusic.ui.component.RemoteFocus
import kotlinx.coroutines.launch

/**
 * the frame every generated page sits in. [rows] fills the list under the header; the header,
 * with its search capsule, stays put while you type so the field never loses focus.
 */
@Composable
fun GeneratedPlaylistPage(
    title: String,
    coverUrl: String?,
    stats: String,
    lazyListState: LazyListState,
    contentPadding: PaddingValues,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    onShuffleClick: () -> Unit,
    query: TextFieldValue,
    onQueryChange: (TextFieldValue) -> Unit,
    searchPlaceholder: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    creator: String? = null,
    onMoreClick: (() -> Unit)? = null,
    sortControl: (@Composable () -> Unit)? = null,
    modeBar: PlaylistModeBar? = null,
    searchOpen: Boolean? = null,
    onOpenSearch: (() -> Unit)? = null,
    onCloseSearch: (() -> Unit)? = null,
    overlay: @Composable BoxScope.() -> Unit = {},
    shuffleSelected: Boolean? = null,
    useLibraryHeaderBackdrop: Boolean = false,
    presentation: CollectionPresentation = CollectionPresentation.Existing,
    indexBackdrop: CollectionBackdrop? = null,
    immersiveArtworkUrl: String? = null,
    immersiveSectionCount: Int? = null,
    rows: LazyListScope.() -> Unit,
) {
    var internalSearchOpen by rememberSaveable { mutableStateOf(false) }
    val searching = searchOpen ?: internalSearchOpen
    val searchBar = collectionSearchBar(searching, query, onQueryChange, {
        internalSearchOpen = false
        onQueryChange(TextFieldValue())
        onCloseSearch?.invoke()
    }, lazyListState, searchPlaceholder)
    PlaylistDetailScaffold(
        supportsImmersiveCover = true,
        immersiveSectionCount = immersiveSectionCount,
        immersiveArtworkUrl = immersiveArtworkUrl,
        useLibraryHeaderBackdrop = useLibraryHeaderBackdrop,
        presentation = presentation,
        indexBackdrop = indexBackdrop,
        sideBySide = presentation != CollectionPresentation.Songs,
        headerBackStyle = CollectionBackStyle.Plain,
        sharedElementKey = null,
        coverUrl = coverUrl,
        lazyListState = lazyListState,
        onBackClick = onBackClick,
        modifier = modifier,
        onMoreClick = onMoreClick,
        showCover = false,
        fadeArtworkToSurface = coverUrl != null,
        roundCapsule = true,
        headerHeight = playlistCompactHeaderHeight(),
        contentPadding = contentPadding,
        barTitle = title,
        topBarOverride = searchBar,
        modeBar = modeBar,
        overlay = overlay,
    ) {
        if (!searching) item(key = "generated_header", contentType = "header") {
            PlaylistHeader(
                title = title,
                creators = listOfNotNull(creator?.takeIf { it.isNotBlank() }?.let { CreatorUi(name = it) }),
                stats = stats,
                isPlaying = isPlaying,
                onPlayClick = onPlayClick,
                onShuffleClick = onShuffleClick,
                shuffleSelected = shuffleSelected,
                sortControl = sortControl,
                compact = true,
                onSearchClick = {
                    internalSearchOpen = true
                    onOpenSearch?.invoke()
                },
            )
        }
        rows()
    }
}

internal inline fun <T> Iterable<T>.headingsBeforeThirdTrack(isHeading: (T) -> Boolean): Int {
    var tracks = 0
    var headers = 0
    for (row in this) {
        if (isHeading(row)) headers++ else if (++tracks == 3) break
    }
    return headers
}

@Composable
fun GeneratedGroupHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = SectionTitleStyle,
        color = LocalCollectionText.current?.primary ?: OpusForeground,
        maxLines = 1,
        modifier = modifier.padding(start = PlaylistInset, end = PlaylistInset, top = 22.dp, bottom = 6.dp),
    )
}

/** what a search that matches nothing says */
@Composable
fun GeneratedNoResults(query: String, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.platform_generated_empty, query),
        style = PlaylistStatsStyle.copy(fontSize = 13.sp),
        color = LocalCollectionText.current?.secondary ?: opusColor(Color.White.copy(alpha = 0.6f), OpusSecondaryForeground),
        modifier = modifier.padding(horizontal = PlaylistInset, vertical = 24.dp),
    )
}

/** "21 songs · 1h 23m" */
@Composable
fun generatedStats(songCount: Int, totalSeconds: Int): String {
    val count = pluralStringResource(R.plurals.pc_detail_songs, songCount, songCount)
    if (totalSeconds <= 0) return count
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val duration = if (hours > 0) {
        stringResource(R.string.platform_duration_hours_minutes, hours, minutes)
    } else {
        stringResource(R.string.platform_duration_minutes, minutes)
    }
    return stringResource(R.string.platform_stats_pair, count, duration)
}

private val OnTheirWay = setOf(
    androidx.media3.exoplayer.offline.Download.STATE_QUEUED,
    androidx.media3.exoplayer.offline.Download.STATE_DOWNLOADING,
    androidx.media3.exoplayer.offline.Download.STATE_COMPLETED,
)

/** all downloaded, some on their way, or neither, for the ••• menu's download line */
@Composable
fun rememberSongsDownloadState(songIds: List<String>): Int {
    val downloadUtil = com.mochyy.mochymusic.LocalDownloadUtil.current
    var state by remember { mutableStateOf(androidx.media3.exoplayer.offline.Download.STATE_STOPPED) }
    androidx.compose.runtime.LaunchedEffect(songIds) {
        if (songIds.isEmpty()) return@LaunchedEffect
        // walked off the main thread: liked songs can run to thousands and the map changes with every song that finishes
        downloadUtil.downloads.collect { downloads ->
            state = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                when {
                    songIds.all { downloads[it]?.state == androidx.media3.exoplayer.offline.Download.STATE_COMPLETED } ->
                        androidx.media3.exoplayer.offline.Download.STATE_COMPLETED
                    songIds.all { downloads[it]?.state in OnTheirWay } -> androidx.media3.exoplayer.offline.Download.STATE_DOWNLOADING
                    else -> androidx.media3.exoplayer.offline.Download.STATE_STOPPED
                }
            }
        }
    }
    return state
}

/** what the menu's download line does from each state: start them, or take them back off */
fun toggleSongsDownload(
    context: android.content.Context,
    songs: List<com.mochyy.mochymusic.db.entities.Song>,
    state: Int,
) {
    val service = com.mochyy.mochymusic.playback.ExoDownloadService::class.java
    if (state == androidx.media3.exoplayer.offline.Download.STATE_COMPLETED ||
        state == androidx.media3.exoplayer.offline.Download.STATE_DOWNLOADING
    ) {
        songs.forEach { androidx.media3.exoplayer.offline.DownloadService.sendRemoveDownload(context, service, it.song.id, false) }
    } else {
        songs.forEach { song ->
            val request = androidx.media3.exoplayer.offline.DownloadRequest
                .Builder(song.song.id, android.net.Uri.parse(song.song.id))
                .setCustomCacheKey(song.song.id)
                .setData(song.song.title.toByteArray())
                .build()
            androidx.media3.exoplayer.offline.DownloadService.sendAddDownload(context, service, request, false)
        }
    }
}
