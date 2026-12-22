package com.mochyy.mochymusic.models

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.db.MusicDatabase
import com.mochyy.mochymusic.db.entities.ArtistEntity
import com.mochyy.mochymusic.db.entities.Song
import com.mochyy.mochymusic.songedit.SongEdits
import com.music.innertube.YouTube
import com.music.innertube.models.Artist
import com.music.innertube.pages.AlbumPage
import com.music.innertube.pages.linkPerformerProfiles
import com.music.innertube.models.SongItem
import com.music.innertube.pages.artistCreditKey
import com.music.innertube.pages.orderRecordingCredits
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import com.mochyy.mochymusic.utils.OfflineMode

internal const val RecordingCreditRepairPreferences = "opus_recording_credit_repair_1020"

/** Recent same-recording updates also label online rows that are still open. Saved songs use Room. */
internal object ResolvedSongCredits {
    data class Credits(val artists: List<Artist>, val authoritative: Boolean = false)

    private val recent = MutableStateFlow<Map<String, Credits>>(emptyMap())

    fun record(song: MediaMetadata, authoritative: Boolean = false) =
        recordBatch(mapOf(song.id to song.artists.map { Artist(it.name, it.id) }), authoritative)

    fun recordRecordings(songs: List<SongItem>) =
        recordBatch(songs.associate { it.id to it.artists }, authoritative = false)

    fun recordBatch(songs: Map<String, List<Artist>>, authoritative: Boolean) {
        recent.update { previous ->
            LinkedHashMap(previous).apply {
                for ((id, artists) in songs) {
                    if (artists.isEmpty()) continue
                    val old = this[id]
                    if (old?.authoritative == true && !authoritative) continue
                    val resolved = if (authoritative) linkPerformerProfiles(artists, old?.artists.orEmpty())
                        else orderRecordingCredits(id, artists, old?.artists.orEmpty())
                    remove(id)
                    put(id, Credits(resolved, authoritative))
                }
                while (size > 192) remove(keys.first())
            }
        }
    }

    fun recordAlbum(page: AlbumPage) = recordRecordings(page.songs)

    fun get(songId: String): Credits? = recent.value[songId]

    fun follow(songId: String) = recent.map { it[songId] }.distinctUntilChanged()

    fun display(songId: String, fallback: List<Artist>): List<Artist> =
        get(songId).let {
            if (it?.authoritative == true) it.artists else orderRecordingCredits(songId, it?.artists.orEmpty(), fallback)
        }
}

internal suspend fun resolveAlbumRecordingCredits(database: MusicDatabase, songs: List<SongItem>) {
    if (OfflineMode.isOn || songs.isEmpty()) return
    val ids = songs.map { it.id }.distinct()
    val exact = withTimeoutOrNull(4_000L) {
        ids.chunked(48).flatMap { YouTube.queue(videoIds = it).getOrNull().orEmpty() }
    }.orEmpty().filter { it.id in ids }.associateBy(SongItem::id)
    val byline = songs.map { song ->
        val details = exact[song.id] ?: return@map song
        song.copy(
            artists = orderRecordingCredits(song.id, details.artists, song.artists),
            creditsBrowseId = details.creditsBrowseId ?: song.creditsBrowseId,
        )
    }
    ResolvedSongCredits.recordRecordings(byline)
    database.applyVerifiedRecordingCredits(byline.associate { it.id to it.artists })
    resolveOfficialPerformers(database, byline)
}

internal suspend fun resolveOfficialPerformers(database: MusicDatabase, songs: List<SongItem>) {
    if (OfflineMode.isOn) return
    val requests = songs.distinctBy(SongItem::id).filter {
        it.creditsBrowseId != null && ResolvedSongCredits.get(it.id)?.authoritative != true
    }
    for (batch in requests.chunked(4)) {
        val credits = coroutineScope {
            batch.map { song ->
                async {
                    val artists = withTimeoutOrNull(2_500L) {
                        YouTube.songPerformerCredits(requireNotNull(song.creditsBrowseId)).getOrNull()
                    }.orEmpty()
                    (song.id to linkPerformerProfiles(artists, song.artists)).takeIf { artists.isNotEmpty() }
                }
            }.awaitAll().filterNotNull().toMap()
        }
        if (credits.isEmpty()) continue
        database.applyVerifiedRecordingCredits(credits, authoritative = true)
        ResolvedSongCredits.recordBatch(credits, authoritative = true)
    }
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
    return (edited?.map { Artist(it.name, it.id) }
        ?: if (credits?.authoritative == true) credits?.artists.orEmpty()
        else orderRecordingCredits(id, credits?.artists.orEmpty().ifEmpty { saved }, fallback)).joinToString { it.name }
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
        return ResolvedSongCredits.display(id, artists.map { Artist(it.name, it.id) }).mapNotNull { credit ->
            val stored = if (credit.id != null) artists.firstOrNull { it.id == credit.id }
            else artists.firstOrNull { it.name.artistCreditKey() == credit.name.artistCreditKey() }
            stored?.copy(name = credit.name) ?: credit.id?.let { ArtistEntity(id = it, name = credit.name) }
        }
    }

internal val MediaMetadata.displayCredits: List<MediaMetadata.Artist>
    get() {
        if (!isProviderRecording(id, localUri) || SongEdits.of(id)?.artistList != null) return artists
        return ResolvedSongCredits.display(id, artists.map { Artist(it.name, it.id) })
            .map { MediaMetadata.Artist(id = it.id, name = it.name) }
    }

private val providerVideoId = Regex("[A-Za-z0-9_-]{11}")

internal fun isProviderRecording(id: String, localUri: String?): Boolean = localUri == null && providerVideoId.matches(id)
