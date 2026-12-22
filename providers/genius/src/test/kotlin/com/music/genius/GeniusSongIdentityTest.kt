package com.music.genius

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeniusSongIdentityTest {
    @Test fun `a shared artist name or a partial title does not identify a song`() {
        assertFalse(Genius.matches(song("Lagrimita", "Feid", "Feid & Alvaro Diaz"), "YOKO", "Álvaro Díaz"))
        assertFalse(Genius.matches(song("YOKO (Live)", "Alvaro Diaz"), "YOKO", "Álvaro Díaz"))
        assertFalse(Genius.matches(song("YOKO", "Alvaro Diaz Tribute"), "YOKO", "Álvaro Díaz"))
        assertTrue(Genius.matches(song("YOKO", "Alvaro Diaz"), "YOKO", "Álvaro Díaz"))
    }

    @Test fun `native title and its Latin spelling can identify the same song`() {
        assertTrue(Genius.matches(song("フィナーレ。(Finale.)", "eill"), "Finale.", "eill"))
    }

    private fun song(title: String, artist: String, credits: String = artist) = buildJsonObject {
        put("title", title)
        put("primary_artist", buildJsonObject { put("name", artist) })
        put("artist_names", credits)
    }
}
