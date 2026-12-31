package com.mochyy.mochymusic.playback

import com.mochyy.mochymusic.constants.AudioQuality
import com.mochyy.mochymusic.module.applemusic.AppleMusicModule
import com.mochyy.mochymusic.module.jiosaavn.JioSaavnModule
import com.mochyy.mochymusic.modules.SourceModules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamCeilingTest {
    private val yt = SourceModules.YouTubeId
    private val order = listOf("flac-addon", JioSaavnModule.Id, AppleMusicModule.Id, yt)
    private fun sources(tier: StreamCeiling) = order.filter(tier::permits)

    @Test fun sourceOrderAndLosslessPermission() {
        assertEquals(order, sources(StreamCeiling.OPUS))
        assertEquals(order, sources(StreamCeiling.LOSSLESS))
        assertEquals(order.drop(1), sources(StreamCeiling.HIGH))
        assertEquals(listOf(yt), sources(StreamCeiling.MEDIUM))
        assertEquals(listOf(yt), sources(StreamCeiling.LOW))
    }

    @Test fun aLowerTierNeverAddsSources() {
        StreamCeiling.entries.zipWithNext().forEach { (low, high) ->
            assertTrue(sources(high).containsAll(sources(low)))
        }
    }

    @Test fun switchingBackRestoresNetworkChoice() {
        fun tier(metered: Boolean?) =
            StreamCeiling.ceilingFor(StreamCeiling.LOSSLESS, StreamCeiling.LOW, metered)
        assertEquals(StreamCeiling.LOSSLESS, tier(false))
        assertEquals(StreamCeiling.LOW, tier(true))
        assertEquals(StreamCeiling.LOSSLESS, tier(false))
        assertEquals(StreamCeiling.LOSSLESS, tier(null))
    }

    @Test fun saverAndManualLowerTiersWin() {
        StreamCeiling.entries.forEach { tier ->
            assertEquals(AudioQuality.LOW, tier.youtube(AudioQuality.HIGH, false, true))
            assertEquals(AudioQuality.LOW, tier.youtube(AudioQuality.LOW, false, false))
        }
        assertEquals(AudioQuality.MEDIUM, StreamCeiling.LOSSLESS.youtube(AudioQuality.MEDIUM, true, false))
        assertEquals(AudioQuality.LOW, StreamCeiling.LOW.youtube(AudioQuality.HIGH, false, false))
    }

    @Test fun defaultsAllowLosslessOnBothNetworksAndRespectSaver() {
        for (metered in listOf(true, false)) {
            val tier = StreamCeiling.ceilingFor(StreamCeiling.Default, StreamCeiling.Default, metered)
            assertEquals(StreamCeiling.LOSSLESS, tier)
            assertEquals(order, sources(tier))
            assertEquals(AudioQuality.HIGH, tier.youtube(AudioQuality.AUTO, metered, false))
            assertEquals(AudioQuality.LOW, tier.youtube(AudioQuality.AUTO, metered, true))
        }
    }

    @Test fun classicStillUsesTheOriginalAutoPolicy() {
        assertEquals(AudioQuality.MEDIUM, StreamCeiling.OPUS.youtube(AudioQuality.AUTO, true, false))
        assertEquals(AudioQuality.HIGH, StreamCeiling.OPUS.youtube(AudioQuality.AUTO, false, false))
        assertEquals(AudioQuality.MEDIUM, StreamCeiling.MEDIUM.youtube(AudioQuality.AUTO, true, false))
        assertEquals(AudioQuality.MEDIUM, StreamCeiling.MEDIUM.youtube(AudioQuality.HIGH, false, false))
        assertEquals(AudioQuality.LOW, StreamCeiling.MEDIUM.youtube(AudioQuality.LOW, false, false))
        assertEquals(AudioQuality.HIGH, StreamCeiling.LOSSLESS.youtube(AudioQuality.LOSSLESS, true, false))
    }
}
