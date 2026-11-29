package dev.ramondantas.habitus.ui.tracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.ramondantas.habitus.data.repository.HabitRepository
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitDayProgress
import dev.ramondantas.habitus.domain.model.HabitEntry
import dev.ramondantas.habitus.domain.model.PeriodOverrideState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TrackerViewModel(
    private val repository: HabitRepository
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    val habits: StateFlow<List<HabitDayProgress>> = _selectedDate
        .flatMapLatest { date -> repository.observeDayProgress(selectedDate = date) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun shiftWeek(deltaWeeks: Long) {
        _selectedDate.value = _selectedDate.value.plusWeeks(deltaWeeks)
    }

    fun jumpToToday() {
        _selectedDate.value = LocalDate.now()
    }

    fun saveHabit(habit: Habit) {
        if (habit.name.isBlank()) return
        viewModelScope.launch {
            repository.saveHabit(habit)
        }
    }

    fun incrementHabit(habit: Habit) {
        val date = _selectedDate.value
        viewModelScope.launch {
            repository.logEntry(
                habitId = habit.id,
                date = date,
                amount = habit.incrementStep
            )
        }
    }

    fun decrementHabit(habit: Habit) {
        val date = _selectedDate.value
        viewModelScope.launch {
            repository.decrementHabit(habit = habit, date = date)
        }
    }

    fun logCustomAmount(habit: Habit, amount: Int) {
        val date = _selectedDate.value
        if (amount <= 0) return
        viewModelScope.launch {
            repository.logEntry(
                habitId = habit.id,
                date = date,
                amount = amount
            )
        }
    }

    fun setPeriodOverride(habit: Habit, state: PeriodOverrideState?) {
        val date = _selectedDate.value
        viewModelScope.launch {
            repository.setPeriodOverride(habit = habit, date = date, state = state)
        }
    }

    fun resetQuitHabit(habit: Habit) {
        viewModelScope.launch {
            repository.resetQuitHabit(habit)
        }
    }

    fun observeEntriesForHabit(habitId: String): Flow<List<HabitEntry>> =
        repository.observeEntriesForHabit(habitId)

    fun updateEntryAmount(
        entry: HabitEntry,
        newAmount: Int,
        newTimestampMillis: Long = entry.timestampMillis
    ) {
        viewModelScope.launch {
            repository.updateEntryAmount(entry, newAmount, newTimestampMillis)
        }
    }

    fun deleteEntry(entryId: String) {
        viewModelScope.launch {
            repository.deleteEntry(entryId)
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            repository.deleteHabit(habit)
        }
    }

    class Factory(private val repository: HabitRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TrackerViewModel(repository) as T
        }
    }
}
