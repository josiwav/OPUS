package com.mochyy.mochymusic.models

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.db.entities.ArtistEntity
import com.mochyy.mochymusic.db.entities.Song
import com.mochyy.mochymusic.songedit.SongEdits
import com.music.innertube.models.Artist
import com.music.innertube.pages.AlbumPage
import com.music.innertube.models.SongItem
import com.music.innertube.pages.artistCreditKey
import com.music.innertube.pages.orderRecordingCredits
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal const val RecordingCreditRepairPreferences = "opus_recording_credit_repair_1020"

/** Recent same-recording updates also label online rows that are still open. Saved songs use Room. */
internal object ResolvedSongCredits {
    private val recent = MutableStateFlow<Map<String, List<Artist>>>(emptyMap())

    fun record(song: MediaMetadata) {
        val artists = song.artists.map { Artist(it.name, it.id) }
        recent.update { previous ->
            if (previous[song.id] == artists) previous else LinkedHashMap(previous).apply {
                remove(song.id)
                put(song.id, artists)
                if (size > 192) remove(keys.first())
            }
        }
    }

    fun recordRecordings(songs: List<SongItem>) {
        recent.update { previous ->
            LinkedHashMap(previous).apply {
                for (song in songs) {
                    if (song.artists.isNotEmpty()) {
                        val credits = orderRecordingCredits(song.id, song.artists, remove(song.id).orEmpty())
                        put(song.id, credits)
                    }
                }
                while (size > 192) remove(keys.first())
            }
        }
    }

    fun recordAlbum(page: AlbumPage) = recordRecordings(page.songs)

    fun get(songId: String): List<Artist> = recent.value[songId].orEmpty()

    fun follow(songId: String) = recent.map { it[songId].orEmpty() }.distinctUntilChanged()
}

@Composable
private fun artistCreditText(id: String, fallback: List<Artist>, isProvider: Boolean, readSaved: Boolean = false): String {
    if (!isProvider) return fallback.joinToString { it.name }
    val credits by remember(id) { ResolvedSongCredits.follow(id) }
        .collectAsStateWithLifecycle(initialValue = ResolvedSongCredits.get(id))
    val edited by remember(id) { SongEdits.all.map { it[id]?.artistList }.distinctUntilChanged() }
        .collectAsStateWithLifecycle(initialValue = SongEdits.of(id)?.artistList)
    val saved = if (readSaved) {
        val database = LocalDatabase.current
        val savedCredits by remember(database, id) { database.observeRecordingCredits(id) }
            .collectAsStateWithLifecycle(initialValue = emptyList())
        savedCredits.map { Artist(it.name, it.id) }
    } else emptyList()
    val known = credits.ifEmpty { saved }
    return (edited?.map { Artist(it.name, it.id) }
        ?: orderRecordingCredits(id, known, fallback)).joinToString { it.name }
}

@Composable
internal fun SongItem.artistCreditText(): String = artistCreditText(id, artists, isProviderRecording(id, null), readSaved = true)

@Composable
internal fun MediaMetadata.artistCreditText(): String = artistCreditText(
    id, artists.map { Artist(it.name, it.id) }, isProviderRecording(id, localUri),
)

@Composable
internal fun Song.artistCreditText(): String = artistCreditText(
    id, artists.map { Artist(it.name, it.id) }, !song.isLocal && isProviderRecording(id, song.localUri),
)

/** Project saved provider credits without changing local or manually edited artists. */
internal val Song.displayArtists: List<ArtistEntity>
    get() {
        if (song.isLocal || !isProviderRecording(id, song.localUri) || SongEdits.of(id)?.artistList != null) return artists
        return orderRecordingCredits(id, ResolvedSongCredits.get(id), artists.map { Artist(it.name, it.id) }).mapNotNull { credit ->
            val stored = if (credit.id != null) artists.firstOrNull { it.id == credit.id }
            else artists.firstOrNull { it.name.artistCreditKey() == credit.name.artistCreditKey() }
            stored?.copy(name = credit.name) ?: credit.id?.let { ArtistEntity(id = it, name = credit.name) }
        }
    }

internal val MediaMetadata.displayCredits: List<MediaMetadata.Artist>
    get() {
        if (!isProviderRecording(id, localUri) || SongEdits.of(id)?.artistList != null) return artists
        return orderRecordingCredits(id, ResolvedSongCredits.get(id), artists.map { Artist(it.name, it.id) })
            .map { MediaMetadata.Artist(id = it.id, name = it.name) }
    }

private val providerVideoId = Regex("[A-Za-z0-9_-]{11}")

internal fun isProviderRecording(id: String, localUri: String?): Boolean = localUri == null && providerVideoId.matches(id)
