package dev.ramondantas.habitus.domain.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

/**
 * A scheduled time block and reminder configuration for a [Habit] or [TaskItem].
 */
data class ReminderSchedule(
    val id: String = UUID.randomUUID().toString(),
    val targetId: String,
    val isHabit: Boolean,
    val title: String,
    val colorArgb: Long,
    val hour: Int,
    val minute: Int,
    val durationMinutes: Int = 30,
    val daysOfWeek: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val enabled: Boolean = true
)

/**
 * Pure schedule calculations for reminder trigger times and weekly time-block grids.
 */
object ReminderScheduleCalculator {

    fun nextTriggerAtMillis(
        schedule: ReminderSchedule,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (!schedule.enabled || schedule.daysOfWeek.isEmpty()) return null

        val now = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val triggerTime = LocalTime.of(
            schedule.hour.coerceIn(0, 23),
            schedule.minute.coerceIn(0, 59)
        )

        for (dayOffset in 0L..7L) {
            val candidateDate = now.toLocalDate().plusDays(dayOffset)
            if (candidateDate.dayOfWeek in schedule.daysOfWeek) {
                val candidateMillis = ZonedDateTime.of(candidateDate, triggerTime, zoneId)
                    .toInstant()
                    .toEpochMilli()
                if (candidateMillis > nowMillis) {
                    return candidateMillis
                }
            }
        }
        return null
    }

    fun blocksForWeek(
        schedules: List<ReminderSchedule>,
        weekStart: LocalDate
    ): Map<LocalDate, List<ReminderSchedule>> {
        val comparator = compareBy<ReminderSchedule>({ it.hour }, { it.minute }, { it.title })
        return (0L..6L).associate { offset ->
            val date = weekStart.plusDays(offset)
            val dayBlocks = schedules
                .filter { it.enabled && date.dayOfWeek in it.daysOfWeek }
                .sortedWith(comparator)
            date to dayBlocks
        }
    }
}
