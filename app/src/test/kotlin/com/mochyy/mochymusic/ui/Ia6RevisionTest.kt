package com.mochyy.mochymusic.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.mochyy.mochymusic.eq.stage.StageBox
import com.mochyy.mochymusic.ui.screens.audiolab.stage.StageView
import com.mochyy.mochymusic.playback.SleepTimer
import com.mochyy.mochymusic.playback.sleepGain
import com.mochyy.mochymusic.ui.component.LikedCoverColors
import com.mochyy.mochymusic.ui.component.backdrop.BackdropEffectScopeImpl
import com.mochyy.mochymusic.ui.player.QueueRow
import com.mochyy.mochymusic.ui.player.QueueSection
import com.mochyy.mochymusic.ui.player.buildQueueRows
import com.mochyy.mochymusic.ui.player.models.QueueItemData
import com.mochyy.mochymusic.ui.player.precedingUid
import java.lang.reflect.Proxy
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class Ia6RevisionTest {
    @Test fun scaledGlassUsesTheSameRadiusAsTheOuterClip() {
        val scope = CanvasDrawScope()
        scope.drawContext.density = Density(3f)
        scope.drawContext.layoutDirection = LayoutDirection.Ltr
        scope.drawContext.size = Size(980f, 294f)
        for (scale in listOf(1f, .33f, .25f)) {
            for (radius in listOf(5, 11, 22)) {
                val effect = object : BackdropEffectScopeImpl() {
                    override val shape = RoundedCornerShape(radius.dp)
                }
                effect.update(scope, scale)
                val actual = effect.shape.topStart.toPx(effect.size, effect)
                assertEquals(radius * 3f, actual / scale, .001f)
            }
        }
    }

    @Test fun stageProjectionPreservesSourcePositionAcrossRoomSizesAndRotation() {
        for (box in listOf(StageBox(5f, 6f, 3f), StageBox(13f, 8f, 4f))) {
            for (yaw in listOf(-22f, 0f, 22f, 135f)) {
                val view = StageView(Size(800f, 680f), box, yaw, 32f)
                for (height in listOf(0f, .4f, .9f)) {
                    val position = view.project(.22f, height, -.63f)
                    val hit = requireNotNull(view.onLevel(position.point, height))
                    assertEquals(.22f, hit.first, .0001f)
                    assertEquals(-.63f, hit.second, .0001f)
                    assertTrue(view.heightPixels(.22f, height, -.63f) > 1f)
                }
            }
        }
    }

    @Test fun likedPaletteMatches142ForEmptySingleMultipleAndChangedFavorites() {
        val r = Color.Red
        val b = Color.Blue
        val g = Color.Green
        val y = Color.Yellow
        val samples = listOf(
            emptyList(), listOf(emptyList()), listOf(listOf(r)), listOf(listOf(r, b, g)),
            listOf(listOf(r, b), listOf(g, r), emptyList(), listOf(y)),
            listOf(listOf(y), listOf(y, b), listOf(g), listOf(r), listOf(Color.Magenta)),
        )
        for (input in samples + samples.asReversed()) {
            val palettes = input.take(4).filter { it.isNotEmpty() }
            val read = (palettes.map { it.first() } + palettes.flatten()).distinct().take(4)
            val expected = if (read.isEmpty()) LikedCoverColors.Default else List(4) { i -> read[i % read.size] }
            val actual = LikedCoverColors.selectLikedColors(input)
            assertEquals(expected, actual)
            assertEquals(expected.first(), LikedCoverColors.theme(actual))
        }
    }

    @Test fun pendingQueueUsesWindowIdsAndNeverMovesNowPlayingOrHistory() {
        val items = (1..100).map { QueueItemData(it, "same", "title", "artist", null, isAutoplay = it == 100) }
        for (source in listOf(items, items.dropLast(1).reversed() + items.last())) {
            val initial = buildQueueRows(source, 3)
            val rows = initial.toMutableList()
            val start = rows.indexOfFirst { it is QueueRow.Song && it.section == QueueSection.CONTINUE }
            val end = rows.indexOfLast { it is QueueRow.Song && it.section == QueueSection.CONTINUE }
            val last = rows.removeAt(end)
            rows.add(start, last)
            assertEquals(source[3].uid, precedingUid(rows, start, source[3].uid))
            assertEquals(last.key, precedingUid(rows, start + 1, source[3].uid))
            assertEquals(initial.take(start), rows.take(start))
            assertEquals(initial.drop(end + 1), rows.drop(end + 1))
            assertEquals(100, rows.filterIsInstance<QueueRow.Song>().map { it.key }.distinct().size)
            rows.add(end, rows.removeAt(start))
            assertEquals(initial, rows)
            assertEquals(source[97].uid, precedingUid(rows, end, source[3].uid))
        }
    }

    @Test fun endOfTrackTimerPausesOnceAndClearsOnBothKindsOfEnd() {
        var pauses = 0
        val player = Proxy.newProxyInstance(Player::class.java.classLoader, arrayOf(Player::class.java)) { _, method, _ ->
            if (method.name == "pause") { pauses++; null } else error(method.name)
        } as Player
        runBlocking {
            val timer = SleepTimer(this, player)
            timer.start(-1)
            timer.onPlaybackStateChanged(Player.STATE_READY)
            assertTrue(timer.isActive)
            timer.onPlaybackStateChanged(Player.STATE_ENDED)
            timer.notifySongTransition()
            assertFalse(timer.isActive)
            assertEquals(1, pauses)
            timer.start(-1)
            timer.onMediaItemTransition(null, Player.MEDIA_ITEM_TRANSITION_REASON_AUTO)
            assertFalse(timer.isActive)
            assertEquals(2, pauses)
            timer.start(-1)
            timer.clear()
            timer.onPlaybackStateChanged(Player.STATE_ENDED)
            assertEquals(2, pauses)
        }
    }

    @Test fun timerFadesRestoresAndExpiresWithoutChangingUserGain() = runBlocking {
        var gain = .8f
        var pauses = 0
        val player = Proxy.newProxyInstance(Player::class.java.classLoader, arrayOf(Player::class.java)) { _, method, args ->
            when (method.name) {
                "isPlaying" -> true
                "getVolume" -> gain
                "setVolume" -> { gain = args[0] as Float; null }
                "pause" -> { pauses++; null }
                else -> error(method.name)
            }
        } as Player
        assertEquals(1f, sleepGain(15000))
        assertEquals(.5f, sleepGain(5000))
        assertEquals(0f, sleepGain(-1))
        val timer = SleepTimer(this, player)
        timer.fadeEnabled = true
        timer.startSeconds(5)
        delay(160)
        assertTrue(gain in 0f..0.4f)
        timer.pause()
        assertEquals(.8f, gain)
        timer.resume()
        delay(100)
        timer.clear()
        assertEquals(.8f, gain)
        assertEquals(0, pauses)
        timer.startSeconds(1)
        delay(1200)
        assertFalse(timer.isActive)
        assertEquals(1, pauses)
        assertEquals(.8f, gain)
    }
}
