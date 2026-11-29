package dev.ramondantas.habitus.domain

import dev.ramondantas.habitus.domain.model.DurationPeriod
import dev.ramondantas.habitus.domain.model.GoalType
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitEntry
import dev.ramondantas.habitus.domain.model.PeriodOverrideState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class ReportTimeframe(val label: String) {
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year")
}

enum class HeatmapCellState {
    EMPTY,
    PARTIAL,
    COMPLETED,
    SKIPPED,
    FAILED
}

data class HeatmapCell(
    val date: LocalDate,
    val level: Int,
    val state: HeatmapCellState
)

data class HabitReportSummary(
    val habit: Habit,
    val cells: List<HeatmapCell>,
    val completionPercent: Int,
    val columns: Int
)

data class ReportDateRange(
    val periodStart: LocalDate,
    val periodEnd: LocalDate,
    val gridStart: LocalDate,
    val gridEnd: LocalDate,
    val columns: Int
)

object HabitReportCalculator {

    private const val ROWS_PER_WEEK = 7

    fun reportRange(
        timeframe: ReportTimeframe,
        periodOffset: Int = 0,
        referenceDate: LocalDate = LocalDate.now(),
        weekStart: DayOfWeek = DayOfWeek.SUNDAY
    ): ReportDateRange {
        val (periodStart, periodEnd) = when (timeframe) {
            ReportTimeframe.WEEK -> {
                val anchor = referenceDate.plusWeeks(periodOffset.toLong())
                val start = anchor.with(TemporalAdjusters.previousOrSame(weekStart))
                start to start.plusDays(6)
            }
            ReportTimeframe.MONTH -> {
                val ym = YearMonth.from(referenceDate).plusMonths(periodOffset.toLong())
                ym.atDay(1) to ym.atEndOfMonth()
            }
            ReportTimeframe.YEAR -> {
                val year = referenceDate.year + periodOffset
                LocalDate.of(year, 1, 1) to LocalDate.of(year, 12, 31)
            }
        }

        val weekEnd = weekStart.minus(1)
        val gridStart = periodStart.with(TemporalAdjusters.previousOrSame(weekStart))
        val gridEnd = periodEnd.with(TemporalAdjusters.nextOrSame(weekEnd))
        val totalDays = ChronoUnit.DAYS.between(gridStart, gridEnd).toInt() + 1
        val columns = (totalDays / ROWS_PER_WEEK).coerceAtLeast(1)

        return ReportDateRange(
            periodStart = periodStart,
            periodEnd = periodEnd,
            gridStart = gridStart,
            gridEnd = gridEnd,
            columns = columns
        )
    }

    fun formatPeriodLabel(
        timeframe: ReportTimeframe,
        periodOffset: Int = 0,
        referenceDate: LocalDate = LocalDate.now(),
        weekStart: DayOfWeek = DayOfWeek.SUNDAY
    ): String {
        val range = reportRange(timeframe, periodOffset, referenceDate, weekStart)
        return when (timeframe) {
            ReportTimeframe.WEEK -> {
                val startFmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
                val endFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
                "${range.periodStart.format(startFmt)} – ${range.periodEnd.format(endFmt)}"
            }
            ReportTimeframe.MONTH -> {
                val monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
                range.periodStart.format(monthFmt)
            }
            ReportTimeframe.YEAR -> range.periodStart.year.toString()
        }
    }

