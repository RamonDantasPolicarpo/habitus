package dev.ramondantas.habitus.data.repository

import dev.ramondantas.habitus.data.local.TaskCompletionRecordEntity
import dev.ramondantas.habitus.data.local.TaskDao
import dev.ramondantas.habitus.data.local.TaskEntity
import dev.ramondantas.habitus.domain.model.TaskItem
import dev.ramondantas.habitus.domain.model.TaskOccurrence
import dev.ramondantas.habitus.domain.model.TaskRepeatType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class TaskRepository(
    private val taskDao: TaskDao
) {
    fun observeTasksForDay(date: LocalDate): Flow<List<TaskItem>> {
        val targetEpochDay = date.toEpochDay()
        return combine(
            taskDao.observeActiveTasks(),
            taskDao.observeCompletions()
        ) { entities, completions ->
            val completedTaskIdsForDay = completions
                .asSequence()
                .filter { it.completedEpochDay == targetEpochDay }
                .map { it.taskId }
                .toSet()

            entities
                .filter { it.deletedAtMillis == null }
                .map { it.toDomain() }
                .mapNotNull { task ->
                    if (task.repeatType == TaskRepeatType.NONE) {
                        if (isVisibleOnDay(task, date)) task else null
                    } else {
                        val completedOnDay = task.id in completedTaskIdsForDay
                        val due = task.dueEpochDay
                        val visible = completedOnDay || due == null || due <= targetEpochDay
                        if (!visible) null
                        else if (completedOnDay) task.copy(isCompleted = true)
                        else task
                    }
                }
        }
    }

    fun observeAllTasks(): Flow<List<TaskItem>> {
        return taskDao.observeActiveTasks().map { entities ->
            entities
                .filter { it.deletedAtMillis == null }
                .map { it.toDomain() }
        }
    }

    fun observeAllTasksWithCompletions(): Flow<List<TaskItem>> {
        return combine(
            taskDao.observeActiveTasks(),
            taskDao.observeCompletions()
        ) { entities, completions ->
            val completionsByTask = completions.groupBy { it.taskId }
            entities
                .filter { it.deletedAtMillis == null }
                .map { it.toDomain() }
                .flatMap { task ->
                    if (task.repeatType == TaskRepeatType.NONE) {
                        listOf(task)
                    } else {
                        val completedOccurrences = completionsByTask[task.id].orEmpty().map { record ->
                            task.copy(
                                dueEpochDay = record.completedEpochDay,
                                isCompleted = true,
                                completedAtMillis = record.completedAtMillis
                            )
                        }
                        listOf(task) + completedOccurrences
                    }
                }
        }
    }

    fun observeCompletions(): Flow<List<TaskOccurrence>> {
        return taskDao.observeCompletions().map { records ->
            records.map { it.toDomain() }
        }
    }

    suspend fun saveTask(task: TaskItem): TaskItem {
        val sanitized = task.copy(
            title = task.title.trim(),
            updatedAtMillis = System.currentTimeMillis()
        )
        taskDao.upsertTask(sanitized.toEntity())
        return sanitized
    }

    suspend fun deleteTask(taskId: String) {
        val existing = taskDao.observeActiveTasks().first().find { it.id == taskId } ?: return
        val now = System.currentTimeMillis()
        taskDao.upsertTask(
            existing.copy(
                deletedAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun toggleTaskCompletion(task: TaskItem, date: LocalDate = LocalDate.now()) {
        val now = System.currentTimeMillis()
        if (task.repeatType == TaskRepeatType.NONE) {
            val nextCompleted = !task.isCompleted
            taskDao.upsertTask(
                task.copy(
                    isCompleted = nextCompleted,
                    completedAtMillis = if (nextCompleted) now else null,
                    updatedAtMillis = now
                ).toEntity()
            )
            if (nextCompleted) {
                taskDao.insertCompletion(
                    TaskCompletionRecordEntity(
                        id = UUID.randomUUID().toString(),
                        taskId = task.id,
                        completedEpochDay = date.toEpochDay(),
                        completedAtMillis = now
                    )
                )
            } else {
                taskDao.deleteCompletionForDay(task.id, date.toEpochDay())
            }
        } else {
            val targetEpochDay = date.toEpochDay()
            val alreadyCompletedToday = task.isCompleted || taskDao.observeCompletions().first().any {
                it.taskId == task.id && it.completedEpochDay == targetEpochDay
            }
            if (alreadyCompletedToday) {
                taskDao.deleteCompletionForDay(task.id, targetEpochDay)
                taskDao.upsertTask(
                    task.copy(
                        dueEpochDay = targetEpochDay,
                        isCompleted = false,
                        completedAtMillis = null,
                        updatedAtMillis = now
                    ).toEntity()
                )
            } else {
                taskDao.insertCompletion(
                    TaskCompletionRecordEntity(
                        id = UUID.randomUUID().toString(),
                        taskId = task.id,
                        completedEpochDay = targetEpochDay,
                        completedAtMillis = now
                    )
                )
                val baseDate = task.dueEpochDay?.let(LocalDate::ofEpochDay) ?: date
                val nextDue = task.repeatType.nextOccurrence(baseDate) ?: date
                taskDao.upsertTask(
                    task.copy(
                        dueEpochDay = nextDue.toEpochDay(),
                        isCompleted = false,
                        completedAtMillis = now,
                        updatedAtMillis = now
                    ).toEntity()
                )
            }
        }
    }

    private fun isVisibleOnDay(task: TaskItem, date: LocalDate): Boolean {
        val targetEpochDay = date.toEpochDay()
        val due = task.dueEpochDay
        return when {
            due == null -> !task.isCompleted || isCompletedOnDate(task, date)
            due == targetEpochDay -> true
            due < targetEpochDay -> !task.isCompleted
            else -> false
        }
    }

    private fun isCompletedOnDate(task: TaskItem, date: LocalDate): Boolean {
        val completedAt = task.completedAtMillis ?: return false
        val completedDate = Instant.ofEpochMilli(completedAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        return completedDate == date
    }
}

private fun TaskEntity.toDomain(): TaskItem = TaskItem(
    id = id,
    title = title,
    colorArgb = colorArgb,
    dueEpochDay = dueEpochDay,
    dueTimeMinutes = dueTimeMinutes,
    repeatType = TaskRepeatType.entries.find { it.name == repeatType } ?: TaskRepeatType.NONE,
    isCompleted = isCompleted,
    completedAtMillis = completedAtMillis,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    deletedAtMillis = deletedAtMillis
)

private fun TaskItem.toEntity(): TaskEntity = TaskEntity(
    id = id,
    title = title,
    colorArgb = colorArgb,
    dueEpochDay = dueEpochDay,
    dueTimeMinutes = dueTimeMinutes,
    repeatType = repeatType.name,
    isCompleted = isCompleted,
    completedAtMillis = completedAtMillis,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    deletedAtMillis = deletedAtMillis
)

private fun TaskCompletionRecordEntity.toDomain(): TaskOccurrence = TaskOccurrence(
    id = id,
    taskId = taskId,
    completedEpochDay = completedEpochDay,
    completedAtMillis = completedAtMillis
)
