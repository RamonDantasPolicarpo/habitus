package dev.ramondantas.habitus.ui.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.ramondantas.habitus.data.repository.HabitRepository
import dev.ramondantas.habitus.data.repository.JournalRepository
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.JournalEntryType
import dev.ramondantas.habitus.domain.model.JournalNote
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class JournalViewModel(
    private val journalRepository: JournalRepository,
    private val habitRepository: HabitRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedLabel = MutableStateFlow<String?>(null)
    val selectedLabel: StateFlow<String?> = _selectedLabel.asStateFlow()

    private val _selectedType = MutableStateFlow<JournalEntryType?>(null)
    val selectedType: StateFlow<JournalEntryType?> = _selectedType.asStateFlow()

    val notes: StateFlow<List<JournalNote>> = combine(
        _searchQuery,
        _selectedLabel,
        _selectedType
    ) { query, label, type ->
        Triple(query, label, type)
    }.flatMapLatest { (query, label, type) ->
        journalRepository.observeFilteredNotes(
            query = query,
            label = label,
            entryType = type
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val availableLabels: StateFlow<List<String>> = journalRepository
        .observeFilteredNotes()
        .map { allNotes ->
            allNotes.flatMap { it.labels }
                .distinct()
                .sorted()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val habits: StateFlow<List<Habit>> = habitRepository
        .observeDayProgress()
        .map { progressList -> progressList.map { it.habit } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectLabel(label: String?) {
        _selectedLabel.value = if (_selectedLabel.value == label) null else label
    }

    fun selectType(type: JournalEntryType?) {
        _selectedType.value = if (_selectedType.value == type) null else type
    }

    fun saveNote(note: JournalNote, logToLinkedHabit: Boolean = true) {
        if (note.title.isBlank() && note.body.isBlank()) return
        viewModelScope.launch {
            journalRepository.saveNote(note = note, logToLinkedHabit = logToLinkedHabit)
        }
    }

    fun toggleChecklistLine(note: JournalNote, lineIndex: Int) {
        val lines = note.body.lines().toMutableList()
        if (lineIndex !in lines.indices) return
        val line = lines[lineIndex]
        val updatedLine = when {
            line.startsWith("- [ ] ") -> "- [x] " + line.removePrefix("- [ ] ")
            line.startsWith("- [x] ", ignoreCase = true) -> "- [ ] " + line.drop(6)
            else -> return
        }
        lines[lineIndex] = updatedLine
        viewModelScope.launch {
            journalRepository.saveNote(
                note = note.copy(body = lines.joinToString("\n")),
                logToLinkedHabit = false
            )
        }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch {
            journalRepository.deleteNote(id)
        }
    }

    class Factory(
        private val journalRepository: JournalRepository,
        private val habitRepository: HabitRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return JournalViewModel(
                journalRepository = journalRepository,
                habitRepository = habitRepository
            ) as T
        }
    }
}
