package dev.ramondantas.habitus.data.repository

import dev.ramondantas.habitus.data.local.HabitDao
import dev.ramondantas.habitus.data.local.HabitEntity
import dev.ramondantas.habitus.data.local.HabitEntryDao
import dev.ramondantas.habitus.data.local.HabitEntryEntity
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitDayProgress
import dev.ramondantas.habitus.domain.model.HabitEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

class HabitRepository(
    private val habitDao: HabitDao,
    private val habitEntryDao: HabitEntryDao
) {
    fun observeDayProgress(epochDay: Long = LocalDate.now().toEpochDay()): Flow<List<HabitDayProgress>> {
        return combine(
            habitDao.observeActiveHabits(),
            habitEntryDao.observeEntriesForDay(epochDay)
        ) { habits, entries ->
            val totalsByHabit = entries
                .groupBy { it.habitId }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
            habits.map { entity ->
                val habit = entity.toDomain()
                HabitDayProgress(
                    habit = habit,
                    loggedAmount = totalsByHabit[habit.id] ?: 0
                )
            }
        }
    }

    suspend fun createHabit(name: String, colorArgb: Long, dailyTarget: Int): Habit {
        val habit = Habit(
            name = name.trim(),
            colorArgb = colorArgb,
            dailyTarget = dailyTarget.coerceAtLeast(1)
        )
        habitDao.upsert(habit.toEntity())
        return habit
    }

    suspend fun logEntry(
        habitId: String,
        epochDay: Long = LocalDate.now().toEpochDay(),
        amount: Int = 1
    ) {
        val entry = HabitEntry(
            habitId = habitId,
            epochDay = epochDay,
            amount = amount.coerceAtLeast(1)
        )
        habitEntryDao.upsert(entry.toEntity())
    }
}

private fun HabitEntity.toDomain(): Habit = Habit(
    id = id,
    name = name,
    colorArgb = colorArgb,
    dailyTarget = dailyTarget,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    deletedAtMillis = deletedAtMillis
)

private fun Habit.toEntity(): HabitEntity = HabitEntity(
    id = id,
    name = name,
    colorArgb = colorArgb,
    dailyTarget = dailyTarget,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    deletedAtMillis = deletedAtMillis
)

private fun HabitEntry.toEntity(): HabitEntryEntity = HabitEntryEntity(
    id = id,
    habitId = habitId,
    epochDay = epochDay,
    amount = amount,
    timestampMillis = timestampMillis,
    deletedAtMillis = deletedAtMillis
)
