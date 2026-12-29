package com.mochyy.mochymusic.ui

import com.mochyy.mochymusic.playerBarsHidden
import com.mochyy.mochymusic.ui.screens.search.pickTopResult
import com.mochyy.mochymusic.ui.screens.search.summaryRows
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.YTItem
import com.music.innertube.pages.SearchAudience
import com.music.innertube.pages.SearchSummary
import com.music.innertube.pages.SearchSummaryPage
import org.junit.Assert.*
import org.junit.Test

class Ia5RevisionTest {
    private val artist = ArtistItem("artist", "CORSA", null, shuffleEndpoint = null, radioEndpoint = null)
    private val album = AlbumItem("album", "list", title = "CORSA", artists = null, thumbnail = "")
    private val song = SongItem("song", "Córsa", emptyList(), thumbnail = "")

    @Test fun bothBarChoicesApplyIndependentlyAndRestoreOnCollapse() {
        for (top in listOf(true, false)) for (bottom in listOf(true, false)) {
            assertEquals(!top to !bottom, playerBarsHidden(true, false, top, bottom))
            assertEquals(true to true, playerBarsHidden(true, true, top, bottom))
            assertEquals(false to false, playerBarsHidden(false, false, top, bottom))
            assertEquals(false to false, playerBarsHidden(false, true, top, bottom))
        }
    }

    @Test fun labelledMetricsOnly() {
        assertEquals(2_500_000L, SearchAudience.parse(album, "2,5 M de reproducciones")?.count)
        assertEquals(105_000L, SearchAudience.parse(artist, "105 mil suscriptores")?.count)
        assertEquals(100_000L, SearchAudience.parse(song, "100,000 views")?.count)
        assertEquals(99_900L, SearchAudience.parse(song, "99.9K plays")?.count)
        assertNull(SearchAudience.parse(artist, "600K views"))
        assertNull(SearchAudience.parse(album, "200K subscribers"))
        for (invalid in listOf("2026", "3:48", "120000 tracks", "100K", "1,23,4 views", "3M songs", "1.0 plays")) {
            assertNull(SearchAudience.parse(album, invalid))
        }
    }

    @Test fun comparableExactResultsUseEvidenceWithoutLettingPopularityOverrideQuery() {
        val metrics = mapOf<YTItem, SearchAudience>(
            artist to requireNotNull(SearchAudience.parse(artist, "100 subscribers")),
            album to requireNotNull(SearchAudience.parse(album, "2.4M plays")),
            song to requireNotNull(SearchAudience.parse(song, "3M plays")),
        )
        assertEquals(album, pickTopResult(listOf(artist, album), "Corsa", metrics))
        assertEquals(song, pickTopResult(listOf(artist, album, song), "Corsa", metrics))
        assertEquals(artist, pickTopResult(listOf(artist, album), "Corsa", metrics - album))
        assertEquals(album, pickTopResult(listOf(album, artist), "Corsa", emptyMap()))
        val extended = song.copy(title = "CORSA remix")
        assertEquals(artist, pickTopResult(listOf(extended, artist), "Corsa", metrics + (extended to metrics.getValue(song))))
        assertNull(pickTopResult(emptyList(), "Corsa", metrics))
    }

    @Test fun thresholdOnlyAppliesToSecondaryFeaturedRowsAndSurvivesFilters() {
        val other = song.copy(id = "unreported")
        val items = listOf(artist, album, song, other)
        val metrics = mapOf<YTItem, SearchAudience>(
            artist to requireNotNull(SearchAudience.parse(artist, "99,999 subscribers")),
            song to requireNotNull(SearchAudience.parse(song, "100.000 reproducciones")),
        )
        val featured = SearchSummary("Best match", items, topShelf = true)
        val normal = SearchSummary("Other results", items)
        val page = SearchSummaryPage(listOf(featured, normal), metrics)
            .filterExplicit(true).filterVideoSongs(true).filterYoutubeShorts(true)
        assertEquals(listOf(song), summaryRows(page.summaries.first(), album, page.audiences))
        assertEquals(listOf(artist, song, other), summaryRows(page.summaries.last(), album, page.audiences))
        assertEquals(listOf(song), summaryRows(normal.copy(title = "Resultados principales"), album, metrics))
    }
}
