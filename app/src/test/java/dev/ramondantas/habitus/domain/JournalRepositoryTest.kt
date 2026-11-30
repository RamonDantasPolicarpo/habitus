package dev.ramondantas.habitus.domain

import dev.ramondantas.habitus.data.local.HabitDao
import dev.ramondantas.habitus.data.local.HabitEntity
import dev.ramondantas.habitus.data.local.HabitEntryDao
import dev.ramondantas.habitus.data.local.HabitEntryEntity
import dev.ramondantas.habitus.data.local.HabitPeriodOverrideDao
import dev.ramondantas.habitus.data.local.HabitPeriodOverrideEntity
import dev.ramondantas.habitus.data.local.JournalDao
import dev.ramondantas.habitus.data.local.JournalNoteEntity
import dev.ramondantas.habitus.data.repository.HabitRepository
import dev.ramondantas.habitus.data.repository.JournalRepository
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.JournalEntryType
import dev.ramondantas.habitus.domain.model.JournalNote
import dev.ramondantas.habitus.domain.model.WordCountCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalRepositoryTest {

    private class FakeJournalDao : JournalDao {
        private val notes = MutableStateFlow<List<JournalNoteEntity>>(emptyList())

        override fun observeActiveNotes(): Flow<List<JournalNoteEntity>> =
            notes.map { list ->
                list.filter { it.deletedAtMillis == null }
                    .sortedByDescending { it.createdAtMillis }
            }

        override fun observeAllNotesIncludingDeleted(): Flow<List<JournalNoteEntity>> = notes

        override suspend fun upsert(note: JournalNoteEntity) {
            notes.value = notes.value.filterNot { it.id == note.id } + note
        }

        override suspend fun softDelete(id: String, deletedAtMillis: Long) {
            notes.value = notes.value.map { entity ->
                if (entity.id == id) {
                    entity.copy(deletedAtMillis = deletedAtMillis, updatedAtMillis = deletedAtMillis)
                } else {
                    entity
                }
            }
        }
    }

    private class FakeHabitDao : HabitDao {
        private val habits = MutableStateFlow<List<HabitEntity>>(emptyList())

        override fun observeActiveHabits(): Flow<List<HabitEntity>> =
            habits.map { list -> list.filter { it.deletedAtMillis == null } }

        override fun observeAllHabitsIncludingDeleted(): Flow<List<HabitEntity>> = habits

        override suspend fun upsert(habit: HabitEntity) {
            habits.value = habits.value.filterNot { it.id == habit.id } + habit
        }
    }

    private class FakeHabitEntryDao : HabitEntryDao {
        private val entries = MutableStateFlow<List<HabitEntryEntity>>(emptyList())

        override fun observeAllActiveEntries(): Flow<List<HabitEntryEntity>> =
            entries.map { list -> list.filter { it.deletedAtMillis == null } }

        override fun observeAllEntriesIncludingDeleted(): Flow<List<HabitEntryEntity>> = entries

        override fun observeEntriesForHabit(habitId: String): Flow<List<HabitEntryEntity>> =
            entries.map { list ->
                list.filter { it.habitId == habitId && it.deletedAtMillis == null }
                    .sortedByDescending { it.epochDay }
            }

        override suspend fun upsert(entry: HabitEntryEntity) {
            entries.value = entries.value.filterNot { it.id == entry.id } + entry
        }

        override suspend fun softDelete(entryId: String, deletedAtMillis: Long) {
            entries.value = entries.value.map {
                if (it.id == entryId) it.copy(deletedAtMillis = deletedAtMillis) else it
            }
        }
    }

    private class FakeHabitPeriodOverrideDao : HabitPeriodOverrideDao {
        private val overrides = MutableStateFlow<List<HabitPeriodOverrideEntity>>(emptyList())

        override fun observeAll(): Flow<List<HabitPeriodOverrideEntity>> = overrides

        override suspend fun upsert(override: HabitPeriodOverrideEntity) {
            overrides.value = overrides.value.filterNot {
                it.habitId == override.habitId && it.periodKey == override.periodKey
            } + override
        }

        override suspend fun delete(habitId: String, periodKey: String) {
            overrides.value = overrides.value.filterNot {
                it.habitId == habitId && it.periodKey == periodKey
            }
        }
    }

    @Test
    fun `word count calculator handles empty, whitespace, prose, and checklist lines`() {
        assertEquals(0, WordCountCalculator.countWords(""))
        assertEquals(0, WordCountCalculator.countWords("   \n\t  "))
        assertEquals(4, WordCountCalculator.countWords("Morning reflection went well"))
        assertEquals(3, WordCountCalculator.countWords("- [ ] Buy oat milk\n- [x]"))
    }

    @Test
    fun `observeFilteredNotes filters by query, label, entryType, and excludes soft-deleted notes`() = runTest {
        val journalDao = FakeJournalDao()
        val habitRepository = HabitRepository(
            habitDao = FakeHabitDao(),
            habitEntryDao = FakeHabitEntryDao(),
            overrideDao = FakeHabitPeriodOverrideDao()
        )
        val repository = JournalRepository(journalDao, habitRepository)

        val note1 = repository.saveNote(
            JournalNote(
                title = "Morning Gratitude",
                body = "Grateful for coffee and quiet morning",
                labels = setOf("gratitude", "morning"),
                entryType = JournalEntryType.NOTE
            )
        )
        val note2 = repository.saveNote(
            JournalNote(
                title = "Afternoon Check-in",
                body = "Feeling focused after walk",
                labels = setOf("energy"),
                entryType = JournalEntryType.MOOD,
                moodPercent = 85
            )
        )

        assertEquals(2, repository.observeFilteredNotes().first().size)
        assertEquals(listOf(note1.id), repository.observeFilteredNotes(query = "coffee").first().map { it.id })
        assertEquals(listOf(note1.id), repository.observeFilteredNotes(label = "GRATITUDE").first().map { it.id })
        assertEquals(listOf(note2.id), repository.observeFilteredNotes(entryType = JournalEntryType.MOOD).first().map { it.id })

        repository.deleteNote(note1.id)
        val remaining = repository.observeFilteredNotes().first()
        assertEquals(1, remaining.size)
        assertEquals(note2.id, remaining.single().id)
    }

    @Test
    fun `saving a note linked to a habit logs incrementStep or moodPercent`() = runTest {
        val journalDao = FakeJournalDao()
        val habitDao = FakeHabitDao()
        val habitEntryDao = FakeHabitEntryDao()
        val habitRepository = HabitRepository(
            habitDao = habitDao,
            habitEntryDao = habitEntryDao,
            overrideDao = FakeHabitPeriodOverrideDao()
        )
        val journalRepository = JournalRepository(journalDao, habitRepository)

        val writingHabit = habitRepository.saveHabit(
            Habit(name = "Daily Writing", colorArgb = 0xFF38BDF8, targetAmount = 10, incrementStep = 1)
        )
        val moodHabit = habitRepository.saveHabit(
            Habit(name = "Mood Tracker", colorArgb = 0xFF34D399, targetAmount = 100, incrementStep = 1)
        )

        journalRepository.saveNote(
            JournalNote(
                title = "Journal",
                body = "One two three four five",
                entryType = JournalEntryType.HABIT_LOG,
                linkedHabitId = writingHabit.id
            )
        )
        journalRepository.saveNote(
            JournalNote(
                title = "Mood",
                body = "Calm",
                entryType = JournalEntryType.MOOD,
                linkedHabitId = moodHabit.id,
                moodPercent = 82
            )
        )

        val entries = habitEntryDao.observeAllActiveEntries().first()
        assertEquals(2, entries.size)
        assertEquals(1, entries.first { it.habitId == writingHabit.id }.amount)
        assertEquals(82, entries.first { it.habitId == moodHabit.id }.amount)
    }

    @Test
    fun `saving a note with logToLinkedHabit false does not create HabitEntry`() = runTest {
        val journalDao = FakeJournalDao()
        val habitEntryDao = FakeHabitEntryDao()
        val habitRepository = HabitRepository(
            habitDao = FakeHabitDao(),
            habitEntryDao = habitEntryDao,
            overrideDao = FakeHabitPeriodOverrideDao()
        )
        val journalRepository = JournalRepository(journalDao, habitRepository)
        val habit = habitRepository.saveHabit(Habit(name = "Reading", colorArgb = 0xFFA78BFA))

        journalRepository.saveNote(
            note = JournalNote(
                body = "Updated checklist",
                linkedHabitId = habit.id
            ),
            logToLinkedHabit = false
        )

        assertTrue(habitEntryDao.observeAllActiveEntries().first().isEmpty())
    }

    @Test
    fun `saving a 3-word note linked to a water habit logs incrementStep instead of wordCount`() = runTest {
        val journalDao = FakeJournalDao()
        val habitDao = FakeHabitDao()
        val habitEntryDao = FakeHabitEntryDao()
        val habitRepository = HabitRepository(
            habitDao = habitDao,
            habitEntryDao = habitEntryDao,
            overrideDao = FakeHabitPeriodOverrideDao()
        )
        val journalRepository = JournalRepository(journalDao, habitRepository)

        val waterHabit = habitRepository.saveHabit(
            Habit(
                name = "Água",
                colorArgb = 0xFF38BDF8,
                targetAmount = 2000,
                incrementStep = 250,
                unit = dev.ramondantas.habitus.domain.model.HabitUnit.CUSTOM,
                customUnitLabel = "ml"
            )
        )

        val saved = journalRepository.saveNote(
            JournalNote(
                title = "Água",
                body = "Tomei um copo",
                entryType = JournalEntryType.HABIT_LOG,
                linkedHabitId = waterHabit.id
            )
        )

        // Editing the same note must not log a duplicate HabitEntry
        journalRepository.saveNote(saved.copy(body = "Tomei um copo agora"))

        val entries = habitEntryDao.observeAllActiveEntries().first()
        assertEquals(1, entries.size)
        assertEquals(250, entries.single().amount)
    }
}
