package com.mochyy.mochymusic.homepicks

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import com.mochyy.mochymusic.constants.*
import com.mochyy.mochymusic.db.MusicDatabase
import com.mochyy.mochymusic.db.entities.Song
import com.mochyy.mochymusic.utils.NotRecommended
import com.mochyy.mochymusic.utils.dataStore
import com.music.innertube.YouTube
import com.music.innertube.models.*
import com.music.innertube.pages.HomePage
import java.io.File
import java.security.MessageDigest
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

private data class Policy(
    val owner: String,
    val account: Boolean,
    val remoteHistory: Boolean,
    val offline: Boolean,
    val explicit: Boolean,
    val videos: Boolean,
    val shorts: Boolean,
    val ai: Boolean,
) {
    fun <T : YTItem> allow(items: List<T>): List<T> {
        val hidden = NotRecommended.songs
        return items.filterExplicit(explicit).filterVideoSongs(videos).filterYoutubeShorts(shorts)
            .filterAiGenerated(ai).filterNot { it.id in hidden }
    }

    // Neither account identifiers nor credentials are written to the cache.
    val key: String get() = MessageDigest.getInstance("SHA-256")
        .digest(toString().toByteArray()).joinToString("") { "%02x".format(it) }
}

private fun Preferences.policy(): Policy {
    val signedIn = !this[InnerTubeCookieKey].isNullOrBlank() && this[UseLoginForBrowse] != false
    return Policy(
        if (signedIn) this[DataSyncIdKey]?.takeIf { it.isNotBlank() } ?: this[AccountEmailKey].orEmpty() else "local",
        signedIn, signedIn && this[YtPullHistoryKey] != false && this[PauseListenHistoryKey] != true,
        this[OfflineModeKey] == true, this[HideExplicitKey] == true, this[HideVideoSongsKey] == true,
        this[HideYoutubeShortsKey] != false, this[DisableAiFilterKey] != true,
    )
}

private fun Song.seed() = SongItem(
    id = id, title = title, artists = artists.map { Artist(it.name, it.id) },
    thumbnail = thumbnailUrl.orEmpty(), explicit = song.explicit,
)

private fun WatchEndpoint.target() = playlistId?.let { WatchTarget(it, videoId, params) }

private class Provider(
    private val policy: Policy,
    private val database: MusicDatabase,
    private val artist: suspend (String) -> com.music.innertube.pages.ArtistPage?,
) : PickSource {
    fun shelf(title: String, items: List<YTItem>) = HomeShelf(title, policy.allow(items).mapNotNull { item ->
        when (item) {
            is PlaylistItem -> ShelfItem("VL" + item.id.removePrefix("VL"), item.title, item.author?.name.orEmpty(), item.thumbnail)
            is AlbumItem -> ShelfItem(item.browseId, item.title,
                listOfNotNull(item.releaseKind.name.lowercase().replaceFirstChar { it.uppercase() }, item.year).joinToString(" · "), item.thumbnail)
            is ArtistItem -> ShelfItem(item.id, item.title, "", item.thumbnail)
            else -> null
        }
    })

    override suspend fun recentHistory(): Result<List<SongItem>> {
        if (policy.remoteHistory) {
            val history = YouTube.musicHistory().getOrNull()?.sections.orEmpty().flatMap { it.songs }
            if (history.isNotEmpty()) return Result.success(policy.allow(history))
        }
        val events = database.recentEvents(200).first().map { it.song }
        return Result.success(policy.allow(events.filterNot { it.song.isLocal }.map { it.seed() }))
    }

    override suspend fun mixedForYou(): Result<List<ShelfItem>> {
        if (!policy.account) return Result.success(emptyList())
        return moodGenreShelves("FEmusic_mixed_for_you", "").map { rows -> rows.flatMap { it.items } }
    }

    override suspend fun artistLanding(id: String): Result<ArtistPage> {
        val page = artist(id) ?: return Result.failure(IllegalStateException("Artist unavailable"))
        val ref = page.artist
        return Result.success(ArtistPage(
            ref.title, page.profilePhotoUrl ?: ref.thumbnail, page.sections.map { shelf(it.title, it.items) },
            ref.radioEndpoint?.target(), ref.shuffleEndpoint?.target(), page.monthlyListenerCount, page.subscriberCountText,
        ))
    }

    override suspend fun watchQueue(target: WatchTarget) =
        YouTube.next(WatchEndpoint(videoId = target.videoId, playlistId = target.playlistId, params = target.params))
            .map { policy.allow(it.items).distinctBy { song -> song.id } }

    override suspend fun moodGenreShelves(id: String, params: String) =
        YouTube.browse(id, params.takeIf { it.isNotBlank() }).map { result ->
            result.items.map { shelf(it.title.orEmpty(), it.items) }
        }

    override suspend fun playlist(id: String) = YouTube.playlist(id).map { policy.allow(it.songs) }
}

