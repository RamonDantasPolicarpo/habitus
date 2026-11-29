package dev.ramondantas.habitus.domain

import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitDayProgress
import dev.ramondantas.habitus.domain.model.TaskItem
import dev.ramondantas.habitus.domain.model.ViewCompletionMode
import dev.ramondantas.habitus.domain.model.ViewTransform
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class CustomViewTransformTest {

    private val today = LocalDate.of(2026, 11, 29)

    private fun habitProgress(
        id: String,
        name: String,
        completed: Boolean
    ): HabitDayProgress {
        val habit = Habit(
            id = id,
            name = name,
            colorArgb = 0xFF38BDF8,
            targetAmount = 1
        )
        return HabitDayProgress(
            habit = habit,
            selectedDate = today,
            loggedAmount = if (completed) 1 else 0,
            activeStreak = if (completed) 1 else 0
        )
    }

    private fun task(
        id: String,
        title: String,
        completed: Boolean
    ): TaskItem {
        return TaskItem(
            id = id,
            title = title,
            colorArgb = 0xFF34D399,
            isCompleted = completed
        )
    }

    @Test
    fun `applyToHabits filters by active tags case-insensitively`() {
        val items = listOf(
            habitProgress("h1", "Drink Water", completed = false),
            habitProgress("h2", "Read", completed = false),
            habitProgress("h3", "Run", completed = true)
        )
        val tagsByHabitId = mapOf(
            "h1" to setOf("Health", "Morning"),
            "h2" to setOf("Learning"),
            "h3" to setOf("fitness", "morning")
        )

        val filtered = ViewTransform.applyToHabits(
            items = items,
            tagsByHabitId = tagsByHabitId,
            activeTags = setOf("  morning "),
            completionMode = ViewCompletionMode.ORDERED
        )

        assertEquals(listOf("h1", "h3"), filtered.map { it.habit.id })
    }

    @Test
    fun `applyToHabits with empty activeTags keeps all habits`() {
        val items = listOf(
            habitProgress("h1", "Drink Water", completed = true),
            habitProgress("h2", "Read", completed = false)
        )

        val result = ViewTransform.applyToHabits(
            items = items,
            tagsByHabitId = mapOf("h1" to setOf("Health")),
            activeTags = emptySet(),
            completionMode = ViewCompletionMode.ORDERED
        )

        assertEquals(listOf("h1", "h2"), result.map { it.habit.id })
    }

    @Test
    fun `applyToHabits applies ORDERED, BOTTOM, and HIDDEN completion modes`() {
        val items = listOf(
            habitProgress("h1", "Completed First", completed = true),
            habitProgress("h2", "Pending First", completed = false),
            habitProgress("h3", "Completed Second", completed = true),
            habitProgress("h4", "Pending Second", completed = false)
        )

        val ordered = ViewTransform.applyToHabits(
            items = items,
            tagsByHabitId = emptyMap(),
            activeTags = emptySet(),
            completionMode = ViewCompletionMode.ORDERED
        )
        assertEquals(listOf("h1", "h2", "h3", "h4"), ordered.map { it.habit.id })

        val bottom = ViewTransform.applyToHabits(
            items = items,
            tagsByHabitId = emptyMap(),
            activeTags = emptySet(),
            completionMode = ViewCompletionMode.BOTTOM
        )
        assertEquals(listOf("h2", "h4", "h1", "h3"), bottom.map { it.habit.id })

        val hidden = ViewTransform.applyToHabits(
            items = items,
            tagsByHabitId = emptyMap(),
            activeTags = emptySet(),
            completionMode = ViewCompletionMode.HIDDEN
        )
        assertEquals(listOf("h2", "h4"), hidden.map { it.habit.id })
    }

    @Test
    fun `applyToHabits combines tag filtering with completion mode`() {
        val items = listOf(
            habitProgress("h1", "Meditate", completed = true),
            habitProgress("h2", "Journal", completed = false),
            habitProgress("h3", "Stretch", completed = false)
        )
        val tagsByHabitId = mapOf(
            "h1" to setOf("mindfulness"),
            "h2" to setOf("mindfulness"),
            "h3" to setOf("fitness")
        )

        val bottom = ViewTransform.applyToHabits(
            items = items,
            tagsByHabitId = tagsByHabitId,
            activeTags = setOf("mindfulness"),
            completionMode = ViewCompletionMode.BOTTOM
        )
        assertEquals(listOf("h2", "h1"), bottom.map { it.habit.id })

        val hidden = ViewTransform.applyToHabits(
            items = items,
            tagsByHabitId = tagsByHabitId,
            activeTags = setOf("mindfulness"),
            completionMode = ViewCompletionMode.HIDDEN
        )
        assertEquals(listOf("h2"), hidden.map { it.habit.id })
    }

    @Test
    fun `applyToTasks applies ORDERED, BOTTOM, and HIDDEN completion modes`() {
        val tasks = listOf(
            task("t1", "Done 1", completed = true),
            task("t2", "Todo 1", completed = false),
            task("t3", "Done 2", completed = true),
            task("t4", "Todo 2", completed = false)
        )

        val ordered = ViewTransform.applyToTasks(tasks, ViewCompletionMode.ORDERED)
        assertEquals(listOf("t1", "t2", "t3", "t4"), ordered.map { it.id })

        val bottom = ViewTransform.applyToTasks(tasks, ViewCompletionMode.BOTTOM)
        assertEquals(listOf("t2", "t4", "t1", "t3"), bottom.map { it.id })

        val hidden = ViewTransform.applyToTasks(tasks, ViewCompletionMode.HIDDEN)
        assertEquals(listOf("t2", "t4"), hidden.map { it.id })
    }
}
