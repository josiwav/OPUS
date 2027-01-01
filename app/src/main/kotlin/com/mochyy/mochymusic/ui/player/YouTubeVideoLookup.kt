// YouTubeVideoLookup.kt

package com.mochyy.mochymusic.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_OMV
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.models.MediaMetadata
import com.music.innertube.pages.isYouTubeArtistProfileId
import com.mochyy.mochymusic.constants.YtVideoBackgroundLyricsSyncKey
import com.mochyy.mochymusic.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import com.mochyy.mochymusic.songedit.SongEdits
import com.mochyy.mochymusic.utils.VideoStreams
import com.mochyy.mochymusic.utils.YTPlayerUtils
import com.mochyy.mochymusic.utils.rememberPreference

data class OfficialMusicVideo(
    val videoId: String,
    val streams: VideoStreams,
)

// a song's video and where on it the song is right now; positionAt is null when the two simply run side by side
@Immutable
class SongVideo(
    val videoId: String,
    val streams: VideoStreams,
    val positionAt: ((songPositionMs: Long) -> Long)?,
)

object YouTubeVideoUrlCache {
    private const val maxSize = 64
    private val map = LinkedHashMap<String, OfficialMusicVideo>(maxSize, 0.75f, true)

    // only resolved streams are cached: a lookup miss can be a temporary network failure, not a song with no video
    @Synchronized
    fun contains(mediaId: String): Boolean =
        map[mediaId]?.streams?.isExpired == false

    @Synchronized
    fun get(mediaId: String): OfficialMusicVideo? = map[mediaId]

    @Synchronized
    fun put(mediaId: String, video: OfficialMusicVideo) {
        if (mediaId.isBlank()) return
        map[mediaId] = video
        while (map.size > maxSize) {
            val it = map.entries.iterator()
            if (it.hasNext()) {
                it.next()
                it.remove()
            } else {
                break
            }
        }
    }
}

// a track that is a video itself plays its own stream, which lines up with the audio exactly
suspend fun ownMusicVideo(mediaId: String): OfficialMusicVideo? =
    YTPlayerUtils.resolveVideoStreams(mediaId).getOrNull()?.let { OfficialMusicVideo(mediaId, it) }

// Prefer the provider's explicit counterpart. Use the same search ranking for the
// player, share sheet and captions. Never use partial title containment as identity.
suspend fun findOfficialMusicVideoId(
    title: String,
    artist: String,
    mediaId: String,
    recording: MediaMetadata? = null,
): String? {
    val lead = recording?.artists?.firstOrNull()?.id?.takeIf { it.isYouTubeArtistProfileId() }
    val key = "$mediaId|$title|$artist|$lead|${recording?.duration}|${!YouTube.cookie.isNullOrBlank()}"
    OfficialVideoIdCache.get(key)?.let { return it }
    val pair = kotlinx.coroutines.withTimeoutOrNull(3_000) { YouTube.pairedMusicVideoId(mediaId) }
    if (pair != null) {
        OfficialVideoIdCache.put(key, pair)
        return pair
    }
    if (title.isBlank() || artist.isBlank() || (recording != null && lead == null)) return null
    val target = VideoTrackMatcher.Target(title, artist, recording?.duration?.takeIf { it > 0 }, recording?.album?.title)
    val wanted = VideoTrackMatcher.parseTitle(title, artist)
    for (query in VideoTrackMatcher.queries(target)) {
        val results = YouTube.search(query, YouTube.SearchFilter.FILTER_VIDEO).getOrElse {
            if (it is kotlinx.coroutines.CancellationException) throw it
            return null
        }
        val candidates = results.items.filterIsInstance<SongItem>().filter { item ->
            item.id != mediaId && item.musicVideoType == MUSIC_VIDEO_TYPE_OMV &&
                item.artists.isNotEmpty() && (lead == null || item.artists.any { it.id == lead }) &&
                (target.durationSec != null && item.duration != null ||
                    VideoTrackMatcher.parseTitle(item.title, item.artists.joinToString(", ") { it.name }).core == wanted.core)
        }.distinctBy { it.id }
        val ranked = VideoTrackMatcher.ranked(candidates, target)
        val best = ranked.firstOrNull() ?: continue
        if (ranked.size > 1 && VideoTrackMatcher.score(best, target) == VideoTrackMatcher.score(ranked[1], target)) continue
        OfficialVideoIdCache.put(key, best.id)
        return best.id
    }
    return null
}

