package dev.ramondantas.habitus.domain

import dev.ramondantas.habitus.data.local.HabitDao
import dev.ramondantas.habitus.data.local.HabitEntity
import dev.ramondantas.habitus.data.local.HabitEntryDao
import dev.ramondantas.habitus.data.local.HabitEntryEntity
import dev.ramondantas.habitus.data.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitProgressTest {

    private class FakeHabitDao : HabitDao {
        private val items = MutableStateFlow<List<HabitEntity>>(emptyList())
        override fun observeActiveHabits(): Flow<List<HabitEntity>> = items
        override suspend fun upsert(habit: HabitEntity) {
            items.value = items.value.filterNot { it.id == habit.id } + habit
        }
    }

    private class FakeHabitEntryDao : HabitEntryDao {
        private val items = MutableStateFlow<List<HabitEntryEntity>>(emptyList())
        override fun observeEntriesForDay(epochDay: Long): Flow<List<HabitEntryEntity>> =
            items.map { list -> list.filter { it.epochDay == epochDay && it.deletedAtMillis == null } }

        override suspend fun upsert(entry: HabitEntryEntity) {
            items.value = items.value.filterNot { it.id == entry.id } + entry
        }
    }

    @Test
    fun `creating habit and logging entries updates daily progress and completion`() = runTest {
        val repository = HabitRepository(FakeHabitDao(), FakeHabitEntryDao())
        val day = 20_000L

        val habit = repository.createHabit(name = "Drink Water", colorArgb = 0xFF38BDF8, dailyTarget = 3)

        val initial = repository.observeDayProgress(day).first().single()
        assertEquals(0, initial.loggedAmount)
        assertEquals(0f, initial.fraction, 0.001f)
        assertFalse(initial.isCompleted)

        repository.logEntry(habit.id, epochDay = day, amount = 1)
        repository.logEntry(habit.id, epochDay = day, amount = 2)

        val updated = repository.observeDayProgress(day).first().single()
        assertEquals(3, updated.loggedAmount)
        assertEquals(1f, updated.fraction, 0.001f)
        assertTrue(updated.isCompleted)
    }
}
