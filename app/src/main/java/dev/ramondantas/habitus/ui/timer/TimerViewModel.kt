package dev.ramondantas.habitus.ui.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.ramondantas.habitus.data.repository.HabitRepository
import dev.ramondantas.habitus.domain.TimerHabitLogCalculator
import dev.ramondantas.habitus.domain.TimerMode
import dev.ramondantas.habitus.domain.TimerReducer
import dev.ramondantas.habitus.domain.TimerState
import dev.ramondantas.habitus.domain.model.Habit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TimerViewModel(
    private val habitRepository: HabitRepository,
    private val onCountdownCompleted: ((habitName: String?) -> Unit)? = null
) : ViewModel() {

    private val _state = MutableStateFlow(TimerState())
    val state: StateFlow<TimerState> = _state.asStateFlow()

    val habits: StateFlow<List<Habit>> = habitRepository.observeDayProgress()
        .map { progressList -> progressList.map { it.habit } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private var tickerJob: Job? = null

    fun start() {
        val updated = TimerReducer.start(_state.value, System.currentTimeMillis())
        _state.value = updated
        if (updated.isRunning) {
            startTicker()
        }
    }

    fun pause() {
        tickerJob?.cancel()
        tickerJob = null
        _state.value = TimerReducer.pause(_state.value, System.currentTimeMillis())
    }

    fun resume() {
        val updated = TimerReducer.resume(_state.value, System.currentTimeMillis())
        _state.value = updated
        if (updated.isRunning) {
            startTicker()
        }
    }

    fun stop() {
        tickerJob?.cancel()
        tickerJob = null
        val updated = TimerReducer.stop(_state.value, System.currentTimeMillis())
        _state.value = updated
        logFocusedHabitIfNeeded(updated)
    }

    fun setMode(mode: TimerMode) {
        _state.value = TimerReducer.setMode(_state.value, mode)
    }

    fun setTargetMinutes(minutes: Int) {
        _state.value = TimerReducer.setTargetMinutes(_state.value, minutes)
    }

    fun setTargetSeconds(totalSeconds: Int) {
        _state.value = TimerReducer.setTargetSeconds(_state.value, totalSeconds)
    }

    fun recordLap() {
        _state.value = TimerReducer.recordLap(_state.value)
    }

    fun setFocusedHabit(habitId: String?) {
        _state.value = TimerReducer.setFocusedHabit(_state.value, habitId)
    }

    fun setCompletionNotificationEnabled(enabled: Boolean) {
        _state.value = TimerReducer.setCompletionNotificationEnabled(_state.value, enabled)
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                val before = _state.value
                if (!before.isRunning) break
                val after = TimerReducer.tick(before, System.currentTimeMillis())
                _state.value = after
                if (!after.isRunning && before.isRunning) {
                    if (after.completionNotificationEnabled) {
                        val habitName = after.focusedHabitId?.let { id ->
                            habits.value.find { it.id == id }?.name
                                ?: habitRepository.getHabitById(id)?.name
                        }
                        onCountdownCompleted?.invoke(habitName)
                    }
                    logFocusedHabitIfNeeded(after)
                    break
                }
            }
        }
    }

    private fun logFocusedHabitIfNeeded(timerState: TimerState) {
        val habitId = timerState.focusedHabitId ?: return
        if (timerState.elapsedSeconds <= 0) return
        viewModelScope.launch {
            val habit = habitRepository.getHabitById(habitId) ?: return@launch
            val amount = TimerHabitLogCalculator.computeLogAmount(habit, timerState.elapsedSeconds)
            if (amount > 0) {
                habitRepository.logEntry(
                    habitId = habitId,
                    amount = amount
                )
            }
        }
    }

    override fun onCleared() {
        tickerJob?.cancel()
        super.onCleared()
    }

    class Factory(
        private val habitRepository: HabitRepository,
        private val onCountdownCompleted: ((habitName: String?) -> Unit)? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TimerViewModel(habitRepository, onCountdownCompleted) as T
        }
    }
}
