package com.mochyy.mochymusic

import app.podium.player.api.QueuePosition
import com.mochyy.mochymusic.db.matchesCollectionQuery
import com.mochyy.mochymusic.playback.LegacyPlaybackQueue
import com.mochyy.mochymusic.playback.QueuePositionProgress
import com.mochyy.mochymusic.playback.SavedPlaybackQueue
import com.mochyy.mochymusic.playback.SavedQueueTrack
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Opus124RegressionTest {
    @Test fun restoresSyntheticQueueSerializedWithTheOfficialMinified1009Classes() {
        fun fixture(name: String) = File(requireNotNull(javaClass.getResource("/opus124/official-1009/$name")).toURI())
        val queue = fixture("queue.data")
        val optional = File(queue.parentFile, "absent-for-this-fixture")
        val restored = LegacyPlaybackQueue.read(queue, fixture("state.data"), fixture("manual.data"), optional, optional)
        assertEquals(listOf("QA Legacy A", "QA Legacy A", "QA Legacy B"), restored.entries.map { it.title })
        assertEquals(1, restored.index)
        assertEquals(9_700L, restored.position)
        assertEquals(listOf(false, true, false), restored.entries.map { it.manual })
        assertTrue(restored.shuffle)
        assertEquals(2, restored.repeatMode)
        assertFalse(restored.playing)
    }

    @Test fun restoresLikedQueueWrittenByTheOfficialMinified1010Apk() {
        val file = File(requireNotNull(javaClass.getResource("/opus124/official-1010-liked-queue.data")).toURI())
        val optional = File(file.parentFile, "absent-for-this-fixture")
        val restored = LegacyPlaybackQueue.read(file, optional, optional, optional, optional)
        assertEquals(listOf("OPUS QA Catalog C", "OPUS QA Trace B", "OPUS QA Trace A"), restored.entries.map { it.title })
        assertEquals(2, restored.index)
        assertTrue(restored.likedCollection)
        assertTrue(restored.finiteCollection)
        assertTrue(restored.progressive)
        assertEquals(listOf("OPUS QA", "Credit QA"), restored.entries.last().artists.map { it.name })
    }

    @Test fun restoredCollectionKeepsTheReachedWindowUntilAReplacement() {
        val before = QueuePositionProgress()
        assertEquals(QueuePosition(1, 50), before.update(9, 0, 161, 0, 0))
        assertEquals(QueuePosition(50, 50), before.update(9, 49, 161, 0, 0))
        assertEquals(QueuePosition(51, 60), before.update(9, 50, 161, 0, 0))
        assertEquals(QueuePosition(60, 60), before.update(9, 59, 161, 0, 0))
        assertEquals(QueuePosition(61, 70), before.update(9, 60, 161, 0, 0))

        val reopened = QueuePositionProgress()
        reopened.restore(2, before.reached(9))
        assertEquals(QueuePosition(45, 70), reopened.update(2, 44, 161, 0, 0))
        assertEquals(QueuePosition(45, 48), reopened.update(2, 44, 48, 0, 0))
        assertEquals(QueuePosition(45, 70), reopened.update(2, 44, 161, 0, 0))
        assertEquals(QueuePosition(151, 160), reopened.update(2, 150, 161, 0, 0))
        assertEquals(QueuePosition(161, 161), reopened.update(2, 160, 161, 0, 0))
        assertEquals(QueuePosition(1, 55), reopened.update(3, 0, 166, 5, 0))
        assertEquals(QueuePosition(1, 65), reopened.update(4, 0, 65, 65, 1))
    }

    @Test fun savedStateRetainsTheCurrentOccurrenceAndManualMarks() {
        val song = SavedQueueTrack("sameId", "Local track", emptyList(), 240, localUri = "content://music/1")
        val saved = SavedPlaybackQueue(
            title = "QA",
            entries = listOf(song, song.copy(manual = true), song),
            index = 1,
            position = 56_000,
            playlistId = "playlistId",
            collectionId = "collectionId",
            finiteCollection = true,
            progressive = true,
            shuffle = true,
            shuffleOrder = listOf(2, 1, 0),
            automaticReached = 61,
        )
        val decoded = Json.decodeFromString<SavedPlaybackQueue>(Json.encodeToString(saved))
        assertEquals(saved, decoded)
        assertTrue(decoded.entries[decoded.index].manual)
        assertFalse(decoded.playing)
    }

    @Test fun collectionSearchMatchesAlbumAndEveryCreditedArtistWithinTheCollection() {
        val artists = sequenceOf("Lead Artist", "Featured Artist")
        val albums = listOf("An Album", "Another Release", null)
        assertEquals(listOf(0), albums.indices.filter { matchesCollectionQuery("an alb", "Other title", artists, albums[it]) })
        assertTrue(matchesCollectionQuery("featured", "Other title", artists, null))
        assertTrue(matchesCollectionQuery("TITLE", "Other title", emptySequence(), null))
        assertFalse(matchesCollectionQuery("External Album", "Other title", artists, null))
    }
}
