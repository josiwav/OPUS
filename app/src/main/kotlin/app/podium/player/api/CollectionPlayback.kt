package app.podium.player.api

/** Stable queue origin and shuffle preference key. Each part is length-prefixed to avoid collisions. */
@JvmInline
value class CollectionPlaybackId(val value: String) {
    // The first length-prefixed component identifies the collection type.
    fun isKind(kind: String): Boolean = value.startsWith("${kind.length}:$kind")

    companion object {
        fun of(kind: String, vararg parts: String): CollectionPlaybackId =
            CollectionPlaybackId((listOf(kind) + parts).joinToString("") { "${it.length}:$it" })
    }
}

interface CollectionShuffleStore {
    fun enabled(id: CollectionPlaybackId): Boolean
    fun set(id: CollectionPlaybackId, enabled: Boolean)
}

enum class CollectionTransport { START, RESUME, PAUSE }

fun PlaybackSnapshot.transportFor(id: CollectionPlaybackId): CollectionTransport = collectionTransport(
    requested = id,
    active = collectionId,
    resumable = owner == PlaybackOwner.Podium && item != null && status != PlaybackStatus.Ended &&
        (status !is PlaybackStatus.Error || recovery == Recovery.SKIPPING),
    playing = intent == PlayIntent.PLAY,
)

internal fun collectionTransport(
    requested: CollectionPlaybackId,
    active: CollectionPlaybackId?,
    resumable: Boolean,
    playing: Boolean,
): CollectionTransport = when {
    !resumable || active != requested -> CollectionTransport.START
    playing -> CollectionTransport.PAUSE
    else -> CollectionTransport.RESUME
}

/** Presentation contract for a collection's existing buttons and track rows. */
data class CollectionControls(
    val playing: Boolean,
    val shuffled: Boolean,
    val playOrPause: (List<app.podium.core.model.Track>, String) -> Unit,
    val selectTrack: (List<app.podium.core.model.Track>, Int, String) -> Unit,
    val toggleShuffle: () -> Unit,
)
