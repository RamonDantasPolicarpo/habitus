package dev.ramondantas.habitus.domain

import dev.ramondantas.habitus.domain.model.ReminderSchedule
import dev.ramondantas.habitus.domain.model.ReminderScheduleCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderScheduleTest {

    private val utc: ZoneId = ZoneId.of("UTC")

    @Test
    fun `nextTriggerAtMillis returns null when schedule is disabled`() {
        val schedule = ReminderSchedule(
            targetId = "habit-1",
            isHabit = true,
            title = "Meditate",
            colorArgb = 0xFF38BDF8,
            hour = 9,
            minute = 0,
            daysOfWeek = setOf(DayOfWeek.MONDAY),
            enabled = false
        )
        val now = ZonedDateTime.of(2026, 11, 30, 8, 0, 0, 0, utc).toInstant().toEpochMilli()

        assertNull(ReminderScheduleCalculator.nextTriggerAtMillis(schedule, now, utc))
    }

    @Test
    fun `nextTriggerAtMillis returns same day when scheduled time is in the future`() {
        val monday = ZonedDateTime.of(2026, 11, 30, 8, 15, 0, 0, utc)
        val schedule = ReminderSchedule(
            targetId = "habit-1",
            isHabit = true,
            title = "Hydrate",
            colorArgb = 0xFF38BDF8,
            hour = 9,
            minute = 30,
            daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)
        )

        val expected = ZonedDateTime.of(2026, 11, 30, 9, 30, 0, 0, utc).toInstant().toEpochMilli()
        val actual = ReminderScheduleCalculator.nextTriggerAtMillis(
            schedule = schedule,
            nowMillis = monday.toInstant().toEpochMilli(),
            zoneId = utc
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `nextTriggerAtMillis advances to next matching weekday when today's time has passed`() {
        val mondayAfter = ZonedDateTime.of(2026, 11, 30, 10, 0, 0, 0, utc)
        val schedule = ReminderSchedule(
            targetId = "task-1",
            isHabit = false,
            title = "Review notes",
            colorArgb = 0xFF2DD4BF,
            hour = 9,
            minute = 30,
            daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)
        )

        val expectedWednesday = ZonedDateTime.of(2026, 12, 2, 9, 30, 0, 0, utc).toInstant().toEpochMilli()
        val actual = ReminderScheduleCalculator.nextTriggerAtMillis(
            schedule = schedule,
            nowMillis = mondayAfter.toInstant().toEpochMilli(),
            zoneId = utc
        )

        assertEquals(expectedWednesday, actual)
    }

    @Test
    fun `nextTriggerAtMillis wraps to next week when only today is scheduled and time has passed`() {
        val mondayAfter = ZonedDateTime.of(2026, 11, 30, 10, 0, 0, 0, utc)
        val schedule = ReminderSchedule(
            targetId = "habit-2",
            isHabit = true,
            title = "Weekly review",
            colorArgb = 0xFFA78BFA,
            hour = 9,
            minute = 0,
            daysOfWeek = setOf(DayOfWeek.MONDAY)
        )

        val expectedNextMonday = ZonedDateTime.of(2026, 12, 7, 9, 0, 0, 0, utc).toInstant().toEpochMilli()
        val actual = ReminderScheduleCalculator.nextTriggerAtMillis(
            schedule = schedule,
            nowMillis = mondayAfter.toInstant().toEpochMilli(),
            zoneId = utc
        )

        assertEquals(expectedNextMonday, actual)
    }

    @Test
    fun `blocksForWeek maps enabled schedules to matching weekdays sorted by time`() {
        val weekStart = LocalDate.of(2026, 11, 29) // Sunday
        val morning = ReminderSchedule(
            id = "s1",
            targetId = "h1",
            isHabit = true,
            title = "Run",
            colorArgb = 0xFF34D399,
            hour = 7,
            minute = 0,
            daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)
        )
        val early = ReminderSchedule(
            id = "s2",
            targetId = "t1",
            isHabit = false,
            title = "Stretch",
            colorArgb = 0xFF38BDF8,
            hour = 6,
            minute = 30,
            daysOfWeek = setOf(DayOfWeek.MONDAY)
        )
        val disabled = ReminderSchedule(
            id = "s3",
            targetId = "h2",
            isHabit = true,
            title = "Disabled",
            colorArgb = 0xFFFB7185,
            hour = 8,
            minute = 0,
            daysOfWeek = setOf(DayOfWeek.SUNDAY),
            enabled = false
        )

        val blocks = ReminderScheduleCalculator.blocksForWeek(
            schedules = listOf(morning, early, disabled),
            weekStart = weekStart
        )

        assertEquals(7, blocks.size)
        assertEquals(emptyList<ReminderSchedule>(), blocks[weekStart]) // Sunday (disabled excluded)
        assertEquals(listOf(early, morning), blocks[weekStart.plusDays(1)]) // Monday sorted 06:30 then 07:00
        assertEquals(listOf(morning), blocks[weekStart.plusDays(3)]) // Wednesday
    }
}
