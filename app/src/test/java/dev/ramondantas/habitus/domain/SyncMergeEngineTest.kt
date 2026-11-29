package dev.ramondantas.habitus.domain

import dev.ramondantas.habitus.data.backup.HabitusBackupPayload
import dev.ramondantas.habitus.domain.model.AppSettings
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitEntry
import dev.ramondantas.habitus.domain.model.JournalNote
import dev.ramondantas.habitus.domain.model.TaskItem
import dev.ramondantas.habitus.domain.model.ThemePreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek

class SyncMergeEngineTest {

    @Test
    fun `two-device offline additive merge preserves all unique HabitEntry records`() {
        val sharedHabit = Habit(
            id = "habit-1",
            name = "Read",
            colorArgb = 0xFF38BDF8L,
            createdAtMillis = 1_000L,
            updatedAtMillis = 1_000L
        )
        val entryDeviceA1 = HabitEntry(
            id = "entry-a1",
            habitId = "habit-1",
            epochDay = 20_000L,
            amount = 10,
            timestampMillis = 2_000L
        )
        val entryDeviceB1 = HabitEntry(
            id = "entry-b1",
            habitId = "habit-1",
            epochDay = 20_000L,
            amount = 15,
            timestampMillis = 2_500L
        )
        val entryDeviceB2 = HabitEntry(
            id = "entry-b2",
            habitId = "habit-1",
            epochDay = 20_001L,
            amount = 20,
            timestampMillis = 3_000L
        )

        val local = HabitusBackupPayload(
            habits = listOf(sharedHabit),
            entries = listOf(entryDeviceA1),
            settings = AppSettings(updatedAtMillis = 1_000L),
            exportedAtMillis = 2_000L
        )
        val remote = HabitusBackupPayload(
            habits = listOf(sharedHabit),
            entries = listOf(entryDeviceB1, entryDeviceB2),
            settings = AppSettings(updatedAtMillis = 1_000L),
            exportedAtMillis = 3_000L
        )

        val merged = SyncMergeEngine.merge(local, remote)

        assertEquals(listOf("entry-a1", "entry-b1", "entry-b2"), merged.entries.map { it.id })
        assertEquals(45, merged.entries.sumOf { it.amount })
    }

    @Test
    fun `same HabitEntry UUID keeps latest deletedAtMillis or timestampMillis`() {
        val olderEntry = HabitEntry(
            id = "entry-shared",
            habitId = "habit-1",
            epochDay = 20_000L,
            amount = 1,
            timestampMillis = 1_000L,
            deletedAtMillis = null
        )
        val deletedLaterEntry = olderEntry.copy(
            deletedAtMillis = 5_000L
        )

        val local = HabitusBackupPayload(entries = listOf(olderEntry), exportedAtMillis = 1_000L)
        val remote = HabitusBackupPayload(entries = listOf(deletedLaterEntry), exportedAtMillis = 5_000L)

        val merged = SyncMergeEngine.merge(local, remote)

        assertEquals(1, merged.entries.size)
        assertEquals(5_000L, merged.entries.single().deletedAtMillis)
    }

    @Test
    fun `LWW conflict resolution picks newest updatedAtMillis for Habit, TaskItem, JournalNote, and AppSettings`() {
        val localHabit = Habit(
            id = "habit-1",
            name = "Old Name",
            colorArgb = 0xFF000001L,
            targetAmount = 5,
            createdAtMillis = 1_000L,
            updatedAtMillis = 2_000L
        )
        val remoteHabit = localHabit.copy(
            name = "New Remote Name",
            targetAmount = 10,
            updatedAtMillis = 4_000L
        )

        val localTask = TaskItem(
            id = "task-1",
            title = "Local Newer Task",
            colorArgb = 0xFF000002L,
            isCompleted = true,
            completedAtMillis = 6_000L,
            createdAtMillis = 1_000L,
            updatedAtMillis = 6_000L
        )
        val remoteTask = localTask.copy(
            title = "Remote Older Task",
            isCompleted = false,
            completedAtMillis = null,
            updatedAtMillis = 3_000L
        )

        val localNote = JournalNote(
            id = "note-1",
            title = "Draft",
            body = "Old body",
            createdAtMillis = 1_000L,
            updatedAtMillis = 2_000L
        )
        val remoteNote = localNote.copy(
            title = "Edited",
            body = "Updated remote body",
            updatedAtMillis = 5_000L
        )

        val localSettings = AppSettings(
            theme = ThemePreference.LIGHT,
            startDayOfWeek = DayOfWeek.MONDAY,
            appLockEnabled = false,
            updatedAtMillis = 3_000L
        )
        val remoteSettings = AppSettings(
            theme = ThemePreference.DARK,
            startDayOfWeek = DayOfWeek.SUNDAY,
            appLockEnabled = true,
            updatedAtMillis = 7_000L
        )

        val local = HabitusBackupPayload(
            habits = listOf(localHabit),
            tasks = listOf(localTask),
            notes = listOf(localNote),
            settings = localSettings,
            exportedAtMillis = 6_000L
        )
        val remote = HabitusBackupPayload(
            habits = listOf(remoteHabit),
            tasks = listOf(remoteTask),
            notes = listOf(remoteNote),
            settings = remoteSettings,
            exportedAtMillis = 7_000L
        )

        val merged = SyncMergeEngine.merge(local, remote)

        assertEquals("New Remote Name", merged.habits.single().name)
        assertEquals(10, merged.habits.single().targetAmount)
        assertEquals("Local Newer Task", merged.tasks.single().title)
        assertEquals(true, merged.tasks.single().isCompleted)
        assertEquals("Updated remote body", merged.notes.single().body)
        assertEquals(ThemePreference.DARK, merged.settings.theme)
        assertEquals(true, merged.settings.appLockEnabled)
    }

