package dev.ramondantas.habitus.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.util.UUID

enum class TrackingType(val label: String) {
    COUNT("Count"),
    SINCE("Quit / Since"),
    HEALTH_CONNECT("Health Connect")
}

enum class DurationPeriod(val label: String) {
    HOURLY("Hourly"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    ALL("All Time")
}

enum class GoalType(val label: String) {
    AT_LEAST("At least"),
    LESS_THAN("Less than")
}

enum class HabitUnit(val singular: String, val plural: String) {
    TIME("time", "times"),
    MINUTE("min", "min"),
    HOUR("hr", "hrs"),
    CUP("cup", "cups"),
    PAGE("page", "pages"),
    STEP("step", "steps"),
    KILOMETER("km", "km"),
    MILE("mi", "mi"),
    CALORIE("cal", "cal"),
    CUSTOM("unit", "units");

    fun format(count: Int, customLabel: String = ""): String {
        val unitText = when {
            this == CUSTOM && customLabel.isNotBlank() -> customLabel.trim()
            count == 1 -> singular
            else -> plural
        }
        return "$count $unitText"
    }
}

enum class PeriodOverrideState {
    SKIPPED,
    FAILED
}

data class RepeatSchedule(
    val daysOfWeek: Set<DayOfWeek> = emptySet(),
    val timesPerPeriod: Int? = null
)

/**
 * A recurring behavior or goal configured by the user.
 */
data class Habit(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorArgb: Long,
    val trackingType: TrackingType = TrackingType.COUNT,
    val targetAmount: Int = 1,
    val incrementStep: Int = 1,
    val durationPeriod: DurationPeriod = DurationPeriod.DAILY,
    val goalType: GoalType = GoalType.AT_LEAST,
    val unit: HabitUnit = HabitUnit.TIME,
    val customUnitLabel: String = "",
    val repeatSchedule: RepeatSchedule = RepeatSchedule(),
    val tags: Set<String> = emptySet(),
    val healthMetricType: HealthMetricType? = null,
    val milestoneMillis: Long? = null,
    val lastResetAtMillis: Long? = null,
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
    val isReset: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis(),
    val deletedAtMillis: Long? = null
)

/**
 * Aggregated progress and streak of a [Habit] for a selected date and its goal period.
 */
data class HabitDayProgress(
    val habit: Habit,
    val selectedDate: LocalDate,
    val loggedAmount: Int,
    val activeStreak: Int,
    val overrideState: PeriodOverrideState? = null,
    val isScheduledOnDay: Boolean = true
) {
    val targetAmount: Int get() = habit.targetAmount.coerceAtLeast(1)
    val isSkipped: Boolean get() = overrideState == PeriodOverrideState.SKIPPED
    val isFailed: Boolean get() = overrideState == PeriodOverrideState.FAILED
    val isCompleted: Boolean
        get() = when {
            isFailed || isSkipped -> false
            habit.goalType == GoalType.AT_LEAST -> loggedAmount >= targetAmount
            else -> loggedAmount < targetAmount
        }
    val fraction: Float
        get() = if (habit.goalType == GoalType.AT_LEAST) {
            (loggedAmount.toFloat() / targetAmount.toFloat()).coerceIn(0f, 1f)
        } else {
            (loggedAmount.toFloat() / targetAmount.toFloat()).coerceIn(0f, 1f)
        }
}
