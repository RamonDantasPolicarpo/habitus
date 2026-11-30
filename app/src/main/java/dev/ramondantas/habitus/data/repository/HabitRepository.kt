package dev.ramondantas.habitus.data.repository

import dev.ramondantas.habitus.data.local.HabitDao
import dev.ramondantas.habitus.data.local.HabitEntity
import dev.ramondantas.habitus.data.local.HabitEntryDao
import dev.ramondantas.habitus.data.local.HabitEntryEntity
import dev.ramondantas.habitus.data.local.HabitPeriodOverrideDao
import dev.ramondantas.habitus.data.local.HabitPeriodOverrideEntity
import dev.ramondantas.habitus.domain.HabitProgressCalculator
import dev.ramondantas.habitus.domain.model.DurationPeriod
import dev.ramondantas.habitus.domain.model.GoalType
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitDayProgress
import dev.ramondantas.habitus.domain.model.HabitEntry
import dev.ramondantas.habitus.domain.model.HabitUnit
import dev.ramondantas.habitus.domain.model.HealthMetricType
import dev.ramondantas.habitus.domain.model.PeriodOverrideState
import dev.ramondantas.habitus.domain.model.RepeatSchedule
import dev.ramondantas.habitus.domain.model.TrackingType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate

class HabitRepository(
    private val habitDao: HabitDao,
    private val habitEntryDao: HabitEntryDao,
    private val overrideDao: HabitPeriodOverrideDao
) {
    fun observeDayProgress(
        selectedDate: LocalDate = LocalDate.now(),
        weekStart: DayOfWeek = DayOfWeek.SUNDAY
    ): Flow<List<HabitDayProgress>> {
        return combine(
            habitDao.observeActiveHabits(),
            habitEntryDao.observeAllActiveEntries(),
            overrideDao.observeAll()
        ) { habitEntities, entryEntities, overrideEntities ->
            val entriesByHabit = entryEntities.map { it.toDomain() }.groupBy { it.habitId }
            val overridesByHabit = overrideEntities.groupBy { it.habitId }
                .mapValues { (_, list) ->
                    list.associate { it.periodKey to PeriodOverrideState.valueOf(it.state) }
                }

            habitEntities.map { entity ->
                val habit = entity.toDomain()
                HabitProgressCalculator.computeDayProgress(
                    habit = habit,
                    selectedDate = selectedDate,
                    entries = entriesByHabit[habit.id].orEmpty(),
                    overridesByPeriodKey = overridesByHabit[habit.id].orEmpty(),
                    weekStart = weekStart
                )
            }
        }
    }

    suspend fun saveHabit(habit: Habit): Habit {
        val now = System.currentTimeMillis()
        val resetAt = if (habit.trackingType == TrackingType.SINCE) {
            habit.lastResetAtMillis ?: now
        } else {
            habit.lastResetAtMillis
        }
        val sanitized = habit.copy(
            name = habit.name.trim(),
            targetAmount = habit.targetAmount.coerceAtLeast(1),
            incrementStep = habit.incrementStep.coerceAtLeast(1),
            lastResetAtMillis = resetAt,
            updatedAtMillis = now
        )
        habitDao.upsert(sanitized.toEntity())
        return sanitized
    }

    suspend fun resetQuitHabit(
        habit: Habit,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val updated = habit.copy(
            lastResetAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        )
        habitDao.upsert(updated.toEntity())
        habitEntryDao.upsert(
            HabitEntry(
                habitId = habit.id,
                epochDay = LocalDate.now().toEpochDay(),
                amount = 1,
                isReset = true,
                timestampMillis = nowMillis
            ).toEntity()
        )
    }

    suspend fun getHabitById(habitId: String): Habit? {
        return habitDao.observeActiveHabits().first()
            .find { it.id == habitId }
            ?.toDomain()
    }

    suspend fun logEntry(
        habitId: String,
        date: LocalDate = LocalDate.now(),
        amount: Int = 1
    ) {
        val entry = HabitEntry(
            habitId = habitId,
            epochDay = date.toEpochDay(),
            amount = amount.coerceAtLeast(1)
        )
        habitEntryDao.upsert(entry.toEntity())
    }

    suspend fun decrementHabit(
        habit: Habit,
        date: LocalDate = LocalDate.now()
    ) {
        val epochDay = date.toEpochDay()
        val dayEntries = habitEntryDao.observeEntriesForHabit(habit.id)
            .first()
            .filter { it.epochDay == epochDay && !it.isReset && it.deletedAtMillis == null }
            .sortedByDescending { it.timestampMillis }

        var remaining = habit.incrementStep.coerceAtLeast(1)
        val now = System.currentTimeMillis()
        for (entity in dayEntries) {
            if (remaining <= 0) break
            if (entity.amount <= remaining) {
                remaining -= entity.amount
                habitEntryDao.softDelete(entity.id, now)
            } else {
                habitEntryDao.upsert(
                    entity.copy(
                        amount = entity.amount - remaining,
                        timestampMillis = now
                    )
                )
                remaining = 0
            }
        }
    }

    fun observeAllActiveEntries(): Flow<List<HabitEntry>> {
        return habitEntryDao.observeAllActiveEntries().map { list ->
            list.map { it.toDomain() }
        }
    }

    suspend fun restoreEntry(entry: HabitEntry) {
        habitEntryDao.upsert(entry.toEntity())
    }

    fun observeEntriesForHabit(habitId: String): Flow<List<HabitEntry>> {
        return habitEntryDao.observeEntriesForHabit(habitId).map { list ->
            list.map { it.toDomain() }
        }
    }

    suspend fun updateEntryAmount(
        entry: HabitEntry,
        newAmount: Int,
        newTimestampMillis: Long = entry.timestampMillis
    ) {
        habitEntryDao.upsert(
            entry.copy(
                amount = newAmount.coerceAtLeast(1),
                timestampMillis = newTimestampMillis
            ).toEntity()
        )
    }

    suspend fun deleteEntry(entryId: String) {
        habitEntryDao.softDelete(entryId, System.currentTimeMillis())
    }

    suspend fun deleteHabit(habit: Habit) {
        val now = System.currentTimeMillis()
        habitDao.upsert(
            habit.copy(
                deletedAtMillis = now,
                updatedAtMillis = now
            ).toEntity()
        )
    }

    suspend fun setPeriodOverride(
        habit: Habit,
        date: LocalDate,
        state: PeriodOverrideState?,
        weekStart: DayOfWeek = DayOfWeek.SUNDAY
    ) {
        val periodKey = HabitProgressCalculator.periodWindow(date, habit.durationPeriod, weekStart).key
        if (state == null) {
            overrideDao.delete(habit.id, periodKey)
        } else {
            overrideDao.upsert(
                HabitPeriodOverrideEntity(
                    habitId = habit.id,
                    periodKey = periodKey,
                    state = state.name,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }
}

private fun HabitEntity.toDomain(): Habit {
    val days = repeatDaysCsv
        .split(",")
        .mapNotNull { token -> token.trim().takeIf { it.isNotEmpty() }?.let { DayOfWeek.valueOf(it) } }
        .toSet()
    val tags = tagsCsv
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()
    return Habit(
        id = id,
        name = name,
        colorArgb = colorArgb,
        trackingType = TrackingType.valueOf(trackingType),
        targetAmount = targetAmount,
        incrementStep = incrementStep,
        durationPeriod = DurationPeriod.valueOf(durationPeriod),
        goalType = GoalType.valueOf(goalType),
        unit = HabitUnit.valueOf(unit),
        customUnitLabel = customUnitLabel,
        repeatSchedule = RepeatSchedule(daysOfWeek = days, timesPerPeriod = timesPerPeriod),
        tags = tags,
        healthMetricType = healthMetricType?.let { HealthMetricType.valueOf(it) },
        milestoneMillis = milestoneMillis,
        lastResetAtMillis = lastResetAtMillis,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        deletedAtMillis = deletedAtMillis
    )
}

private fun Habit.toEntity(): HabitEntity = HabitEntity(
    id = id,
    name = name,
    colorArgb = colorArgb,
    trackingType = trackingType.name,
    targetAmount = targetAmount,
    incrementStep = incrementStep,
    durationPeriod = durationPeriod.name,
    goalType = goalType.name,
    unit = unit.name,
    customUnitLabel = customUnitLabel,
    repeatDaysCsv = repeatSchedule.daysOfWeek.joinToString(",") { it.name },
    timesPerPeriod = repeatSchedule.timesPerPeriod,
    tagsCsv = tags.joinToString(","),
    healthMetricType = healthMetricType?.name,
    milestoneMillis = milestoneMillis,
    lastResetAtMillis = lastResetAtMillis,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    deletedAtMillis = deletedAtMillis
)

private fun HabitEntryEntity.toDomain(): HabitEntry = HabitEntry(
    id = id,
    habitId = habitId,
    epochDay = epochDay,
    amount = amount,
    isReset = isReset,
    timestampMillis = timestampMillis,
    deletedAtMillis = deletedAtMillis
)

private fun HabitEntry.toEntity(): HabitEntryEntity = HabitEntryEntity(
    id = id,
    habitId = habitId,
    epochDay = epochDay,
    amount = amount,
    isReset = isReset,
    timestampMillis = timestampMillis,
    deletedAtMillis = deletedAtMillis
)