private object OfficialVideoIdCache {
    private const val maxSize = 64
    private val map = LinkedHashMap<String, String?>(maxSize, 0.75f, true)

    @Synchronized
    fun get(key: String): String? = map[key]

    @Synchronized
    fun put(key: String, videoId: String) {
        map[key] = videoId
        if (map.size > maxSize) map.remove(map.keys.first())
    }
}

// a song's video once found, and whether it's still being looked for
@Immutable
class SongVideoLookup(val video: SongVideo?, val searching: Boolean)

/** An explicit video option requires a verified upload or a video chosen by the listener. */
@Composable
internal fun rememberConfirmedSongVideo(recording: MediaMetadata?): SongVideoLookup {
    val edits by SongEdits.all.collectAsState()
    val edit = recording?.let { edits[it.id] }
    val picked = edit?.videoId
    val mediaId = recording?.id.orEmpty()
    val cacheKey = "confirmed:$mediaId:${picked.orEmpty()}"
    val disabled = recording == null || recording.localUri != null || edit?.noVideo == true
    var video by remember(cacheKey, disabled) {
        mutableStateOf(if (!disabled && YouTubeVideoUrlCache.contains(cacheKey)) YouTubeVideoUrlCache.get(cacheKey) else null)
    }
    var searching by remember(cacheKey, disabled) { mutableStateOf(!disabled && video == null) }
    LaunchedEffect(recording, picked, disabled) {
        if (disabled || recording == null || video != null) return@LaunchedEffect
        searching = true
        try {
            video = when {
                picked != null -> ownMusicVideo(picked)
                recording.isVideoSong -> ownMusicVideo(recording.id)
                else -> findConfirmedVideo(recording)
            }?.also { YouTubeVideoUrlCache.put(cacheKey, it) }
        } finally {
            searching = false
        }
    }
    val found = video
    val positionAt = found?.let { rememberVideoTimeline(mediaId, it.videoId) }
    val playable = remember(found, positionAt) {
        found?.let { SongVideo(it.videoId, it.streams, positionAt) }
    }
    return SongVideoLookup(playable, searching)
}

private suspend fun findConfirmedVideo(recording: MediaMetadata): OfficialMusicVideo? {
    val id = findOfficialMusicVideoId(
        recording.title, recording.artists.joinToString(", ") { it.name }, recording.id, recording,
    ) ?: return null
    return ownMusicVideo(id)
}

// finds the video for a song (its own when it is a video, the official one otherwise) and lines the two up; null while looking or when there is none
@Composable
fun rememberSongVideo(
    mediaId: String,
    title: String,
    artist: String,
    isVideoSong: Boolean,
    enabled: Boolean,
): SongVideo? = rememberSongVideoLookup(mediaId, title, artist, isVideoSong, enabled).video

@Composable
fun rememberSongVideoLookup(
    mediaId: String,
    title: String,
    artist: String,
    isVideoSong: Boolean,
    enabled: Boolean,
): SongVideoLookup {
    // a video picked in "select video" (or none) changes what's looked up, so it keys everything below
    val edits by SongEdits.all.collectAsState()
    val pick = edits[mediaId]?.let { if (it.noVideo) NoVideoPick else it.videoId }
    // the first song takes its video straight from the cache, so the cover's video turning into the full video mode never gaps; later songs settle first
    val firstId = remember { mediaId }
    var found by remember(mediaId, pick) {
        mutableStateOf(if (enabled && mediaId == firstId) cachedVideo(mediaId, isVideoSong) else null)
    }
    var searching by remember(mediaId, pick) { mutableStateOf(enabled && found == null) }
    LaunchedEffect(mediaId, title, artist, enabled, isVideoSong, pick) {
        if (!enabled || mediaId.isBlank()) {
            found = null
            searching = false
            return@LaunchedEffect
        }
        if (found != null) {
            searching = false
            return@LaunchedEffect
        }
        searching = true
        // skipping through songs shouldn't look up, and then start a decoder for, every song passed on the way
        delay(LookupSettleMs)
        found = lookUpVideo(mediaId, title, artist, isVideoSong)
        searching = false
    }
    val video = found
    val positionAt = if (video != null) rememberVideoTimeline(mediaId, video.videoId) else null
    val songVideo = remember(video, positionAt) { video?.let { SongVideo(it.videoId, it.streams, positionAt) } }
    return remember(songVideo, searching) { SongVideoLookup(songVideo, searching) }
}

