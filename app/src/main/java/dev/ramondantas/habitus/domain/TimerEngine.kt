package dev.ramondantas.habitus.domain

import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitUnit
import java.util.Locale

object TimerHabitLogCalculator {
    fun computeLogAmount(habit: Habit, elapsedSeconds: Int): Int {
        if (elapsedSeconds <= 0) return 0
        return when (habit.unit) {
            HabitUnit.MINUTE -> (elapsedSeconds / 60).coerceAtLeast(1)
            HabitUnit.HOUR -> (elapsedSeconds / 3_600).coerceAtLeast(1)
            else -> habit.incrementStep.coerceAtLeast(1)
        }
    }
}

enum class TimerMode(val label: String) {
    STOPWATCH("Stopwatch"),
    COUNTDOWN("Countdown")
}

enum class TimerEventType(val label: String) {
    START("Start"),
    PAUSE("Pause"),
    RESUME("Resume"),
    STOP("Stop"),
    COMPLETE("Complete")
}

data class TimerEvent(
    val type: TimerEventType,
    val timestampMillis: Long
)

data class TimerState(
    val mode: TimerMode = TimerMode.COUNTDOWN,
    val targetSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val completionNotificationEnabled: Boolean = true,
    val focusedHabitId: String? = null,
    val events: List<TimerEvent> = emptyList(),
    val laps: List<Long> = emptyList()
) {
    val remainingSeconds: Int
        get() = if (mode == TimerMode.COUNTDOWN) {
            (targetSeconds - elapsedSeconds).coerceAtLeast(0)
        } else {
            0
        }

    val progressFraction: Float
        get() = if (mode == TimerMode.COUNTDOWN && targetSeconds > 0) {
            (elapsedSeconds.toFloat() / targetSeconds.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val displayTimeFormatted: String
        get() {
            val totalSeconds = if (mode == TimerMode.COUNTDOWN) remainingSeconds else elapsedSeconds
            val hours = totalSeconds / 3600
            val minutes = (totalSeconds % 3600) / 60
            val seconds = totalSeconds % 60
            return if (hours > 0) {
                String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format(Locale.US, "%02d:%02d", minutes, seconds)
            }
        }

    val loggedMinutes: Int
        get() = if (elapsedSeconds > 0) {
            (elapsedSeconds / 60).coerceAtLeast(1)
        } else {
            0
        }
}

object TimerReducer {

    fun start(state: TimerState, timestampMillis: Long): TimerState {
        if (state.isRunning) return state
        return state.copy(
            elapsedSeconds = 0,
            isRunning = true,
            isPaused = false,
            events = listOf(TimerEvent(TimerEventType.START, timestampMillis)),
            laps = emptyList()
        )
    }

    fun pause(state: TimerState, timestampMillis: Long): TimerState {
        if (!state.isRunning) return state
        return state.copy(
            isRunning = false,
            isPaused = true,
            events = state.events + TimerEvent(TimerEventType.PAUSE, timestampMillis)
        )
    }

    fun resume(state: TimerState, timestampMillis: Long): TimerState {
        if (state.isRunning || !state.isPaused) return state
        return state.copy(
            isRunning = true,
            isPaused = false,
            events = state.events + TimerEvent(TimerEventType.RESUME, timestampMillis)
        )
    }

    fun tick(state: TimerState, timestampMillis: Long): TimerState {
        if (!state.isRunning) return state
        val nextElapsed = state.elapsedSeconds + 1
        return if (state.mode == TimerMode.COUNTDOWN && nextElapsed >= state.targetSeconds) {
            state.copy(
                elapsedSeconds = state.targetSeconds,
                isRunning = false,
                isPaused = false,
                events = state.events + TimerEvent(TimerEventType.COMPLETE, timestampMillis)
            )
        } else {
            state.copy(elapsedSeconds = nextElapsed)
        }
    }

    fun stop(state: TimerState, timestampMillis: Long): TimerState {
        if (!state.isRunning && !state.isPaused) return state
        return state.copy(
            isRunning = false,
            isPaused = false,
            events = state.events + TimerEvent(TimerEventType.STOP, timestampMillis),
            laps = emptyList()
        )
    }

    fun recordLap(state: TimerState): TimerState {
        if (state.mode != TimerMode.STOPWATCH || (!state.isRunning && !state.isPaused)) {
            return state
        }
        val previousTotal = state.laps.sum()
        val lapSeconds = (state.elapsedSeconds.toLong() - previousTotal).coerceAtLeast(0L)
        return state.copy(laps = state.laps + lapSeconds)
    }

    fun setMode(state: TimerState, mode: TimerMode): TimerState {
        if (state.isRunning || state.isPaused || state.mode == mode) return state
        return state.copy(
            mode = mode,
            elapsedSeconds = 0,
            events = emptyList(),
            laps = emptyList()
        )
    }

    fun setTargetMinutes(state: TimerState, minutes: Int): TimerState {
        return setTargetSeconds(state, minutes.coerceAtLeast(1) * 60)
    }

    fun setTargetSeconds(state: TimerState, totalSeconds: Int): TimerState {
        if (state.isRunning || state.isPaused) return state
        return state.copy(
            targetSeconds = totalSeconds.coerceAtLeast(1),
            elapsedSeconds = 0,
            events = emptyList()
        )
    }

    fun setFocusedHabit(state: TimerState, habitId: String?): TimerState {
        return state.copy(focusedHabitId = habitId)
    }

    fun setCompletionNotificationEnabled(state: TimerState, enabled: Boolean): TimerState {
        return state.copy(completionNotificationEnabled = enabled)
    }
}
