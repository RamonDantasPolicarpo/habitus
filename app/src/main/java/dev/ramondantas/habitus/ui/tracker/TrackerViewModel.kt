package dev.ramondantas.habitus.ui.tracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.ramondantas.habitus.data.repository.HabitRepository
import dev.ramondantas.habitus.domain.model.HabitDayProgress
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrackerViewModel(
    private val repository: HabitRepository
) : ViewModel() {

    val todayHabits: StateFlow<List<HabitDayProgress>> = repository
        .observeDayProgress()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun createHabit(name: String, colorArgb: Long, dailyTarget: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createHabit(
                name = name,
                colorArgb = colorArgb,
                dailyTarget = dailyTarget
            )
        }
    }

    fun incrementHabit(habitId: String) {
        viewModelScope.launch {
            repository.logEntry(habitId = habitId, amount = 1)
        }
    }

    class Factory(private val repository: HabitRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TrackerViewModel(repository) as T
        }
    }
}
