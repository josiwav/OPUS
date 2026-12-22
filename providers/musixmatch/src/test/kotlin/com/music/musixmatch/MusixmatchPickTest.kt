package com.music.musixmatch

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// real track.search answers (trimmed) from 2026-10-31, so the picks are checked against what musixmatch actually sends
class MusixmatchPickTest {

    private fun tracks(name: String): List<JsonObject> {
        val text = javaClass.classLoader!!.getResource(name)!!.readText()
        return (Json.parseToJsonElement(text) as JsonArray).map { (it as JsonObject)["track"] as JsonObject }
    }

    private fun page(candidate: MusixmatchApi.Candidate) = candidate.track.string("track_share_url").orEmpty().substringAfter("/lyrics/")

    @Test fun `a title written two ways is searched each way`() {
        assertEquals(listOf("フィナーレ。 - Finale.", "フィナーレ。", "Finale."), titleVariants("フィナーレ。 - Finale."))
        assertEquals(listOf("フィナーレ。(Finale.)", "フィナーレ。", "Finale."), titleVariants("フィナーレ。(Finale.)"))
        assertEquals(listOf("Chandelier"), titleVariants("Chandelier"))
        assertEquals(listOf("YOKO - Live"), titleVariants("YOKO - Live"))
    }

    @Test fun `finale is found by its latin half and keeps its analysed page`() {
        val titles = titleVariants("フィナーレ。 - Finale.")
        assertTrue(MusixmatchApi.rank(tracks("finale_full.json"), titles, "eill", 247).isEmpty())
        val ranked = MusixmatchApi.rank(tracks("finale_latin.json"), titles, "eill", 247)
        assertEquals("eill-3/Finale", page(ranked.first()))
        assertTrue(ranked.first().analysed)
    }

    @Test fun `the artist's own copy beats a tribute act of the same length`() {
        val ranked = MusixmatchApi.rank(tracks("someone_like_you.json"), listOf("Someone Like You"), "Adele", 285)
        assertEquals("Adele-5/Someone-Like-You-1", page(ranked.first()))
        assertTrue(ranked.drop(1).any { page(it).startsWith("Adele-3/") })
        assertTrue(ranked.none { page(it).startsWith("Hello-I-m-Adele/") })
    }

    @Test fun `a named page beats one made before the song had its name`() {
        val ranked = MusixmatchApi.rank(tracks("drop_dead.json"), listOf("drop dead"), "Olivia Rodrigo", 225)
        assertEquals("Olivia-Rodrigo/drop-dead-1", page(ranked.first()))
        assertTrue(ranked.any { page(it) == "Olivia-Rodrigo/track-1" })
    }

    @Test fun `duration cannot stand in for a song title`() {
        val candidates = listOf(
            """{"track_id":10,"track_name":"Lagrimita","artist_name":"Alvaro Diaz","track_length":200,"has_lyrics_analysis":1}""",
            """{"track_id":11,"track_name":"YOKO (Live)","artist_name":"Alvaro Diaz","track_length":200}""",
            """{"track_id":12,"track_name":"YOKO","artist_name":"Another Artist","track_length":200}""",
        ).map { Json.parseToJsonElement(it) as JsonObject }
        assertTrue(MusixmatchApi.rank(candidates, titleVariants("YOKO"), "Álvaro Díaz", 200).isEmpty())
        val actual = Json.parseToJsonElement(
            """{"track_id":13,"track_name":"YOKO","artist_name":"Alvaro Diaz","track_length":200}"""
        ) as JsonObject
        assertEquals(actual, MusixmatchApi.rank(candidates + actual, titleVariants("YOKO"), "Álvaro Díaz", 200).single().track)
    }

    @Test fun `a page for another track cannot be merged under the requested URL`() {
        val track = MusixmatchSong(title = "YOKO", artist = "Álvaro Díaz")
        val url = "https://www.musixmatch.com/lyrics/Alvaro-Diaz/YOKO"
        val other = Json.parseToJsonElement(
            """{"name":"Lagrimita","artistName":"Feid","artists":[{"name":"Alvaro Diaz"}],"lens":{"meaning":{"explanation":"Only about Lagrimita"}}}"""
        ) as JsonObject
        assertNull(Musixmatch.mergeVerifiedPage(track, other, url))
        val correct = Json.parseToJsonElement(
            """{"name":"YOKO","artistName":"Alvaro Diaz","lens":{"meaning":{"explanation":"Only about YOKO"}}}"""
        ) as JsonObject
        assertEquals("Only about YOKO", Musixmatch.mergeVerifiedPage(track, correct, url)?.meaning)
        assertNull(Musixmatch.mergeVerifiedPage(track, JsonObject(emptyMap()), url))
    }
}
