package com.mochyy.mochymusic.playback

import android.util.AtomicFile
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import app.podium.player.api.CollectionPlaybackId
import com.mochyy.mochymusic.extensions.creditsBrowseId
import com.mochyy.mochymusic.extensions.isAutoplay
import com.mochyy.mochymusic.extensions.isManualQueued
import com.mochyy.mochymusic.extensions.metadata
import com.mochyy.mochymusic.extensions.toMediaItem
import com.mochyy.mochymusic.extensions.withAutoplay
import com.mochyy.mochymusic.extensions.withCreditsBrowseId
import com.mochyy.mochymusic.extensions.withManualQueued
import com.mochyy.mochymusic.models.MediaMetadata
import com.mochyy.mochymusic.models.displayCredits
import com.mochyy.mochymusic.models.isProviderRecording
import com.music.innertube.models.Artist
import com.music.innertube.pages.orderRecordingCredits
import java.time.LocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Versioned on-disk representation independent of the APK's minified class names. */
@Serializable
internal data class SavedPlaybackQueue(
    val title: String?,
    val entries: List<SavedQueueTrack>,
    val index: Int,
    val position: Long,
    val playlistId: String? = null,
    val collectionId: String? = null,
    val finiteCollection: Boolean = false,
    val likedCollection: Boolean = false,
    val progressive: Boolean = false,
    val automaticReached: Int = 0,
    val playing: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffle: Boolean = false,
    val shuffleOrder: List<Int> = emptyList(),
    val volume: Float? = null,
    val radioByChoice: Boolean = false,
    val remotePlaylistId: String? = null,
    val remoteContinuation: String? = null,
    val automix: List<SavedQueueTrack> = emptyList(),
    val schema: Int = 1,
) {
    val origin get() = collectionId?.let(::CollectionPlaybackId)

    fun readItems() = entries.map { entry ->
        val albumId = entry.album?.id
        val fromAlbum = entry.localUri == null && albumId?.startsWith("MPRE") == true &&
            origin == app.podium.opusAlbumPlaybackId(albumId)
        (if (fromAlbum) entry.copy(exactAlbumAudio = true) else entry).toMediaItem()
    }

    fun withCreditOrder(
        recordingArtists: Map<String, List<Artist>>,
        editedSongIds: Set<String>,
    ): SavedPlaybackQueue {
        fun reconcile(track: SavedQueueTrack): SavedQueueTrack {
            if (track.id in editedSongIds || !isProviderRecording(track.id, track.localUri)) return track
            val stored = track.artists.map { Artist(it.name, it.id) }
            val artists = orderRecordingCredits(track.id, recordingArtists[track.id].orEmpty(), stored).map {
                SavedQueueTrack.SavedArtist(it.id, it.name)
            }
            return track.copy(artists = artists)
        }
        return copy(entries = entries.map(::reconcile), automix = automix.map(::reconcile))
    }

    fun writeTo(file: AtomicFile) {
        val output = file.startWrite()
        try {
            output.write(Json.encodeToString(this).toByteArray(Charsets.UTF_8))
            file.finishWrite(output)
        } catch (error: Exception) {
            file.failWrite(output)
            throw error
        }
    }

    companion object {
        fun readFrom(file: AtomicFile): SavedPlaybackQueue =
            Json.decodeFromString<SavedPlaybackQueue>(file.readFully().decodeToString())
                .also { require(it.schema == 1 && it.index in it.entries.indices) }
    }
}

@Serializable
internal data class SavedQueueTrack(
    val id: String,
    val title: String,
    val artists: List<SavedArtist>,
    val duration: Int,
    val thumbnail: String? = null,
    val album: SavedAlbum? = null,
    val videoSetId: String? = null,
    val videoType: String? = null,
    val explicit: Boolean = false,
    val liked: Boolean = false,
    val likedAt: String? = null,
    val addedAt: String? = null,
    val libraryAddToken: String? = null,
    val libraryRemoveToken: String? = null,
    val suggestedBy: String? = null,
    val localUri: String? = null,
    val manual: Boolean = false,
    val autoplay: Boolean = false,
    val creditsBrowseId: String? = null,
    val exactAlbumAudio: Boolean = false,
) {
    @Serializable data class SavedArtist(val id: String?, val name: String)
    @Serializable data class SavedAlbum(val id: String, val title: String)

    fun toMediaItem(): MediaItem = MediaMetadata(
        id, title, artists.map { MediaMetadata.Artist(it.id, it.name) }, duration, thumbnail,
        album?.let { MediaMetadata.Album(it.id, it.title) }, videoSetId, videoType, explicit, liked,
        likedAt?.let(LocalDateTime::parse), addedAt?.let(LocalDateTime::parse),
        libraryAddToken, libraryRemoveToken, suggestedBy, localUri, exactAlbumAudio,
    ).let { it.copy(artists = it.displayCredits) }.toMediaItem().withManualQueued(manual).withAutoplay(autoplay).withCreditsBrowseId(creditsBrowseId)

    companion object {
        fun from(item: MediaItem): SavedQueueTrack {
            val metadata = item.metadata ?: MediaMetadata(
                id = item.mediaId,
                title = item.mediaMetadata.title?.toString().orEmpty(),
                artists = listOfNotNull(item.mediaMetadata.artist?.toString()?.let { MediaMetadata.Artist(null, it) }),
                duration = -1,
                thumbnailUrl = item.mediaMetadata.artworkUri?.toString(),
                localUri = item.localConfiguration?.uri?.takeIf { it.scheme in setOf("file", "content") }?.toString(),
            )
            return from(metadata, item.isManualQueued, item.isAutoplay).copy(creditsBrowseId = item.creditsBrowseId)
        }

        fun from(metadata: MediaMetadata, manual: Boolean = false, autoplay: Boolean = false) = SavedQueueTrack(
            metadata.id, metadata.title, metadata.artists.map { SavedArtist(it.id, it.name) }, metadata.duration,
            metadata.thumbnailUrl, metadata.album?.let { SavedAlbum(it.id, it.title) }, metadata.setVideoId,
            metadata.musicVideoType, metadata.explicit, metadata.liked, metadata.likedDate?.toString(),
            metadata.inLibrary?.toString(), metadata.libraryAddToken, metadata.libraryRemoveToken, metadata.suggestedBy,
            metadata.localUri, manual, autoplay, exactAlbumAudio = metadata.exactAlbumAudio,
        )
    }
}
