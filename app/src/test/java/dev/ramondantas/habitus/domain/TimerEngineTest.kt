package dev.ramondantas.habitus.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerEngineTest {

    @Test
    fun `start, pause, resume, and stop record ordered session events`() {
        val initial = TimerState(mode = TimerMode.COUNTDOWN, targetSeconds = 60)

        val started = TimerReducer.start(initial, timestampMillis = 1_000L)
        assertTrue(started.isRunning)
        assertFalse(started.isPaused)
        assertEquals(listOf(TimerEvent(TimerEventType.START, 1_000L)), started.events)

        val ticked = TimerReducer.tick(started, timestampMillis = 2_000L)
        assertEquals(1, ticked.elapsedSeconds)
        assertEquals(59, ticked.remainingSeconds)
        assertEquals("00:59", ticked.displayTimeFormatted)

        val paused = TimerReducer.pause(ticked, timestampMillis = 3_000L)
        assertFalse(paused.isRunning)
        assertTrue(paused.isPaused)
        assertEquals(
            listOf(
                TimerEventType.START,
                TimerEventType.PAUSE
            ),
            paused.events.map { it.type }
        )

        val ignoredTick = TimerReducer.tick(paused, timestampMillis = 4_000L)
        assertEquals(1, ignoredTick.elapsedSeconds)

        val resumed = TimerReducer.resume(paused, timestampMillis = 5_000L)
        assertTrue(resumed.isRunning)
        assertFalse(resumed.isPaused)

        val stopped = TimerReducer.stop(resumed, timestampMillis = 6_000L)
        assertFalse(stopped.isRunning)
        assertFalse(stopped.isPaused)
        assertEquals(
            listOf(
                TimerEventType.START,
                TimerEventType.PAUSE,
                TimerEventType.RESUME,
                TimerEventType.STOP
            ),
            stopped.events.map { it.type }
        )
    }

    @Test
    fun `countdown completes when elapsed reaches targetSeconds`() {
        val initial = TimerState(mode = TimerMode.COUNTDOWN, targetSeconds = 2)
        var state = TimerReducer.start(initial, timestampMillis = 1_000L)

        state = TimerReducer.tick(state, timestampMillis = 2_000L)
        assertTrue(state.isRunning)
        assertEquals(1, state.elapsedSeconds)
        assertEquals(1, state.remainingSeconds)
        assertEquals(0.5f, state.progressFraction, 0.0001f)

        state = TimerReducer.tick(state, timestampMillis = 3_000L)
        assertFalse(state.isRunning)
        assertFalse(state.isPaused)
        assertEquals(2, state.elapsedSeconds)
        assertEquals(0, state.remainingSeconds)
        assertEquals(1.0f, state.progressFraction, 0.0001f)
        assertEquals("00:00", state.displayTimeFormatted)
        assertEquals(TimerEventType.COMPLETE, state.events.last().type)
        assertEquals(3_000L, state.events.last().timestampMillis)
    }

    @Test
    fun `stopwatch ticks past targetSeconds and formats hours when needed`() {
        var state = TimerReducer.setMode(TimerState(), TimerMode.STOPWATCH)
        state = TimerReducer.start(state, timestampMillis = 1_000L)

        repeat(3_665) { index ->
            state = TimerReducer.tick(state, timestampMillis = 2_000L + index)
        }

        assertTrue(state.isRunning)
        assertEquals(3_665, state.elapsedSeconds)
        assertEquals("01:01:05", state.displayTimeFormatted)
    }

    @Test
    fun `loggedMinutes converts elapsedSeconds with minimum 1 minute when positive`() {
        assertEquals(0, TimerState(elapsedSeconds = 0).loggedMinutes)
        assertEquals(1, TimerState(elapsedSeconds = 1).loggedMinutes)
        assertEquals(1, TimerState(elapsedSeconds = 59).loggedMinutes)
        assertEquals(1, TimerState(elapsedSeconds = 60).loggedMinutes)
        assertEquals(2, TimerState(elapsedSeconds = 125).loggedMinutes)
    }

    @Test
    fun `computeLogAmount respects habit unit and incrementStep`() {
        val minuteHabit = dev.ramondantas.habitus.domain.model.Habit(
            name = "Meditar",
            colorArgb = 0xFF38BDF8,
            unit = dev.ramondantas.habitus.domain.model.HabitUnit.MINUTE,
            incrementStep = 1
        )
        val hourHabit = dev.ramondantas.habitus.domain.model.Habit(
            name = "Estudar",
            colorArgb = 0xFF34D399,
            unit = dev.ramondantas.habitus.domain.model.HabitUnit.HOUR,
            incrementStep = 1
        )
        val waterHabit = dev.ramondantas.habitus.domain.model.Habit(
            name = "Água",
            colorArgb = 0xFF22D3EE,
            unit = dev.ramondantas.habitus.domain.model.HabitUnit.CUSTOM,
            customUnitLabel = "ml",
            incrementStep = 250
        )

        assertEquals(25, TimerHabitLogCalculator.computeLogAmount(minuteHabit, 25 * 60))
        assertEquals(1, TimerHabitLogCalculator.computeLogAmount(minuteHabit, 5))
        assertEquals(2, TimerHabitLogCalculator.computeLogAmount(hourHabit, 2 * 3_600))
        assertEquals(250, TimerHabitLogCalculator.computeLogAmount(waterHabit, 25 * 60))
    }
}
