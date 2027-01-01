// LyricsPickBar and selection from TeamBitChord/BitChord 7709344 (GPL-3.0). See NOTICE.
package com.mochyy.mochymusic.ui.player.share.verse

import com.mochyy.mochymusic.ui.theme.*
import com.mochyy.mochymusic.ui.player.OpusLyricsHeader
import com.mochyy.mochymusic.ui.player.opusTrackBackdrop
import com.mochyy.mochymusic.ui.player.LyricsSourceFooter
import com.mochyy.mochymusic.ui.player.lyricsSourceName
import com.mochyy.mochymusic.ui.player.models.TrackInfo
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.IosShare
import com.mochyy.mochymusic.ui.component.liveMenuFrost
import com.mochyy.mochymusic.ui.component.MenuFrostDark
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.lyrics.LyricsEntry
import com.mochyy.mochymusic.models.MediaMetadata
import com.mochyy.mochymusic.ui.player.ShownLyric
import com.mochyy.mochymusic.ui.player.share.ShareSong

@Stable
internal class VersePicker {
    var active by mutableStateOf(false)
        private set
    var choices by mutableStateOf<Map<Int, ShownLyric>>(emptyMap())
        private set
    var request by mutableStateOf<LyricsShareRequest?>(null)
        private set

    private var overBudget by mutableStateOf(false)
    val canSend get() = choices.isNotEmpty() && !overBudget
    private val size get() = choices.values.sumOf { it.entry.text.length }

    fun open() { active = true }

