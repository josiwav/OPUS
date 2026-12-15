package com.mochyy.mochymusic.playback

import androidx.annotation.Keep
import androidx.media3.common.Player
import app.podium.localFavoritesId
import app.podium.localPlaylistId
import app.podium.player.api.CollectionPlaybackId
import java.io.File
import java.io.InputStream
import java.io.InvalidClassException
import java.io.ObjectInputStream
import java.io.ObjectStreamClass
import java.io.Serializable

/** Reads the private queue files written by the released 1.2.1–1.2.3 APKs. */
@Keep
internal object LegacyPlaybackQueue {
    fun read(
        queue: File,
        player: File,
        manual: File,
        playlist: File,
        automix: File,
    ): SavedPlaybackQueue {
        val saved = queue.inputStream().use { LegacyQueueInput(it).use { input -> input.readObject() as Queue } }
        val side = runCatching {
            player.inputStream().use { LegacyQueueInput(it).use { input -> input.readObject() as State } }
        }.getOrNull()
        val playback = side?.takeIf { it.currentMediaItemIndex == saved.mediaItemIndex && it.currentPosition >= 0 }
        val manualIndices = runCatching {
            manual.inputStream().use { LegacyQueueInput(it).use { input -> (input.readObject() as IntArray).toSet() } }
        }.getOrDefault(emptySet())
        val playlistId = runCatching { playlist.readText().trim().takeIf(String::isNotEmpty) }.getOrNull()
        val liked = saved.queueData is Liked
        val album = when (val data = saved.queueData) {
            is TextData -> data.p
            is IndexedData -> data.p
            else -> null
        }?.let(::CollectionPlaybackId)?.takeIf { it.isKind("local-album") }
        val origin = when {
            liked -> localFavoritesId
            album != null -> album
            playlistId != null -> localPlaylistId(playlistId)
            else -> null
        }
        val savedAutomix = runCatching {
            automix.inputStream().use { LegacyQueueInput(it).use { input ->
                (input.readObject() as Queue).items.map { it.snapshot(false) }
            } }
        }.getOrDefault(emptyList())
        require(saved.mediaItemIndex in saved.items.indices)
        return SavedPlaybackQueue(
            title = saved.title, entries = saved.items.mapIndexed { index, item -> item.snapshot(index in manualIndices) },
            index = saved.mediaItemIndex, position = playback?.currentPosition ?: saved.position,
            playlistId = playlistId, collectionId = origin?.value, finiteCollection = origin != null,
            progressive = origin != null, likedCollection = liked, playing = playback?.let { it.playWhenReady && it.playbackState != Player.STATE_ENDED } == true,
            shuffle = side?.shuffleModeEnabled == true, repeatMode = side?.repeatMode ?: Player.REPEAT_MODE_OFF,
            volume = side?.volume, automix = savedAutomix,
        )
    }

    private class LegacyQueueInput(stream: InputStream) : ObjectInputStream(stream) {
        override fun readClassDescriptor(): ObjectStreamClass {
            val wire = super.readClassDescriptor()
            val type = when (wire.name) {
                "com.mochyy.mochymusic.models.PersistQueue" -> Queue::class.java
                "com.mochyy.mochymusic.models.PersistPlayerState" -> State::class.java
                "com.mochyy.mochymusic.models.QueueType" -> QueueType::class.java
                "com.mochyy.mochymusic.models.QueueData" -> QueueData::class.java
                "cf.c", "cf.d" -> Credit::class.java
                "cf.e" -> Track::class.java
                "cf.f" -> if (wire.fields.isEmpty()) Liked::class.java else TextData::class.java
                "cf.g" -> if (wire.fields.size == 2) IndexedData::class.java else TextData::class.java
                "cf.h" -> TextData::class.java
                "cf.i" -> if (wire.fields.isEmpty()) QueueTypeValue::class.java else TextData::class.java
                "cf.j", "cf.k", "cf.l", "cf.m" -> QueueTypeValue::class.java
                else -> return wire
            }
            val local = ObjectStreamClass.lookup(type)
            if (wire.fields.map { it.name to it.typeCode } != local.fields.map { it.name to it.typeCode }) {
                throw InvalidClassException(wire.name, "Unexpected queue field layout")
            }
            return local
        }

        override fun resolveClass(desc: ObjectStreamClass): Class<*> {
            if (desc.name.startsWith(LegacyPlaybackQueue::class.java.name + '$') ||
                desc.name in collectionTypes
            ) return super.resolveClass(desc)
            throw InvalidClassException(desc.name, "Unsupported queue data")
        }

        override fun resolveProxyClass(interfaces: Array<out String>): Class<*> =
            throw InvalidClassException("Proxy classes are not queue data")
    }

    private val collectionTypes = setOf(
        "java.lang.String", "java.util.ArrayList", "java.util.LinkedList",
        "java.util.Arrays\$ArrayList", "java.util.Collections\$EmptyList", "java.util.Collections\$SingletonList",
        "[I", "[Ljava.lang.Object;",
    )

    // These field names and layouts come from the official APKs' serialization descriptors.
    @Keep private class Queue : Serializable {
        var items: List<Track> = emptyList()
        var mediaItemIndex: Int = -1
        var position: Long = 0
        var queueData: QueueData? = null
        var queueType: QueueType? = null
        var title: String? = null
    }

    @Keep private class State : Serializable {
        var currentMediaItemIndex = -1
        var currentPosition = 0L
        var playWhenReady = false
        var playbackState = Player.STATE_IDLE
        var repeatMode = Player.REPEAT_MODE_OFF
        var shuffleModeEnabled = false
        var timestamp = 0L
        var volume = 0f
    }

    @Keep private open class QueueType : Serializable
    @Keep private class QueueTypeValue : QueueType()
    @Keep private open class QueueData : Serializable
    @Keep private class Liked : QueueData()
    @Keep private class TextData(var p: String?) : QueueData()
    @Keep private class IndexedData(var p: String?, var q: Int) : QueueData()
    @Keep private class Credit(var p: String?, var q: String) : Serializable

    @Keep private class Track : Serializable {
        var p = ""
        var q = ""
        var r: List<Credit>? = null
        var s = -1
        var t: String? = null
        var u: Credit? = null
        var v: String? = null
        var w: String? = null
        var x = false
        var y: String? = null
        var z: String? = null
        var A: String? = null
        var B: String? = null

        fun snapshot(manual: Boolean) = SavedQueueTrack(
            id = p, title = q, artists = r.orEmpty().map { SavedQueueTrack.SavedArtist(it.p, it.q) }, duration = s,
            thumbnail = t, album = u?.let { SavedQueueTrack.SavedAlbum(requireNotNull(it.p), it.q) },
            videoSetId = v, videoType = w, explicit = x, libraryAddToken = y, libraryRemoveToken = z,
            suggestedBy = A, localUri = B, manual = manual,
        )
    }
}
