package com.music.innertube.pages

import com.music.innertube.models.Artist
import com.music.innertube.models.BrowseEndpoint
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
            artistRun("Lead", "UC-lead"), Run(" & ", null), Run("A, B & C", null),
            Run(" • ", null), Run("Album", NavigationEndpoint(browseEndpoint = BrowseEndpoint("MPREb_record"))),
            Run(" • ", null), Run("3:22", null),
        )
        assertEquals(listOf(Artist("Lead", "UC-lead"), Artist("A, B & C", null)), songCredits(runs.splitBySeparator()))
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
        val primary = listOf(Artist("Same Name", "UC-one"), Artist("Same Name", "UC-two"))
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
        val byline = listOf(Artist("YENA", "UC-yena"))
        val complete = mergeSongCredits(performerCreditsFromDialog(response), byline)
        assertEquals(listOf(Artist("YENA", "UC-yena"), Artist("MRCH", null)), complete)
    }

    private fun artistRun(name: String, id: String) = Run(name, NavigationEndpoint(browseEndpoint = BrowseEndpoint(id)))
}
