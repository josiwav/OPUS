package com.mochyy.mochymusic.playback

import app.podium.player.api.QueuePosition

/** One instance per connection, shared by both player interfaces. */
internal class QueuePositionProgress {
    private var generation: Long? = null
    private var automaticPositionReached = 0

    fun restore(progressiveGeneration: Long, reached: Int) {
        generation = progressiveGeneration
        automaticPositionReached = reached.coerceAtLeast(0)
    }

    fun reached(progressiveGeneration: Long?): Int =
        automaticPositionReached.takeIf { generation != null && generation == progressiveGeneration } ?: 0

    fun update(
        progressiveGeneration: Long?,
        index: Int,
        size: Int,
        manualCount: Int,
        manualThroughCurrent: Int,
    ): QueuePosition? {
        val full = QueuePosition.full(index, size) ?: return null
        if (progressiveGeneration == null) return full
        if (generation != progressiveGeneration) {
            generation = progressiveGeneration
            automaticPositionReached = 0
        }

        val automaticSize = size - manualCount
        automaticPositionReached = maxOf(
            automaticPositionReached.coerceAtMost(automaticSize),
            full.position - manualThroughCurrent,
        )
        val automaticLimit = if (automaticPositionReached <= 50) 50L
            else ((automaticPositionReached.toLong() + 9) / 10) * 10
        val displayedTotal = automaticLimit.coerceAtMost(automaticSize.toLong()).toInt() + manualCount
        return QueuePosition(full.position, maxOf(full.position, displayedTotal))
    }
}
