package dev.ramondantas.habitus.domain.model

import java.util.UUID

enum class ViewCompletionMode(val label: String) {
    ORDERED("Keep in order"),
    BOTTOM("Move to bottom"),
    HIDDEN("Hide completed")
}

enum class BuiltInView(val id: String, val label: String) {
    TODAY("today", "Today View"),
    ALL_HABITS("all_habits", "All Habits"),
    ALL_TASKS("all_tasks", "All Tasks")
}

/**
 * A user-defined view filtering habits by tags and controlling how completed items are displayed.
 */
data class CustomView(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val filterTags: Set<String> = emptySet(),
    val completionMode: ViewCompletionMode = ViewCompletionMode.ORDERED,
    val sortOrder: Int = 0,
    val isDefault: Boolean = false
)

/**
 * Pure transformations for filtering and ordering habits and tasks according to view settings.
 */
object ViewTransform {

    fun applyToHabits(
        items: List<HabitDayProgress>,
        tagsByHabitId: Map<String, Set<String>>,
        activeTags: Set<String>,
        completionMode: ViewCompletionMode
    ): List<HabitDayProgress> {
        val normalizedActiveTags = activeTags
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()

        val filtered = if (normalizedActiveTags.isEmpty()) {
            items
        } else {
            items.filter { progress ->
                val habitTags = tagsByHabitId[progress.habit.id].orEmpty()
                habitTags.any { it.trim().lowercase() in normalizedActiveTags }
            }
        }

        return applyCompletionMode(filtered, completionMode) { it.isCompleted }
    }

    fun applyToTasks(
        tasks: List<TaskItem>,
        completionMode: ViewCompletionMode
    ): List<TaskItem> {
        return applyCompletionMode(tasks, completionMode) { it.isCompleted }
    }

    private inline fun <T> applyCompletionMode(
        items: List<T>,
        completionMode: ViewCompletionMode,
        isCompleted: (T) -> Boolean
    ): List<T> {
        return when (completionMode) {
            ViewCompletionMode.ORDERED -> items
            ViewCompletionMode.BOTTOM -> {
                val (completed, incomplete) = items.partition(isCompleted)
                incomplete + completed
            }
            ViewCompletionMode.HIDDEN -> items.filterNot(isCompleted)
        }
    }
}
