package dev.ramondantas.habitus.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class QuitHabitTest {

    @Test
    fun `computeElapsed returns zero when now equals or precedes start`() {
        val start = 1_000_000L

        assertEquals(
            ElapsedDuration(days = 0L, hours = 0L, minutes = 0L, seconds = 0L),
            QuitProgressCalculator.computeElapsed(startMillis = start, nowMillis = start)
        )
        assertEquals(
            ElapsedDuration(days = 0L, hours = 0L, minutes = 0L, seconds = 0L),
            QuitProgressCalculator.computeElapsed(startMillis = start, nowMillis = start - 5_000L)
        )
    }

    @Test
    fun `computeElapsed decomposes days hours minutes and seconds accurately`() {
        val start = 10_000L
        val elapsedMillis = (35L * 86_400L + 2L * 3_600L + 15L * 60L + 33L) * 1000L + 750L

        val result = QuitProgressCalculator.computeElapsed(
            startMillis = start,
            nowMillis = start + elapsedMillis
        )

        assertEquals(ElapsedDuration(days = 35L, hours = 2L, minutes = 15L, seconds = 33L), result)
        assertEquals("35d, 2h, 15m, 33s", result.formatCompact())
    }

    @Test
    fun `formatCompact omits zero leading units`() {
        assertEquals("0s", ElapsedDuration(0L, 0L, 0L, 0L).formatCompact())
        assertEquals("42s", ElapsedDuration(0L, 0L, 0L, 42L).formatCompact())
        assertEquals("5m, 0s", ElapsedDuration(0L, 0L, 5L, 0L).formatCompact())
        assertEquals("3h, 0m, 9s", ElapsedDuration(0L, 3L, 0L, 9L).formatCompact())
        assertEquals("1d, 0h, 0m, 0s", ElapsedDuration(1L, 0L, 0L, 0L).formatCompact())
    }

    @Test
    fun `milestoneFraction handles null zero negative partial and completed milestones`() {
        val start = 5_000L
        val milestone = 10_000L

        assertEquals(0f, QuitProgressCalculator.milestoneFraction(start, start + 5_000L, null), 0.0001f)
        assertEquals(0f, QuitProgressCalculator.milestoneFraction(start, start + 5_000L, 0L), 0.0001f)
        assertEquals(0f, QuitProgressCalculator.milestoneFraction(start, start + 5_000L, -100L), 0.0001f)

        assertEquals(0f, QuitProgressCalculator.milestoneFraction(start, start - 1_000L, milestone), 0.0001f)
        assertEquals(0f, QuitProgressCalculator.milestoneFraction(start, start, milestone), 0.0001f)
        assertEquals(0.25f, QuitProgressCalculator.milestoneFraction(start, start + 2_500L, milestone), 0.0001f)
        assertEquals(1f, QuitProgressCalculator.milestoneFraction(start, start + 10_000L, milestone), 0.0001f)
        assertEquals(1f, QuitProgressCalculator.milestoneFraction(start, start + 25_000L, milestone), 0.0001f)
    }
}
