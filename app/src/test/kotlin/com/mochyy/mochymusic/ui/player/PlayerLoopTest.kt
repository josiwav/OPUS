package com.mochyy.mochymusic.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerLoopTest {
    private fun plan(title: Int, credits: Int?) = PlayerLines().apply {
        this.title.span = LineSpan(title, 100, 28)
        this.credits.span = credits?.let { LineSpan(it, 100, 28) }
    }

    @Test fun stopsAtEndThenAdvancesOneFullPeriodInTheSameOrder() {
        val lines = plan(136, 148)
        val cycle = lines.sequence()
        assertEquals(listOf(lines.title, lines.credits), cycle.map { it.line })
        assertEquals(listOf(36, 48), cycle.map { it.target(true) })
        assertEquals(listOf(200, 224), cycle.map { it.target(false) })
        for (leg in cycle) {
            val span = leg.span
            assertEquals(span.end, span.offset(leg.target(false)))
            assertEquals(span.end + 1, span.offset(leg.target(true) + 1))
            // The leading edge of the copy moves from x=1 to x=0 to x=-1.
            assertEquals(1, span.period - span.offset(span.period - 1))
            assertEquals(0, -span.offset(span.period))
            assertEquals(-1, -span.offset(span.period + 1))
        }
    }

    @Test fun fitsExactlyAndMissingCreditsDoNotAddATurn() {
        assertEquals(0, plan(100, 99).sequence().size)
        assertEquals(0, plan(90, null).sequence().size)
        for (lines in listOf(plan(101, 100), plan(101, null))) {
            assertEquals(lines.title, lines.sequence().single().line)
        }
        val onlyCredits = plan(44, 132)
        assertEquals(onlyCredits.credits, onlyCredits.sequence().single().line)
    }
}
