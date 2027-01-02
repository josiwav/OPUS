// SongDetailsSheet.kt

package com.mochyy.mochymusic.ui.player.menu

import com.mochyy.mochymusic.ui.component.SheetControlFill
import com.mochyy.mochymusic.ui.component.homeArtwork
import com.mochyy.mochymusic.models.displayCredits
import com.mochyy.mochymusic.utils.rememberArtistPortrait

import com.mochyy.mochymusic.ui.theme.OpusForeground
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.displayReleaseKind
import com.mochyy.mochymusic.models.MediaMetadata
import com.mochyy.mochymusic.models.ResolvedSongCredits
import com.mochyy.mochymusic.models.isProviderRecording
import com.mochyy.mochymusic.models.rememberRecordingPresentation
import com.mochyy.mochymusic.songedit.SongEdits
import com.mochyy.mochymusic.ui.player.info.AboutPreviewCard
import com.mochyy.mochymusic.ui.player.info.SongAbout
import com.mochyy.mochymusic.ui.player.info.SongAboutLoader
import com.mochyy.mochymusic.ui.utils.resize
import com.music.innertube.YouTube
import com.music.innertube.models.ReleaseKind
import com.music.innertube.models.Artist
import com.music.innertube.models.releaseKindFor
import com.music.innertube.pages.isYouTubeArtistProfileId
import com.music.innertube.pages.linkPerformerProfiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import com.mochyy.mochymusic.ui.component.RemoteFocus
import com.mochyy.mochymusic.ui.component.sheetHandleRoom

internal fun MediaMetadata.profileIdFor(artist: MediaMetadata.Artist): String? =
    artist.id?.takeIf { id ->
        id.isNotBlank() && (!isProviderRecording(this.id, localUri) ||
            id.isYouTubeArtistProfileId() || id.startsWith("FEmusic_library_privately_owned_artist"))
    }

@Composable
internal fun rememberCreditedTrack(metadata: MediaMetadata): MediaMetadata {
    val track = rememberRecordingPresentation(metadata)
    val database = LocalDatabase.current
    val resolved = key(track.id) {
        remember(track.id) { ResolvedSongCredits.follow(track.id) }.collectAsState(initial = null).value
    }
    val stored by remember(database, track.id) { database.song(track.id) }.collectAsState(initial = null)
    val credits = when {
        SongEdits.of(track.id)?.artistList != null || !isProviderRecording(track.id, track.localUri) -> track.artists
        else -> {
            val current = track.displayCredits.map { Artist(it.name, it.id) }
            val saved = stored?.takeIf { it.id == track.id }?.artists.orEmpty().map { Artist(it.name, it.id) }
            // A later performer response may supply names without browse IDs. Keep the exact
            // recording's known profile links and keep an unlinked credit visible.
            val playing = track.artists.map { Artist(it.name, it.id) }
            val performers = com.music.innertube.pages.mergeSongCredits(
                resolved?.artists.orEmpty().ifEmpty { current }, playing,
            )
            linkPerformerProfiles(performers.ifEmpty { saved }, current + playing + saved)
                .map { MediaMetadata.Artist(it.id, it.name) }
        }
    }
    return track.copy(artists = credits)
}

/** tapping the player's title opens this: the song, a few lines about it, its artists and album, then about song and stream info */
@Composable
fun SongDetailsSheet(
    onDismiss: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val metadata by playerConnection.mediaMetadata.collectAsState()
    val song = rememberCreditedTrack(metadata ?: return)
    val database = LocalDatabase.current
    // stream info is about the song really playing: until a stream is found for it there's nothing to show
    val streaming by remember(song.id) {
        playerConnection.service.playingFrom.map { it.containsKey(song.id) }.distinctUntilChanged()
    }.collectAsState(initial = false)
    val context = LocalContext.current
    // loaded here, so the card under the song and the about sheet share one lookup and the sheet opens already filled
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val about = key(song.id, locale) {
        remember(song.id, locale) { SongAboutLoader.load(song, database, context.applicationContext, locale) }
            .collectAsState(initial = SongAbout(artist = song.artists.joinToString(", ") { it.name })).value
    }

    var showAbout by remember(song.id) { mutableStateOf(false) }
    var showStream by remember(song.id) { mutableStateOf(false) }
    // Shared by this sheet and the about sheet, so the about sheet stacks on this one (it shrinks
    // back and peeks its handle above) instead of opening over it as a second dimmed sheet.
    val stack = rememberMenuSheetStack()

    CompositionLocalProvider(LocalMenuSheetStack provides stack) {
        MenuSheetSurface(onDismiss = onDismiss, wrapHeight = true) { _ ->
            val closeSheet = LocalMenuSheetClose.current
            SheetColumn {
                SongHeader(song)
                Spacer(modifier = Modifier.height(18.dp))
                key(song.id) { AboutPreviewCard(about, onOpen = { showAbout = true }) }
                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    song.artists.forEach { artist ->
                        val artistId = song.profileIdFor(artist) ?: return@forEach
                        key(artistId, artist.name) {
                            val avatar = rememberArtistAvatar(artistId, artist.name)
                            DetailRow(
                                title = stringResource(R.string.opus_go_artist_profile, artist.name),
                                enabled = true,
                                onClick = { onOpenArtist(artistId) },
                            ) {
                                DetailImage(url = avatar, shape = CircleShape, placeholder = R.drawable.podium_person)
                            }
                        }
                    }
                    song.album?.let { album ->
                        val release by rememberDetailsRelease(album.id, album.title, song.thumbnailUrl, includeCover = true)
                        DetailRow(
                            title = stringResource(com.mochyy.mochymusic.ui.component.viewReleaseLabel(release.kind)),
                            onClick = { onOpenAlbum(album.id) },
                        ) {
                            DetailImage(
                                url = release.cover?.resize(120, 120),
                                shape = RoundedCornerShape(7.dp),
                                placeholder = R.drawable.podium_album,
                            )
                        }
                    }
                    DetailRow(
                        title = stringResource(R.string.ps_details_about_song),
                        onClick = { showAbout = true },
                    ) {
                        DetailGlyph(R.drawable.podium_credits)
                    }
                    DetailRow(
                        title = stringResource(R.string.ps_details_stream_info),
                        enabled = streaming,
                        onClick = { showStream = true },
                    ) {
                        DetailGlyph(R.drawable.graphic_eq)
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
                DoneButton(onClick = closeSheet)
            }
        }

        if (showAbout) {
            com.mochyy.mochymusic.ui.player.info.AboutSongSheet(
                song = song,
                about = about,
                onDismiss = { showAbout = false },
                onOpenArtist = onOpenArtist,
            )
        }
        if (showStream) {
            com.mochyy.mochymusic.ui.player.info.StreamInfoSheet(onDismiss = { showStream = false })
        }
    }
}

@Composable
private fun ColumnScope.SheetColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f, fill = false)
            // the full video mode's card is only as tall as the phone is wide, so the rows scroll there
            .verticalScroll(rememberScrollState())
            .padding(top = sheetHandleRoom())
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 22.dp),
        content = content,
    )
}

