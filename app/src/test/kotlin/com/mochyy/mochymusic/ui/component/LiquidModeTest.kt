package com.mochyy.mochymusic.ui.component

import org.junit.Assert.assertEquals
import org.junit.Test

class LiquidModeTest {
    @Test fun switchingOnDefaultsToPerformanceAndRemembersBothModes() {
        for (raw in listOf("", "Frost", "unknown")) {
            assertEquals(MiniLens.Soft, MiniLens.Frost.switched(true, raw))
        }
        for (chosen in listOf(MiniLens.Soft, MiniLens.Deep)) {
            val off = chosen.switched(false, "")
            assertEquals(MiniLens.Frost, off)
            assertEquals(chosen, off.switched(true, chosen.name))
            assertEquals(chosen, chosen.switched(true, ""))
        }
    }

    @Test fun headerBlurWorksWithoutALensAndHonorsTheGlobalBlurSwitch() {
        assertEquals(MiniLens.Frost, MiniLens.Frost.effective(31, true, true, false))
        assertEquals(true, headerBlurSupported(31, true, true))
        assertEquals(true, headerBlurSupported(36, true, true))
        assertEquals(false, headerBlurSupported(30, true, true))
        assertEquals(false, headerBlurSupported(33, false, true))
        assertEquals(false, headerBlurSupported(35, true, false))
    }

    @Test fun blurTracksTheVisibleHeaderAndExtendsBeyondItsLastRow() {
        assertEquals(124, headerBlurHeight(84, 0f, 40))
        assertEquals(244, headerBlurHeight(204, 0f, 40))
        assertEquals(200, headerBlurHeight(204, 44.2f, 40))
        assertEquals(124, headerBlurHeight(204, 120f, 40))
        assertEquals(248, headerBlurHeight(408, 240f, 80))
    }

    @Test fun blurBoundsSurviveOverscrollAndAnUnmeasuredHeader() {
        assertEquals(0, headerBlurHeight(0, 0f, 40))
        assertEquals(124, headerBlurHeight(84, -20f, 40))
        assertEquals(124, headerBlurHeight(84, Float.NaN, 40))
        assertEquals(40, headerBlurHeight(84, 100f, 40))
    }

    @Test fun artistPhotoStaysClearBeforeFadeAndThenReachesFullBlur() {
        assertEquals(0f, artistEdgeOpacity(0f), 0f)
        assertEquals(0f, artistEdgeOpacity(0.55f), 0f)
        assertEquals(0.5f, artistEdgeOpacity(0.70f), 0.0001f)
        assertEquals(1f, artistEdgeOpacity(0.85f), 0.0001f)
        assertEquals(1f, artistEdgeOpacity(1.2f), 0f)
    }

    @Test fun optInOnly() {
        for (raw in listOf("", "Frost", "unknown")) {
            assertEquals(MiniLens.Frost, MiniLens.read(raw).effective(35, true, true, false))
        }
    }

    @Test fun oldPicksAndAndroid12Fallback() {
        val requested = MiniLens.read("Deep")
        assertEquals(MiniLens.Soft, requested.effective(31, true, true, false))
        assertEquals(MiniLens.Soft, requested.effective(32, true, true, false))
        assertEquals(MiniLens.Deep, requested.effective(33, true, true, false))
        assertEquals(MiniLens.Soft, MiniLens.read("Soft").effective(35, true, true, false))
    }

    @Test fun incompatibleSurfacesKeepOriginalMaterial() {
        for (mode in MiniLens.entries) {
            assertEquals(MiniLens.Frost, mode.effective(30, true, true, false))
            assertEquals(MiniLens.Frost, mode.effective(35, false, true, false))
            assertEquals(MiniLens.Frost, mode.effective(35, true, false, false))
            assertEquals(MiniLens.Frost, mode.effective(35, true, true, true))
        }
    }
}
