package com.mochyy.mochymusic.ui.screens.profile

import com.mochyy.mochymusic.ui.theme.opusColor
import com.mochyy.mochymusic.ui.theme.OpusPanel
import com.mochyy.mochymusic.ui.theme.OpusSecondaryForeground
import com.mochyy.mochymusic.ui.theme.OpusForeground
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.db.entities.Playlist
import com.mochyy.mochymusic.db.entities.Song
import com.mochyy.mochymusic.models.toMediaMetadata
import com.mochyy.mochymusic.playback.queues.YouTubeQueue
import com.mochyy.mochymusic.ui.component.HomeCardCornerRadius
import com.mochyy.mochymusic.ui.component.HomeCardHighlight
import com.mochyy.mochymusic.ui.component.HomeCardSpacing
import com.mochyy.mochymusic.ui.component.HomeContentInset
import com.mochyy.mochymusic.ui.component.HomeCoverCard
import com.mochyy.mochymusic.ui.component.HomeSectionTitle
import com.mochyy.mochymusic.ui.component.LikedSongsThumbnail
import com.mochyy.mochymusic.ui.component.LocalMenuState
import com.mochyy.mochymusic.ui.component.LocalZoomOutOverlayState
import com.mochyy.mochymusic.ui.component.OdometerNumber
import com.mochyy.mochymusic.ui.component.containerTransformSource
import com.mochyy.mochymusic.ui.component.PlaylistThumbnail
import com.mochyy.mochymusic.ui.component.homeCardSize
import com.mochyy.mochymusic.ui.menu.ArtistMenu
import com.mochyy.mochymusic.ui.menu.SongMenu
import com.mochyy.mochymusic.ui.screens.settings.figureSp
import com.mochyy.mochymusic.ui.screens.setup.onboarding.idCardName
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.ui.utils.stableSystemBars
import com.mochyy.mochymusic.viewmodels.ListenTotal
import com.mochyy.mochymusic.viewmodels.UserProfileViewModel

internal val ProfilePhotoSize = 98.dp
internal val ProfilePhotoGrey = Color(0xFF4F4F4F)

// both match the ID card's name and number (weight, tracking), so the copies flying between them
// are the same text at both ends, only bigger or smaller
private val ProfileNameStyleCache = com.mochyy.mochymusic.ui.theme.headingTextStyle(
    TextStyle(fontWeight = FontWeight.Bold, fontSize = 48.sp, lineHeight = 1.1.em, letterSpacing = (-0.05).em, color = Color.White),
)
internal val ProfileNameStyle: TextStyle get() = ProfileNameStyleCache.current()

internal val ProfileTagStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.sp,
    letterSpacing = (-0.05).em,
    color = Color(0xFFB5B5B5),
)

internal fun profileTag(cardNumber: String) = "PROFILE USR#$cardNumber"

private val ProfileBlue: Color
    @Composable get() = opusColor(Color(0xFFBCD7FB), Color(0xFF285890))

private val EmptyStyleCache = com.mochyy.mochymusic.ui.theme.globalTextStyle(
    TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp, color = Color.White.copy(alpha = 0.45f)),
)
private val EmptyStyle: TextStyle get() = EmptyStyleCache.current()