/** The song itself at the top of the song's sheets, like the player's action menu has it. */
@Composable
internal fun SongHeader(song: MediaMetadata) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        AsyncImage(
            model = song.thumbnailUrl?.resize(240, 240),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(52.dp)
                .homeArtwork(RoundedCornerShape(com.mochyy.mochymusic.constants.ThumbnailCornerRadius))
                .background(SheetControlFill),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = OpusForeground,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                // two lines before it gives up: long titles and features were cut halfway through a word
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val artists = song.artists.joinToString(", ") { it.name }
            if (artists.isNotBlank()) {
                Text(
                    text = artists,
                    color = com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val DetailImageSize = 28.dp

/** A row of the details sheet: the picture it's about, then what tapping it does. */
@Composable
private fun DetailRow(
    title: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    leading: @Composable () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .clip(RoundedCornerShape(16.dp))
            .background(MenuRowSurface)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = RemoteFocus,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        leading()
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            color = OpusForeground,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** a row's white square with a glyph on it, for the rows that aren't a person or a cover */
@Composable
private fun DetailGlyph(icon: Int) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(DetailImageSize)
            .clip(RoundedCornerShape(7.dp))
            .background(Color.White.copy(alpha = 0.9f)),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = Color.Black.copy(alpha = 0.75f),
            modifier = Modifier.size(16.dp),
        )
    }
}

/** A photo or cover in a row; the glyph shows until (or instead of, if there's none) it loads. */
@Composable
private fun DetailImage(url: String?, shape: Shape, placeholder: Int) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(DetailImageSize)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.9f)),
    ) {
        Icon(
            painter = painterResource(placeholder),
            contentDescription = null,
            tint = Color.Black.copy(alpha = 0.6f),
            modifier = Modifier.size(16.dp),
        )
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(DetailImageSize),
            )
        }
    }
}

/** The mock's "done": a full-width pill, lighter than the rows so it reads as the way out. */
@Composable
private fun DoneButton(onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(50))
            .background(SheetControlFill)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = RemoteFocus,
                onClick = onClick,
            ),
    ) {
        Text(text = stringResource(R.string.ps_offset_done), color = OpusForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

/** Artist id -> photo url, for this run: the sheet asks again every time it opens. */

/**
 * Use the provider's profile photos for this artist, retaining the user's local artwork.
 */
@Composable
private fun rememberArtistAvatar(artistId: String, artistName: String): String? {
    val database = LocalDatabase.current
    val stored by produceState<com.mochyy.mochymusic.db.entities.ArtistEntity?>(null, artistId) {
        value = database.artist(artistId).first()?.artist
    }
    return rememberArtistPortrait(artistId, artistName, stored?.thumbnailUrl)?.resize(120, 120)
}

/** Prefer the album's artwork, even when the track is a video or has its own thumbnail. */
internal data class DetailsRelease(val kind: ReleaseKind, val cover: String?)

@Composable
internal fun rememberDetailsRelease(
    id: String,
    title: String,
    fallback: String? = null,
    includeCover: Boolean = false,
): State<DetailsRelease> {
    val database = LocalDatabase.current
    val known = releaseKindFor(id, title)
    return key(id, title, fallback, includeCover, database) {
        produceState(DetailsRelease(known, fallback)) {
            val album = database.album(id).first()?.album
            val storedKind = album?.displayReleaseKind()?.takeUnless { it == ReleaseKind.UNKNOWN } ?: known
            val storedCover = album?.thumbnailUrl?.takeIf { it.isNotBlank() }
            value = DetailsRelease(storedKind, storedCover ?: fallback)
            if (id.startsWith("MPRE") && !com.mochyy.mochymusic.utils.OfflineMode.isOn &&
                (storedKind == ReleaseKind.UNKNOWN || includeCover && storedCover == null)
            ) {
                val fetched = YouTube.album(id, withSongs = false).getOrNull()?.album ?: return@produceState
                value = DetailsRelease(
                    fetched.releaseKind.takeUnless { it == ReleaseKind.UNKNOWN } ?: storedKind,
                    storedCover ?: fetched.thumbnail.takeIf { it.isNotBlank() } ?: fallback,
                )
            }
        }
    }
}
