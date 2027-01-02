package com.mochyy.mochymusic.playback

import androidx.datastore.preferences.core.preferencesOf
import com.mochyy.mochymusic.constants.MeteredCeilingKey
import com.mochyy.mochymusic.constants.UnmeteredCeilingKey
import com.mochyy.mochymusic.modules.playbackMix
import com.mochyy.mochymusic.modules.web.chooseMix
import com.mochyy.mochymusic.module.CatalogTrack
import com.mochyy.mochymusic.module.TrackMatcher
import org.junit.Assert.*
import org.junit.Test

class Ia5StreamEvidenceTest {
    @Test fun decoderMimeWinsOverAdvertisedTier() {
        assertEquals("AAC", StreamFacts.codecOf("audio/mp4a-latm", "flac"))
        assertEquals("FLAC", StreamFacts.codecOf("audio/flac", "mp4a.40.2"))
        assertEquals("OPUS", StreamFacts.codecOf("audio/opus", "alac"))
        assertNull(StreamFacts.codecOf(null, "flac"))
        assertNull(StreamFacts(fromModule = true).describe(null))
    }

    @Test fun ordinaryDolbyBedIsNotJoc() {
        assertEquals("E-AC-3", StreamFacts.codecOf("audio/eac3", "ec+3"))
        assertEquals("DOLBY ATMOS", StreamFacts.codecOf("audio/eac3-joc", "ec-3"))
        assertNull(StreamFacts.codecOf(null, "ec+3"))
    }

    @Test fun exclusiveOutputDoesNotResetUserMixOrTier() {
        val stored = mapOf("quality" to "lossless", "mix" to "atmos")
        val effective = playbackMix(stored, stereoOnly = true)
        assertEquals("stereo", effective["mix"])
        assertEquals("lossless", effective["quality"])
        assertEquals("atmos", playbackMix(stored, stereoOnly = false)["mix"])
        assertTrue(playbackMix(emptyMap(), true).isEmpty())
    }

    @Test fun stereoDoesNotFallThroughToAtmosOnlyResults() {
        val bed = TrackMatcher.Scored(CatalogTrack("stereo", "a", "x"), .96f)
        val joc = TrackMatcher.Scored(CatalogTrack("joc", "a", "x"), .94f)
        val isJoc: (CatalogTrack) -> Boolean = { it.id == "joc" }
        assertNull(chooseMix(listOf(joc), false, isJoc))
        assertSame(bed.track, chooseMix(listOf(joc, bed), false, isJoc))
        assertSame(joc.track, chooseMix(listOf(bed, joc), true, isJoc))
        assertSame(bed.track, chooseMix(listOf(bed), true, isJoc))
    }

    @Test fun allNetworkSelectionsReachPlaybackIndependently() {
        for (wifi in StreamCeiling.entries) for (mobile in StreamCeiling.entries) {
            val snapshot = preferencesOf(UnmeteredCeilingKey to wifi.name, MeteredCeilingKey to mobile.name)
            assertEquals(wifi, StreamCeiling.from(snapshot, false))
            assertEquals(mobile, StreamCeiling.from(snapshot, true))
        }
        val old = preferencesOf(UnmeteredCeilingKey to "unknown", MeteredCeilingKey to "LOW")
        assertEquals(StreamCeiling.Default, StreamCeiling.from(old, false))
        assertEquals(StreamCeiling.LOW, StreamCeiling.from(old, true))
    }
}
