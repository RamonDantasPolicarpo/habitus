package dev.ramondantas.habitus.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.ramondantas.habitus.data.local.ReminderDao
import dev.ramondantas.habitus.data.local.toDomain
import dev.ramondantas.habitus.data.local.toEntity
import dev.ramondantas.habitus.data.repository.HabitRepository
import dev.ramondantas.habitus.data.repository.TaskRepository
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.ReminderSchedule
import dev.ramondantas.habitus.domain.model.TaskItem
import dev.ramondantas.habitus.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ScheduleViewModel(
    private val reminderDao: ReminderDao,
    habitRepository: HabitRepository,
    taskRepository: TaskRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val _weekOffset = MutableStateFlow(0)
    val weekOffset: StateFlow<Int> = _weekOffset.asStateFlow()

    val schedules: StateFlow<List<ReminderSchedule>> = reminderDao.observeAll()
        .map { entities -> entities.map { it.toDomain() } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val habits: StateFlow<List<Habit>> = habitRepository.observeDayProgress()
        .map { progressList -> progressList.map { it.habit } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val tasks: StateFlow<List<TaskItem>> = taskRepository.observeAllTasks()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun previousWeek() {
        _weekOffset.update { it - 1 }
    }

    fun nextWeek() {
        _weekOffset.update { it + 1 }
    }

    fun goToToday() {
        _weekOffset.value = 0
    }

    fun saveSchedule(schedule: ReminderSchedule) {
        if (schedule.title.isBlank() || schedule.targetId.isBlank()) return
        viewModelScope.launch {
            reminderDao.upsert(schedule.toEntity())
            if (schedule.enabled) {
                reminderScheduler.schedule(schedule)
            } else {
                reminderScheduler.cancel(schedule.id)
            }
        }
    }

    fun deleteSchedule(scheduleId: String) {
        viewModelScope.launch {
            reminderDao.deleteById(scheduleId)
            reminderScheduler.cancel(scheduleId)
        }
    }

    class Factory(
        private val reminderDao: ReminderDao,
        private val habitRepository: HabitRepository,
        private val taskRepository: TaskRepository,
        private val reminderScheduler: ReminderScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScheduleViewModel(
                reminderDao = reminderDao,
                habitRepository = habitRepository,
                taskRepository = taskRepository,
                reminderScheduler = reminderScheduler
            ) as T
        }
    }
}
