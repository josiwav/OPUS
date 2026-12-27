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
                listOfNotNull(when (item.releaseKind) {
                    ReleaseKind.EP -> "EP"
                    ReleaseKind.SINGLE -> "Single"
                    else -> null
                }, item.year).joinToString(" · "), item.thumbnail)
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
    private val artist: suspend (String) -> com.music.innertube.pages.ArtistPage?,
) {
    private val policies = context.dataStore.data.map { it.policy() }.distinctUntilChanged()

    // Only explicit mood taps use BitChord stations. Home is ranked by OPUS.
    suspend fun queue(pick: TopPick): List<SongItem> = withContext(Dispatchers.IO) {
        val policy = policies.first()
        if (policy.offline || pick.kind != TopPickKind.MOOD) {
            return@withContext emptyList()
        }
        val songs = withTimeoutOrNull(25_000L) {
            TopPicks.queue(Provider(policy, database, artist), pick).getOrNull()
        }.orEmpty()
        if (policies.first() != policy) emptyList() else policy.allow(songs)
    }
}
