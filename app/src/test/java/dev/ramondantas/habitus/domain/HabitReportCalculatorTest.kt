package dev.ramondantas.habitus.domain

import dev.ramondantas.habitus.domain.model.DurationPeriod
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitEntry
import dev.ramondantas.habitus.domain.model.PeriodOverrideState
import dev.ramondantas.habitus.domain.model.RepeatSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class HabitReportCalculatorTest {

    private val referenceDate = LocalDate.of(2026, 11, 25) // Wednesday

    @Test
    fun `week range aligns to sunday and monday weekStart with offset`() {
        val sundayRange = HabitReportCalculator.reportRange(
            timeframe = ReportTimeframe.WEEK,
            periodOffset = 0,
            referenceDate = referenceDate,
            weekStart = DayOfWeek.SUNDAY
        )
        assertEquals(LocalDate.of(2026, 11, 22), sundayRange.gridStart)
        assertEquals(LocalDate.of(2026, 11, 28), sundayRange.gridEnd)
        assertEquals(1, sundayRange.columns)

        val mondayPrevRange = HabitReportCalculator.reportRange(
            timeframe = ReportTimeframe.WEEK,
            periodOffset = -1,
            referenceDate = referenceDate,
            weekStart = DayOfWeek.MONDAY
        )
        assertEquals(LocalDate.of(2026, 11, 16), mondayPrevRange.gridStart)
        assertEquals(LocalDate.of(2026, 11, 22), mondayPrevRange.gridEnd)
        assertEquals(1, mondayPrevRange.columns)
    }

    @Test
    fun `month grid aligns to weekStart and spans full 7-row columns`() {
        val habit = Habit(id = "h1", name = "Read", colorArgb = 0xFF38BDF8)

        val sundayMonth = HabitReportCalculator.computeReport(
            habit = habit,
            entries = emptyList(),
            overridesByPeriodKey = emptyMap(),
            timeframe = ReportTimeframe.MONTH,
            periodOffset = 0,
            referenceDate = referenceDate,
            weekStart = DayOfWeek.SUNDAY
        )
        assertEquals(DayOfWeek.SUNDAY, sundayMonth.cells.first().date.dayOfWeek)
        assertEquals(DayOfWeek.SATURDAY, sundayMonth.cells.last().date.dayOfWeek)
        assertEquals(sundayMonth.columns * 7, sundayMonth.cells.size)

        val mondayMonth = HabitReportCalculator.computeReport(
            habit = habit,
            entries = emptyList(),
            overridesByPeriodKey = emptyMap(),
            timeframe = ReportTimeframe.MONTH,
            periodOffset = 0,
            referenceDate = referenceDate,
            weekStart = DayOfWeek.MONDAY
        )
        assertEquals(DayOfWeek.MONDAY, mondayMonth.cells.first().date.dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, mondayMonth.cells.last().date.dayOfWeek)
        assertEquals(mondayMonth.columns * 7, mondayMonth.cells.size)
    }

    @Test
    fun `year grid aligns to weekStart and covers full year`() {
        val yearRange = HabitReportCalculator.reportRange(
            timeframe = ReportTimeframe.YEAR,
            periodOffset = -1,
            referenceDate = referenceDate,
            weekStart = DayOfWeek.MONDAY
        )
        assertEquals(LocalDate.of(2025, 1, 1), yearRange.periodStart)
        assertEquals(LocalDate.of(2025, 12, 31), yearRange.periodEnd)
        assertEquals(DayOfWeek.MONDAY, yearRange.gridStart.dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, yearRange.gridEnd.dayOfWeek)
        assertTrue(yearRange.columns in 52..54)
    }

    @Test
    fun `intensity levels map from 0 to 4 based on goal progress`() {
        val habit = Habit(id = "h2", name = "Drink Water", colorArgb = 0xFF38BDF8, targetAmount = 4)
        val weekStartDay = LocalDate.of(2026, 11, 22) // Sunday

        val entries = listOf(
            HabitEntry(habitId = "h2", epochDay = weekStartDay.plusDays(1).toEpochDay(), amount = 1), // 25% -> 1
            HabitEntry(habitId = "h2", epochDay = weekStartDay.plusDays(2).toEpochDay(), amount = 2), // 50% -> 2
            HabitEntry(habitId = "h2", epochDay = weekStartDay.plusDays(3).toEpochDay(), amount = 3), // 75% -> 3
            HabitEntry(habitId = "h2", epochDay = weekStartDay.plusDays(4).toEpochDay(), amount = 4)  // 100% -> 4
        )

        val report = HabitReportCalculator.computeReport(
            habit = habit,
            entries = entries,
            overridesByPeriodKey = emptyMap(),
            timeframe = ReportTimeframe.WEEK,
            periodOffset = 0,
            referenceDate = referenceDate,
            weekStart = DayOfWeek.SUNDAY
        )

        assertEquals(0, report.cells[0].level)
        assertEquals(HeatmapCellState.EMPTY, report.cells[0].state)

        assertEquals(1, report.cells[1].level)
        assertEquals(HeatmapCellState.PARTIAL, report.cells[1].state)

        assertEquals(2, report.cells[2].level)
        assertEquals(HeatmapCellState.PARTIAL, report.cells[2].state)

        assertEquals(3, report.cells[3].level)
        assertEquals(HeatmapCellState.PARTIAL, report.cells[3].state)

        assertEquals(4, report.cells[4].level)
        assertEquals(HeatmapCellState.COMPLETED, report.cells[4].state)
    }

    @Test
    fun `skipped and failed overrides produce distinct states and affect completionPercent`() {
        val habit = Habit(
            id = "h3",
            name = "Gym",
            colorArgb = 0xFF2DD4BF,
            targetAmount = 1,
            repeatSchedule = RepeatSchedule(
                daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
            )
        )
        val mon = LocalDate.of(2026, 11, 23)
        val wed = LocalDate.of(2026, 11, 25)
        val fri = LocalDate.of(2026, 11, 27)

        val wedKey = HabitProgressCalculator.periodWindow(wed, DurationPeriod.DAILY).key
        val friKey = HabitProgressCalculator.periodWindow(fri, DurationPeriod.DAILY).key

        val report = HabitReportCalculator.computeReport(
            habit = habit,
            entries = listOf(HabitEntry(habitId = "h3", epochDay = mon.toEpochDay(), amount = 1)),
            overridesByPeriodKey = mapOf(
                wedKey to PeriodOverrideState.SKIPPED,
                friKey to PeriodOverrideState.FAILED
            ),
            timeframe = ReportTimeframe.WEEK,
            periodOffset = 0,
            referenceDate = referenceDate,
            weekStart = DayOfWeek.SUNDAY
        )

        val wedCell = report.cells.first { it.date == wed }
        val friCell = report.cells.first { it.date == fri }
        assertEquals(HeatmapCellState.SKIPPED, wedCell.state)
        assertEquals(0, wedCell.level)
        assertEquals(HeatmapCellState.FAILED, friCell.state)
        assertEquals(0, friCell.level)

        // Scheduled days: Mon (completed), Wed (skipped -> excluded), Fri (failed) => 1 / 2 = 50%
        assertEquals(50, report.completionPercent)
    }
}
