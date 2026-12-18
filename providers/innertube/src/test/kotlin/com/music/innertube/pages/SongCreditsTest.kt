package com.music.innertube.pages

import com.music.innertube.models.Artist
import com.music.innertube.models.BrowseEndpoint
import com.music.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs
import com.music.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig
import com.music.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_ARTIST
import com.music.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_USER_CHANNEL
import com.music.innertube.models.NavigationEndpoint
import com.music.innertube.models.Run
import com.music.innertube.models.splitBySeparator
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

class SongCreditsTest {
    @Test
    fun aLinkedLeadDoesNotHideUnlinkedCollaboratorsOrSplitArtistNames() {
        val runs = listOf(
            Run("Song", null), Run(" • ", null),
            artistRun("Lead", leadId), Run(" & ", null), Run("A, B & C", null),
            Run(" • ", null), Run("Album", NavigationEndpoint(browseEndpoint = BrowseEndpoint("MPREb_record"))),
            Run(" • ", null), Run("3:22", null),
        )
        assertEquals(listOf(Artist("Lead", leadId), Artist("A, B & C", null)), songCredits(runs.splitBySeparator()))
    }

    @Test
    fun unlinkedCreditsHaveDistinctNamesAndNoPlaceholderId() {
        val runs = listOf(Run("First", null), Run(", ", null), Run("Second", null))
        assertEquals(listOf(Artist("First", null), Artist("Second", null)), songCredits(listOf(runs)))
    }

    @Test
    fun capturedYouTubeAlbumBylinePreservesItsOrderWhenMergedWithPartialMetadata() {
        // Track JcWOSgImiRw, 2026-05 YouTube Music response recorded by ytmusicapi.
        val detail = songCredits(listOf(listOf(
            artistRun("XXXTENTACION", "UCnAcxgRZ065f_eXK1o85c1w"),
            Run(" & ", null),
            artistRun("Trippie Redd", "UCc8qwNDy-XWx8P3qMx1b6Wg"),
        )))
        val partial = listOf(Artist("Trippie Redd", null))
        val resolved = mergeSongCredits(detail, partial)
        assertEquals(listOf("XXXTENTACION", "Trippie Redd"), resolved.map { it.name })
        assertEquals(detail, resolved)
        assertEquals(2, resolved.mapNotNull { it.id }.size)
    }

    @Test
    fun differentKnownIdsDoNotCollapseIntoASingleArtist() {
        val primary = listOf(Artist("Same Name", leadId), Artist("Same Name", otherId))
        assertEquals(primary, mergeSongCredits(primary, listOf(Artist("Same Name", null))))
    }

    @Test
    fun canonicalDialogAddsThePerformerMissingFromTheRecordedByline() {
        // The fixture preserves the roles and names from ytmusicapi issue #883.
        val response = Json.parseToJsonElement("""
            {"onResponseReceivedActions":[{"openPopupAction":{"popup":{"dismissableDialogRenderer":{
              "sections":[
                {"dismissableDialogContentSectionRenderer":{
                  "title":{"runs":[{"text":"Performed by"}]},
                  "subtitle":{"runs":[{"text":"YENA"},{"text":"\n"},{"text":"MRCH"}]}}},
                {"dismissableDialogContentSectionRenderer":{
                  "title":{"runs":[{"text":"Written by"}]},
                  "subtitle":{"runs":[{"text":"MRCH"},{"text":"\n"},{"text":"Roho"}]}}},
                {"dismissableDialogContentSectionRenderer":{
                  "title":{"runs":[{"text":"Music metadata provided by"}]},
                  "subtitle":{"runs":[{"text":"YH 엔터테인먼트"}]}}}
              ]}}}}]}
        """).jsonObject
        val byline = listOf(Artist("YENA", leadId))
        val complete = mergeSongCredits(performerCreditsFromDialog(response), byline)
        assertEquals(listOf(Artist("YENA", leadId), Artist("MRCH", null)), complete)
    }

    @Test
    fun spanishConjunctionAndUnicodeDuplicatesAreRemovedWithoutLosingPerformers() {
        val primary = songCredits(listOf(listOf(
            artistRun("Beyoncé", leadId), Run(" Y ", null), Run("Otro\u00A0Artista", null),
            Run(" y\u200e ", null), Run("Other, & Friends", null),
        )))
        val stored = listOf(Artist("Beyonce\u0301", "LA123"), Artist(" y ", null), Artist("otro artista", "LA456"))
        assertEquals(
            listOf(Artist("Beyoncé", leadId), Artist("Otro Artista", null), Artist("Other, & Friends", null)),
            mergeSongCredits(primary, stored),
        )
    }

    @Test
    fun onlyArtistEndpointsProducePublicProfileLinks() {
        val credits = songCredits(listOf(listOf(
            artistRun("Verified", leadId),
            artistRun("User channel", otherId, MUSIC_PAGE_TYPE_USER_CHANNEL),
            Run("Unverified", NavigationEndpoint(browseEndpoint = BrowseEndpoint(otherId))),
            artistRun("Broken", "UC-broken"),
        )))
        assertEquals(listOf(Artist("Verified", leadId), Artist("Unverified", null)), credits)
    }

    private val leadId = "UCnAcxgRZ065f_eXK1o85c1w"
    private val otherId = "UCc8qwNDy-XWx8P3qMx1b6Wg"

    private fun artistRun(name: String, id: String, pageType: String = MUSIC_PAGE_TYPE_ARTIST) =
        Run(name, NavigationEndpoint(browseEndpoint = BrowseEndpoint(
            browseId = id,
            browseEndpointContextSupportedConfigs = BrowseEndpointContextSupportedConfigs(BrowseEndpointContextMusicConfig(pageType)),
        )))
}
