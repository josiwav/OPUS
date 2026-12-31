package com.mochyy.mochymusic.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.mochyy.mochymusic.constants.*
import com.mochyy.mochymusic.homepicks.TopPick
import com.mochyy.mochymusic.homepicks.TopPickKind
import com.mochyy.mochymusic.homepicks.homeStations
import com.mochyy.mochymusic.ui.component.detail.lightDetailMix
import com.mochyy.mochymusic.ui.theme.ambientInk
import com.mochyy.mochymusic.ui.theme.coverLightSamples
import org.junit.Assert.*
import org.junit.Test

class IntegrationRoundTest {
    @Test fun spatialLightTracksTheImageAndPreservesContrast() {
        val image = IntArray(400) { if (it % 20 < 10) 0xffff2530.toInt() else 0xff264cff.toInt() }
        val samples = coverLightSamples(image, 20, 20, listOf(Color.Gray))
        assertTrue(samples[2].red > samples[2].blue)
        assertTrue(samples[3].red < samples[3].blue)
        assertEquals(samples[2], coverLightSamples(image.reversedArray(), 20, 20, listOf(Color.Gray))[3])
        for (sample in samples + listOf(Color.White, Color.Black, Color.Yellow, Color.Cyan)) {
            assertTrue(ambientInk(sample, .12f).luminance() <= .121f)
        }
        assertTrue(coverLightSamples(IntArray(10), 2, 5, emptyList()).isEmpty())
    }

    @Test fun ambientTailRemainsVisibleThroughFirstTracks() {
        for (width in listOf(320f, 412f, 520f)) {
            val labels = 145f
            val end = labels + width * .78f
            fun at(offset: Float) = lightDetailMix(labels + offset, labels, end, 74f)
            assertTrue(at(0f) in 0.10f..0.13f)
            assertTrue(at(40f) in 0.50f..0.58f)
            assertTrue(at(90f) in 0.68f..0.80f)
            for (i in -40..210) {
                val delta = at(i + 1f) - at(i.toFloat())
                assertTrue(delta >= 0f && delta < .012f)
            }
            assertTrue(at(90f) < at(150f))
            assertTrue(at(150f) < at(210f))
            assertTrue(at(210f) < 1f)
            assertEquals(1f, at(width), .0001f)
        }
    }

    @Test fun retiredStyleMigratesWithoutTouchingVintageOrCovers() {
        for (id in listOf("LYRICS", "LYRICS_ABSTRACT")) {
            val prefs = mutablePreferencesOf(PlayerStyleKey to id, IpodThemeKey to "U2", ImmersiveCollectionsKey to true)
            migrateOpusPresentationStyles(prefs)
            migrateOpusPresentationStyles(prefs)
            assertEquals("FLAGSHIP", prefs[PlayerStyleKey])
            assertEquals("U2", prefs[IpodThemeKey])
            assertEquals(true, prefs[ImmersiveCollectionsKey])
        }
        assertFalse(PlayerStyle.IPOD in PlayerStyle.selectorColumns.flatten())
    }

    @Test fun stationShelfKeepsOrderAndNeverLeavesArtistSlots() {
        val picks = TopPickKind.entries.map { TopPick(it) }
        val excluded = setOf(TopPickKind.ARTIST_AND_SIMILAR, TopPickKind.FEATURED_ARTIST)
        assertTrue(picks.filter { it.kind in excluded }.homeStations().isEmpty())
        assertEquals(TopPickKind.entries.filterNot { it in excluded }, picks.homeStations().map { it.kind })
        assertTrue(picks.homeStations().any { it.kind == TopPickKind.MOOD })
        assertTrue(picks.homeStations().any { it.kind == TopPickKind.PERSONAL_STATION })
    }
}