// how long a song has to stay before its video is looked up
private const val LookupSettleMs = 500L

private const val NoVideoPick = "none"

private fun videoCacheKey(mediaId: String, isVideoSong: Boolean): String {
    val picked = SongEdits.of(mediaId)?.videoId
    return when {
        picked != null -> "pick:$picked"
        isVideoSong -> "self:$mediaId"
        else -> mediaId
    }
}

private fun cachedVideo(mediaId: String, isVideoSong: Boolean): OfficialMusicVideo? {
    if (SongEdits.of(mediaId)?.noVideo == true) return null
    val key = videoCacheKey(mediaId, isVideoSong)
    return if (YouTubeVideoUrlCache.contains(key)) YouTubeVideoUrlCache.get(key) else null
}

// what the menus offer for a song's video: "wrong video?" once one was found, "find video" when the lookup came back empty or it was turned off
fun hasFoundVideo(mediaId: String, isVideoSong: Boolean): Boolean = cachedVideo(mediaId, isVideoSong) != null

// one lookup at a time: the mini player and the full video mode both ask for the playing song, and the second finds the first's answer cached
private val lookupLock = Mutex()

internal suspend fun lookUpVideo(mediaId: String, title: String, artist: String, isVideoSong: Boolean): OfficialMusicVideo? =
    lookupLock.withLock {
        val edit = SongEdits.of(mediaId)
        if (edit?.noVideo == true) return@withLock null
        val key = videoCacheKey(mediaId, isVideoSong)
        if (YouTubeVideoUrlCache.contains(key)) return@withLock YouTubeVideoUrlCache.get(key)
        val picked = edit?.videoId
        if (picked == null && !isVideoSong && (title.isBlank() || artist.isBlank())) return@withLock null
        val resolved = when {
            picked != null -> ownMusicVideo(picked)
            isVideoSong -> ownMusicVideo(mediaId)
            else -> findOfficialMusicVideoId(title, artist, mediaId)?.let { ownMusicVideo(it) }
        }
        resolved?.let { YouTubeVideoUrlCache.put(key, it) }
        resolved
    }

// where a separately found video is for each moment of the song: a first guess from its captions, then the exact answer from listening to both
@Composable
private fun rememberVideoTimeline(mediaId: String, videoId: String): ((Long) -> Long)? {
    val playerConnection = LocalPlayerConnection.current ?: return null
    // the track's own video is already in step with it
    if (videoId == mediaId) return null
    val lyricsSyncEnabled by rememberPreference(YtVideoBackgroundLyricsSyncKey, defaultValue = true)
    val currentLyrics by playerConnection.currentLyrics.collectAsState(initial = null)

    var lyricTimeline by remember(mediaId) { mutableStateOf<LyricVideoTimeline?>(null) }
    var audioMap by remember(mediaId) { mutableStateOf<com.mochyy.mochymusic.lyrics.SongVideoMap?>(null) }
    LaunchedEffect(mediaId, videoId, currentLyrics?.lyrics, lyricsSyncEnabled) {
        val lyricsRaw = currentLyrics?.lyrics?.takeIf { it.isNotBlank() && it != LYRICS_NOT_FOUND }
        if (!lyricsSyncEnabled) {
            lyricTimeline = null
            audioMap = null
            return@LaunchedEffect
        }
        val timeline = if (lyricsRaw == null) {
            null
        } else {
            val key = "$mediaId|$videoId|${lyricsRaw.hashCode()}"
            if (LyricVideoTimelineCache.contains(key)) {
                LyricVideoTimelineCache.get(key)
            } else {
                val built = try {
                    buildLyricVideoTimeline(videoId, lyricsRaw)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                LyricVideoTimelineCache.put(key, built)
                built
            }
        }
        lyricTimeline = timeline
        // only listen to both audio streams when the captions couldn't line the video up
        audioMap = if (timeline == null) playerConnection.service.matchSongToVideo(mediaId, videoId) else null
    }

    return remember(lyricTimeline, audioMap) {
        audioMap?.let { map -> { songMs: Long -> map.videoMsAt(songMs) } }
            ?: lyricTimeline?.let { timeline ->
                // the lyrics' own offset counts too: it's what puts the lyrics, and so the video, on the song
                { songMs: Long -> timeline.videoMsAt(songMs + playerConnection.lyricsOffsetMs.value) }
            }
    }
}
