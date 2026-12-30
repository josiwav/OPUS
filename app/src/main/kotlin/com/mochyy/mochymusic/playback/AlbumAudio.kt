package com.mochyy.mochymusic.playback

import android.net.ConnectivityManager
import android.os.SystemClock
import android.util.Log
import android.util.LruCache
import app.podium.core.model.AlbumIdentityTrace
import com.mochyy.mochymusic.constants.AudioQuality
import com.mochyy.mochymusic.models.confirmedAlbumRecordingAliases
import com.mochyy.mochymusic.utils.YTPlayerUtils
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_ATV
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

internal const val AlbumAudioCachePrefix = "album-audio|"

/** Keep edition-specific resolutions apart, including on resumed downloads and restored queues. */
internal fun albumAudioCacheKey(recordingId: String, editionId: String? = null) =
    AlbumAudioCachePrefix + recordingId + (editionId?.let { "|$it" } ?: "")

internal data class AlbumAudioRequest(val recordingId: String, val editionId: String?) {
    companion object {
        fun fromCacheKey(cacheKey: String): AlbumAudioRequest? {
            if (!cacheKey.startsWith(AlbumAudioCachePrefix)) return null
            val key = cacheKey.removePrefix(AlbumAudioCachePrefix)
            return AlbumAudioRequest(key.substringBefore('|'), key.substringAfter('|', "").ifBlank { null })
        }
    }
}

internal class AlbumAudioUnavailable(
    cause: Throwable? = null,
    val reason: Reason = Reason.NoVerifiedAudio,
) : IOException(cause) {
    enum class Reason { SourceDisabled, CatalogueUnavailable, NoVerifiedAudio }
}

/** Both lists must come from the same release and its provider-declared canonical playlist. */
internal fun canonicalAlbumAudio(
    album: AlbumItem,
    edition: List<SongItem>,
    canonical: List<SongItem>,
): Map<String, String> {
    if (edition.isEmpty() || edition.size != canonical.size) return emptyMap()
    if (edition.map { it.id }.toSet().size != edition.size ||
        canonical.map { it.id }.toSet().size != canonical.size
    ) return emptyMap()

    val pairs = edition.zip(canonical)
    if (pairs.any { (row, candidate) ->
            row.album?.id != album.browseId || candidate.album?.id != album.browseId ||
                (row.id != candidate.id && !sameAlbumSlot(row, candidate))
        }
    ) return emptyMap()

    return pairs.filter { (_, track) -> track.musicVideoType == MUSIC_VIDEO_TYPE_ATV }
        .associate { (row, track) -> row.id to track.id }
}

private fun sameAlbumSlot(row: SongItem, candidate: SongItem): Boolean {
    val duration = row.duration ?: return false
    val canonicalDuration = candidate.duration ?: return false
    val artist = row.artists.firstOrNull()?.id ?: return false
    // The common release and ordered slot establish the relation. These comparisons reject
    // reordered, incomplete or changed lists, including dissimilar edits of the same title.
    return row.title.trim().equals(candidate.title.trim(), ignoreCase = true) &&
        duration > 0 && kotlin.math.abs(duration - canonicalDuration) <= 2 &&
        candidate.artists.firstOrNull()?.id == artist
}

internal object AlbumAudio {
    private data class Edition(
        val album: AlbumItem,
        val rows: List<SongItem>,
        val canonicalAudio: Map<String, String>,
        val expiresAt: Long,
        val canonicalAvailable: Boolean,
    )

    private val editions = LruCache<String, Edition>(24)
    private val locks = Array(16) { Mutex() }

    private suspend fun catalogue(id: String): Edition? =
        locks[(id.hashCode() and Int.MAX_VALUE) % locks.size].withLock {
            val now = SystemClock.elapsedRealtime()
            editions.get(id)?.takeIf { it.expiresAt > now }?.let { return@withLock it }
            val page = withTimeoutOrNull(6_000L) {
                YouTube.album(id).getOrNullUnlessCancelled()
            } ?: return@withLock null
            val original = page.editionSongs ?: page.songs
            val canonical = page.backingSongs ?: withTimeoutOrNull(6_000L) {
                YouTube.albumSongs(page.album.playlistId, page.album).getOrNullUnlessCancelled()
            }
            Edition(
                page.album,
                page.songs,
                canonical?.let {
                    canonicalAlbumAudio(page.album, original, it) + confirmedAlbumRecordingAliases(page.copy(songs = original), it)
                }.orEmpty(),
                now + 300_000L,
                canonicalAvailable = canonical != null,
            ).also { if (it.canonicalAvailable) editions.put(id, it) }
        }

