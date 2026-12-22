// MediaItemExt.kt

package com.mochyy.mochymusic.extensions

import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata.MEDIA_TYPE_MUSIC
import com.music.innertube.models.Artist
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.SongItem
import com.music.innertube.pages.orderRecordingCredits
import com.mochyy.mochymusic.db.entities.Song
import com.mochyy.mochymusic.db.entities.AlbumEntity
import com.mochyy.mochymusic.importer.LocalArtwork
import com.mochyy.mochymusic.models.MediaMetadata
import com.mochyy.mochymusic.models.ResolvedSongCredits
import com.mochyy.mochymusic.models.toMediaMetadata
import com.mochyy.mochymusic.playback.albumAudioCacheKey
import com.mochyy.mochymusic.songedit.SongEdits

val MediaItem.metadata: MediaMetadata?
    get() = localConfiguration?.tag as? MediaMetadata

fun Song.toMediaItem(): MediaItem {
    val metadata = toMediaMetadata()
    val display = metadata.artists.joinToString { it.name }
    return MediaItem.Builder()
        .setMediaId(song.id)
        .setUri(if (song.isLocal && song.localUri != null) song.localUri else song.id)
        .setCustomCacheKey(if (metadata.exactAlbumAudio) albumAudioCacheKey(song.id, metadata.album?.id) else song.id)
        .setTag(metadata)
        .setMediaMetadata(
            androidx.media3.common.MediaMetadata.Builder()
                .setTitle(song.title)
                .setSubtitle(display)
                .setArtist(display)
                // a local cover goes out as a link android auto and widgets can open, not a file inside mochy's own folder
                .setArtworkUri(LocalArtwork.shareableUri(metadata.thumbnailUrl))
                .setAlbumTitle(song.albumName)
                .setAlbumArtist(metadata.artists.firstOrNull()?.name)
                .setDisplayTitle(song.title)
                .setMediaType(MEDIA_TYPE_MUSIC)
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .setExtras(Bundle().apply {
                    putString("artwork_uri", metadata.thumbnailUrl)
                })
                .build()
        )
        .build()
}

// built through the metadata so a youtube result picks up the song's hand edits too
fun SongItem.toMediaItem() = toMediaMetadata().copy(
    exactAlbumAudio = album?.id?.startsWith("MPRE") == true && catalogueAudioId?.let { it != id } == true,
).toMediaItem().withCreditsBrowseId(creditsBrowseId)

internal fun Song.toEditionMediaItem(edition: AlbumEntity): MediaItem =
    if (edition.isLocal || song.isLocal) toMediaItem() else toMediaMetadata().copy(
        album = MediaMetadata.Album(edition.id, edition.title),
        thumbnailUrl = edition.thumbnailUrl?.takeIf(String::isNotBlank) ?: song.thumbnailUrl,
        exactAlbumAudio = true,
    ).toMediaItem()

internal fun SongItem.toEditionMediaItem(edition: AlbumItem): MediaItem = toMediaMetadata().copy(
    album = MediaMetadata.Album(edition.browseId, edition.title),
    thumbnailUrl = edition.thumbnail.takeIf(String::isNotBlank) ?: thumbnail,
    exactAlbumAudio = true,
).toMediaItem().withCreditsBrowseId(creditsBrowseId)

// the hand edits from the song edit sheet go on here, so the notification, the lock screen and the queue show them
fun MediaMetadata.toMediaItem(): MediaItem {
    val edited = SongEdits.applyTo(this)
    return (if (exactAlbumAudio) edited.copy(album = album, thumbnailUrl = thumbnailUrl) else edited).buildMediaItem()
}

private fun MediaMetadata.buildMediaItem() = MediaItem.Builder()
    .setMediaId(id)
    .setUri(localUri ?: id)
    .setCustomCacheKey(if (exactAlbumAudio) albumAudioCacheKey(id, album?.id) else id)
    .setTag(this)
    .setMediaMetadata(
        androidx.media3.common.MediaMetadata.Builder()
            .setTitle(title)
            .setSubtitle(artists.joinToString { it.name })
            .setArtist(artists.joinToString { it.name })
            .setArtworkUri(LocalArtwork.shareableUri(thumbnailUrl))
            .setAlbumTitle(album?.title)
            .setAlbumArtist(artists.firstOrNull()?.name)
            .setDisplayTitle(title)
            .setMediaType(MEDIA_TYPE_MUSIC)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .setExtras(Bundle().apply {
                thumbnailUrl?.let { putString("artwork_uri", it) }
            })
            .build()
    )
    .build()

