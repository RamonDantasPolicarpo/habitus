package dev.ramondantas.habitus.domain

import dev.ramondantas.habitus.domain.model.DurationPeriod
import dev.ramondantas.habitus.domain.model.GoalType
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitDayProgress
import dev.ramondantas.habitus.domain.model.HabitEntry
import dev.ramondantas.habitus.domain.model.PeriodOverrideState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

data class PeriodWindow(
    val key: String,
    val start: LocalDate,
    val endInclusive: LocalDate
)

object HabitProgressCalculator {

    fun periodWindow(
        date: LocalDate,
        period: DurationPeriod,
        weekStart: DayOfWeek = DayOfWeek.SUNDAY
    ): PeriodWindow = when (period) {
        DurationPeriod.HOURLY, DurationPeriod.DAILY -> PeriodWindow(
            key = "D:${date.toEpochDay()}",
            start = date,
            endInclusive = date
        )
        DurationPeriod.WEEKLY -> {
            val start = date.with(TemporalAdjusters.previousOrSame(weekStart))
            PeriodWindow(
                key = "W:${start.toEpochDay()}",
                start = start,
                endInclusive = start.plusDays(6)
            )
        }
        DurationPeriod.MONTHLY -> {
            val ym = YearMonth.from(date)
            PeriodWindow(
                key = "M:${ym.year}-${ym.monthValue}",
                start = ym.atDay(1),
                endInclusive = ym.atEndOfMonth()
            )
        }
        DurationPeriod.YEARLY -> PeriodWindow(
            key = "Y:${date.year}",
            start = LocalDate.of(date.year, 1, 1),
            endInclusive = LocalDate.of(date.year, 12, 31)
        )
        DurationPeriod.ALL -> PeriodWindow(
            key = "ALL",
            start = LocalDate.of(1970, 1, 1),
            endInclusive = LocalDate.of(2999, 12, 31)
        )
    }

    fun previousPeriodDate(date: LocalDate, period: DurationPeriod): LocalDate = when (period) {
        DurationPeriod.HOURLY, DurationPeriod.DAILY -> date.minusDays(1)
        DurationPeriod.WEEKLY -> date.minusWeeks(1)
        DurationPeriod.MONTHLY -> date.minusMonths(1)
        DurationPeriod.YEARLY -> date.minusYears(1)
        DurationPeriod.ALL -> date
    }

    fun isScheduledOn(habit: Habit, date: LocalDate): Boolean {
        if (habit.durationPeriod != DurationPeriod.DAILY) return true
        val days = habit.repeatSchedule.daysOfWeek
        return days.isEmpty() || date.dayOfWeek in days
    }

    fun computeDayProgress(
        habit: Habit,
        selectedDate: LocalDate,
        entries: List<HabitEntry>,
        overridesByPeriodKey: Map<String, PeriodOverrideState>,
        weekStart: DayOfWeek = DayOfWeek.SUNDAY
    ): HabitDayProgress {
        val window = periodWindow(selectedDate, habit.durationPeriod, weekStart)
        val loggedAmount = entries
            .filter { entry ->
                entry.deletedAtMillis == null &&
                    entry.epochDay in window.start.toEpochDay()..window.endInclusive.toEpochDay()
            }
            .sumOf { it.amount }

        val overrideState = overridesByPeriodKey[window.key]
        val streak = calculateStreak(
            habit = habit,
            asOfDate = selectedDate,
            entries = entries,
            overridesByPeriodKey = overridesByPeriodKey,
            weekStart = weekStart
        )

        return HabitDayProgress(
            habit = habit,
            selectedDate = selectedDate,
            loggedAmount = loggedAmount,
            activeStreak = streak,
            overrideState = overrideState,
            isScheduledOnDay = isScheduledOn(habit, selectedDate)
        )
    }

    /**
     * Counts consecutive completed periods ending at [asOfDate] (or the prior period if [asOfDate]
     * is still in progress/unscheduled). `SKIPPED` periods bridge the streak without incrementing it;
     * `FAILED` periods break the streak immediately.
     */
    fun calculateStreak(
        habit: Habit,
        asOfDate: LocalDate,
        entries: List<HabitEntry>,
        overridesByPeriodKey: Map<String, PeriodOverrideState>,
        weekStart: DayOfWeek = DayOfWeek.SUNDAY,
        maxLookbackPeriods: Int = 365
    ): Int {
        if (habit.durationPeriod == DurationPeriod.ALL) {
            val total = entries.filter { it.deletedAtMillis == null }.sumOf { it.amount }
            return if (isGoalMet(habit, total)) 1 else 0
        }

        val entriesByDay = entries
            .filter { it.deletedAtMillis == null }
            .groupBy { it.epochDay }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val earliestDay = entriesByDay.keys.minOrNull() ?: return 0

        var streak = 0
        var cursor = asOfDate
        var isCurrentPeriod = true

        for (step in 0 until maxLookbackPeriods) {
            val window = periodWindow(cursor, habit.durationPeriod, weekStart)
            if (window.endInclusive.toEpochDay() < earliestDay && !isCurrentPeriod) {
                break
            }

            if (habit.durationPeriod == DurationPeriod.DAILY && !isScheduledOn(habit, cursor)) {
                cursor = previousPeriodDate(cursor, habit.durationPeriod)
                isCurrentPeriod = false
                continue
            }

            val overrideState = overridesByPeriodKey[window.key]
            if (overrideState == PeriodOverrideState.FAILED) {
                break
            }
            if (overrideState == PeriodOverrideState.SKIPPED) {
                cursor = previousPeriodDate(cursor, habit.durationPeriod)
                isCurrentPeriod = false
                continue
            }

            val periodTotal = (window.start.toEpochDay()..window.endInclusive.toEpochDay())
                .sumOf { day -> entriesByDay[day] ?: 0 }

            val met = isGoalMet(habit, periodTotal)
            if (met) {
                streak++
            } else if (!isCurrentPeriod) {
                break
            }

            cursor = previousPeriodDate(cursor, habit.durationPeriod)
            isCurrentPeriod = false
        }

        return streak
    }

    fun isGoalMet(habit: Habit, amount: Int): Boolean = when (habit.goalType) {
        GoalType.AT_LEAST -> amount >= habit.targetAmount.coerceAtLeast(1)
        GoalType.LESS_THAN -> amount < habit.targetAmount.coerceAtLeast(1)
    }
}
