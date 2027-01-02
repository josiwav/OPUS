package com.mochyy.mochymusic.viewmodels

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mochyy.mochymusic.constants.ArtistSortType
import com.mochyy.mochymusic.db.MusicDatabase
import com.mochyy.mochymusic.db.entities.Artist
import com.mochyy.mochymusic.db.entities.ArtistEntity
import com.mochyy.mochymusic.utils.dataStore
import com.music.innertube.YouTube
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.SongItem
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDateTime

internal const val MaxInitialArtists = 10

internal fun List<ArtistEntity>.canFinishSelection() =
    size in 3..MaxInitialArtists && distinctBy { it.id }.size == size &&
        all { it.id.startsWith("UC") && it.name.isNotBlank() }

internal fun List<ArtistEntity>.toggleSelection(artist: ArtistEntity): List<ArtistEntity> = when {
    any { it.id == artist.id } -> filterNot { it.id == artist.id }
    size >= MaxInitialArtists -> this
    else -> this + artist
}

// Local profile hearts only. Do not subscribe a Google account or overwrite existing metadata.
internal fun ArtistEntity.savedForSetup(previous: ArtistEntity?, now: LocalDateTime): ArtistEntity {
    val row = previous ?: this
    return row.copy(
        bookmarkedAt = row.bookmarkedAt ?: now,
        thumbnailUrl = row.thumbnailUrl ?: thumbnailUrl,
        channelId = row.channelId ?: channelId,
    )
}

private val initialArtistIds = stringPreferencesKey("onboarding.initialArtistIds")
internal fun Context.initialArtists() = dataStore.data.map { prefs ->
    prefs[initialArtistIds].orEmpty().split(',').filter { it.isNotBlank() }
}.distinctUntilChanged()

internal suspend fun saveInitialArtists(context: Context, db: MusicDatabase, artists: List<ArtistEntity>) {
    require(artists.canFinishSelection())
    // Register the local picks before Room notifies collectors, including the remote sync worker.
    context.dataStore.edit { it[initialArtistIds] = artists.joinToString(",") { artist -> artist.id } }
    db.withTransaction {
        val now = LocalDateTime.now()
        artists.forEach { artist ->
            val previous = getArtistById(artist.id)
            val saved = artist.savedForSetup(previous, now)
            if (previous == null) insert(saved) else if (previous != saved) update(saved)
        }
    }
}

internal fun selectedArtists(ids: List<String>, library: List<Artist>): List<Artist> {
    val byId = library.associateBy { it.id }
    return ids.mapNotNull(byId::get).filter { it.artist.bookmarkedAt != null }
}

internal fun MusicDatabase.starterArtists(context: Context) = combine(
    context.initialArtists(),
    artistsBookmarkedByCreateDateAsc(),
    artists(ArtistSortType.CREATE_DATE, true),
) { ids, saved, songs ->
    selectedArtists(ids, saved).ifEmpty { songs.filter { it.artist.isYouTubeArtist } }
}.distinctUntilChanged()

// IDs also used by OPUS's saved-queue and provider credit tests. A first run can finish without a network connection.
internal val offlineArtists = listOf(
    ArtistEntity("UCoHRmfxqEHTHoNTddLS3ErQ", "Álvaro Díaz"),
    ArtistEntity("UCdZtwhUvPz7akSSIbsG1VJA", "LATIN MAFIA"),
    ArtistEntity("UCeN6GRz4bN054slorYxms0w", "Tainy"),
    ArtistEntity("UCc3e8O2V5_7OA300ursDyFQ", "Feid"),
    ArtistEntity("UCc8qwNDy-XWx8P3qMx1b6Wg", "Trippie Redd"),
    ArtistEntity("UCnAcxgRZ065f_eXK1o85c1w", "XXXTENTACION"),
)

internal suspend fun artistSuggestions(query: String): List<ArtistEntity> =
    withTimeoutOrNull(12_000L) {
        val results = if (query.isBlank()) {
            YouTube.getChartsPage().getOrNull()?.sections.orEmpty().flatMap { it.items }
        } else {
            YouTube.search(query, YouTube.SearchFilter.FILTER_ARTIST).getOrNull()?.items.orEmpty()
        }
        val profiles = results.filterIsInstance<ArtistItem>().map {
            ArtistEntity(it.id, it.title, it.thumbnail, it.channelId)
        }
        // Some markets return chart tracks without artist rows. Only use their credits,
        // never the song artwork, as the profile image comes from the artist resolver.
        val credits = if (query.isNotBlank()) emptyList() else results.filterIsInstance<SongItem>()
            .flatMap { it.artists }.mapNotNull { artist -> artist.id?.let { ArtistEntity(it, artist.name) } }
        (profiles + credits).filter { it.id.startsWith("UC") && it.name.isNotBlank() }
            .distinctBy { it.id }.take(40)
    }.orEmpty()

internal fun artistChoices(
    saved: List<ArtistEntity>,
    results: List<ArtistEntity>,
    selected: List<ArtistEntity>,
    query: String,
): List<ArtistEntity> {
    val matches = results.associateBy { it.id }
    return (saved + results + offlineArtists + selected)
        .filter { it.id.startsWith("UC") && it.name.isNotBlank() }
        .filter { it.name.contains(query, ignoreCase = true) || it.id in matches }
        .distinctBy { it.id }
        .map { artist ->
            val photo = matches[artist.id]?.thumbnailUrl
            if (artist.thumbnailUrl.isNullOrBlank() && !photo.isNullOrBlank()) artist.copy(thumbnailUrl = photo)
            else artist
        }
}
