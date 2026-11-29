# 02: Week strip, Habit goals, schedules, skip/fail & streaks

**What to build:** Interactive 7-day week strip on Today View (navigating between days), full `COUNT` **Habit** goal configuration (`HOURLY`/`DAILY`/`WEEKLY`/`MONTHLY`/`YEARLY`/`ALL`, `AT_LEAST`/`LESS_THAN`, specific weekdays or N-days-per-period, units, custom increment step), segmented progress ring button, `Skip`/`Fail` actions, and accurate streak + period progress calculation.

**Blocked by:** 01

**Status:** ready-for-agent

- [ ] Selecting any day in the 7-day week strip updates Today View **Habit** progress and allows logging a **HabitEntry** for that date
- [ ] **Habit** editor supports all duration periods, `AT_LEAST`/`LESS_THAN` goals, weekday/N-random-day schedules, units, and custom increment step
- [ ] Habit card displays segmented progress ring button (`+` / `✓`) and active streak badge
- [ ] User can mark a **Habit** as `Skipped` or `Failed` for a period without breaking/corrupting streak rules
- [ ] Unit tests verify streak calculation, `LESS_THAN` goals, weekly/monthly period rollovers, and `Skip`/`Fail` behavior
