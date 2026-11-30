package dev.ramondantas.habitus.widgets

import dev.ramondantas.habitus.HabitusApplication
import dev.ramondantas.habitus.domain.QuitProgressCalculator
import dev.ramondantas.habitus.domain.model.HabitDayProgress
import dev.ramondantas.habitus.domain.model.TaskItem
import dev.ramondantas.habitus.domain.model.TrackingType
import kotlinx.coroutines.flow.first
import java.time.LocalDate

data class WidgetHabitSnapshot(
    val progress: HabitDayProgress,
    val intensitiesByEpochDay: Map<Long, Float>,
    val quitElapsedLabel: String? = null,
    val quitFraction: Float = 0f
)

data class WidgetFocusSnapshot(
    val completedCount: Int,
    val totalCount: Int,
    val nextPending: HabitDayProgress?
)

object WidgetDataLoader {

    suspend fun loadSingleHabit(
        app: HabitusApplication,
        habitId: String?,
        today: LocalDate = LocalDate.now()
    ): WidgetHabitSnapshot? {
        val settings = app.settingsRepository.settings.first()
        val allProgress = app.habitRepository.observeDayProgress(
            selectedDate = today,
            weekStart = settings.startDayOfWeek
        ).first()
        val target = (if (habitId != null) allProgress.find { it.habit.id == habitId } else null)
            ?: allProgress.firstOrNull()
            ?: return null

        val entries = app.habitRepository.observeEntriesForHabit(target.habit.id).first()
        val targetAmt = target.habit.targetAmount.coerceAtLeast(1).toFloat()
        val intensities = if (target.habit.trackingType == TrackingType.SINCE) {
            val resetDays = entries.filter { it.isReset }.map { it.epochDay }.toSet()
            val startEpoch = target.habit.lastResetAtMillis?.let {
                java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
            } ?: today.toEpochDay()
            (0L..180L).associate { daysAgo ->
                val day = today.toEpochDay() - daysAgo
                val value = when {
                    day in resetDays -> 0.25f
                    day >= startEpoch -> 1f
                    else -> 0f
                }
                day to value
            }
        } else {
            entries
                .filter { !it.isReset && it.deletedAtMillis == null }
                .groupBy { it.epochDay }
                .mapValues { (_, dayEntries) ->
                    val sum = dayEntries.sumOf { it.amount }
                    (sum.toFloat() / targetAmt).coerceIn(0f, 1f)
                }
        }

        val now = System.currentTimeMillis()
        val quitLabel = if (target.habit.trackingType == TrackingType.SINCE) {
            val start = target.habit.lastResetAtMillis ?: target.habit.createdAtMillis
            val elapsed = QuitProgressCalculator.computeElapsed(start, now)
            when {
                elapsed.days > 0L -> "${elapsed.days}d ${elapsed.hours}h"
                elapsed.hours > 0L -> "${elapsed.hours}h ${elapsed.minutes}m"
                else -> "${elapsed.minutes}m"
            }
        } else null

        val quitFraction = if (target.habit.trackingType == TrackingType.SINCE) {
            val start = target.habit.lastResetAtMillis ?: target.habit.createdAtMillis
            QuitProgressCalculator.milestoneFraction(start, now, target.habit.milestoneMillis)
        } else 0f

        return WidgetHabitSnapshot(
            progress = target,
            intensitiesByEpochDay = intensities,
            quitElapsedLabel = quitLabel,
            quitFraction = quitFraction
        )
    }

    suspend fun loadHabitList(
        app: HabitusApplication,
        config: WidgetConfig,
        today: LocalDate = LocalDate.now()
    ): List<HabitDayProgress> {
        val settings = app.settingsRepository.settings.first()
        val allProgress = app.habitRepository.observeDayProgress(
            selectedDate = today,
            weekStart = settings.startDayOfWeek
        ).first()

        val filtered = when (config.habitListSource) {
            HabitListSource.ALL_TODAY -> allProgress.filter { it.isScheduledOnDay }
            HabitListSource.CUSTOM_VIEW -> {
                val view = app.customViewRepository.observeViews().first()
                    .find { it.id == config.customViewId }
                if (view == null || view.filterTags.isEmpty()) {
                    allProgress.filter { it.isScheduledOnDay }
                } else {
                    allProgress.filter { p -> p.habit.tags.any { it in view.filterTags } }
                }
            }
            HabitListSource.MANUAL -> {
                if (config.selectedHabitIds.isEmpty()) {
                    allProgress
                } else {
                    allProgress.filter { it.habit.id in config.selectedHabitIds }
                }
            }
        }

        // Pending habits first, completed-today at bottom
        return filtered.sortedWith(
            compareBy<HabitDayProgress> { it.isCompleted }
                .thenBy { it.habit.name.lowercase() }
        )
    }

    suspend fun loadHabitListWithHeatmaps(
        app: HabitusApplication,
        config: WidgetConfig,
        today: LocalDate = LocalDate.now()
    ): List<WidgetHabitSnapshot> {
        val list = loadHabitList(app, config, today)
        val allEntries = app.habitRepository.observeAllActiveEntries().first()
        val entriesByHabit = allEntries.groupBy { it.habitId }
        return list.map { progress ->
            val targetAmt = progress.habit.targetAmount.coerceAtLeast(1).toFloat()
            val habitEntries = entriesByHabit[progress.habit.id].orEmpty()
            val intensities = if (progress.habit.trackingType == TrackingType.SINCE) {
                emptyMap()
            } else {
                habitEntries
                    .filter { !it.isReset && it.deletedAtMillis == null }
                    .groupBy { it.epochDay }
                    .mapValues { (_, dayEntries) ->
                        (dayEntries.sumOf { it.amount }.toFloat() / targetAmt).coerceIn(0f, 1f)
                    }
            }
            WidgetHabitSnapshot(
                progress = progress,
                intensitiesByEpochDay = intensities
            )
        }
    }

    suspend fun loadFocusHabit(
        app: HabitusApplication,
        today: LocalDate = LocalDate.now()
    ): WidgetFocusSnapshot {
        val settings = app.settingsRepository.settings.first()
        val scheduled = app.habitRepository.observeDayProgress(
            selectedDate = today,
            weekStart = settings.startDayOfWeek
        ).first().filter { it.isScheduledOnDay && it.habit.trackingType != TrackingType.SINCE }

        val completedCount = scheduled.count { it.isCompleted }
        val nextPending = scheduled.firstOrNull { !it.isCompleted }
        return WidgetFocusSnapshot(
            completedCount = completedCount,
            totalCount = scheduled.size,
            nextPending = nextPending
        )
    }

    suspend fun loadTasks(
        app: HabitusApplication,
        config: WidgetConfig,
        today: LocalDate = LocalDate.now()
    ): List<TaskItem> {
        val todayEpoch = today.toEpochDay()
        val tasks = app.taskRepository.observeTasksForDay(today).first()
        return when (config.taskListSource) {
            TaskListSource.TODAY_AND_OVERDUE -> tasks.filter { !it.isCompleted }
            TaskListSource.ALL_PENDING -> app.taskRepository.observeAllTasks().first()
                .filter { !it.isCompleted }
        }.sortedWith(
            compareBy<TaskItem>(
                { it.dueEpochDay == null },
                { it.dueEpochDay ?: Long.MAX_VALUE },
                { it.dueTimeMinutes ?: Int.MAX_VALUE },
                { it.title.lowercase() }
            )
        ).filter {
            config.taskListSource == TaskListSource.ALL_PENDING ||
                it.dueEpochDay == null ||
                it.dueEpochDay <= todayEpoch
        }
    }
}
