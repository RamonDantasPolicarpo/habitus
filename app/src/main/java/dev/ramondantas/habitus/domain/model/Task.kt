package dev.ramondantas.habitus.domain.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID

enum class TaskRepeatType(val label: String) {
    NONE("Once"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly");

    fun nextOccurrence(from: LocalDate): LocalDate? = when (this) {
        NONE -> null
        DAILY -> from.plusDays(1)
        WEEKLY -> from.plusWeeks(1)
        MONTHLY -> from.plusMonths(1)
    }
}

/**
 * A one-off or repeating to-do item with optional due date/time and color.
 */
data class TaskItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val colorArgb: Long,
    val dueEpochDay: Long? = null,
    val dueTimeMinutes: Int? = null,
    val repeatType: TaskRepeatType = TaskRepeatType.NONE,
    val repeatDaysOfWeek: Set<DayOfWeek> = emptySet(),
    val repeatDayOfMonth: Int? = null,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = createdAtMillis,
    val deletedAtMillis: Long? = null
) {
    fun anchorDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
        dueEpochDay?.let(LocalDate::ofEpochDay)
            ?: Instant.ofEpochMilli(createdAtMillis).atZone(zoneId).toLocalDate()

    fun effectiveRepeatDays(zoneId: ZoneId = ZoneId.systemDefault()): Set<DayOfWeek> {
        if (repeatType != TaskRepeatType.WEEKLY) return emptySet()
        return repeatDaysOfWeek.ifEmpty { setOf(anchorDate(zoneId).dayOfWeek) }
    }

    fun effectiveRepeatDayOfMonth(zoneId: ZoneId = ZoneId.systemDefault()): Int? {
        if (repeatType != TaskRepeatType.MONTHLY) return null
        return (repeatDayOfMonth ?: anchorDate(zoneId).dayOfMonth).coerceIn(1, 31)
    }

    fun occursOn(date: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        if (repeatType == TaskRepeatType.NONE) {
            return dueEpochDay == date.toEpochDay()
        }
        val start = anchorDate(zoneId)
        if (date.isBefore(start)) return false
        return when (repeatType) {
            TaskRepeatType.NONE -> false
            TaskRepeatType.DAILY -> true
            TaskRepeatType.WEEKLY -> date.dayOfWeek in effectiveRepeatDays(zoneId)
            TaskRepeatType.MONTHLY -> {
                val targetDay = effectiveRepeatDayOfMonth(zoneId) ?: return false
                val clampedDay = minOf(targetDay, YearMonth.from(date).lengthOfMonth())
                date.dayOfMonth == clampedDay
            }
        }
    }

    fun nextOccurrenceAfter(from: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate? =
        when (repeatType) {
            TaskRepeatType.NONE -> null
            TaskRepeatType.DAILY -> from.plusDays(1)
            TaskRepeatType.WEEKLY -> {
                val days = effectiveRepeatDays(zoneId)
                (1L..7L).asSequence().map(from::plusDays).first { it.dayOfWeek in days }
            }
            TaskRepeatType.MONTHLY -> {
                val targetDay = effectiveRepeatDayOfMonth(zoneId) ?: from.dayOfMonth
                val nextMonth = YearMonth.from(from).plusMonths(1)
                nextMonth.atDay(minOf(targetDay, nextMonth.lengthOfMonth()))
            }
        }

    fun firstOccurrenceOnOrAfter(from: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate? =
        when (repeatType) {
            TaskRepeatType.NONE -> dueEpochDay?.let(LocalDate::ofEpochDay)
            TaskRepeatType.DAILY -> from
            TaskRepeatType.WEEKLY -> {
                val days = effectiveRepeatDays(zoneId)
                (0L..6L).asSequence().map(from::plusDays).first { it.dayOfWeek in days }
            }
            TaskRepeatType.MONTHLY -> {
                val targetDay = effectiveRepeatDayOfMonth(zoneId) ?: from.dayOfMonth
                val currentMonth = YearMonth.from(from)
                val candidate = currentMonth.atDay(minOf(targetDay, currentMonth.lengthOfMonth()))
                if (!candidate.isBefore(from)) {
                    candidate
                } else {
                    val nextMonth = currentMonth.plusMonths(1)
                    nextMonth.atDay(minOf(targetDay, nextMonth.lengthOfMonth()))
                }
            }
        }
}

/**
 * A dated completion record preserving history for repeating (and one-off) tasks.
 */
data class TaskOccurrence(
    val id: String = UUID.randomUUID().toString(),
    val taskId: String,
    val completedEpochDay: Long,
    val completedAtMillis: Long = System.currentTimeMillis()
)
