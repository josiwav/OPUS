package com.mochyy.mochymusic.ui.player.share.verse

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

    val size get() = choices.values.sumOf { it.entry.text.length }

    fun open() { active = true }

    fun toggle(context: Context, index: Int, line: ShownLyric) {
        open()
        when {
            index in choices -> choices = choices - index
            fitsOnCard(size, line.entry.text) -> choices = choices + (index to line)
            else -> Toast.makeText(context, R.string.verse_limit, Toast.LENGTH_SHORT).show()
        }
    }

    fun cancel() {
        active = false
        choices = emptyMap()
        request = null
    }

    fun back() {
        if (request == null) cancel() else request = null
    }

    fun prepare(meta: MediaMetadata, lines: List<LyricsEntry>, synced: Boolean, offset: Long) {
        val source = lines.mapIndexed { i, line ->
            choices[i]?.entry?.forShare(offset) ?: LyricLine(line.time - offset, line.text)
        }
        val subs = choices.mapValues { (_, shown) -> shown.translation ?: shown.subLine }
        val picked = selectedVerses(source, subs, choices.keys, synced)
        if (picked.isNotEmpty()) {
            request = LyricsShareRequest(ShareSong(meta.title, meta.artists.joinToString { it.name }, meta.thumbnailUrl), picked)
        }
    }
}

@Composable
internal fun VerseBar(picker: VersePicker, onShare: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = picker::cancel) { Text(stringResource(R.string.cancel)) }
        Text("${picker.size} / $SHARE_CARD_CHAR_BUDGET", style = MaterialTheme.typography.labelMedium)
        Button(onClick = onShare, enabled = picker.choices.isNotEmpty()) { Text(stringResource(R.string.share)) }
    }
}