    fun toggle(context: Context, index: Int, line: ShownLyric) {
        open()
        overBudget = false
        when {
            index in choices -> choices = choices - index
            fitsOnCard(size, line.entry.text) -> choices = choices + (index to line)
            else -> {
                overBudget = true
                Toast.makeText(context, R.string.verse_limit, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun cancel() {
        active = false
        overBudget = false
        choices = emptyMap()
        request = null
    }

    // BitChord leaves selection when handing a completed card to the drawer.
    fun back() = cancel()

    fun prepare(meta: MediaMetadata, lines: List<LyricsEntry>, synced: Boolean, offset: Long) {
        if (!canSend) return
        val source = lines.mapIndexed { i, line ->
            choices[i]?.entry?.forShare(offset) ?: LyricLine(line.time - offset, line.text)
        }
        val subs = choices.mapValues { (_, shown) -> shown.translation ?: shown.subLine }
        val picked = selectedVerses(source, subs, choices.keys, synced)
        if (picked.isNotEmpty()) {
            choices = emptyMap()
            request = LyricsShareRequest(ShareSong(meta.title, meta.artists.joinToString { it.name }, meta.thumbnailUrl), picked)
        }
    }
}

@Composable
internal fun LyricsPickBar(
    /** False until something is picked, and again once the pick is over budget. */
    shareEnabled: Boolean,
    onCancel: () -> Unit,
    onShare: () -> Unit,
    /** What the bar frosts over: the queue's source, which holds the backdrop and the lyrics. */
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier,
) {
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val (off) = com.mochyy.mochymusic.utils.rememberPreference(com.mochyy.mochymusic.constants.DisableBlurKey, false)
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .fillMaxWidth()
            .clip(shape).then(if (off || hazeState == null) Modifier.background(MenuFrostDark) else
                Modifier.liveMenuFrost(hazeState, MenuFrostDark, 0.45f))
            .border(0.5.dp, Color.White.copy(alpha = 0.10f), shape)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PickAction(
            label = stringResource(R.string.cancel),
            icon = Icons.Rounded.Close,
            accent = false,
            enabled = true,
            modifier = Modifier.weight(1f),
            onClick = {
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                onCancel()
            },
        )
        PickAction(
            label = stringResource(R.string.share),
            icon = Icons.Rounded.IosShare,
            accent = true,
            enabled = shareEnabled,
            modifier = Modifier.weight(1f),
            onClick = {
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                onShare()
            },
        )
    }
}

/**
 * One button of [LyricsPickBar], in the player's own colours.
 *
 * White alphas rather than the theme's, because that is what every other
 * control in this player is drawn with — see [AudioOutputSheet] — and a bar
 * picked out of a different palette reads as a sheet borrowed from another app.
 * Share is the solid one: it is the only thing the whole mode is for, and it
 * should be the thing the eye lands on.
 */
@Composable
private fun RowScope.PickAction(
    label: String,
    icon: ImageVector,
    /** The one that sends it, which is the one that should be reached for. */
    accent: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val background = if (accent) {
        OpusAccent.copy(alpha = if (enabled) 1f else 0.3f)
    } else {
        Color.White.copy(alpha = if (enabled) 0.10f else 0.05f)
    }
    // The drawer's own base colour, so the label on the solid button reads as
    // cut out of it rather than as black paint laid over white.
    val foreground = if (accent) {
        artworkForeground(OpusAccent).copy(alpha = if (enabled) 1f else 0.4f)
    } else {
        Color.White.copy(alpha = if (enabled) 0.85f else 0.4f)
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.W700,
            color = foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// The share menu may target a song other than the one playing.
@Composable
internal fun OpusVerseSelection(
    picker: VersePicker, song: MediaMetadata, lines: List<LyricsEntry>, synced: Boolean, offset: Long,
    provider: String?, rawLyrics: String?,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val haze = remember { HazeState() }
    val track = remember(song) {
        TrackInfo(song.id, song.title, song.artists.joinToString { it.name }, thumbnailUrl = song.thumbnailUrl)
    }
    val credit = provider?.takeUnless { it.isBlank() || it == "Unknown" ||
        it == com.mochyy.mochymusic.lyrics.LyricsHelper.NoConnectionProvider }
    val accent = rememberOpusAccent()
    androidx.activity.compose.BackHandler { picker.back() }
    Box(Modifier.fillMaxSize().navigationBarsPadding()) {
        CompositionLocalProvider(LocalArtworkForeground provides Color.White) {
            androidx.compose.foundation.lazy.LazyColumn(
                Modifier.fillMaxSize().hazeSource(haze).opusTrackBackdrop(song.thumbnailUrl, lyrics = true),
                contentPadding = PaddingValues(bottom = 116.dp),
            ) {
                item {
                    OpusLyricsHeader(track, picker::cancel) {}
                    HorizontalDivider(Modifier.padding(horizontal = 28.dp, vertical = 12.dp), color = Color.White.copy(.2f))
                    credit?.let {
                        Text(stringResource(R.string.opus_lyrics_credit, lyricsSourceName(it)),
                            color = Color.White.copy(.76f), style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 28.dp))
                    }
                    Spacer(Modifier.height(36.dp))
                }
                items(lines.size) { i ->
                    val shown = com.mochyy.mochymusic.ui.player.rememberShownLyric(lines[i])
                    val selected = i in picker.choices
                    Column(Modifier.fillMaxWidth().selectable(selected) { picker.toggle(context, i, shown) }
                        .padding(horizontal = 28.dp, vertical = 12.dp)) {
                        Text(shown.entry.text, fontSize = 30.sp, lineHeight = 36.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = (-.75).sp,
                            color = if (selected) accent else Color.White.copy(.66f))
                        (shown.translation ?: shown.subLine)?.let {
                            Text(it, style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) accent else Color.White.copy(.70f))
                        }
                    }
                }
                if (credit != null) item {
                    CompositionLocalProvider(LocalOpusDarkTheme provides true) {
                        LyricsSourceFooter(credit, null, Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                            rawLyrics = rawLyrics)
                    }
                }
            }
        }
        val request = picker.request
        if (request == null) LyricsPickBar(picker.canSend, picker::cancel,
            { picker.prepare(song, lines, synced, offset) }, haze, Modifier.align(Alignment.BottomCenter))
        else VerseSheet(song, haze, request, picker::back)
    }
}
