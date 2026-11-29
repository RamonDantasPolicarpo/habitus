package dev.ramondantas.habitus.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.ramondantas.habitus.data.local.HabitDao
import dev.ramondantas.habitus.data.local.HabitEntity
import dev.ramondantas.habitus.data.local.HabitEntryDao
import dev.ramondantas.habitus.data.local.HabitEntryEntity
import dev.ramondantas.habitus.data.local.HabitPeriodOverrideDao
import dev.ramondantas.habitus.domain.HabitReportCalculator
import dev.ramondantas.habitus.domain.HabitReportSummary
import dev.ramondantas.habitus.domain.ReportTimeframe
import dev.ramondantas.habitus.domain.model.DurationPeriod
import dev.ramondantas.habitus.domain.model.GoalType
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitEntry
import dev.ramondantas.habitus.domain.model.HabitUnit
import dev.ramondantas.habitus.domain.model.PeriodOverrideState
import dev.ramondantas.habitus.domain.model.RepeatSchedule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate

class ReportsViewModel(
    habitDao: HabitDao,
    habitEntryDao: HabitEntryDao,
    overrideDao: HabitPeriodOverrideDao,
    private val weekStart: DayOfWeek = DayOfWeek.SUNDAY
) : ViewModel() {

    private val _timeframe = MutableStateFlow(ReportTimeframe.MONTH)
    val timeframe: StateFlow<ReportTimeframe> = _timeframe.asStateFlow()

    private val _periodOffset = MutableStateFlow(0)
    val periodOffset: StateFlow<Int> = _periodOffset.asStateFlow()

    val reports: StateFlow<List<HabitReportSummary>> = combine(
        habitDao.observeActiveHabits(),
        habitEntryDao.observeAllActiveEntries(),
        overrideDao.observeAll(),
        _timeframe,
        _periodOffset
    ) { habitEntities, entryEntities, overrideEntities, currentTimeframe, currentOffset ->
        val entriesByHabit = entryEntities.map { it.toDomain() }.groupBy { it.habitId }
        val overridesByHabit = overrideEntities.groupBy { it.habitId }
            .mapValues { (_, list) ->
                list.associate { it.periodKey to PeriodOverrideState.valueOf(it.state) }
            }
        val today = LocalDate.now()

        habitEntities.map { entity ->
            val habit = entity.toDomain()
            HabitReportCalculator.computeReport(
                habit = habit,
                entries = entriesByHabit[habit.id].orEmpty(),
                overridesByPeriodKey = overridesByHabit[habit.id].orEmpty(),
                timeframe = currentTimeframe,
                periodOffset = currentOffset,
                referenceDate = today,
                weekStart = weekStart
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun selectTimeframe(timeframe: ReportTimeframe) {
        if (_timeframe.value != timeframe) {
            _timeframe.value = timeframe
            _periodOffset.value = 0
        }
    }

    fun shiftPeriod(delta: Int) {
        _periodOffset.value += delta
    }

    fun jumpToToday() {
        _periodOffset.value = 0
    }

    class Factory(
        private val habitDao: HabitDao,
        private val habitEntryDao: HabitEntryDao,
        private val overrideDao: HabitPeriodOverrideDao,
        private val weekStart: DayOfWeek = DayOfWeek.SUNDAY
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReportsViewModel(
                habitDao = habitDao,
                habitEntryDao = habitEntryDao,
                overrideDao = overrideDao,
                weekStart = weekStart
            ) as T
        }
    }
}

private fun HabitEntity.toDomain(): Habit {
    val days = repeatDaysCsv
        .split(",")
        .mapNotNull { token -> token.trim().takeIf { it.isNotEmpty() }?.let { DayOfWeek.valueOf(it) } }
        .toSet()
    return Habit(
        id = id,
        name = name,
        colorArgb = colorArgb,
        targetAmount = targetAmount,
        incrementStep = incrementStep,
        durationPeriod = DurationPeriod.valueOf(durationPeriod),
        goalType = GoalType.valueOf(goalType),
        unit = HabitUnit.valueOf(unit),
        customUnitLabel = customUnitLabel,
        repeatSchedule = RepeatSchedule(daysOfWeek = days, timesPerPeriod = timesPerPeriod),
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        deletedAtMillis = deletedAtMillis
    )
}

private fun HabitEntryEntity.toDomain(): HabitEntry = HabitEntry(
    id = id,
    habitId = habitId,
    epochDay = epochDay,
    amount = amount,
    timestampMillis = timestampMillis,
    deletedAtMillis = deletedAtMillis
)
