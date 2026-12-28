// LibraryMoreTabs.kt
//
// The Library's History and Genres tabs: the last few days of what you played, and the genres of
// everything you keep or play, each with a way into its full page.

package com.mochyy.mochymusic.ui.screens.library

import com.mochyy.mochymusic.ui.component.homeArtwork
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import com.mochyy.mochymusic.ui.component.opusCardShadow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.db.entities.EventWithSong
import com.mochyy.mochymusic.extensions.toMediaItem
import com.mochyy.mochymusic.models.MediaMetadata
import com.mochyy.mochymusic.playback.PlayerConnection
import com.mochyy.mochymusic.playback.queues.ListQueue
import com.mochyy.mochymusic.ui.screens.historyDayHeading
import com.mochyy.mochymusic.ui.screens.search.SearchHorizontalPadding
import com.mochyy.mochymusic.ui.screens.search.SearchLoadingDots
import com.mochyy.mochymusic.viewmodels.LocalGenre
import com.mochyy.mochymusic.viewmodels.localGenreRoute
import java.time.LocalDate

private const val HistoryDays = 3
private const val HistoryPerDay = 8

/** the last few days of plays, a handful each, under a card that opens all of History */
fun LazyListScope.libraryHistoryTab(
    events: Map<LocalDate, List<EventWithSong>>?,
    nowPlaying: State<MediaMetadata?>?,
    isPlaying: State<Boolean>?,
    player: PlayerConnection?,
    navController: NavController,
) {
    if (events == null) {
        item(key = "history_loading") {
            Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { SearchLoadingDots() }
        }
        return
    }
    if (events.isEmpty()) {
        item(key = "history_empty") { LibraryEmptyState(text = stringResource(R.string.lib_history_empty)) }
        return
    }
    val days = events.entries.take(HistoryDays).map { (day, plays) -> day to plays.take(HistoryPerDay) }
    // a tap plays what this tab shows, from that song on, like History does with all of it
    val shown = days.flatMap { (_, plays) -> plays.map { it.song } }
    item(key = "history_all") {
        LibraryWideCard(
            title = stringResource(R.string.lib_history_all),
            count = null,
            covers = shown.take(4).map { it.song.thumbnailUrl },
            onClick = { navController.navigate("history") },
            modifier = Modifier.padding(horizontal = SearchHorizontalPadding),
        )
        Spacer(Modifier.height(8.dp))
    }
    days.forEach { (day, plays) ->
        item(key = "history_day_$day", contentType = "historyDay") {
            Spacer(Modifier.height(13.dp))
            LibrarySectionTitle(historyDayHeading(day))
            Spacer(Modifier.height(7.dp))
            val shape = RoundedCornerShape(16.dp)
            Column(
                Modifier.fillMaxWidth().padding(horizontal = SearchHorizontalPadding)
                    .clip(shape).background(LibraryCardSurface).border(1.dp, LibraryCardBorder, shape),
            ) {
                plays.forEachIndexed { index, play ->
                    if (index > 0) HorizontalDivider(color = LibraryCardBorder)
                    androidx.compose.runtime.key(play.event.id) {
                        val song = play.song
                        val active = song.id == nowPlaying?.value?.id
                        LibraryListRow(
                            title = song.song.title,
                            subtitle = song.artists.joinToString { it.name }.ifBlank { null },
                            thumbnailUrl = song.song.thumbnailUrl,
                            isActive = active,
                            isPlaying = active && isPlaying?.value == true,
                            songId = song.id,
                            compact = true,
                            onClick = {
                                if (active) {
                                    player?.togglePlayPause()
                                } else {
                                    player?.playQueue(
                                        ListQueue(items = shown.map { it.toMediaItem() }, startIndex = shown.indexOf(song).coerceAtLeast(0)),
                                    )
                                }
                            },
                            onLongClick = { navController.navigate("history") },
                        )
                    }
                }
            }
        }
    }
}

/** The genre grid always shows the library's own covers and opens the same filtered collections. */
fun LazyListScope.libraryGenresTab(genres: List<LocalGenre>?, navController: NavController) {
    if (genres == null) {
        item(key = "genres_loading") {
            Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { SearchLoadingDots() }
        }
        return
    }
    if (genres.isEmpty()) {
        item(key = "genres_empty") { LibraryEmptyState(text = stringResource(R.string.lib_genres_local_empty)) }
        return
    }
    items(genres.chunked(2), key = { "genre_${it.first().name}" }, contentType = { "genreTiles" }) { pair ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = SearchHorizontalPadding).padding(bottom = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            pair.forEach { genre ->
                GenreTile(genre, Modifier.weight(1f), wide = pair.size == 1) { navController.navigate(localGenreRoute(genre.name)) }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GenreTile(genre: LocalGenre, modifier: Modifier, wide: Boolean, onOpen: () -> Unit) {
    val cover = genre.songs.firstNotNullOfOrNull { it.song.thumbnailUrl?.takeIf(String::isNotEmpty) }
    Box(
        modifier
            .heightIn(min = if (wide) 82.dp else 101.dp)
            .opusCardShadow(RoundedCornerShape(15.dp))
            .homeArtwork(RoundedCornerShape(15.dp))
            .background(Color(0xFF242428))
            .border(1.dp, LibraryCardBorder, RoundedCornerShape(15.dp))
            .combinedClickable(onClick = onOpen, onLongClick = onOpen),
    ) {
        if (cover != null) {
            AsyncImage(cover, null, modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(0f to Color.Transparent, 0.47f to Color.Black.copy(alpha = 0.18f), 1f to Color.Black.copy(alpha = 0.91f))
            ),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(10.dp)) {
            Text(genre.name, color = Color.White, fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold)
            Text(
                pluralStringResource(R.plurals.n_song, genre.songs.size, genre.songs.size),
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 11.sp,
                lineHeight = 14.sp,
            )
        }
    }
}
