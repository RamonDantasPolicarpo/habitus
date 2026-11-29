package dev.ramondantas.habitus.domain

import dev.ramondantas.habitus.data.backup.HabitusBackupPayload
import dev.ramondantas.habitus.domain.model.AppSettings
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitEntry
import dev.ramondantas.habitus.domain.model.JournalNote
import dev.ramondantas.habitus.domain.model.TaskItem

/**
 * Pure deterministic merge engine for Habitus multi-device sync (ADR-0001).
 *
 * Combines local and remote [HabitusBackupPayload] snapshots using:
 * - Timestamped last-write-wins (LWW) with `deletedAtMillis` tombstone preservation for
 *   [Habit], [TaskItem], [JournalNote], and [AppSettings].
 * - Additive UUID merge for [HabitEntry] records, keeping all unique entries and resolving
 *   same-UUID collisions by latest `deletedAtMillis ?: timestampMillis`.
 */
object SyncMergeEngine {

    fun merge(
        local: HabitusBackupPayload,
        remote: HabitusBackupPayload
    ): HabitusBackupPayload {
        val mergedHabits = mergeLwwById(
            local = local.habits,
            remote = remote.habits,
            idOf = Habit::id,
            timestampOf = { maxOf(it.updatedAtMillis, it.deletedAtMillis ?: Long.MIN_VALUE) },
            isDeleted = { it.deletedAtMillis != null },
            sortKeyOf = Habit::createdAtMillis
        )

        val mergedEntries = mergeLwwById(
            local = local.entries,
            remote = remote.entries,
            idOf = HabitEntry::id,
            timestampOf = { it.deletedAtMillis ?: it.timestampMillis },
            isDeleted = { it.deletedAtMillis != null },
            sortKeyOf = HabitEntry::timestampMillis
        )

        val mergedTasks = mergeLwwById(
            local = local.tasks,
            remote = remote.tasks,
            idOf = TaskItem::id,
            timestampOf = { maxOf(it.updatedAtMillis, it.deletedAtMillis ?: Long.MIN_VALUE) },
            isDeleted = { it.deletedAtMillis != null },
            sortKeyOf = TaskItem::createdAtMillis
        )

        val mergedNotes = mergeLwwById(
            local = local.notes,
            remote = remote.notes,
            idOf = JournalNote::id,
            timestampOf = { maxOf(it.updatedAtMillis, it.deletedAtMillis ?: Long.MIN_VALUE) },
            isDeleted = { it.deletedAtMillis != null },
            sortKeyOf = JournalNote::createdAtMillis
        )

        val mergedSettings = mergeSettings(local.settings, remote.settings)

        return HabitusBackupPayload(
            habits = mergedHabits,
            entries = mergedEntries,
            tasks = mergedTasks,
            notes = mergedNotes,
            settings = mergedSettings,
            exportedAtMillis = maxOf(local.exportedAtMillis, remote.exportedAtMillis),
            schemaVersion = maxOf(local.schemaVersion, remote.schemaVersion)
        )
    }

    private fun mergeSettings(local: AppSettings, remote: AppSettings): AppSettings =
        if (remote.updatedAtMillis > local.updatedAtMillis) remote else local

    private fun <T> mergeLwwById(
        local: List<T>,
        remote: List<T>,
        idOf: (T) -> String,
        timestampOf: (T) -> Long,
        isDeleted: (T) -> Boolean,
        sortKeyOf: (T) -> Long
    ): List<T> {
        val byId = LinkedHashMap<String, T>(local.size + remote.size)

        fun putWinner(candidate: T) {
            val id = idOf(candidate)
            val existing = byId[id]
            if (existing == null) {
                byId[id] = candidate
                return
            }
            val candidateTs = timestampOf(candidate)
            val existingTs = timestampOf(existing)
            val candidateWins = when {
                candidateTs > existingTs -> true
                candidateTs < existingTs -> false
                isDeleted(candidate) && !isDeleted(existing) -> true
                else -> false
            }
            if (candidateWins) {
                byId[id] = candidate
            }
        }

        local.forEach(::putWinner)
        remote.forEach(::putWinner)

        return byId.values.sortedWith(
            compareBy<T> { sortKeyOf(it) }.thenBy { idOf(it) }
        )
    }
}
