package com.mochyy.mochymusic.models

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.db.DatabaseDao
import com.mochyy.mochymusic.db.entities.AlbumEntity
import com.mochyy.mochymusic.songedit.SongEdits
import com.mochyy.mochymusic.utils.OfflineMode
import com.music.innertube.YouTube
import com.music.innertube.models.ReleaseKind
import com.music.innertube.pages.AlbumPage
import kotlinx.coroutines.withTimeoutOrNull

/** Prefer a uniquely confirmed album over a single, while keeping an actual album context. */
internal fun preferredRecordingRelease(contextId: String?, releases: List<AlbumEntity>): AlbumEntity? {
    val current = releases.firstOrNull { it.id == contextId }
    if (contextId != null && current?.releaseKind != ReleaseKind.SINGLE.name) return current
    val full = releases.filter { it.releaseKind == ReleaseKind.ALBUM.name || it.releaseKind == ReleaseKind.EP.name }
    return full.singleOrNull() ?: current ?: releases.singleOrNull()
}

internal fun MediaMetadata.withRecordingRelease(releases: List<AlbumEntity>): MediaMetadata {
    val release = preferredRecordingRelease(album?.id, releases) ?: return this
    val edits = SongEdits.of(id)
    return copy(
        album = MediaMetadata.Album(release.id, edits?.album ?: release.title),
        thumbnailUrl = edits?.cover ?: release.thumbnailUrl?.takeIf(String::isNotBlank) ?: thumbnailUrl,
    )
}

@Composable
internal fun rememberRecordingPresentation(metadata: MediaMetadata): MediaMetadata {
    val database = LocalDatabase.current
    val releases = recordingReleases(metadata.id)
    val displayed = remember(metadata, releases) { metadata.withRecordingRelease(releases) }
    LaunchedEffect(metadata.id, displayed.album?.id) {
        if (displayed.album != null || OfflineMode.isOn || !isProviderRecording(metadata.id, metadata.localUri)) return@LaunchedEffect
        val detail = withTimeoutOrNull(4_000L) {
            YouTube.queue(videoIds = listOf(metadata.id)).getOrNull()?.firstOrNull { it.id == metadata.id }
        } ?: return@LaunchedEffect
        val albumId = detail.album?.id?.takeIf { it.startsWith("MPRE") } ?: return@LaunchedEffect
        val page = withTimeoutOrNull(5_000L) { YouTube.album(albumId).getOrNull() } ?: return@LaunchedEffect
        if (page.album.browseId != albumId) return@LaunchedEffect
        if (page.songs.none { it.id == metadata.id }) {
            reconcileAlbumRecordings(database, page)
            return@LaunchedEffect
        }
        database.withTransaction {
            if (getSongByIdBlocking(metadata.id) == null) insert(detail.toMediaMetadata())
            storeAlbumRecordingMetadata(page, listOf(metadata.id))
        }
    }
    return displayed
}

@Composable
internal fun rememberRecordingArtwork(id: String, albumId: String?, fallback: String?): String? {
    if (!isProviderRecording(id, null)) return fallback
    val releases = recordingReleases(id)
    return SongEdits.of(id)?.cover
        ?: preferredRecordingRelease(albumId, releases)?.thumbnailUrl?.takeIf(String::isNotBlank)
        ?: fallback
}

@Composable
private fun recordingReleases(id: String): List<AlbumEntity> = key(id) {
    val database = LocalDatabase.current
    remember(database, id) { database.recordingReleases(id) }
        .collectAsState(initial = emptyList()).value
}

/** Update display metadata for a catalogue-confirmed recording without inserting another album row. */
internal fun DatabaseDao.storeAlbumRecordingMetadata(page: AlbumPage, recordingIds: Collection<String>) {
    val album = page.album
    if (recordingIds.isEmpty() || !album.browseId.startsWith("MPRE")) return
    val cover = album.thumbnail.takeIf(String::isNotBlank)
    val releaseKind = album.releaseKind.takeUnless { it == ReleaseKind.UNKNOWN }?.name
    val existing = getAlbumEntity(album.browseId)
    if (existing == null) {
        insert(AlbumEntity(
            id = album.browseId,
            playlistId = album.playlistId,
            title = album.title,
            thumbnailUrl = cover,
            songCount = 0,
            duration = 0,
            year = album.year,
            releaseKind = releaseKind,
        ))
    } else {
        val refreshed = existing.copy(
            thumbnailUrl = cover ?: existing.thumbnailUrl,
            releaseKind = releaseKind ?: existing.releaseKind,
        )
        if (refreshed != existing) update(refreshed)
    }
    for (id in recordingIds) {
        storeVerifiedRecordingRelease(id, album.browseId, album.title, cover)
    }
}
