package app.podium.player.api

/** Player label only. The timeline keeps its own index and size. */
data class QueuePosition(val position: Int, val total: Int) {
    companion object {
        fun full(index: Int, size: Int): QueuePosition? =
            if (index in 0 until size) QueuePosition(index + 1, size) else null
    }
}
