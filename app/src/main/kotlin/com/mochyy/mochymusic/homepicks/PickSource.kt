package com.mochyy.mochymusic.homepicks

import com.music.innertube.models.SongItem
import java.text.Normalizer
import java.util.Locale

internal data class ArtistRef(val name: String, val browseId: String? = null)
internal data class ShelfItem(val browseId: String?, val title: String, val subtitle: String, val thumbnailUrl: String?)
internal data class HomeShelf(val title: String, val items: List<ShelfItem>)
internal data class ArtistPage(
    val name: String?,
    val portrait: String?,
    val sections: List<HomeShelf>,
    val radio: WatchTarget?,
    val shuffle: WatchTarget?,
    val monthlyListenerCount: String?,
    val subscriberCountText: String?,
)

private val marks = Regex("\\p{M}+")
private val spaces = Regex("\\s+")
internal fun normalizedArtistName(raw: String): String =
    Normalizer.normalize(raw, Normalizer.Form.NFD).replace(marks, "")
        .lowercase(Locale.ROOT).replace(spaces, " ").trim()

internal interface PickSource {
    suspend fun recentHistory(): Result<List<SongItem>>
    suspend fun mixedForYou(): Result<List<ShelfItem>>
    suspend fun artistLanding(id: String): Result<ArtistPage>
    suspend fun watchQueue(target: WatchTarget): Result<List<SongItem>>
    suspend fun moodGenreShelves(id: String, params: String): Result<List<HomeShelf>>
    suspend fun playlistAsAudio(id: String) = watchQueue(WatchTarget(id))
    suspend fun playlist(id: String): Result<List<SongItem>>
}
