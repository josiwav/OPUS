package com.mochyy.mochymusic.models

import android.content.Context
import com.mochyy.mochymusic.db.MusicDatabase
import com.mochyy.mochymusic.playback.canonicalAlbumAudio
import com.mochyy.mochymusic.utils.OfflineMode
import com.mochyy.mochymusic.extensions.isInternetConnected
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import com.music.innertube.pages.AlbumPage
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** Use the list declared by this release, never search results or another edition. */
internal fun confirmedAlbumRecordingAliases(page: AlbumPage, canonical: List<SongItem>): Map<String, String> {
    if (!page.album.browseId.startsWith("MPRE") || !page.album.playlistId.startsWith("OLAK")) return emptyMap()
    val pairs = canonicalAlbumAudio(page.album, page.songs, canonical)
    val rows = page.songs.associateBy { it.id }
    val references = canonical.associateBy { it.id }
    return pairs.filter { (id, reference) ->
        val first = rows.getValue(id)
        val other = references.getValue(reference)
        id != reference && first.duration != null && first.duration == other.duration &&
            first.explicit == other.explicit && first.musicVideoType != "MUSIC_VIDEO_TYPE_UGC"
    }
}

internal suspend fun reconcileAlbumRecordings(database: MusicDatabase, page: AlbumPage): Boolean {
    if (OfflineMode.isOn || !page.album.playlistId.startsWith("OLAK") || !page.album.browseId.startsWith("MPRE")) return false
    val canonical = withTimeoutOrNull(5_000) {
        YouTube.albumSongs(page.album.playlistId, page.album).getOrNull()
    } ?: return false
    val pairs = confirmedAlbumRecordingAliases(page, canonical)
    if (pairs.isNotEmpty()) database.withTransaction {
        val ids = pairs.keys + pairs.values
        (page.songs + canonical).distinctBy { it.id }.filter { it.id in ids }.forEach { song ->
            if (getSongByIdBlocking(song.id) == null) insert(song.toMediaMetadata())
        }
        linkVerifiedAlbumRecordings(pairs)
    }
    return true
}

/** Previous favorites are reconciled gradually even if their album is never opened again. */
internal suspend fun repairSavedRecordingAliases(context: Context, database: MusicDatabase) {
    delay(2_000)
    if (OfflineMode.isOn || !context.isInternetConnected()) return
    val checked = context.getSharedPreferences("opus_recording_alias_checks", Context.MODE_PRIVATE)
    val now = System.currentTimeMillis()
    val retryAfter = 7 * 24 * 60 * 60 * 1000L
    for (albumId in database.albumsForRecordingReconciliation().asSequence()
        .filter { now - checked.getLong(it, 0L) >= retryAfter }.take(12)
    ) {
        if (OfflineMode.isOn || !context.isInternetConnected()) break
        val album = withTimeoutOrNull(5_000) { YouTube.album(albumId).getOrNull() } ?: continue
        if (reconcileAlbumRecordings(database, album)) checked.edit().putLong(albumId, now).apply()
        delay(750)
    }
}
