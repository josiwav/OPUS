package com.music.innertube.pages

import com.music.innertube.models.ArtistItem
import com.music.innertube.models.Run
import com.music.innertube.models.YTItem
import com.music.innertube.models.splitBySeparator

/** Reported precision only. Never infer plays from year, track count, credits, or shelf order. */
data class SearchAudience(val metric: Metric, val count: Long) {
    enum class Metric { SUBSCRIBERS, PLAYS, VIEWS }

    fun outranks(other: SearchAudience): Boolean =
        if (metric == other.metric) count > other.count
        // Unlike units only break relevance ties across orders of magnitude.
        else count.toString().length > other.count.toString().length

    companion object {
        private val labelled = Regex(
            """([0-9][0-9., ]*?) *(k|m|b|mil|millón|millones|million|billion)? *(?:de )?(subscribers?|suscriptor(?:es)?|views?|vistas?|visualizaciones|plays?|reproducciones)"""
        )
        private val grouped = Regex("""[0-9]{1,3}([., ])[0-9]{3}(?:\1[0-9]{3})*""")
        private val short = Regex("""[0-9]+(?:[.,][0-9]{1,2})?""")

        fun parse(item: YTItem, text: String): SearchAudience? {
            val normalized = text.trim().lowercase().replace(' ', ' ').replace(' ', ' ')
            val (number, scale, label) = labelled.matchEntire(normalized)?.destructured ?: return null
            val metric = when {
                label.startsWith("su") -> Metric.SUBSCRIBERS
                label.startsWith("v") -> Metric.VIEWS
                else -> Metric.PLAYS
            }
            if ((item is ArtistItem) != (metric == Metric.SUBSCRIBERS)) return null
            val count = if (scale.isEmpty()) {
                if (number.all(Char::isDigit)) number.toLongOrNull()
                else if (grouped.matches(number)) number.filter(Char::isDigit).toLongOrNull()
                else null
            } else {
                if (!short.matches(number)) return null
                val exponent = when (scale) {
                    "k", "mil" -> 3
                    "b", "billion" -> 9
                    else -> 6
                }
                number.replace(',', '.').toBigDecimalOrNull()?.movePointRight(exponent)?.toPlainString()?.toLongOrNull()
            }
            return SearchAudience(metric, count ?: return null)
        }

        internal fun from(item: YTItem, runs: List<Run>): SearchAudience? =
            runs.splitBySeparator().firstNotNullOfOrNull { segment ->
                if (segment.any { it.navigationEndpoint != null }) null
                else parse(item, segment.joinToString("") { it.text })
            }
    }
}
