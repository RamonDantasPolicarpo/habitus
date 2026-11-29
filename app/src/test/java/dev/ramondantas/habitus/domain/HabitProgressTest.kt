package dev.ramondantas.habitus.domain

import dev.ramondantas.habitus.data.local.HabitDao
import dev.ramondantas.habitus.data.local.HabitEntity
import dev.ramondantas.habitus.data.local.HabitEntryDao
import dev.ramondantas.habitus.data.local.HabitEntryEntity
import dev.ramondantas.habitus.data.local.HabitPeriodOverrideDao
import dev.ramondantas.habitus.data.local.HabitPeriodOverrideEntity
import dev.ramondantas.habitus.data.repository.HabitRepository
import dev.ramondantas.habitus.domain.model.DurationPeriod
import dev.ramondantas.habitus.domain.model.GoalType
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitEntry
import dev.ramondantas.habitus.domain.model.PeriodOverrideState
import dev.ramondantas.habitus.domain.model.RepeatSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class HabitProgressTest {

    private class FakeHabitDao : HabitDao {
        private val items = MutableStateFlow<List<HabitEntity>>(emptyList())
        override fun observeActiveHabits(): Flow<List<HabitEntity>> = items
        override fun observeAllHabitsIncludingDeleted(): Flow<List<HabitEntity>> = items
        override suspend fun upsert(habit: HabitEntity) {
            items.value = items.value.filterNot { it.id == habit.id } + habit
        }
    }

    private class FakeHabitEntryDao : HabitEntryDao {
        private val items = MutableStateFlow<List<HabitEntryEntity>>(emptyList())
        override fun observeAllActiveEntries(): Flow<List<HabitEntryEntity>> =
            items.map { list -> list.filter { it.deletedAtMillis == null } }

        override fun observeAllEntriesIncludingDeleted(): Flow<List<HabitEntryEntity>> = items

        override fun observeEntriesForHabit(habitId: String): Flow<List<HabitEntryEntity>> =
            items.map { list ->
                list.filter { it.habitId == habitId && it.deletedAtMillis == null }
                    .sortedByDescending { it.epochDay }
            }

        override suspend fun upsert(entry: HabitEntryEntity) {
            items.value = items.value.filterNot { it.id == entry.id } + entry
        }

        override suspend fun softDelete(entryId: String, deletedAtMillis: Long) {
            items.value = items.value.map {
                if (it.id == entryId) it.copy(deletedAtMillis = deletedAtMillis) else it
            }
        }
    }

    private class FakeOverrideDao : HabitPeriodOverrideDao {
        private val items = MutableStateFlow<List<HabitPeriodOverrideEntity>>(emptyList())
        override fun observeAll(): Flow<List<HabitPeriodOverrideEntity>> = items
        override suspend fun upsert(override: HabitPeriodOverrideEntity) {
            items.value = items.value.filterNot {
                it.habitId == override.habitId && it.periodKey == override.periodKey
            } + override
        }

        override suspend fun delete(habitId: String, periodKey: String) {
            items.value = items.value.filterNot { it.habitId == habitId && it.periodKey == periodKey }
        }
    }

    @Test
    fun `creating habit and logging entries updates daily progress and completion`() = runTest {
        val repository = HabitRepository(FakeHabitDao(), FakeHabitEntryDao(), FakeOverrideDao())
        val day = LocalDate.of(2026, 11, 29)

        val habit = repository.saveHabit(
            Habit(name = "Drink Water", colorArgb = 0xFF38BDF8, targetAmount = 3, incrementStep = 1)
        )

        val initial = repository.observeDayProgress(day).first().single()
        assertEquals(0, initial.loggedAmount)
        assertEquals(0, initial.activeStreak)
        assertFalse(initial.isCompleted)

        repository.logEntry(habit.id, date = day, amount = 1)
        repository.logEntry(habit.id, date = day, amount = 2)

        val updated = repository.observeDayProgress(day).first().single()
        assertEquals(3, updated.loggedAmount)
        assertEquals(1, updated.activeStreak)
        assertTrue(updated.isCompleted)

        val entries = repository.observeEntriesForHabit(habit.id).first()
        assertEquals(2, entries.size)

        repository.updateEntryAmount(entries.first(), newAmount = 5)
        val afterEdit = repository.observeDayProgress(day).first().single()
        assertEquals(7, afterEdit.loggedAmount)

        repository.deleteEntry(entries.last().id)
        val afterDelete = repository.observeDayProgress(day).first().single()
        assertEquals(5, afterDelete.loggedAmount)
        assertEquals(1, repository.observeEntriesForHabit(habit.id).first().size)

        repository.decrementHabit(habit, date = day)
        val afterDecrement = repository.observeDayProgress(day).first().single()
        assertEquals(4, afterDecrement.loggedAmount)
    }

    @Test
    fun `stats calculator computes totals, averages, and records across timeframes`() {
        val habit = Habit(id = "h1", name = "Water", colorArgb = 0xFF38BDF8, targetAmount = 4)
        val day1 = LocalDate.of(2026, 11, 24)
        val day2 = LocalDate.of(2026, 11, 25)
        val entries = listOf(
            HabitEntry(habitId = "h1", epochDay = day1.toEpochDay(), amount = 4),
            HabitEntry(habitId = "h1", epochDay = day2.toEpochDay(), amount = 6)
        )

        val monthStats = HabitStatsCalculator.compute(
            habit = habit,
            entries = entries,
            timeframe = StatsTimeframe.MONTH,
            anchorDate = day2
        )
        assertEquals(10, monthStats.total)
        assertEquals(2, monthStats.bestStreak)
        assertEquals(day2, monthStats.bestStreakDate)
        assertEquals(6, monthStats.dailyRecord)
        assertEquals(day2, monthStats.dailyRecordDate)

        val perDay = HabitStatsCalculator.computeAverage(10, periodDays = 10, averagePeriod = AveragePeriod.DAY)
        assertEquals(1.0, perDay, 0.001)
    }

    @Test
    fun `skipped period bridges streak while failed period breaks streak`() {
        val habit = Habit(id = "h1", name = "Read", colorArgb = 0xFF34D399, targetAmount = 1)
        val day3 = LocalDate.of(2026, 11, 29)
        val day2 = day3.minusDays(1)
        val day1 = day3.minusDays(2)

        val entries = listOf(
            HabitEntry(habitId = "h1", epochDay = day1.toEpochDay(), amount = 1),
            HabitEntry(habitId = "h1", epochDay = day3.toEpochDay(), amount = 1)
        )

        val day2Key = HabitProgressCalculator.periodWindow(day2, DurationPeriod.DAILY).key
        val bridged = HabitProgressCalculator.calculateStreak(
            habit = habit,
            asOfDate = day3,
            entries = entries,
            overridesByPeriodKey = mapOf(day2Key to PeriodOverrideState.SKIPPED)
        )
        assertEquals(2, bridged)

        val broken = HabitProgressCalculator.calculateStreak(
            habit = habit,
            asOfDate = day3,
            entries = entries,
            overridesByPeriodKey = mapOf(day2Key to PeriodOverrideState.FAILED)
        )
        assertEquals(1, broken)
    }

    @Test
    fun `less than goal is completed when logged below target`() {
        val habit = Habit(
            id = "h2",
            name = "Limit Sugar",
            colorArgb = 0xFFFB7185,
            targetAmount = 2,
            goalType = GoalType.LESS_THAN
        )
        val day = LocalDate.of(2026, 11, 29)
        val under = HabitProgressCalculator.computeDayProgress(
            habit = habit,
            selectedDate = day,
            entries = listOf(HabitEntry(habitId = "h2", epochDay = day.toEpochDay(), amount = 1)),
            overridesByPeriodKey = emptyMap()
        )
        assertTrue(under.isCompleted)

        val atLimit = HabitProgressCalculator.computeDayProgress(
            habit = habit,
            selectedDate = day,
            entries = listOf(HabitEntry(habitId = "h2", epochDay = day.toEpochDay(), amount = 2)),
            overridesByPeriodKey = emptyMap()
        )
        assertFalse(atLimit.isCompleted)
    }

    @Test
    fun `weekly and monthly habits aggregate across period boundaries`() {
        val weeklyHabit = Habit(
            id = "w1",
            name = "Run",
            colorArgb = 0xFF60A5FA,
            targetAmount = 10,
            durationPeriod = DurationPeriod.WEEKLY
        )
        val wed = LocalDate.of(2026, 11, 25)
        val prevWed = wed.minusWeeks(1)
        val entries = listOf(
            HabitEntry(habitId = "w1", epochDay = prevWed.toEpochDay(), amount = 10),
            HabitEntry(habitId = "w1", epochDay = wed.minusDays(1).toEpochDay(), amount = 6),
            HabitEntry(habitId = "w1", epochDay = wed.toEpochDay(), amount = 4)
        )

        val weeklyProgress = HabitProgressCalculator.computeDayProgress(
            habit = weeklyHabit,
            selectedDate = wed,
            entries = entries,
            overridesByPeriodKey = emptyMap(),
            weekStart = DayOfWeek.SUNDAY
        )
        assertEquals(10, weeklyProgress.loggedAmount)
        assertTrue(weeklyProgress.isCompleted)
        assertEquals(2, weeklyProgress.activeStreak)

        val monthlyHabit = Habit(
            id = "m1",
            name = "Budget Review",
            colorArgb = 0xFFFBBF24,
            targetAmount = 1,
            durationPeriod = DurationPeriod.MONTHLY
        )
        val nov20 = LocalDate.of(2026, 11, 20)
        val oct15 = LocalDate.of(2026, 10, 15)
        val monthlyProgress = HabitProgressCalculator.computeDayProgress(
            habit = monthlyHabit,
            selectedDate = nov20,
            entries = listOf(
                HabitEntry(habitId = "m1", epochDay = oct15.toEpochDay(), amount = 1),
                HabitEntry(habitId = "m1", epochDay = LocalDate.of(2026, 11, 2).toEpochDay(), amount = 1)
            ),
            overridesByPeriodKey = emptyMap()
        )
        assertEquals(2, monthlyProgress.activeStreak)
    }

    @Test
    fun `weekday schedule skips non-scheduled days in streak`() {
        val habit = Habit(
            id = "s1",
            name = "Gym",
            colorArgb = 0xFF2DD4BF,
            targetAmount = 1,
            repeatSchedule = RepeatSchedule(daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY))
        )
        val wed = LocalDate.of(2026, 11, 25)
        val mon = LocalDate.of(2026, 11, 23)
        val streak = HabitProgressCalculator.calculateStreak(
            habit = habit,
            asOfDate = wed,
            entries = listOf(
                HabitEntry(habitId = "s1", epochDay = mon.toEpochDay(), amount = 1),
                HabitEntry(habitId = "s1", epochDay = wed.toEpochDay(), amount = 1)
            ),
            overridesByPeriodKey = emptyMap()
        )
        assertEquals(2, streak)
    }
}
