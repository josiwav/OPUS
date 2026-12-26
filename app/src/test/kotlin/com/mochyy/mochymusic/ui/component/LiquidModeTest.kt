package com.mochyy.mochymusic.ui.component

import org.junit.Assert.assertEquals
import org.junit.Test

class LiquidModeTest {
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
