package com.mochyy.mochymusic

import app.podium.core.model.AlbumId
import app.podium.albumQueuePlaybackId
import app.podium.localAlbumId
import app.podium.opus.OpusCatalogueSource
import app.podium.opusAlbumPlaybackId
import app.podium.player.api.CollectionPlaybackId
import app.podium.player.api.CollectionTransport
import app.podium.player.api.QueuePosition
import app.podium.player.api.collectionTransport
import com.mochyy.mochymusic.db.entities.ArtistEntity
import com.mochyy.mochymusic.extensions.savedAlbumId
import com.mochyy.mochymusic.extensions.toPersistQueue
import com.mochyy.mochymusic.extensions.toQueue
import com.mochyy.mochymusic.models.PersistQueue
import com.mochyy.mochymusic.models.QueueData
import com.mochyy.mochymusic.playback.queues.ListQueue
import com.mochyy.mochymusic.playback.QueuePositionProgress
import com.mochyy.mochymusic.viewmodels.artistProfilePhotos
import com.music.innertube.models.ArtistItem
import com.music.innertube.pages.ArtistPage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Opus123CorrectionsTest {
    @Test
    fun automaticQueueExpandsByTensAndKeepsTheReachedRangeWhenGoingBack() {
        val progress = QueuePositionProgress()
        listOf(
            1 to 50, 49 to 50, 50 to 50, 51 to 60, 52 to 60, 60 to 60, 61 to 70,
            100 to 100, 101 to 110, 421 to 428, 428 to 428, 10 to 428,
        ).forEach { (position, expectedTotal) ->
            assertEquals(QueuePosition(position, expectedTotal), progress.update(1, position - 1, 428, 0, 0))
        }
        assertEquals(QueuePosition(1, 50), progress.update(2, 0, 428, 0, 0))
    }

    @Test
    fun automaticQueueHonorsSmallExactAndNonMultipleSizesAndClampsAfterRemoval() {
        val progress = QueuePositionProgress()
        assertEquals(QueuePosition(1, 32), progress.update(1, 0, 32, 0, 0))
        assertEquals(QueuePosition(50, 50), progress.update(2, 49, 50, 0, 0))
        assertEquals(QueuePosition(50, 50), progress.update(3, 49, 53, 0, 0))
        assertEquals(QueuePosition(51, 53), progress.update(3, 50, 53, 0, 0))
        assertEquals(QueuePosition(51, 51), progress.update(5, 50, 51, 0, 0))
        assertEquals(QueuePosition(101, 110), progress.update(4, 100, 428, 0, 0))
        assertEquals(QueuePosition(46, 46), progress.update(4, 45, 46, 0, 0))
    }

    @Test
    fun manualQueuesShowTheirRealTotalAndUnknownOriginDoesNotRemoveTheVisualLimit() {
        val progress = QueuePositionProgress()
        assertEquals(QueuePosition(1, 65), progress.update(-1, 0, 65, 65, 1))
        assertEquals(QueuePosition(1, 50), progress.update(-2, 0, 428, 0, 0))
        assertNull(progress.update(1, -1, 0, 0, 0))
        assertNull(progress.update(1, 3, 3, 0, 0))
    }

    @Test
    fun mixedQueueCountsManualEntriesOnceAtTheirActualPositions() {
        val progress = QueuePositionProgress()
        assertEquals(QueuePosition(1, 55), progress.update(1, 0, 433, 5, 0))
        assertEquals(QueuePosition(55, 55), progress.update(1, 54, 433, 5, 5))
        assertEquals(QueuePosition(56, 65), progress.update(1, 55, 433, 5, 5))
        assertEquals(QueuePosition(2, 63), progress.update(1, 1, 431, 3, 1))
        assertEquals(QueuePosition(1, 55), progress.update(2, 0, 55, 10, 1))
    }

    @Test
    fun albumControlFollowsTheActualIdentifiedQueueAndNotAMatchingSong() {
        val album = opusAlbumPlaybackId("album-A")
        val sourceAlbum = AlbumId.of(OpusCatalogueSource, "album-A")
        val sameAlbumVintage = albumQueuePlaybackId(sourceAlbum)
        assertEquals("290026a1755efdd5fb0b966040daa554feb9b1fb16be5bfa1eb8094f2edcb3e7", localAlbumId(sourceAlbum).value)
        val otherAlbumSameTitle = opusAlbumPlaybackId("album-B")
        val localWithSameProviderKey = opusAlbumPlaybackId("album-A", local = true)
        val favorites = CollectionPlaybackId.of("favorites")
        assertEquals(album, sameAlbumVintage)
        for (other in listOf(favorites, null, otherAlbumSameTitle, localWithSameProviderKey)) {
            assertEquals(CollectionTransport.START, collectionTransport(album, other, resumable = true, playing = true))
        }
        assertEquals(CollectionTransport.PAUSE, collectionTransport(album, sameAlbumVintage, resumable = true, playing = true))
        assertEquals(CollectionTransport.RESUME, collectionTransport(sameAlbumVintage, album, resumable = true, playing = false))
        assertEquals(CollectionTransport.START, collectionTransport(album, album, resumable = false, playing = false))
    }

    @Test
    fun albumIdentitySurvivesTheExistingSerializedQueueSlotWhileLegacyPlaceholdersDoNotMatch() {
        val album = opusAlbumPlaybackId("album-A")
        val known = ListQueue(title = "title", items = emptyList(), collectionId = album)
            .toPersistQueue("title", emptyList(), 7, 12345)
        val buffer = ByteArrayOutputStream()
        ObjectOutputStream(buffer).use { it.writeObject(known) }
        val restored = ObjectInputStream(ByteArrayInputStream(buffer.toByteArray())).use { it.readObject() as PersistQueue }
        assertEquals(7, restored.mediaItemIndex)
        assertEquals(12345L, restored.position)
        val queue = restored.toQueue() as ListQueue
        assertEquals(7, queue.startIndex)
        assertEquals(12345L, queue.position)
        assertEquals(album, queue.collectionId)
        assertNull(QueueData.LocalAlbumRadioData("local_album_radio").savedAlbumId())
        assertNull(QueueData.LikedCollection.savedAlbumId())
        assertNull(null.savedAlbumId())
    }

    @Test
    fun artistProfileFallsBackOnlyToImagesOfTheSameArtist() {
        val artist = ArtistItem("UC_A", "Artist A", "page-photo", shuffleEndpoint = null, radioEndpoint = null)
        val page = ArtistPage(artist, emptyList(), null, null, profilePhotoUrl = "profile-photo")
        val stored = ArtistEntity("UC_A", "Artist A", thumbnailUrl = "library-photo")
        assertEquals(listOf("profile-photo", "page-photo", "library-photo"), artistProfilePhotos("UC_A", page, stored))
        assertEquals(listOf("page-photo", "library-photo"), artistProfilePhotos("UC_A", page.copy(profilePhotoUrl = ""), stored))
        assertEquals(listOf("library-photo"), artistProfilePhotos("UC_A", page.copy(artist = artist.copy(id = "UC_B")), stored))
        assertEquals(emptyList<String>(), artistProfilePhotos("UC_B", page, stored))
    }
}
