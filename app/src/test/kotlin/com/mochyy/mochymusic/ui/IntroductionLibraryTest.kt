package com.mochyy.mochymusic.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.mochyy.mochymusic.db.entities.*
import com.mochyy.mochymusic.ui.component.detail.uncroppedArtwork
import com.mochyy.mochymusic.ui.screens.library.CollectionEntry
import com.mochyy.mochymusic.ui.screens.library.layoutOf
import com.mochyy.mochymusic.ui.theme.collectionSamples
import com.mochyy.mochymusic.viewmodels.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime
import java.util.Locale

class IntroductionLibraryTest {
    private val choices = (1..11).map { ArtistEntity("UC$it", "Artist $it") }

    @Test fun artistGridKeepsSelectionsAndFillsMissingPortraits() {
        val saved = choices.first().copy(name = "Guardado")
        val remote = choices.first().copy(name = "Original", thumbnailUrl = "portrait")
        val selected = choices.last().copy(name = "Otro artista")
        val all = artistChoices(listOf(saved), listOf(remote, remote), listOf(selected), "")
        assertEquals(1, all.count { it.id == saved.id })
        assertEquals("portrait", all.first().thumbnailUrl)
        assertEquals("Guardado", all.first().name)
        assertTrue(selected in all)
        assertEquals(listOf(selected), artistChoices(listOf(saved), emptyList(), listOf(selected), "oTrO"))
        assertEquals(1, artistChoices(listOf(saved), listOf(remote), listOf(selected), "Original").size)
        assertTrue(artistChoices(emptyList(), emptyList(), emptyList(), "qqqqq").isEmpty())
    }

    @Test fun distinctSelectionAndBoundaries() {
        var selected = emptyList<ArtistEntity>()
        assertFalse(selected.canFinishSelection())
        choices.forEachIndexed { i, artist ->
            selected = selected.toggleSelection(artist)
            assertEquals(minOf(i + 1, 10), selected.size)
            assertEquals(i >= 2, selected.canFinishSelection())
        }
        assertFalse(choices.canFinishSelection())
        assertFalse((choices.take(2) + choices.first()).canFinishSelection())
        assertEquals(9, selected.toggleSelection(choices.first().copy(name = "new name")).size)
        assertFalse(selected.take(3).toggleSelection(choices.first()).canFinishSelection())
        assertTrue(offlineArtists.canFinishSelection())
    }

    @Test fun localHeartsPreserveBookmarksAndFeedOnlyCurrentPicks() {
        val time = LocalDateTime.of(2026, 1, 2, 0, 0)
        val old = choices.first().copy(name = "saved", thumbnailUrl = "portrait", bookmarkedAt = time)
        assertEquals(old, choices.first().savedForSetup(old, time.plusDays(1)))
        val picked = choices[1].savedForSetup(null, time)
        assertEquals(time, picked.bookmarkedAt)
        val records = listOf(Artist(old, 2), Artist(picked, 0), Artist(choices[2], 6))
        assertEquals(listOf("UC2", "UC1"), selectedArtists(listOf("UC2", "UC3", "UC1"), records).map { it.id })
    }

    @Test fun preserveAspectAtSource() {
        assertEquals("https://lh3.googleusercontent.com/x=s1440",
            "https://lh3.googleusercontent.com/x=w420-h420-p-l90-rj".uncroppedArtwork())
        for (url in listOf("content://media/external/audio/media/2", "https://host/image?token=w41-h42"))
            assertEquals(url, url.uncroppedArtwork())
    }

    @Test fun localHueWithoutCrossBleedOrTransparentPixels() {
        val image = IntArray(400) { if (it % 20 < 10) Color.Red.toArgb() else Color.Blue.toArgb() }
        image[380] = 0x0000ff00
        val samples = collectionSamples(image, 20, 20, listOf(Color.Green, Color.Yellow))
        assertEquals(listOf(Color.Green, Color.Yellow, Color.Red, Color.Blue), samples)
        val gray = Color(0xff868686)
        assertEquals(gray, collectionSamples(IntArray(20) { gray.toArgb() }, 5, 4, listOf(Color.Red))[2])
        assertEquals(Color.White, collectionSamples(IntArray(4), 2, 2, listOf(Color.White))[3])
    }

    @Test fun leaderNeverRepeatsInEitherModeAndSearchStillFindsThem() {
        for (columns in listOf(null, 3)) {
            fun rows(ids: List<String>, leader: String?, term: String = "") = layoutOf(ids,
                { CollectionEntry(it, it, null, "portrait-$it") }, term, columns, { null }, Locale.ROOT, leader, null)
            val all = listOf("A", "B", "C")
            assertEquals(listOf("A", "C"), rows(all, "B").ordered)
            assertEquals("portrait-B", rows(all, "B").coverUrl)
            assertEquals(all, rows(all, null).ordered)
            assertEquals(all, rows(all, "D").ordered)
            assertEquals(listOf("B"), rows(all, "B", "B").ordered)
            assertTrue(rows(listOf("B"), "B").rows.isEmpty())
            assertTrue(rows(emptyList(), null).rows.isEmpty())
        }
    }

    private fun song(id: String, duration: Int = 30, uri: String? = null) =
        Song(SongEntity(id, "Same title", duration, isLocal = uri != null, localUri = uri), choices.take(2))

    @Test fun aliasesUseOnePlayableRowWithoutMergingNames() {
        val song = song("1")
        val offline = song.copy(song = song.song.copy(id = "2", isDownloaded = true), recordingAlias = RecordingAlias("2", "1"))
        val rows = libraryUnion(listOf(song, offline, song("3", -1), song("4", 145)), emptyList(), ::mediaKey)
        assertEquals(listOf("2", "3", "4"), rows.map { it.id })
        assertEquals(175, rows.sumOf { it.song.duration.coerceAtLeast(0) })
        assertEquals(mapOf("UC1" to 3, "UC2" to 3), rows.artistCounts())
    }

    @Test fun deviceRowsRespectGrantsAndPreferExistingImports() {
        val saved = song("stored", uri = "content://media/external/audio/media/72")
        val files = listOf(song("A", uri = "content://media/external_primary/audio/media/72"),
            song("B", uri = "content://media/external/audio/media/74"))
        assertEquals(listOf("stored", "B"), libraryUnion(listOf(saved), files, ::mediaKey).map { it.id })
        val sd = song("sd", uri = "content://media/CAFE-1234/audio/media/72")
        assertEquals(2, libraryUnion(listOf(saved), listOf(sd), ::mediaKey).size)
        assertTrue(libraryUnion(listOf(saved), emptyList()) { null }.isEmpty())
        assertEquals(listOf(saved), libraryUnion(listOf(saved), emptyList(), ::mediaKey))
    }
}