/** Refresh only credits for the same recording, keeping the media source and queue extras. */
fun MediaItem.withProviderCredits(
    detail: MediaMetadata,
    browseId: String? = null,
    canonical: Boolean = false,
    authoritative: Boolean = false,
): MediaItem {
    val current = metadata ?: return this
    if (detail.id != current.id || current.localUri != null ||
        SongEdits.of(current.id)?.artistList != null
    ) return this
    val storedCredits = current.artists.map { Artist(name = it.name, id = it.id) }
    val detailCredits = detail.artists.map { Artist(name = it.name, id = it.id) }
    val artists = when {
        authoritative -> com.music.innertube.pages.mergeSongCredits(detailCredits, emptyList())
        canonical -> orderRecordingCredits(current.id, detailCredits, storedCredits)
        else -> ResolvedSongCredits.display(current.id, orderRecordingCredits(current.id, storedCredits, detailCredits))
    }
    val mapped = artists.map { MediaMetadata.Artist(id = it.id, name = it.name) }
    val endpoint = browseId ?: creditsBrowseId
    if (mapped == current.artists) return withCreditsBrowseId(endpoint)
    val display = mapped.joinToString { it.name }
    return buildUpon()
        .setTag(current.copy(artists = mapped))
        .setMediaMetadata(mediaMetadata.buildUpon().setArtist(display).setSubtitle(display)
            .setAlbumArtist(mapped.firstOrNull()?.name).build())
        .build()
        .withCreditsBrowseId(endpoint)
}

private const val CreditsBrowseIdExtra = "opus.creditsBrowseId"

val MediaItem.creditsBrowseId: String?
    get() = mediaMetadata.extras?.getString(CreditsBrowseIdExtra)

fun MediaItem.withCreditsBrowseId(id: String?): MediaItem {
    if (id == null || id == creditsBrowseId) return this
    val extras = Bundle(mediaMetadata.extras ?: Bundle()).apply { putString(CreditsBrowseIdExtra, id) }
    return buildUpon().setMediaMetadata(mediaMetadata.buildUpon().setExtras(extras).build()).build()
}

/**
 * Flags a song the infinite queue lined up on its own (the queue's "Autoplay" section), as
 * opposed to one the user queued. Kept in the media metadata extras so it travels with the item
 * through the player's timeline.
 */
private const val AutoplayExtra = "mochy.autoplay"

val MediaItem.isAutoplay: Boolean
    get() = mediaMetadata.extras?.getBoolean(AutoplayExtra, false) == true

fun MediaItem.withAutoplay(autoplay: Boolean): MediaItem {
    if (isAutoplay == autoplay) return this
    val extras = Bundle(mediaMetadata.extras ?: Bundle()).apply { putBoolean(AutoplayExtra, autoplay) }
    return buildUpon()
        .setMediaMetadata(mediaMetadata.buildUpon().setExtras(extras).build())
        .build()
}

/**
 * Flags a song the user queued by hand ("Add to Queue" / "Play next"), as opposed to one that
 * came with the queue they started or one Autoplay lined up. These are the queue's "Next in Queue"
 * songs: they play ahead of everything else, and starting another song doesn't drop them.
 */
private const val ManualQueueExtra = "mochy.manualqueue"

val MediaItem.isManualQueued: Boolean
    get() = mediaMetadata.extras?.getBoolean(ManualQueueExtra, false) == true

fun MediaItem.withManualQueued(manual: Boolean): MediaItem {
    if (isManualQueued == manual) return this
    val extras = Bundle(mediaMetadata.extras ?: Bundle()).apply { putBoolean(ManualQueueExtra, manual) }
    return buildUpon()
        .setMediaMetadata(mediaMetadata.buildUpon().setExtras(extras).build())
        .build()
}