@Composable
internal fun UserProfilePage(
    state: ProfileMorphState,
    username: String,
    photo: Any?,
    cardNumber: String,
    nameStyle: TextStyle,
    navController: NavController,
    viewModel: UserProfileViewModel,
) {
    val popup = LocalZoomOutOverlayState.current
    val statusBarTop = WindowInsets.stableSystemBars.asPaddingValues().calculateTopPadding()
    val name = idCardName(username)
    val openEditor = { popup.showEditProfileSheet(currentName = username, currentPhoto = photo) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(statusBarTop + 19.dp))
        val avatarEdge = ProfileBlue.copy(alpha = 0.16f)
        Box(
            Modifier.size(ProfilePhotoSize + 8.dp).border(1.dp, avatarEdge, CircleShape).padding(4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier.size(ProfilePhotoSize)
                    .onPlaced { state.target.photo = it }
                    .landedOnly(state)
                    .clip(CircleShape)
                    .background(ProfileBlue.copy(alpha = 0.10f))
                    .border(1.dp, avatarEdge, CircleShape)
                    .padding(5.dp)
                    .border(1.dp, avatarEdge, CircleShape)
                    .clip(CircleShape)
                    .clickable(onClick = openEditor),
                contentAlignment = Alignment.Center,
            ) {
                if (photo != null) {
                    AsyncImage(
                        model = photo, contentDescription = stringResource(R.string.profile_picture_cd),
                        contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(painterResource(R.drawable.podium_person), stringResource(R.string.profile_picture_cd),
                        tint = ProfileBlue, modifier = Modifier.size(34.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = name,
            style = nameStyle,
            color = OpusForeground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { state.target.nameLayout = it },
            modifier = Modifier.padding(horizontal = HomeContentInset)
                .onPlaced { state.target.name = it }.landedOnly(state),
        )
        Spacer(Modifier.height(5.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = HomeContentInset),
        ) {
            EditProfilePill(openEditor, Modifier.reveal(state, row = 0))
            Text(
                text = stringResource(R.string.profile_tag, cardNumber),
                style = ProfileTagStyle,
                color = OpusSecondaryForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { state.target.numberLayout = it },
                modifier = Modifier.onPlaced { state.target.number = it }.landedOnly(state),
            )
        }
        Spacer(Modifier.height(21.dp))
        ListensRow(state, viewModel, onOpenStats = { navController.navigate("stats") })
        Spacer(Modifier.height(15.dp))
        RecentSection(state, viewModel, navController)
        Spacer(Modifier.height(14.dp))
        PlaylistsSection(state, viewModel, navController)
        Spacer(Modifier.height(17.dp))
        ArtistsSection(state, viewModel, navController)
        Spacer(Modifier.height(180.dp))
    }
}

/** Hidden until the flying copy of this part has landed on it. */
private fun Modifier.landedOnly(state: ProfileMorphState): Modifier = graphicsLayer {
    alpha = if (state.isOpen) 1f else 0f
}

@Composable
private fun EditProfilePill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(9.dp)
    Row(
        modifier = modifier.clip(shape)
            .background(opusColor(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.63f)))
            .border(1.dp, OpusForeground.copy(alpha = 0.13f), shape)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.edit), null, tint = OpusForeground, modifier = Modifier.size(14.dp))
        Text(stringResource(R.string.profile_edit_button), color = OpusForeground, fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    }
}

@Composable
private fun ListensRow(state: ProfileMorphState, viewModel: UserProfileViewModel, onOpenStats: () -> Unit) {
    val totals by viewModel.listens.collectAsState()
    val entries = totals ?: ListenTotal.Placeholder
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val total = entries.getOrElse(selected) { entries.first() }
    val (timeValue, timeUnit) = total.timeFigure()
    val edge = ProfileBlue.copy(alpha = 0.17f)
    Column(
        Modifier.fillMaxWidth().reveal(state, row = 2).padding(horizontal = HomeContentInset)
            .background(Brush.horizontalGradient(listOf(ProfileBlue.copy(alpha = 0.07f),
                opusColor(Color(0xFF9D83F2), Color(0xFF8E6ED3)).copy(alpha = 0.15f)))),
    ) {
        HorizontalDivider(color = edge)
        Row(
            Modifier.fillMaxWidth().padding(top = 9.dp, start = 2.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.profile_total_listens), color = OpusForeground, fontFamily = InterFontFamily,
                fontSize = 15.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                entries.forEachIndexed { index, scope ->
                    val shape = RoundedCornerShape(6.dp)
                    Text(
                        profilePeriodLabel(index, scope.label),
                        fontFamily = InterFontFamily, fontSize = 11.sp,
                        color = if (index == selected) ProfileBlue else OpusSecondaryForeground,
                        modifier = Modifier.clip(shape)
                            .background(if (index == selected) ProfileBlue.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable(onClick = { selected = index }).padding(horizontal = 7.dp, vertical = 6.dp),
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onOpenStats).padding(start = 2.dp, top = 5.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ListensFigure(total.songs.toString(), pluralStringResource(R.plurals.profile_unit_songs, total.songs), Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(31.dp).background(edge))
            ListensFigure(timeValue, timeUnit, Modifier.weight(1f))
        }
        HorizontalDivider(color = edge)
    }
}

@Composable
private fun profilePeriodLabel(index: Int, fallback: String): String = when (index) {
    0 -> stringResource(R.string.all_time)
    1 -> stringResource(R.string.rc_stats_kind_month)
    2 -> stringResource(R.string.this_week)
    else -> fallback
}

/** Long counts step down a size to keep space for the unit. */
@Composable
private fun ListensFigure(value: String, unit: String, modifier: Modifier = Modifier) {
    val k = when {
        value.length >= 5 -> 0.7f
        value.length == 4 -> 0.8f
        value.length == 3 -> 0.9f
        else -> 1f
    }
    Row(verticalAlignment = Alignment.Bottom, modifier = modifier) {
        OdometerNumber(
            value = value,
            fontSize = figureSp(37f * k),
            fontWeight = FontWeight.Bold,
            fontFamily = InterFontFamily,
            color = ProfileBlue,
            letterSpacing = (-2).sp,
        )
        Text(
            text = unit,
            style = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.Medium, fontSize = figureSp(11f * k), color = OpusSecondaryForeground),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp, bottom = (6 * k).dp),
        )
    }
}

/** "26 Hours", or "42 Mins" while it's still under an hour. */
@Composable
private fun ListenTotal.timeFigure(): Pair<String, String> {
    val minutes = playTimeMs / 60_000L
    if (minutes < 60) return minutes.toString() to pluralStringResource(R.plurals.profile_unit_minutes, minutes.toInt())
    val hours = minutes / 60
    return hours.toString() to pluralStringResource(R.plurals.profile_unit_hours, hours.toInt())
}

// ---- Rows of covers ---------------------------------------------------------------------------

/** A titled row of covers, the same cards and spacing as Home. */
@Composable
private fun <T> ProfileSection(
    title: String,
    state: ProfileMorphState,
    row: Int,
    items: List<T>?,
    key: (T) -> Any,
    emptyText: String,
    card: @Composable (item: T, order: Int) -> Unit,
) {
    HomeSectionTitle(title = title, modifier = Modifier.reveal(state, row))
    when {
        // not loaded yet: hold the row's height so nothing under it jumps when it arrives
        items == null -> Spacer(Modifier.height(homeCardSize() + 44.dp))
        items.isEmpty() -> Text(
            text = emptyText,
            style = EmptyStyle.copy(color = opusColor(EmptyStyle.color, OpusSecondaryForeground)),
            modifier = Modifier
                .reveal(state, row, order = 1)
                .padding(horizontal = HomeContentInset, vertical = 6.dp),
        )
        else -> LazyRow(
            contentPadding = PaddingValues(horizontal = HomeContentInset),
            horizontalArrangement = Arrangement.spacedBy(HomeCardSpacing),
        ) {
            itemsIndexed(items, key = { _, item -> key(item) }) { index, item -> card(item, index) }
        }
    }
}

@Composable
private fun RecentSection(state: ProfileMorphState, viewModel: UserProfileViewModel, navController: NavController) {
    val songs by viewModel.recentSongs.collectAsState()
    val playerConnection = LocalPlayerConnection.current ?: return
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val playing by playerConnection.mediaMetadata.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()

    HomeSectionTitle(stringResource(R.string.profile_listening_to), modifier = Modifier.reveal(state, row = 3))
    val recent = songs
    if (recent.isNullOrEmpty()) {
        if (recent == null) Spacer(Modifier.height(135.dp)) else ProfileEmpty(R.string.profile_recent_empty)
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val groupWidth = maxWidth - HomeContentInset * 2
        LazyRow(
            contentPadding = PaddingValues(horizontal = HomeContentInset),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.reveal(state, row = 3),
        ) {
            itemsIndexed(recent.chunked(3), key = { _, group -> group.first().id }) { _, group ->
                val click: (Song) -> Unit = { song ->
                    if (song.id == playing?.id) playerConnection.togglePlayPause()
                    else playerConnection.playQueue(YouTubeQueue.radio(song.toMediaMetadata()))
                }
                val menu: (Song) -> Unit = { song ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuState.show { SongMenu(originalSong = song, navController = navController, onDismiss = menuState::dismiss) }
                }
                Row(Modifier.width(groupWidth), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val lead = group.first()
                    Column(
                        Modifier.weight(1.03f).combinedClickable(onClick = { click(lead) }, onLongClick = { menu(lead) }),
                    ) {
                        ProfileTrackCover(lead, Modifier.fillMaxWidth().aspectRatio(1.4f), active = isPlaying && lead.id == playing?.id)
                        ProfileItemText(lead.title, lead.artists.joinToString(", ") { it.name })
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        group.drop(1).forEach { song ->
                            Row(
                                Modifier.fillMaxWidth().combinedClickable(onClick = { click(song) }, onLongClick = { menu(song) }),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ProfileTrackCover(song, Modifier.size(54.dp), active = isPlaying && song.id == playing?.id)
                                ProfileItemText(song.title, song.artists.joinToString(", ") { it.name }, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileEmpty(message: Int) {
    Text(stringResource(message), style = EmptyStyle.copy(color = OpusSecondaryForeground),
        modifier = Modifier.fillMaxWidth().padding(horizontal = HomeContentInset, vertical = 6.dp))
}

@Composable
private fun ProfileTrackCover(song: Song, modifier: Modifier, active: Boolean) {
    Box(modifier.clip(RoundedCornerShape(9.dp)).background(OpusPanel), contentAlignment = Alignment.Center) {
        AsyncImage(model = song.thumbnailUrl, contentDescription = null,
            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        if (active) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.24f)))
            com.mochyy.mochymusic.ui.component.PlayingIndicator(color = Color.White, modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun ProfileItemText(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp,
            color = OpusForeground, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, fontFamily = InterFontFamily, fontSize = 11.sp, color = OpusSecondaryForeground,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PlaylistsSection(state: ProfileMorphState, viewModel: UserProfileViewModel, navController: NavController) {
    val playlists by viewModel.playlists.collectAsState()
    val likedCount by viewModel.likedCount.collectAsState()
    val entries = remember(playlists) { listOf<Playlist?>(null) + playlists.orEmpty() }
    val shape = RoundedCornerShape(8.dp)
    HomeSectionTitle(title = stringResource(R.string.profile_your_playlists), modifier = Modifier.reveal(state, row = 4))
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = maxWidth - HomeContentInset * 2 - if (entries.size > 1) 9.dp else 0.dp
        LazyRow(
            contentPadding = PaddingValues(horizontal = HomeContentInset),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(entries, key = { _, item -> item?.id ?: "liked" }) { index, playlist ->
                val count = playlist?.songCount ?: likedCount
                Column(Modifier.width(width).reveal(state, row = 4, order = index)) {
                    HorizontalDivider(color = OpusForeground.copy(alpha = 0.12f))
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable {
                            navController.navigate(if (playlist == null) "auto_playlist/liked" else "local_playlist/${playlist.id}")
                        }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(Modifier.containerTransformSource("playlist-${playlist?.id ?: "liked"}", cornerRadius = 8.dp)) {
                            if (playlist == null) {
                                LikedSongsThumbnail(size = 43.dp, shape = shape)
                            } else {
                                PlaylistThumbnail(thumbnails = playlist.thumbnails, size = 43.dp, shape = shape,
                                    placeHolder = { Icon(painterResource(R.drawable.podium_queue), null, modifier = Modifier.size(18.dp)) })
                            }
                        }
                        ProfileItemText(playlist?.title ?: stringResource(R.string.liked_songs),
                            pluralStringResource(R.plurals.n_song, count, count), Modifier.weight(1f))
                        Box(Modifier.size(26.dp).border(1.dp, OpusForeground.copy(alpha = 0.13f), CircleShape),
                            contentAlignment = Alignment.Center) {
                            Icon(painterResource(R.drawable.arrow_forward), null, modifier = Modifier.size(13.dp), tint = OpusForeground)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistsSection(state: ProfileMorphState, viewModel: UserProfileViewModel, navController: NavController) {
    val artists by viewModel.topArtists.collectAsState()
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    ProfileSection(
        title = stringResource(R.string.profile_top_artists),
        state = state,
        row = 5,
        items = artists,
        key = { it.id },
        emptyText = stringResource(R.string.profile_top_artists_empty),
    ) { artist, order ->
        HomeCoverCard(
            title = artist.title,
            subtitle = null,
            thumbnailUrl = artist.thumbnailUrl,
            circular = true,
            modifier = Modifier
                .reveal(state, row = 5, order = order)
                .combinedClickable(
                    interactionSource = null,
                    indication = HomeCardHighlight,
                    onClick = { navController.navigate("artist/${artist.id}") },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuState.show {
                            ArtistMenu(originalArtist = artist, coroutineScope = scope, onDismiss = menuState::dismiss)
                        }
                    },
                ),
        )
    }
}