    fun computeReport(
        habit: Habit,
        entries: List<HabitEntry>,
        overridesByPeriodKey: Map<String, PeriodOverrideState>,
        timeframe: ReportTimeframe,
        periodOffset: Int = 0,
        referenceDate: LocalDate = LocalDate.now(),
        weekStart: DayOfWeek = DayOfWeek.SUNDAY
    ): HabitReportSummary {
        val range = reportRange(timeframe, periodOffset, referenceDate, weekStart)
        val entriesByDay = entries
            .filter { it.deletedAtMillis == null && it.habitId == habit.id }
            .groupBy { it.epochDay }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val totalGridDays = range.columns * ROWS_PER_WEEK
        val cells = ArrayList<HeatmapCell>(totalGridDays)

        var scheduledCount = 0
        var completedCount = 0

        for (dayIndex in 0 until totalGridDays) {
            val date = range.gridStart.plusDays(dayIndex.toLong())
            val cell = evaluateCell(
                habit = habit,
                date = date,
                entriesByDay = entriesByDay,
                overridesByPeriodKey = overridesByPeriodKey,
                weekStart = weekStart
            )
            cells.add(cell)

            if (!date.isBefore(range.periodStart) && !date.isAfter(range.periodEnd)) {
                val isScheduled = HabitProgressCalculator.isScheduledOn(habit, date)
                if (isScheduled && cell.state != HeatmapCellState.SKIPPED) {
                    scheduledCount++
                    if (cell.state == HeatmapCellState.COMPLETED) {
                        completedCount++
                    }
                }
            }
        }

        val completionPercent = if (scheduledCount == 0) {
            0
        } else {
            ((completedCount.toFloat() / scheduledCount.toFloat()) * 100f).toInt().coerceIn(0, 100)
        }

        return HabitReportSummary(
            habit = habit,
            cells = cells,
            completionPercent = completionPercent,
            columns = range.columns
        )
    }

    fun evaluateCell(
        habit: Habit,
        date: LocalDate,
        entriesByDay: Map<Long, Int>,
        overridesByPeriodKey: Map<String, PeriodOverrideState>,
        weekStart: DayOfWeek = DayOfWeek.SUNDAY
    ): HeatmapCell {
        val window = HabitProgressCalculator.periodWindow(date, habit.durationPeriod, weekStart)
        val overrideState = overridesByPeriodKey[window.key]
        if (overrideState == PeriodOverrideState.SKIPPED) {
            return HeatmapCell(date = date, level = 0, state = HeatmapCellState.SKIPPED)
        }
        if (overrideState == PeriodOverrideState.FAILED) {
            return HeatmapCell(date = date, level = 0, state = HeatmapCellState.FAILED)
        }

        val (loggedAmount, hasAnyEntry) = if (habit.durationPeriod == DurationPeriod.DAILY ||
            habit.durationPeriod == DurationPeriod.HOURLY
        ) {
            val amount = entriesByDay[date.toEpochDay()] ?: 0
            amount to (date.toEpochDay() in entriesByDay)
        } else {
            var sum = 0
            var found = false
            val startDay = window.start.toEpochDay()
            val endDay = window.endInclusive.toEpochDay()
            for ((epochDay, amount) in entriesByDay) {
                if (epochDay in startDay..endDay) {
                    sum += amount
                    found = true
                }
            }
            sum to found
        }

        val target = habit.targetAmount.coerceAtLeast(1)
        return when (habit.goalType) {
            GoalType.AT_LEAST -> {
                when {
                    loggedAmount <= 0 -> HeatmapCell(date, level = 0, state = HeatmapCellState.EMPTY)
                    loggedAmount >= target -> HeatmapCell(date, level = 4, state = HeatmapCellState.COMPLETED)
                    else -> {
                        val fraction = loggedAmount.toFloat() / target.toFloat()
                        val level = when {
                            fraction >= 0.67f -> 3
                            fraction >= 0.34f -> 2
                            else -> 1
                        }
                        HeatmapCell(date, level = level, state = HeatmapCellState.PARTIAL)
                    }
                }
            }
            GoalType.LESS_THAN -> {
                when {
                    !hasAnyEntry -> HeatmapCell(date, level = 0, state = HeatmapCellState.EMPTY)
                    loggedAmount < target -> HeatmapCell(date, level = 4, state = HeatmapCellState.COMPLETED)
                    else -> HeatmapCell(date, level = 0, state = HeatmapCellState.FAILED)
                }
            }
        }
    }
}
