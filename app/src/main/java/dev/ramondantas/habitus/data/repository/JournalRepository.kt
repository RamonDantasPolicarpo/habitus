package dev.ramondantas.habitus.data.repository

import dev.ramondantas.habitus.data.local.JournalDao
import dev.ramondantas.habitus.data.local.JournalNoteEntity
import dev.ramondantas.habitus.domain.model.JournalEntryType
import dev.ramondantas.habitus.domain.model.JournalNote
import dev.ramondantas.habitus.domain.model.WordCountCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId

class JournalRepository(
    private val journalDao: JournalDao,
    private val habitRepository: HabitRepository
) {
    fun observeFilteredNotes(
        query: String = "",
        label: String? = null,
        entryType: JournalEntryType? = null
    ): Flow<List<JournalNote>> {
        val trimmedQuery = query.trim()
        val trimmedLabel = label?.trim()?.takeIf { it.isNotEmpty() }

        return journalDao.observeActiveNotes().map { entities ->
            entities
                .asSequence()
                .filter { it.deletedAtMillis == null }
                .map { it.toDomain() }
                .filter { note -> entryType == null || note.entryType == entryType }
                .filter { note ->
                    trimmedLabel == null ||
                        note.labels.any { it.equals(trimmedLabel, ignoreCase = true) }
                }
                .filter { note ->
                    trimmedQuery.isEmpty() ||
                        note.title.contains(trimmedQuery, ignoreCase = true) ||
                        note.body.contains(trimmedQuery, ignoreCase = true) ||
                        note.labels.any { it.contains(trimmedQuery, ignoreCase = true) }
                }
                .toList()
        }
    }

    suspend fun saveNote(
        note: JournalNote,
        logToLinkedHabit: Boolean = true
    ): JournalNote {
        val now = System.currentTimeMillis()
        val cleanLabels = note.labels
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        val sanitized = note.copy(
            title = note.title.trim(),
            labels = cleanLabels,
            moodPercent = note.moodPercent?.coerceIn(0, 100),
            wordCount = WordCountCalculator.countWords(note.body),
            updatedAtMillis = now
        )
        val isNewNote = journalDao.observeActiveNotes().first().none { it.id == sanitized.id }
        journalDao.upsert(sanitized.toEntity())

        if (isNewNote && logToLinkedHabit && sanitized.linkedHabitId != null) {
            val linkedHabit = habitRepository.getHabitById(sanitized.linkedHabitId)
            if (linkedHabit != null) {
                val amount = if (
                    sanitized.entryType == JournalEntryType.MOOD &&
                    sanitized.moodPercent != null &&
                    linkedHabit.targetAmount == 100 &&
                    linkedHabit.incrementStep == 1
                ) {
                    sanitized.moodPercent
                } else {
                    linkedHabit.incrementStep.coerceAtLeast(1)
                }
                val entryDate = Instant.ofEpochMilli(sanitized.createdAtMillis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                habitRepository.logEntry(
                    habitId = sanitized.linkedHabitId,
                    date = entryDate,
                    amount = amount
                )
            }
        }

        return sanitized
    }

    suspend fun deleteNote(id: String) {
        journalDao.softDelete(id = id, deletedAtMillis = System.currentTimeMillis())
    }
}

private fun JournalNoteEntity.toDomain(): JournalNote {
    val parsedLabels = labelsCsv
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()
    val parsedType = JournalEntryType.entries.find { it.name == entryType } ?: JournalEntryType.NOTE
    return JournalNote(
        id = id,
        title = title,
        body = body,
        labels = parsedLabels,
        entryType = parsedType,
        linkedHabitId = linkedHabitId,
        moodPercent = moodPercent,
        wordCount = wordCount,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        deletedAtMillis = deletedAtMillis
    )
}

private fun JournalNote.toEntity(): JournalNoteEntity = JournalNoteEntity(
    id = id,
    title = title,
    body = body,
    labelsCsv = labels.joinToString(","),
    entryType = entryType.name,
    linkedHabitId = linkedHabitId,
    moodPercent = moodPercent,
    wordCount = wordCount,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    deletedAtMillis = deletedAtMillis
)