    suspend fun resolve(
        request: AlbumAudioRequest,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
        preferMp4: Boolean = false,
    ): YTPlayerUtils.PlaybackData {
        suspend fun exact(id: String, playlistId: String? = null): Result<YTPlayerUtils.PlaybackData> =
            YTPlayerUtils.playerResponseForPlayback(
                videoId = id,
                playlistId = playlistId,
                audioQuality = audioQuality,
                connectivityManager = connectivityManager,
                preferMp4 = preferMp4,
                exactAlbumAudio = true,
            ).also { result -> (result.exceptionOrNull() as? CancellationException)?.let { throw it } }

        val direct = exact(request.recordingId)
        if (direct.getOrNull()?.videoDetails?.musicVideoType == MUSIC_VIDEO_TYPE_ATV) {
            trace(request, "same-recording")
            return direct.getOrThrow()
        }

        val edition = request.editionId?.let { catalogue(it) }
        val verifiedId = edition?.rows?.firstOrNull {
            it.id == request.recordingId && it.musicVideoType == MUSIC_VIDEO_TYPE_ATV
        }?.id ?: edition?.canonicalAudio?.get(request.recordingId)
            ?: request.recordingId.takeIf { edition?.canonicalAudio?.containsValue(it) == true }

        if (verifiedId != null) {
            val directAudio = direct.getOrNull()
            if (verifiedId == request.recordingId && directAudio != null && directAudio.videoDetails?.musicVideoType == null) {
                trace(request, "catalogue-audio", verifiedId)
                return directAudio
            }
            // Supplying the edition context keeps the catalogue choice independent of the UI entry point.
            val verified = exact(verifiedId, edition?.album?.playlistId)
            verified.getOrNull()?.let { playback ->
                val type = playback.videoDetails?.musicVideoType
                if (type == null || type == MUSIC_VIDEO_TYPE_ATV) {
                    trace(request, if (verifiedId == request.recordingId) "catalogue-audio" else "canonical-audio", verifiedId)
                    return playback
                }
            }
            trace(request, "verified-source-unavailable", verifiedId)
            throw AlbumAudioUnavailable(verified.exceptionOrNull())
        }

        // A previous cache key or a sparse album page can omit the catalogue type. Check the exact ID only.
        val directDetails = direct.getOrNull()
        if (directDetails != null && directDetails.videoDetails?.musicVideoType == null) {
            val confirmed = withTimeoutOrNull(4_000L) {
                YouTube.queue(videoIds = listOf(request.recordingId)).getOrNullUnlessCancelled()
                    ?.any { it.id == request.recordingId && it.musicVideoType == MUSIC_VIDEO_TYPE_ATV }
            }
            if (confirmed == true) {
                trace(request, "confirmed-recording")
                return directDetails
            }
        }
        val reason = if (request.editionId != null && edition?.canonicalAvailable != true) AlbumAudioUnavailable.Reason.CatalogueUnavailable
            else AlbumAudioUnavailable.Reason.NoVerifiedAudio
        trace(request, reason.name)
        throw AlbumAudioUnavailable(direct.exceptionOrNull(), reason)
    }

    private fun trace(request: AlbumAudioRequest, decision: String, resolvedId: String? = null) {
        if (!Log.isLoggable("AlbumAudio", Log.DEBUG)) return
        val edition = AlbumIdentityTrace.album(request.editionId) ?: return
        val track = AlbumIdentityTrace.video(request.recordingId) ?: return
        val audio = AlbumIdentityTrace.video(resolvedId)
        Log.i("AlbumAudio", "edition=$edition track=$track decision=$decision audio=$audio")
    }

    private fun <T> Result<T>.getOrNullUnlessCancelled(): T? {
        (exceptionOrNull() as? CancellationException)?.let { throw it }
        return getOrNull()
    }
}
