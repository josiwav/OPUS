package com.mochyy.mochymusic.ui

import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.mochyy.mochymusic.constants.*
import com.mochyy.mochymusic.playback.StreamFacts
import com.mochyy.mochymusic.ui.player.immersiveControlGap
import com.mochyy.mochymusic.ui.player.immersiveControlsInset
import com.mochyy.mochymusic.playback.StreamCeiling
import com.mochyy.mochymusic.ui.screens.audiolab.quickAudioChoice
import com.mochyy.mochymusic.ui.screens.audiolab.quickLimits
import org.junit.Assert.*
import org.junit.Test

class Ia5AudioPersonalizationTest {
    @Test fun distinguishJocFromOrdinaryDolbyAndStereoFormats() {
        assertEquals("DOLBY ATMOS", StreamFacts.codecOf("audio/eac3-joc"))
        assertEquals("E-AC-3", StreamFacts.codecOf("audio/eac3"))
        assertEquals("AC-3", StreamFacts.codecOf("audio/ac3"))
        assertEquals("AAC", StreamFacts.codecOf("audio/mp4", "mp4a.40.2"))
        assertEquals("OPUS", StreamFacts.codecOf("audio/webm", "opus"))
        assertEquals("FLAC", StreamFacts.codecOf("audio/flac"))
        assertEquals("ALAC", StreamFacts.codecOf("audio/alac"))
        assertNull(StreamFacts.codecOf(null))
    }

    @Test fun styleSurvivesMigrationAndLeavesCollectionsIndependent() {
        val prefs = mutablePreferencesOf(PlayerStyleKey to "IMMERSIVE", PlaylistStyleKey to "CLASSIC")
        assertNull(prefs[ImmersiveCollectionsKey])
        for (enabled in listOf(true, false, true)) {
            prefs[ImmersiveCollectionsKey] = enabled
            migrateOpusPresentationStyles(prefs)
            assertEquals(enabled, prefs[ImmersiveCollectionsKey])
            assertEquals("CLASSIC", prefs[PlaylistStyleKey])
            assertEquals(PlayerStyle.IMMERSIVE, PlayerStyle.fromStored(prefs[PlayerStyleKey])?.modernStyle)
        }
    }

    @Test fun studioCanSelectAndEditWithoutSharingFlagshipSettings() {
        val choices = PlayerStyle.selectorColumns.flatten()
        assertEquals(1, choices.count { it == PlayerStyle.IMMERSIVE })
        for (former in listOf("LYRICS", "LYRICS_ABSTRACT")) {
            assertEquals(PlayerStyle.FLAGSHIP, PlayerStyle.fromStored(former))
        }
        assertEquals(listOf("FLAGSHIP", "VIDEO", "POSTER"),
            choices.filterNot { it == PlayerStyle.IMMERSIVE }.map { it.name })
        assertTrue(PlayerStyle.IMMERSIVE.hasFullEditor && PlayerStyle.IMMERSIVE.editable)
        assertTrue(PlayerStyle.IMMERSIVE.flagshipFamily)
        assertNotEquals(FlagshipBackgroundStyleKey, ImmersiveBackgroundKey)
        assertNotEquals(FlagshipBottomBarStyleKey, ImmersiveBarKey)
        assertNotEquals(FlagshipTransportLayoutKey, ImmersiveTransportKey)
    }

    @Test fun footerReservesVolumeSpaceAndHonoursSystemInsets() {
        for (nav in listOf(0, 24, 48, 64)) {
            assertEquals((nav + 48).dp, immersiveControlsInset(nav.dp, false))
            assertEquals((nav + 76).dp, immersiveControlsInset(nav.dp, true))
        }
        for (height in 320..1600) assertTrue(immersiveControlGap(height.dp) in 8.dp..54.dp)
    }

    @Test fun quickControlsUseRealChoicesAndPreserveTheCurrentLimit() {
        assertTrue(quickAudioChoice("mix", listOf("stereo", "atmos")))
        assertTrue(quickAudioChoice("quality", listOf("high", "lossless")))
        assertFalse(quickAudioChoice("quality", listOf("high", "low")))
        assertFalse(quickAudioChoice("mix", listOf("stereo")))
        assertFalse(quickAudioChoice("other", listOf("stereo", "atmos")))
        assertEquals(listOf(StreamCeiling.HIGH, StreamCeiling.OPUS), quickLimits(emptyList(), StreamCeiling.HIGH))
        val limits = quickLimits(listOf("external-module"), StreamCeiling.LOSSLESS)
        assertEquals(listOf(StreamCeiling.LOSSLESS, StreamCeiling.OPUS), limits)
    }
}