    @Test
    fun `deletedAtMillis tombstones propagate across devices and beat older edits`() {
        val localHabitEdited = Habit(
            id = "habit-del",
            name = "Edited Earlier",
            colorArgb = 0xFF111111L,
            createdAtMillis = 1_000L,
            updatedAtMillis = 2_000L,
            deletedAtMillis = null
        )
        val remoteHabitDeleted = localHabitEdited.copy(
            updatedAtMillis = 5_000L,
            deletedAtMillis = 5_000L
        )

        val localTaskDeleted = TaskItem(
            id = "task-del",
            title = "Deleted Locally",
            colorArgb = 0xFF222222L,
            createdAtMillis = 1_000L,
            updatedAtMillis = 4_000L,
            deletedAtMillis = 4_000L
        )
        val remoteTaskOlder = localTaskDeleted.copy(
            title = "Still Active Remotely",
            updatedAtMillis = 2_500L,
            deletedAtMillis = null
        )

        val localNoteEdited = JournalNote(
            id = "note-keep",
            title = "Active Note",
            body = "Keep me",
            createdAtMillis = 1_000L,
            updatedAtMillis = 8_000L,
            deletedAtMillis = null
        )
        val remoteNoteOlderDelete = localNoteEdited.copy(
            updatedAtMillis = 3_000L,
            deletedAtMillis = 3_000L
        )

        val local = HabitusBackupPayload(
            habits = listOf(localHabitEdited),
            tasks = listOf(localTaskDeleted),
            notes = listOf(localNoteEdited),
            settings = AppSettings(updatedAtMillis = 1_000L),
            exportedAtMillis = 8_000L
        )
        val remote = HabitusBackupPayload(
            habits = listOf(remoteHabitDeleted),
            tasks = listOf(remoteTaskOlder),
            notes = listOf(remoteNoteOlderDelete),
            settings = AppSettings(updatedAtMillis = 1_000L),
            exportedAtMillis = 5_000L
        )

        val merged = SyncMergeEngine.merge(local, remote)

        assertNotNull(merged.habits.single().deletedAtMillis)
        assertEquals(5_000L, merged.habits.single().deletedAtMillis)
        assertNotNull(merged.tasks.single().deletedAtMillis)
        assertEquals(4_000L, merged.tasks.single().deletedAtMillis)
        assertNull(merged.notes.single().deletedAtMillis)
        assertEquals("Keep me", merged.notes.single().body)
    }

    @Test
    fun `merge is deterministic and commutative across device order`() {
        val settings = AppSettings(updatedAtMillis = 1_000L)
        val deviceA = HabitusBackupPayload(
            habits = listOf(
                Habit(id = "h1", name = "A", colorArgb = 1L, createdAtMillis = 100L, updatedAtMillis = 200L)
            ),
            entries = listOf(
                HabitEntry(id = "e1", habitId = "h1", epochDay = 1L, timestampMillis = 150L)
            ),
            settings = settings,
            exportedAtMillis = 200L
        )
        val deviceB = HabitusBackupPayload(
            habits = listOf(
                Habit(id = "h1", name = "B", colorArgb = 1L, createdAtMillis = 100L, updatedAtMillis = 300L),
                Habit(id = "h2", name = "C", colorArgb = 2L, createdAtMillis = 120L, updatedAtMillis = 350L)
            ),
            entries = listOf(
                HabitEntry(id = "e2", habitId = "h2", epochDay = 1L, timestampMillis = 250L)
            ),
            settings = settings,
            exportedAtMillis = 350L
        )

        val ab = SyncMergeEngine.merge(deviceA, deviceB)
        val ba = SyncMergeEngine.merge(deviceB, deviceA)

        assertEquals(ab, ba)
    }
}
