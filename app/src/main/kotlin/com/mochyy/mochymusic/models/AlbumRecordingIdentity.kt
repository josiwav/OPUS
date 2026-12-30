package com.mochyy.mochymusic.models

import android.content.Context
import com.mochyy.mochymusic.db.MusicDatabase
import com.mochyy.mochymusic.playback.canonicalAlbumAudio
import com.mochyy.mochymusic.utils.OfflineMode
import com.mochyy.mochymusic.extensions.isInternetConnected
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_ATV
import com.music.innertube.pages.AlbumPage
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** Use the list declared by this release, never search results or another edition. */
internal fun confirmedAlbumRecordingAliases(page: AlbumPage, canonical: List<SongItem>): Map<String, String> {
    if (!page.album.browseId.startsWith("MPRE") || !page.album.playlistId.startsWith("OLAK")) return emptyMap()
    val rows = page.songs.associateBy { it.id }
    val references = canonical.associateBy { it.id }
    val orderedPairs = canonicalAlbumAudio(page.album, page.songs, canonical).filter { (id, reference) ->
        val first = rows.getValue(id)
        val other = references.getValue(reference)
        id != reference && first.duration != null && first.duration == other.duration &&
            first.explicit == other.explicit && first.musicVideoType != "MUSIC_VIDEO_TYPE_UGC"
    }
    // The provider's Play endpoint on the same album row can prove the audio ID even if
    // other slots in the two listings differ. Never infer a pair from search text.
    val directPairs = page.songs.mapNotNull { row ->
        val audio = references[row.catalogueAudioId] ?: return@mapNotNull null
        if (row.id == audio.id || row.musicVideoType == "MUSIC_VIDEO_TYPE_UGC" ||
            row.album?.id != page.album.browseId || audio.album?.id != page.album.browseId ||
            row.explicit != audio.explicit || audio.musicVideoType != MUSIC_VIDEO_TYPE_ATV
        ) return@mapNotNull null
        row.id to audio.id
    }.toMap()
    return orderedPairs + directPairs
}

internal suspend fun reconcileAlbumRecordings(database: MusicDatabase, page: AlbumPage): Boolean {
    if (OfflineMode.isOn || !page.album.playlistId.startsWith("OLAK") || !page.album.browseId.startsWith("MPRE")) return false
    val canonical = page.backingSongs ?: withTimeoutOrNull(5_000) {
        YouTube.albumSongs(page.album.playlistId, page.album).getOrNull()
    } ?: return false
    val edition = page.editionSongs ?: page.songs
    val pairs = confirmedAlbumRecordingAliases(page.copy(songs = edition), canonical)
    database.withTransaction {
        val ids = pairs.keys + pairs.values
        (edition + canonical).distinctBy { it.id }.filter { it.id in ids }.forEach { song ->
            if (getSongByIdBlocking(song.id) == null) insert(song.toMediaMetadata())
        }
        linkVerifiedAlbumRecordings(pairs)
        storeAlbumRecordingMetadata(page, page.songs.map { it.id } + ids)
    }
    return true
}

/** Previous favorites are reconciled gradually even if their album is never opened again. */
internal suspend fun repairSavedRecordingAliases(context: Context, database: MusicDatabase) {
    delay(2_000)
    if (OfflineMode.isOn || !context.isInternetConnected()) return
    val checked = context.getSharedPreferences("opus_recording_alias_checks_v2", Context.MODE_PRIVATE)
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
