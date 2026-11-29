# Hello Habit — Cleanroom Reverse Engineering Spec

Target: `com.studio.hellohabit` (v3.6.2, versionCode 581, minSdk 28, targetSdk 36).

## Session 1 — Architecture, Feature Map & Domain Model

### 1. Architecture Overview (Observed)

- **App shell:** Flutter (`libflutter.so` + `libapp.so` in `arm64-v8a` split) with native Android/Kotlin integrations:
  - **Home Widgets (Post-MVP in Habitus):** Jetpack Glance (`TrackerWidget`, `TrackerListWidget`, `TaskListWidget`, `NoteWidget` + configuration activities).
  - **Reminders:** Local notifications + FCM (`ReminderActionReceiver` with actions: `Complete`, `Log Entry`, `Snooze 15 min`, `Snooze 1 hr`).
  - **Health Connect:** Steps, weight, distance, calories burned, nutrition, exercise, floors climbed, health data history.
  - **Wear OS:** Companion bridge (`WearPhoneService`, `/hellohabit/v1/`).
  - **Notes / Journal:** Rich-text editor (`appflowy_editor` assets).

### 2. Core Feature Areas & Views

- **Views / Filters:** `Today View`, `All Habits`, `All Tasks`, custom views, and `Habit Tag` filtering.
- **Habits:** Create/track/skip/fail habits, custom colors (including dark-mode color variants), custom views & ordering.
- **Reports:** GitHub-style activity heatmap grid (`HabitReportData`, `HabitReportDay`, `HabitReportGridLayout`), streaks, period progress.
- **Tasks:** One-off and repeating tasks (`TaskItemInfo`, `All Tasks`).
- **Journal / Notes:** Dated notes / rich-text entries (`Journal`, `New Note`).
- **Timer:** Built-in timer with chime sound (`assets/sounds/chime_1.wav`).
- **Quit / Since Habits:** Track elapsed time since last reset (`TrackingType.SINCE`, `lastResetDateMillis`, `milestoneDurationMillis`).
- **Reminders:** Scheduled notifications with quick actions (`Complete`, `Log Entry`, `Snooze 15 min`, `Snooze 1 hr`).

### 3. Domain Model (Mapped to Habitus Glossary)

#### Habit (`TrackerInfo` + `CountTrackerInfo` / `WeightTrackerInfo`)
- `id`: String (UUID)
- `name`: String
- `colorValue` (and dark-mode color override)
- `type` (`TrackingType`): `COUNT`, `SINCE` (quit), `MOOD`, `WEIGHT`, `HEALTH_CONNECT`, `HELLO_HABIT_JOURNAL` *(plus `APPLE_HEALTH` on iOS)*
- **Count / Goal configuration (`CountTrackerInfo`):**
  - `durationType` (`DurationType`): `HOURLY`, `DAILY`, `WEEKLY`, `MONTHLY`, `YEARLY`, `ALL`
  - `durationInterval`: Int? (e.g., every N days/weeks)
  - `durationRepeatInfo` (`DurationRepeatInfo`): `dayOfWeekSet` (specific days) or `randomDayCount` (N times per period)
  - `unitType` (`UnitType`): `INSTANCE`, `MINUTE`, `HOUR`, `STEP`, `KILOMETER`, `MILE`, `CALORIE`, `FLIGHT`, `KILOGRAM`, `POUND`, `WORD`, `CUSTOM`
  - `goalType` (`CountGoalType`): `AT_LEAST`, `LESS_THAN`
  - `goalFrequency`: Int? (target count/amount per period)
- **Weight configuration (`WeightTrackerInfo`):** `unitType` (`kg`/`lbs`), `targetValue`, `syncFromHealth`.

#### HabitEntry & Period State (`TrackerActivityInfo` / `TrackerUpdateEntry` / `HabitReportDay`)
- Dated record (`activityDateMillis` / `updateDateMillis`), `amount` / `activeValue`, `activeCount`
- State flags: `isSkipped`, `isHidden` (Failed), `activeStreak`
- Period window: `goalPeriodStartMillis`, `goalPeriodEndMillis`, UTC offsets, `goalPeriodLabel`, `isCustomGoalPeriod`
- Quit/Since support: `lastResetDateMillis`, `milestoneDurationMillis`
- Heatmap cell (`HabitReportDay`): `dateMillis`, `state`, `level` (intensity), `hasActivity`, `periodCount`

#### Task (`TaskItemInfo`) — *to be detailed in Session 3*
- `id`, `listId`, `title`, `colorValue`, `colorDarkModeValue`, `canComplete`, `occurrence` (supporting repeating tasks).

## Next Sessions
- **Session 2:** GitHub-style activity heatmap, calendar, and metrics (`HabitReportDrawing`, `HabitReportGridLayout`, `HabitReportHistory`, `HabitReportProgress`, onboarding screenshots).
- **Session 3:** Timers, tasks, journal/notes, reminders, and quit/since mechanics.
- **Session 4:** Settings, export/backup, and remaining parity details.
