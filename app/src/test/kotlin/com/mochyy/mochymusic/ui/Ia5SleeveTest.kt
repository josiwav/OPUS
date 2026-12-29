package com.mochyy.mochymusic.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.mochyy.mochymusic.ui.component.detail.SleeveFadeLength
import com.mochyy.mochymusic.ui.component.detail.SleeveClearance
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.constants.PlayerCoverStyle
import com.mochyy.mochymusic.ui.component.detail.sleeveMix
import com.mochyy.mochymusic.ui.player.customize.coverArtBox
import com.mochyy.mochymusic.ui.player.immersiveArtBox
import org.junit.Assert.*
import org.junit.Test

class Ia5SleeveTest {
    @Test fun immersiveSizeFollowsImageWidthInsteadOfPhoneHeight() {
        for (width in listOf(320, 360, 412, 580)) {
            for (height in listOf(640, 800, 924)) {
                for (ratio in listOf(1f, 16f / 9f, 0.8f, 4f / 3f)) {
                    val box = immersiveArtBox(width.dp, height.dp, ratio)
                    assertEquals(width.dp, box.width)
                    assertEquals(minOf(width.dp / ratio, height.dp), box.height)
                    assertEquals(0.dp, box.x)
                    assertEquals(0.dp, box.y)
                }
            }
        }
        assertEquals(360.dp, immersiveArtBox(360.dp, 800.dp, Float.NaN).height)
    }

    @Test fun existingCoverSizingIsIndependent() {
        val edge = coverArtBox(PlayerCoverStyle.EDGE_TO_EDGE, 360.dp, 800.dp, 24.dp)
        val boxed = coverArtBox(PlayerCoverStyle.SQUARED, 360.dp, 800.dp, 24.dp)
        assertEquals(504.dp, edge.height)
        assertEquals(312.dp, boxed.width)
        assertEquals(boxed.width, boxed.height)
        assertEquals(24.dp, boxed.x)
    }

    @Test fun fadeStartsAtPlayAndClearsBeforeFirstTrack() {
        for (info in listOf(35f, 66f, 104f, 160f, 252f)) {
            for (scale in listOf(1f, 1.5f, 3f)) {
                val end = (info + SleeveFadeLength.value) * scale
                val firstTrack = end + SleeveClearance.value * scale
                fun mix(y: Float) = sleeveMix(y, info * scale, end)
                assertEquals(0f, mix(0f), 0f)
                assertEquals(0f, mix(info * scale), 0f)
                assertEquals(0.5f, mix((info * scale + end) / 2f), 0.00001f)
                assertTrue(SleeveFadeLength >= 200.dp)
                assertEquals(1f, mix(firstTrack - 12f * scale), 0f)
                assertEquals(1f, mix(end), 0.00001f)
                assertEquals(1f, mix(end + 10), 0.00001f)
                var last = 0f
                for (i in 1..end.toInt()) {
                    val next = mix(i.toFloat())
                    assertTrue(next >= last - 0.000001f && next <= 1.000001f)
                    assertTrue(next - last < 0.009f)
                    last = next
                }
            }
        }
    }

    @Test fun darkExtractedTonesKeepLightLabelsAndThemeActionsReadable() {
        val colors = listOf(0xff570d28, 0xff073b63, 0xff033a2b, 0xff161619, 0xff4f420c, 0xff451450)
        for (source in colors.map { Color(it) }) {
            for (surface in listOf(Color.White, Color(0xfff8f8fa), Color(0xff101014), Color.Black)) {
                val label = surface.copy(alpha = sleeveMix(76f, 118f, 334f)).compositeOver(source)
                val action = surface.copy(alpha = sleeveMix(138f, 118f, 334f)).compositeOver(source)
                assertTrue(1.05f / (label.luminance() + 0.05f) >= 4.5f)
                val contrast = if (action.luminance() > 0.179f) (action.luminance() + 0.05f) / 0.05f
                    else 1.05f / (action.luminance() + 0.05f)
                assertTrue(contrast >= 4.5f)
            }
        }
    }
}
