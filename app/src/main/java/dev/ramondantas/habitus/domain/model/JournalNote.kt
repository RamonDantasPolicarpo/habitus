package dev.ramondantas.habitus.domain.model

import java.util.UUID

enum class JournalEntryType(val label: String) {
    NOTE("Note"),
    MOOD("Mood"),
    HABIT_LOG("Habit Log")
}

object WordCountCalculator {
    private val CHECKLIST_PREFIX_REGEX = Regex("(?m)^\\s*(?:[-*]\\s*)?\\[[xX ]\\]\\s*")
    private val WHITESPACE_REGEX = Regex("\\s+")

    fun countWords(text: String): Int {
        val cleaned = CHECKLIST_PREFIX_REGEX.replace(text, " ").trim()
        if (cleaned.isEmpty()) return 0
        return cleaned
            .split(WHITESPACE_REGEX)
            .count { token -> token.any { it.isLetterOrDigit() } }
    }
}

data class JournalNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val body: String,
    val labels: Set<String> = emptySet(),
    val entryType: JournalEntryType = JournalEntryType.NOTE,
    val linkedHabitId: String? = null,
    val moodPercent: Int? = null,
    val wordCount: Int = WordCountCalculator.countWords(body),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = createdAtMillis,
    val deletedAtMillis: Long? = null
)
