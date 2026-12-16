package com.mochyy.mochymusic.playback

import app.podium.player.api.QueuePosition

/** One counter per playback service, independent of the queue's origin. */
internal class QueuePositionProgress {
    private var generation: Long? = null
    private var automaticPositionReached = 0

    fun restore(progressiveGeneration: Long, reached: Int) {
        generation = progressiveGeneration
        automaticPositionReached = reached.coerceAtLeast(0)
    }

    fun reached(queueGeneration: Long): Int =
        automaticPositionReached.takeIf { generation == queueGeneration } ?: 0

    fun update(
        queueGeneration: Long,
        index: Int,
        size: Int,
        manualCount: Int,
        manualThroughCurrent: Int,
    ): QueuePosition? {
        val full = QueuePosition.full(index, size) ?: return null
        if (generation != queueGeneration) restore(queueGeneration, 0)

        val automaticSize = size - manualCount
        automaticPositionReached = maxOf(
            automaticPositionReached,
            full.position - manualThroughCurrent,
        )
        val automaticLimit = if (automaticPositionReached <= 50) 50L
            else ((automaticPositionReached.toLong() + 9) / 10) * 10
        val displayedTotal = automaticLimit.coerceAtMost(automaticSize.toLong()).toInt() + manualCount
        return QueuePosition(full.position, maxOf(full.position, displayedTotal))
    }
}
