package dev.ramondantas.habitus.domain

import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitEntry
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.max

enum class StatsTimeframe { ALL, YEAR, MONTH, WEEK, DAY }

enum class AveragePeriod {
    HOUR, DAY, WEEK, MONTH;

    fun next(): AveragePeriod = entries[(ordinal + 1) % entries.size]
}

data class StatsPoint(
    val label: String,
    val value: Int
)

data class HabitStatsSummary(
    val total: Int,
    val points: List<StatsPoint>,
    val periodDays: Int,
    val bestStreak: Int,
    val bestStreakDate: LocalDate?,
    val dailyRecord: Int,
    val dailyRecordDate: LocalDate?
)

object HabitStatsCalculator {

    fun compute(
        habit: Habit,
        entries: List<HabitEntry>,
        timeframe: StatsTimeframe,
        anchorDate: LocalDate,
        weekStart: DayOfWeek = DayOfWeek.SUNDAY,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): HabitStatsSummary {
        val activeEntries = entries.filter { !it.isReset }
        val byEpochDay = activeEntries.groupBy { it.epochDay }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val points: List<StatsPoint>
        val periodDays: Int
        val total: Int

        when (timeframe) {
            StatsTimeframe.DAY -> {
                val targetDay = anchorDate.toEpochDay()
                val dayEntries = activeEntries.filter { it.epochDay == targetDay }
                val byHour = IntArray(24)
                dayEntries.forEach { entry ->
                    val hour = Instant.ofEpochMilli(entry.timestampMillis)
                        .atZone(zoneId)
                        .hour
                        .coerceIn(0, 23)
                    byHour[hour] += entry.amount
                }
                points = (0..23).map { h -> StatsPoint(label = "%02d".format(h), value = byHour[h]) }
                total = dayEntries.sumOf { it.amount }
                periodDays = 1
            }

            StatsTimeframe.WEEK -> {
                val start = anchorDate.with(TemporalAdjusters.previousOrSame(weekStart))
                points = (0..6).map { offset ->
                    val d = start.plusDays(offset.toLong())
                    StatsPoint(label = d.dayOfMonth.toString(), value = byEpochDay[d.toEpochDay()] ?: 0)
                }
                total = points.sumOf { it.value }
                periodDays = 7
            }

            StatsTimeframe.MONTH -> {
                val ym = YearMonth.from(anchorDate)
                points = (1..ym.lengthOfMonth()).map { day ->
                    val d = ym.atDay(day)
                    StatsPoint(label = day.toString(), value = byEpochDay[d.toEpochDay()] ?: 0)
                }
                total = points.sumOf { it.value }
                periodDays = ym.lengthOfMonth()
            }

            StatsTimeframe.YEAR -> {
                val year = anchorDate.year
                points = (1..12).map { month ->
                    val ym = YearMonth.of(year, month)
                    val sum = (1..ym.lengthOfMonth()).sumOf { day ->
                        byEpochDay[ym.atDay(day).toEpochDay()] ?: 0
                    }
                    StatsPoint(label = month.toString(), value = sum)
                }
                total = points.sumOf { it.value }
                periodDays = if (anchorDate.isLeapYear) 366 else 365
            }

            StatsTimeframe.ALL -> {
                val minDay = activeEntries.minOfOrNull { it.epochDay }?.let(LocalDate::ofEpochDay)
                    ?: anchorDate.minusMonths(5)
                val startYm = YearMonth.from(minDay)
                val endYm = YearMonth.from(anchorDate)
                val months = mutableListOf<YearMonth>()
                var cursor = startYm
                while (!cursor.isAfter(endYm)) {
                    months += cursor
                    cursor = cursor.plusMonths(1)
                }
                if (months.size == 1) {
                    val ym = months.first()
                    points = (1..ym.lengthOfMonth()).map { day ->
                        val d = ym.atDay(day)
                        StatsPoint(label = day.toString(), value = byEpochDay[d.toEpochDay()] ?: 0)
                    }
                } else {
                    points = months.map { ym ->
                        val sum = (1..ym.lengthOfMonth()).sumOf { day ->
                            byEpochDay[ym.atDay(day).toEpochDay()] ?: 0
                        }
                        StatsPoint(label = "${ym.monthValue}/${ym.year % 100}", value = sum)
                    }
                }
                total = activeEntries.sumOf { it.amount }
                periodDays = max(1, ChronoUnit.DAYS.between(minDay, anchorDate).toInt() + 1)
            }
        }

        val bestDayEntry = byEpochDay.maxByOrNull { it.value }
        val dailyRecord = bestDayEntry?.value ?: 0
        val dailyRecordDate = bestDayEntry?.key?.let(LocalDate::ofEpochDay)

        val (bestStreak, bestStreakDate) = computeBestDailyStreak(habit, byEpochDay)

        return HabitStatsSummary(
            total = total,
            points = points,
            periodDays = periodDays,
            bestStreak = bestStreak,
            bestStreakDate = bestStreakDate,
            dailyRecord = dailyRecord,
            dailyRecordDate = dailyRecordDate
        )
    }

    fun computeAverage(
        total: Int,
        periodDays: Int,
        averagePeriod: AveragePeriod
    ): Double {
        val safeDays = max(1, periodDays)
        return when (averagePeriod) {
            AveragePeriod.HOUR -> total / (safeDays * 24.0)
            AveragePeriod.DAY -> total / safeDays.toDouble()
            AveragePeriod.WEEK -> total / max(1.0, safeDays / 7.0)
            AveragePeriod.MONTH -> total / max(1.0, safeDays / 30.4375)
        }
    }

    private fun computeBestDailyStreak(
        habit: Habit,
        byEpochDay: Map<Long, Int>
    ): Pair<Int, LocalDate?> {
        if (byEpochDay.isEmpty()) return 0 to null
        val sortedDays = byEpochDay.keys.sorted()
        val first = LocalDate.ofEpochDay(sortedDays.first())
        val last = LocalDate.ofEpochDay(sortedDays.last())

        var current = 0
        var best = 0
        var bestDate: LocalDate? = null

        var cursor = first
        while (!cursor.isAfter(last)) {
            val amount = byEpochDay[cursor.toEpochDay()] ?: 0
            val scheduled = habit.repeatSchedule.daysOfWeek.isEmpty() || cursor.dayOfWeek in habit.repeatSchedule.daysOfWeek
            val met = amount >= habit.targetAmount
            if (met) {
                current += 1
                if (current >= best) {
                    best = current
                    bestDate = cursor
                }
            } else if (scheduled) {
                current = 0
            }
            cursor = cursor.plusDays(1)
        }
        return best to bestDate
    }
}
