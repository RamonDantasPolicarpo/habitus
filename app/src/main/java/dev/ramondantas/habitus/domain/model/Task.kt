package dev.ramondantas.habitus.domain.model

import java.time.LocalDate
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
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = createdAtMillis,
    val deletedAtMillis: Long? = null
)

/**
 * A dated completion record preserving history for repeating (and one-off) tasks.
 */
data class TaskOccurrence(
    val id: String = UUID.randomUUID().toString(),
    val taskId: String,
    val completedEpochDay: Long,
    val completedAtMillis: Long = System.currentTimeMillis()
)
