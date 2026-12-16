package com.mochyy.mochymusic

import androidx.media3.common.C
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import app.podium.player.api.QueuePosition
import com.mochyy.mochymusic.playback.QueuePositionProgress
import org.junit.Assert.assertEquals
import org.junit.Test

class Opus126RegressionTest {
    @Test
    fun settledShuffleOrderUsesPlaybackPositionInsteadOfSourceIndex() {
        val total = 161
        val firstTrack = 150
        // Media3 generates a provisional order before OPUS moves the chosen song to the front.
        val provisional = DefaultShuffleOrder((0 until total).filter { it != firstTrack }.plus(firstTrack).toIntArray(), 1)
        val active = DefaultShuffleOrder((listOf(firstTrack) + (0 until total).filter { it != firstTrack }).toIntArray(), 2)
        val provisionalIndex = provisional.trackIndices().indexOf(firstTrack)
        val actual = active.trackIndices()
        assertEquals(total - 1, provisionalIndex)
        assertEquals(0, actual.indexOf(firstTrack))
        assertEquals((0 until total).toSet(), actual.toSet())

        val previous = QueuePositionProgress()
        previous.update(1, provisionalIndex, total, 0, 0)
        assertEquals(QueuePosition(1, total), previous.update(1, actual.indexOf(firstTrack), total, 0, 0))

        val settled = QueuePositionProgress()
        listOf(1 to 50, 50 to 50, 51 to 60, 60 to 60, 61 to 70, 151 to 160, 161 to 161).forEach { (position, cap) ->
            val playingTrack = actual[position - 1]
            assertEquals(QueuePosition(position, cap), settled.update(1, actual.indexOf(playingTrack), total, 0, 0))
        }
        assertEquals(QueuePosition(1, total), settled.update(1, actual.indexOf(firstTrack), total, 0, 0))
        assertEquals(QueuePosition(1, 50), settled.update(2, actual.indexOf(firstTrack), total, 0, 0))
    }

    @Test
    fun restoredShuffleProgressCountsManualTracksInActiveOrder() {
        val manual = setOf(140, 141)
        val actual = DefaultShuffleOrder((listOf(160, 140) + (0 until 160).filter { it != 140 }).toIntArray(), 3)
            .trackIndices()
        val current = actual.indexOf(140)
        val restored = QueuePositionProgress().apply { restore(4, 61) }

        assertEquals(
            QueuePosition(2, 72),
            restored.update(4, current, actual.size, manual.size, actual.take(current + 1).count { it in manual }),
        )
        assertEquals(61, restored.reached(4))
        assertEquals(161, actual.size)
    }

    private fun DefaultShuffleOrder.trackIndices(): List<Int> =
        generateSequence(firstIndex) { getNextIndex(it) }.takeWhile { it != C.INDEX_UNSET }.toList()
}