internal class HomePicks(
    context: Context,
    private val database: MusicDatabase,
    scope: CoroutineScope,
    private val home: StateFlow<HomePage?>,
    private val artist: suspend (String) -> com.music.innertube.pages.ArtistPage?,
) {
    private val cache = File(context.cacheDir, "home-picks-v1.json")
    private val policies = context.dataStore.data.map { it.policy() }.distinctUntilChanged()

    private suspend fun taste(policy: Policy, now: LocalDateTime): TopPicks.LocalTaste {
        val month = now.toLocalDate().withDayOfMonth(1).atStartOfDay()
        val since = month.toInstant(ZoneOffset.UTC).toEpochMilli()
        val artists = database.mostPlayedArtists(since, limit = 10).first()
        val songs = database.mostPlayedSongs(since, limit = 30).first()
        val plays = database.recentEvents(500).first().filter { it.event.timestamp >= month }
            .flatMap { it.song.artists }.groupingBy { it.id }.eachCount()
        return TopPicks.LocalTaste(
            artists.map { ArtistRef(it.title, it.id) },
            policy.allow(songs.filterNot { it.song.isLocal }.map { it.seed() }).take(5),
            songs.mapNotNull { it.song.genre }.filter { it.isNotBlank() }.groupingBy { it }.eachCount()
                .entries.sortedByDescending { it.value }.take(3).map { it.key },
            plays,
        )
    }

    // Tie requests to the visible Home screen. Cancel all old work on account/filter changes.
    @OptIn(ExperimentalCoroutinesApi::class)
    val cards = policies.transformLatest { policy ->
        emit(emptyList<TopPick>())
        if (policy.offline) return@transformLatest
        val key = policy.key
        val canCache = policy.owner.isNotBlank()
        var old = runCatching {
            if (canCache && cache.isFile && cache.length() <= 512_000) TopPicks.decode(cache.readText()) else null
        }.getOrNull()?.takeIf { it.listener == key }
        old?.let { emit(it.picks) }
        while (currentCoroutineContext().isActive) {
            val now = LocalDateTime.now()
            val hour = now.truncatedTo(ChronoUnit.HOURS).toString()
            if (old?.day != hour) {
                val source = Provider(policy, database, artist)
                val built = try {
                    withTimeoutOrNull(25_000L) {
                        val local = taste(policy, now)
                        val rows = withTimeoutOrNull(8_000L) { home.filterNotNull().first() }?.sections.orEmpty()
                        TopPicks.build(source, rows.map { source.shelf(it.title, it.items) }, local, now,
                            old?.affinity.orEmpty(), old?.recent.orEmpty())
                    }
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Exception) { null }
                currentCoroutineContext().ensureActive()
                if (built != null && built.picks.isNotEmpty()) {
                    val stored = TopPicks.Stored(key, hour, built.picks, built.affinity, built.recent)
                    old = stored
                    emit(stored.picks)
                    if (canCache) runCatching {
                        val temp = File(cache.parentFile, cache.name + ".tmp")
                        temp.writeText(TopPicks.encode(stored))
                        temp.renameTo(cache)
                    }
                }
            }
            delay(if (old?.day == hour) 60_000L else 120_000L)
        }
    }.flowOn(Dispatchers.IO).stateIn(scope, SharingStarted.WhileSubscribed(0, 0), emptyList())

    suspend fun queue(pick: TopPick): List<SongItem> = withContext(Dispatchers.IO) {
        val policy = policies.first()
        if (policy.offline) return@withContext emptyList()
        val songs = withTimeoutOrNull(25_000L) {
            TopPicks.queue(Provider(policy, database, artist), pick).getOrNull()
        }.orEmpty()
        if (policies.first() != policy) emptyList() else policy.allow(songs)
    }
}
