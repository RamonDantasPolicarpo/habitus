package dev.ramondantas.habitus.domain

import dev.ramondantas.habitus.data.backup.HabitusBackupPayload
import dev.ramondantas.habitus.data.backup.JsonBackupSerializer
import dev.ramondantas.habitus.domain.model.AppSettings
import dev.ramondantas.habitus.domain.model.DurationPeriod
import dev.ramondantas.habitus.domain.model.GoalType
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitEntry
import dev.ramondantas.habitus.domain.model.HabitUnit
import dev.ramondantas.habitus.domain.model.JournalEntryType
import dev.ramondantas.habitus.domain.model.JournalNote
import dev.ramondantas.habitus.domain.model.RepeatSchedule
import dev.ramondantas.habitus.domain.model.TaskItem
import dev.ramondantas.habitus.domain.model.TaskRepeatType
import dev.ramondantas.habitus.domain.model.ThemePreference
import dev.ramondantas.habitus.domain.model.TrackingType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class JsonBackupSerializerTest {

    @Test
    fun `round-trip serialize and deserialize preserves all entities and settings`() {
        val habitCount = Habit(
            id = "habit-1",
            name = "Drink Water",
            colorArgb = 0xFF38BDF8L,
            trackingType = TrackingType.COUNT,
            targetAmount = 8,
            incrementStep = 1,
            durationPeriod = DurationPeriod.DAILY,
            goalType = GoalType.AT_LEAST,
            unit = HabitUnit.CUSTOM,
            customUnitLabel = "glasses",
            repeatSchedule = RepeatSchedule(
                daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                timesPerPeriod = 3
            ),
            tags = setOf("health", "morning"),
            milestoneMillis = 1_700_000_000_000L,
            lastResetAtMillis = null,
            createdAtMillis = 1_700_000_000_100L,
            updatedAtMillis = 1_700_000_000_200L,
            deletedAtMillis = null
        )

        val habitQuit = Habit(
            id = "habit-2",
            name = "No Sugar",
            colorArgb = 0xFFEF4444L,
            trackingType = TrackingType.SINCE,
            targetAmount = 30,
            incrementStep = 1,
            durationPeriod = DurationPeriod.ALL,
            goalType = GoalType.AT_LEAST,
            unit = HabitUnit.TIME,
            customUnitLabel = "",
            repeatSchedule = RepeatSchedule(),
            tags = emptySet(),
            milestoneMillis = 1_700_000_100_000L,
            lastResetAtMillis = 1_700_000_200_000L,
            createdAtMillis = 1_700_000_050_000L,
            updatedAtMillis = 1_700_000_200_000L,
            deletedAtMillis = 1_700_000_300_000L
        )

        val entry1 = HabitEntry(
            id = "entry-1",
            habitId = "habit-1",
            epochDay = 20_000L,
            amount = 5,
            isReset = false,
            timestampMillis = 1_700_000_500_000L,
            deletedAtMillis = null
        )
        val entryReset = HabitEntry(
            id = "entry-2",
            habitId = "habit-2",
            epochDay = 20_001L,
            amount = 1,
            isReset = true,
            timestampMillis = 1_700_000_600_000L,
            deletedAtMillis = 1_700_000_700_000L
        )

        val task1 = TaskItem(
            id = "task-1",
            title = "Pay rent",
            colorArgb = 0xFF22C55EL,
            dueEpochDay = 20_010L,
            dueTimeMinutes = 540,
            repeatType = TaskRepeatType.MONTHLY,
            isCompleted = true,
            completedAtMillis = 1_700_000_800_000L,
            createdAtMillis = 1_700_000_000_000L,
            updatedAtMillis = 1_700_000_800_000L,
            deletedAtMillis = null
        )

        val note1 = JournalNote(
            id = "note-1",
            title = "Evening reflection",
            body = "Felt focused today.",
            labels = setOf("gratitude", "focus"),
            entryType = JournalEntryType.MOOD,
            linkedHabitId = "habit-1",
            moodPercent = 85,
            wordCount = 3,
            createdAtMillis = 1_700_000_900_000L,
            updatedAtMillis = 1_700_000_950_000L,
            deletedAtMillis = null
        )

        val settings = AppSettings(
            theme = ThemePreference.DARK,
            startDayOfWeek = DayOfWeek.MONDAY,
            appLockEnabled = true,
            updatedAtMillis = 1_700_001_000_000L
        )

        val original = HabitusBackupPayload(
            habits = listOf(habitCount, habitQuit),
            entries = listOf(entry1, entryReset),
            tasks = listOf(task1),
            notes = listOf(note1),
            settings = settings,
            exportedAtMillis = 1_700_002_000_000L
        )

        val json = JsonBackupSerializer.serialize(original)
        val restored = JsonBackupSerializer.deserialize(json)

        assertEquals(original, restored)
    }

    @Test
    fun `round-trip empty payload preserves defaults`() {
        val original = HabitusBackupPayload(
            habits = emptyList(),
            entries = emptyList(),
            tasks = emptyList(),
            notes = emptyList(),
            settings = AppSettings(
                theme = ThemePreference.SYSTEM,
                startDayOfWeek = DayOfWeek.SUNDAY,
                appLockEnabled = false,
                updatedAtMillis = 1_700_000_000_000L
            ),
            exportedAtMillis = 1_700_000_123_000L
        )

        val restored = JsonBackupSerializer.deserialize(JsonBackupSerializer.serialize(original))

        assertTrue(restored.habits.isEmpty())
        assertTrue(restored.entries.isEmpty())
        assertTrue(restored.tasks.isEmpty())
        assertTrue(restored.notes.isEmpty())
        assertEquals(original, restored)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `deserialize rejects unsupported future schema version`() {
        val json = """
            {
              "schemaVersion": 999,
              "exportedAtMillis": 1700000000000,
              "habits": [],
              "entries": [],
              "tasks": [],
              "notes": []
            }
        """.trimIndent()

        JsonBackupSerializer.deserialize(json)
    }
}
