package com.mochyy.mochymusic.homepicks

import com.music.innertube.models.Artist
import com.music.innertube.models.SongItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class PickQueueTest {
    private fun song(id: String, name: String = "Other") =
        SongItem(id, id, listOf(Artist(name, "UC$name")), thumbnail = "")

    private inner class Source : PickSource {
        override suspend fun recentHistory() = Result.success(listOf(song("heard", "Seed")))
        override suspend fun mixedForYou() = Result.success(listOf(
            ShelfItem("VLRDTMAK1", "Mix de descubrimiento", "", null),
            ShelfItem("VLRDTMAK2", "Novedades", "", null),
        ))
        override suspend fun artistLanding(id: String) = Result.success(ArtistPage(
            "Seed", "cover", listOf(HomeShelf("Albums", listOf(ShelfItem("MPRE1", "New", "Single · 2026", null)))),
            WatchTarget("radio"), null, null, null,
        ))
        override suspend fun watchQueue(target: WatchTarget) = Result.success(
            listOf(song("heard"), song("seed", "Seed"), song("fresh"), song("fresh"))
        )
        override suspend fun moodGenreShelves(id: String, params: String) = Result.success(listOf(
            HomeShelf("Rock", listOf(ShelfItem("VLone", "One", "", null))),
            HomeShelf("Latino", listOf(ShelfItem("VLtwo", "Two", "", null))),
        ))
        override suspend fun playlistAsAudio(id: String) = Result.success(emptyList<SongItem>())
        override suspend fun playlist(id: String) = Result.success(listOf(song(id), song(id)))
    }

    @Test fun stationShelfHasNoReleasesOrRepeatedTargets() = runBlocking {
        val picks = TopPicks.build(Source(), emptyList(), TopPicks.LocalTaste(), stationsOnly = true).picks
        assertEquals(setOf(TopPickKind.PERSONAL_STATION, TopPickKind.DISCOVERY_STATION,
            TopPickKind.ARTIST_AND_SIMILAR, TopPickKind.MOOD), picks.map { it.kind }.toSet())
        assertEquals(picks.size, picks.distinctBy { it.watch?.playlistId }.size)
        assertEquals("RDAMVMheard", picks.single { it.kind == TopPickKind.PERSONAL_STATION }.watch?.playlistId)
        assertTrue(picks.none { it.browseId != null })
    }

    @Test fun stationShelfDeduplicatesRadioFallbackAndSkipsRegularPlaylists() = runBlocking {
        val rows = listOf(HomeShelf("Home", listOf(
            ShelfItem("VLPLordinary", "List", "", null),
            ShelfItem("VLRDTMAK1", "Supermix", "", null),
            ShelfItem("VLRDTMAK1", "Supermix", "", null),
        )))
        val picks = TopPicks.build(Source(), rows, TopPicks.LocalTaste(), stationsOnly = true).picks
        assertEquals(3, picks.size)
        assertEquals(setOf("RDTMAK1", "radio"), picks.mapNotNull { it.watch?.playlistId }.toSet())
        assertEquals(TopPickKind.DISCOVERY_STATION, picks.single { it.watch?.playlistId == "radio" }.kind)
    }

    @Test fun releaseFirstAndSpanishMixes() = runBlocking {
        val built = TopPicks.build(Source(), emptyList(), TopPicks.LocalTaste())
        assertEquals("MPRE1", built.picks.first().browseId)
        assertEquals("RDTMAK1", built.picks.single { it.kind == TopPickKind.DISCOVERY_STATION }.watch?.playlistId)
        assertEquals("RDTMAK2", built.picks.single { it.kind == TopPickKind.NEW_RELEASE_MIX }.watch?.playlistId)
        assertEquals(1, built.picks.count { it.artistName == "Seed" })
    }

    @Test fun discoveryNeverReinsertsHeardOrSeedEvenForShortQueues() = runBlocking {
        val pick = TopPick(TopPickKind.DISCOVERY_STATION, artistName = "Seed", watch = WatchTarget("radio"))
        assertEquals(listOf("fresh"), TopPicks.queue(Source(), pick).getOrThrow().map { it.id })
        assertTrue(TopPicks.queue(Source(), pick.copy(exclude = listOf("fresh"))).isFailure)
    }

    @Test fun moodUsesMatchingShelfAndDeduplicatesFallback() = runBlocking {
        val pick = TopPicks.moodStation(TopPickMood.LOVE, listOf("latino"))
        assertEquals(listOf("two"), TopPicks.queue(Source(), pick).getOrThrow().map { it.id })
    }

    @Test fun corruptCacheAndRoundTrip() {
        assertNull(TopPicks.decode("{"))
        val cache = TopPicks.Stored("user", "hour", listOf(TopPicks.moodStation(TopPickMood.LOVE)),
            mapOf("UC" to 0.5), listOf("first"))
        assertEquals(cache, TopPicks.decode(TopPicks.encode(cache)))
    }
}
