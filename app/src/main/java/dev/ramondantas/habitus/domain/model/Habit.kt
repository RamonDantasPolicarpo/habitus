package dev.ramondantas.habitus.domain.model

import java.time.LocalDate
import java.util.UUID

/**
 * A recurring behavior or goal configured by the user.
 */
data class Habit(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorArgb: Long,
    val dailyTarget: Int = 1,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = createdAtMillis,
    val deletedAtMillis: Long? = null
)

/**
 * A single dated record representing that a [Habit] was performed or progressed.
 */
data class HabitEntry(
    val id: String = UUID.randomUUID().toString(),
    val habitId: String,
    val epochDay: Long = LocalDate.now().toEpochDay(),
    val amount: Int = 1,
    val timestampMillis: Long = System.currentTimeMillis(),
    val deletedAtMillis: Long? = null
)

/**
 * Aggregated progress of a [Habit] for a specific date.
 */
data class HabitDayProgress(
    val habit: Habit,
    val loggedAmount: Int
) {
    val targetAmount: Int get() = habit.dailyTarget.coerceAtLeast(1)
    val isCompleted: Boolean get() = loggedAmount >= targetAmount
    val fraction: Float get() = (loggedAmount.toFloat() / targetAmount.toFloat()).coerceIn(0f, 1f)
}
