package com.mochyy.mochymusic.viewmodels

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Process
import android.provider.MediaStore
import com.mochyy.mochymusic.db.entities.ArtistEntity
import com.mochyy.mochymusic.db.entities.Song
import com.mochyy.mochymusic.db.entities.SongEntity
import com.mochyy.mochymusic.importer.DeviceMusicScanner
import com.mochyy.mochymusic.importer.DeviceSong
import com.mochyy.mochymusic.importer.LocalFolders
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import java.io.File
import java.util.UUID

// No background import. These rows live only in the list and pass their own URI to the player.
private fun DeviceSong.toLibrarySong(): Song {
    val path = uri.toString()
    return Song(
        SongEntity("LOCAL_" + UUID.nameUUIDFromBytes(path.toByteArray()), title,
            (durationMs / 1000).toInt(), artworkUri, isLocal = true, localUri = path),
        listOfNotNull(artist?.let { ArtistEntity("device:$it", it, isLocal = true) }),
    )
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
internal fun Context.deviceLibrary(refresh: Flow<Int>): Flow<List<Song>> = refresh.flatMapLatest {
    if (!DeviceMusicScanner.hasAccess(this)) return@flatMapLatest flowOf(emptyList<Song>())
    callbackFlow {
        val observer = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) { trySend(Unit) }
        }
        val registered = try {
            contentResolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer)
            true
        } catch (_: SecurityException) { false }
        trySend(Unit)
        awaitClose { if (registered) contentResolver.unregisterContentObserver(observer) }
    }.conflate().map {
        try {
            DeviceMusicScanner.scan(this, emptySet()).map { it.toLibrarySong() }
        } catch (_: SecurityException) {
            emptyList()
        }
    }
}

// The virtual external collection and the volume-specific collection can address the same MediaStore row.
internal fun mediaKey(uri: String): String {
    val primary = "content://media/external_primary/audio/media/"
    return if (uri.startsWith(primary)) "content://media/external/audio/media/" + uri.removePrefix(primary) else uri
}

internal fun Context.localFileKey(path: String): String? {
    val uri = Uri.parse(path)
    if (uri.scheme == "file" || uri.scheme == null)
        return uri.path?.takeIf { File(it).canRead() }
    val media = uri.authority == MediaStore.AUTHORITY
    val granted = (media && DeviceMusicScanner.hasAccess(this)) ||
        checkUriPermission(uri, Process.myPid(), Process.myUid(), Intent.FLAG_GRANT_READ_URI_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED
    if (!granted && !runCatching {
            contentResolver.openFileDescriptor(uri, "r")?.use { true } == true
        }.getOrDefault(false)) return null
    val canonical = if (media) uri else LocalFolders.mediaStoreUri(this, uri) ?: uri
    return mediaKey(canonical.toString())
}

// Neither a shared title nor artist metadata establishes that two recordings are identical.
internal fun libraryUnion(stored: List<Song>, device: List<Song>, fileKey: (String) -> String?): List<Song> {
    val rows = LinkedHashMap<String, Song>()
    fun add(track: Song, transient: Boolean) {
        val path = track.song.localUri
        val key = if (track.song.isLocal || path != null) {
            if (path == null) return
            val file = if (transient) mediaKey(path) else fileKey(path) ?: return
            "file:$file"
        } else "recording:" + (track.recordingAlias?.recordingId ?: track.id)
        val previous = rows[key]
        if (previous == null || (!previous.song.isDownloaded && track.song.isDownloaded)) rows[key] = track
    }
    stored.forEach { add(it, false) }
    device.forEach { add(it, true) }
    return rows.values.toList()
}

internal fun List<Song>.artistCounts(): Map<String, Int> =
    asSequence().flatMap { row -> row.artists.map { it.id }.distinct() }.groupingBy { it }.eachCount()
