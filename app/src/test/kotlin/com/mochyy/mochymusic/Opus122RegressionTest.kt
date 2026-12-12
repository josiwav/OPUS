package com.mochyy.mochymusic

import com.mochyy.mochymusic.extensions.toPersistQueue
import com.mochyy.mochymusic.extensions.toQueue
import com.mochyy.mochymusic.i18n.musicDescriptionLanguage
import com.mochyy.mochymusic.importer.TrackMatch
import com.mochyy.mochymusic.models.PersistQueue
import com.mochyy.mochymusic.playback.queues.ListQueue
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Opus122RegressionTest {
    @Test fun likedOriginSurvivesQueueRestoreWhileLegacyQueueHasNoOrigin() {
        val saved = ListQueue(title = "Favorites", items = emptyList(), likedCollection = true)
            .toPersistQueue("Favorites", emptyList(), 0, 0)
        val bytes = ByteArrayOutputStream().apply { ObjectOutputStream(this).use { it.writeObject(saved) } }
        val restored = ObjectInputStream(ByteArrayInputStream(bytes.toByteArray())).use { it.readObject() as PersistQueue }
        assertTrue((restored.toQueue() as ListQueue).likedCollection)
        assertFalse((restored.copy(queueData = null).toQueue() as ListQueue).likedCollection)
    }

    @Test fun pinnedImportReconstructsEveryCreditAndKeepsUnknownIdsUnknown() {
        val match = TrackMatch("fixture", "Title", "A", source = "test", songId = "track",
            songArtists = listOf("A", "B", "C"), songArtistIds = listOf("UCa", "UCb", null))
        assertEquals(listOf("A", "B", "C"), match.pinnedSong().artists.map { it.name })
        assertEquals(listOf("UCa", "UCb", null), match.pinnedSong().artists.map { it.id })
        assertEquals(listOf(null, null, null), match.copy(songArtistIds = emptyList()).pinnedSong().artists.map { it.id })
    }

    @Test fun descriptiveTranslationUsesTheApplicationLanguageAndScript() {
        assertEquals("es", musicDescriptionLanguage(Locale.forLanguageTag("es-NI")))
        assertEquals("en", musicDescriptionLanguage(Locale.forLanguageTag("en-GB")))
        assertEquals("fr", musicDescriptionLanguage(Locale.forLanguageTag("fr-CA")))
        assertEquals("zh-TW", musicDescriptionLanguage(Locale.forLanguageTag("zh-Hant-HK")))
        assertEquals("zh-CN", musicDescriptionLanguage(Locale.forLanguageTag("zh-Hans-CN")))
    }
}
