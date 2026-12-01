package dev.ramondantas.habitus.domain

import dev.ramondantas.habitus.data.local.TaskCompletionRecordEntity
import dev.ramondantas.habitus.data.local.TaskDao
import dev.ramondantas.habitus.data.local.TaskEntity
import dev.ramondantas.habitus.data.repository.TaskRepository
import dev.ramondantas.habitus.domain.model.TaskItem
import dev.ramondantas.habitus.domain.model.TaskRepeatType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class TaskRepositoryTest {

    private class FakeTaskDao : TaskDao {
        private val tasks = MutableStateFlow<List<TaskEntity>>(emptyList())
        private val completions = MutableStateFlow<List<TaskCompletionRecordEntity>>(emptyList())

        override fun observeActiveTasks(): Flow<List<TaskEntity>> =
            tasks.map { list -> list.filter { it.deletedAtMillis == null } }

        override fun observeAllTasksIncludingDeleted(): Flow<List<TaskEntity>> = tasks

        override fun observeCompletions(): Flow<List<TaskCompletionRecordEntity>> = completions

        override suspend fun upsertTask(task: TaskEntity) {
            tasks.value = tasks.value.filterNot { it.id == task.id } + task
        }

        override suspend fun insertCompletion(record: TaskCompletionRecordEntity) {
            completions.value = completions.value + record
        }

        override suspend fun deleteCompletionForDay(taskId: String, completedEpochDay: Long) {
            completions.value = completions.value.filterNot {
                it.taskId == taskId && it.completedEpochDay == completedEpochDay
            }
        }
    }

    @Test
    fun `one-off task toggle marks completed and uncompleted`() = runTest {
        val dao = FakeTaskDao()
        val repository = TaskRepository(dao)
        val today = LocalDate.of(2026, 11, 29)

        val saved = repository.saveTask(
            TaskItem(
                title = "  Buy groceries  ",
                colorArgb = 0xFF38BDF8,
                dueEpochDay = today.toEpochDay()
            )
        )
        assertEquals("Buy groceries", saved.title)
        assertFalse(saved.isCompleted)

        repository.toggleTaskCompletion(saved, today)

        val afterComplete = repository.observeTasksForDay(today).first().single()
        assertTrue(afterComplete.isCompleted)
        assertNotNull(afterComplete.completedAtMillis)
        assertEquals(1, dao.observeCompletions().first().size)

        repository.toggleTaskCompletion(afterComplete, today)

        val afterUncomplete = repository.observeTasksForDay(today).first().single()
        assertFalse(afterUncomplete.isCompleted)
        assertNull(afterUncomplete.completedAtMillis)
    }

    @Test
    fun `soft-delete excludes task from active and day observations`() = runTest {
        val dao = FakeTaskDao()
        val repository = TaskRepository(dao)
        val today = LocalDate.of(2026, 11, 29)

        val task = repository.saveTask(
            TaskItem(
                title = "Call dentist",
                colorArgb = 0xFFFB7185,
                dueEpochDay = today.toEpochDay()
            )
        )
        assertEquals(1, repository.observeAllTasks().first().size)
        assertEquals(1, repository.observeTasksForDay(today).first().size)

        repository.deleteTask(task.id)

        assertTrue(repository.observeAllTasks().first().isEmpty())
        assertTrue(repository.observeTasksForDay(today).first().isEmpty())
    }

    @Test
    fun `repeating task completion records history and advances due date`() = runTest {
        val dao = FakeTaskDao()
        val repository = TaskRepository(dao)
        val day1 = LocalDate.of(2026, 11, 29)
        val day2 = day1.plusDays(1)

        val dailyTask = repository.saveTask(
            TaskItem(
                title = "Take vitamins",
                colorArgb = 0xFF34D399,
                dueEpochDay = day1.toEpochDay(),
                repeatType = TaskRepeatType.DAILY
            )
        )

        repository.toggleTaskCompletion(dailyTask, day1)

        // Completion history preserved
        val completions = repository.observeCompletions().first()
        assertEquals(1, completions.size)
        assertEquals(dailyTask.id, completions.single().taskId)
        assertEquals(day1.toEpochDay(), completions.single().completedEpochDay)

        // Task advanced to next occurrence while remaining visible & completed on day1
        val updated = repository.observeAllTasks().first().single()
        assertFalse(updated.isCompleted)
        assertEquals(day2.toEpochDay(), updated.dueEpochDay)
        val day1Tasks = repository.observeTasksForDay(day1).first()
        assertEquals(1, day1Tasks.size)
        assertTrue(day1Tasks.single().isCompleted)
        assertEquals(1, repository.observeTasksForDay(day2).first().size)

        // Complete second occurrence and verify history accumulates
        repository.toggleTaskCompletion(updated, day2)
        assertEquals(2, repository.observeCompletions().first().size)
        assertEquals(day2.plusDays(1).toEpochDay(), repository.observeAllTasks().first().single().dueEpochDay)
    }

    @Test
    fun `repro - allTasks after completing repeating task on today should reflect completed occurrence or keep visible`() = runTest {
        val dao = FakeTaskDao()
        val repository = TaskRepository(dao)
        val today = LocalDate.of(2026, 11, 29)

        val dailyTask = repository.saveTask(
            TaskItem(
                title = "Fazer PCyber",
                colorArgb = 0xFF60A5FA,
                dueEpochDay = today.toEpochDay(),
                repeatType = TaskRepeatType.DAILY
            )
        )

        repository.toggleTaskCompletion(dailyTask, today)

        val dayTasks = repository.observeTasksForDay(today).first()
        assertEquals(1, dayTasks.size)
        assertTrue(dayTasks.single().isCompleted)

        val allTasks = repository.observeAllTasksWithCompletions().first()
        assertTrue(
            "Expected a completed occurrence for today in allTasks, got: $allTasks",
            allTasks.any { it.isCompleted && it.dueEpochDay == today.toEpochDay() }
        )
    }

    @Test
    fun `weekly and monthly repeating tasks advance by week and month`() = runTest {
        val dao = FakeTaskDao()
        val repository = TaskRepository(dao)
        val start = LocalDate.of(2026, 11, 29)

        val weekly = repository.saveTask(
            TaskItem(
                title = "Water plants",
                colorArgb = 0xFF2DD4BF,
                dueEpochDay = start.toEpochDay(),
                repeatType = TaskRepeatType.WEEKLY
            )
        )
        val monthly = repository.saveTask(
            TaskItem(
                title = "Pay rent",
                colorArgb = 0xFFFBBF24,
                dueEpochDay = start.toEpochDay(),
                repeatType = TaskRepeatType.MONTHLY
            )
        )

        repository.toggleTaskCompletion(weekly, start)
        repository.toggleTaskCompletion(monthly, start)

        val tasks = repository.observeAllTasks().first().associateBy { it.id }
        assertEquals(start.plusWeeks(1).toEpochDay(), tasks.getValue(weekly.id).dueEpochDay)
        assertEquals(start.plusMonths(1).toEpochDay(), tasks.getValue(monthly.id).dueEpochDay)
        assertEquals(2, repository.observeCompletions().first().size)
    }

    @Test
    fun `monthly task on day 14 only appears on day 14 of each month with updated due date`() = runTest {
        val dao = FakeTaskDao()
        val repository = TaskRepository(dao)
        val nov14 = LocalDate.of(2026, 11, 14)

        val monthly = repository.saveTask(
            TaskItem(
                title = "Pagar aluguel",
                colorArgb = 0xFFFBBF24,
                dueEpochDay = nov14.toEpochDay(),
                repeatType = TaskRepeatType.MONTHLY,
                repeatDayOfMonth = 14
            )
        )

        // Visible on Nov 14 with Nov 14 due date
        val nov14Tasks = repository.observeTasksForDay(nov14).first()
        assertEquals(1, nov14Tasks.size)
        assertEquals(nov14.toEpochDay(), nov14Tasks.single().dueEpochDay)

        // NOT visible on Nov 15 or Dec 1 or Dec 13
        assertTrue(repository.observeTasksForDay(LocalDate.of(2026, 11, 15)).first().isEmpty())
        assertTrue(repository.observeTasksForDay(LocalDate.of(2026, 12, 1)).first().isEmpty())
        assertTrue(repository.observeTasksForDay(LocalDate.of(2026, 12, 13)).first().isEmpty())

        // Visible on Dec 14 with Dec 14 due date (not Nov 14!)
        val dec14 = LocalDate.of(2026, 12, 14)
        val dec14Tasks = repository.observeTasksForDay(dec14).first()
        assertEquals(1, dec14Tasks.size)
        assertEquals(dec14.toEpochDay(), dec14Tasks.single().dueEpochDay)

        // Complete Nov 14 -> advances stored dueEpochDay to Dec 14, Nov 14 stays completed
        repository.toggleTaskCompletion(monthly, nov14)
        assertEquals(dec14.toEpochDay(), repository.observeAllTasks().first().single().dueEpochDay)
        assertTrue(repository.observeTasksForDay(nov14).first().single().isCompleted)
        assertFalse(repository.observeTasksForDay(dec14).first().single().isCompleted)
    }

    @Test
    fun `monthly task on day 31 clamps to February length and restores 31 in March`() = runTest {
        val dao = FakeTaskDao()
        val repository = TaskRepository(dao)
        val jan31 = LocalDate.of(2027, 1, 31)

        val monthly31 = repository.saveTask(
            TaskItem(
                title = "Fechamento mensal",
                colorArgb = 0xFF34D399,
                dueEpochDay = jan31.toEpochDay(),
                repeatType = TaskRepeatType.MONTHLY,
                repeatDayOfMonth = 31
            )
        )

        repository.toggleTaskCompletion(monthly31, jan31)
        val feb28 = LocalDate.of(2027, 2, 28)
        val afterJan = repository.observeAllTasks().first().single()
        assertEquals(feb28.toEpochDay(), afterJan.dueEpochDay)

        repository.toggleTaskCompletion(afterJan, feb28)
        val mar31 = LocalDate.of(2027, 3, 31)
        val afterFeb = repository.observeAllTasks().first().single()
        assertEquals(mar31.toEpochDay(), afterFeb.dueEpochDay)
    }

    @Test
    fun `weekly task with multiple days of week only appears on selected days and advances to next selected day`() = runTest {
        val dao = FakeTaskDao()
        val repository = TaskRepository(dao)
        val monday = LocalDate.of(2026, 11, 30) // Monday
        val tuesday = monday.plusDays(1)
        val wednesday = monday.plusDays(2)
        val thursday = monday.plusDays(3)
        val friday = monday.plusDays(4)

        val weekly = repository.saveTask(
            TaskItem(
                title = "Academia",
                colorArgb = 0xFF60A5FA,
                dueEpochDay = monday.toEpochDay(),
                repeatType = TaskRepeatType.WEEKLY,
                repeatDaysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
            )
        )

        assertEquals(1, repository.observeTasksForDay(monday).first().size)
        assertTrue(repository.observeTasksForDay(tuesday).first().isEmpty())
        assertEquals(1, repository.observeTasksForDay(wednesday).first().size)
        assertTrue(repository.observeTasksForDay(thursday).first().isEmpty())
        assertEquals(1, repository.observeTasksForDay(friday).first().size)

        repository.toggleTaskCompletion(weekly, monday)
        val afterMon = repository.observeAllTasks().first().single()
        assertEquals(wednesday.toEpochDay(), afterMon.dueEpochDay)
        assertTrue(repository.observeTasksForDay(monday).first().single().isCompleted)
        assertFalse(repository.observeTasksForDay(wednesday).first().single().isCompleted)
    }
}
