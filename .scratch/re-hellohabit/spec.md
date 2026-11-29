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

#### Task (`TaskItemInfo` / `WidgetTaskInfo`)
- `taskId`, `listId`, `title`, `colorOverrideValue`, `colorOverrideDarkModeValue`
- `occurrenceId`, `isRepeating` (supports one-off and repeating tasks)
- `scheduledDateMillis`, `scheduledDateIncludesTime`, `scheduledDateLabel`
- `canComplete`, `canCompleteFromMillis`

---

## Session 2 — Home Layout, GitHub-Style Heatmap & Metrics

### UI Direction (User Preference)
- Inspired by Hello Habit's clean, low-friction layout, **not** an identical visual clone: refine and improve the color palette while keeping zero learning curve.

### 1. Home / Today Screen (`1_home_mobile.png`)
- **Top bar:** Custom view/menu selector (left), Reports shortcut (next to menu), active view title (`Today`), Timer shortcut (right).
- **Week strip:** 7-day horizontal selector (`Sun..Sat` / configurable `startDayOfWeek`), active day highlighted.
- **Collapsible sections:**
  - `To-Do List` (item count + collapse chevron): colored icon badge, title, due date/time, optional note/reminder/flag indicators, square completion checkbox.
  - `Daily Habits` (count + circular progress ring on chevron): habit card with subtle background progress fill, colored name pill, streak badge (dimmed when pending, colored when active/complete), formatted progress (`6 / 8 cups`), and right action button with segmented/dashed progress ring (`+` increment, `↻` sync, or solid `✓` complete).
- **Bottom Navigation (4 tabs):** Tracker (`✓`), Journal/Notes, Calendar/Schedule, Settings.

### 2. Habit Reports & Heatmap (`2_reports_mobile.png`, `HabitReport*`)
- **Timeframes:** `Week`, `Month`, `Year` segmented toggle + period navigator (`<`, `Today`, `>`).
- **Per-habit report card:** Colored check icon + `"<Name> - <Goal summary>"` + overall completion percentage (`%`).
- **GitHub-style heatmap grid (`HabitReportGridLayout`, `HabitReportDrawing`):**
  - 7 rows (days of week, ordered by `startDayOfWeek`) × N columns.
  - Rounded-square cells with intensity `level` (empty/muted when 0, stepped opacity/shade up to full habit color at 100% goal).
  - Supports `skipped` and `failed` (`isHidden`) states, plus `periodCount` for multi-day/weekly/monthly goals.

---

## Session 3 — Timer, Tasks, Journal/Notes, Reminders & Quit/Since

### 1. Journal / Notes (`4_notes_mobile.png`, `LogController`)
- Search bar + `All Labels` and `All Entries` filter dropdowns.
- Rich-text notes (checklists with strikethrough, bullet lists, text colors/highlights, links).
- Each entry card links to a **Habit** pill + logged metric (`5,000 steps`, `80% (Great)`, `2 hr 30 min`) + timestamp.
- Tracks word count per entry (`logWordCount`) for `HELLO_HABIT_JOURNAL` / `WORD` habits.

### 2. Calendar / Schedule & Reminders (`5_reminders_mobile.png`, `ReminderNotificationRenderer`)
- Hourly week time-blocking grid (`8 AM`..`3 PM`+) with month/period navigation (`< Today >`) and 7-day header.
- Scheduled **Habits** and **Tasks** appear as colored time blocks with a bell icon for active reminders.
- Reminder notifications expose quick actions: `Complete`, `Log Entry`, `Snooze 15 min`, `Snooze 1 hr`.

### 3. Timer (`6_timer_mobile.png`)
- **Modes:** `Stopwatch` and `Countdown`.
- **Controls:** `Completion Notification` toggle (chime sound), `Focus` habit selector (logs session duration to the selected habit), circular progress ring, `Stop` and `Pause`/`Resume` buttons, and timestamped session event log (`Start`, `Pause`, `Resume`).

### 4. Quit / Since Habits (`8_quit_mobile.png`)
- `TrackingType.SINCE`: live elapsed counter (`Xd, Xh, Xm, Xs`), milestone progress bar, `⊘` badge, and reset `↻` action (`lastResetDateMillis`, `milestoneDurationMillis`).

---

## Session 4 — Settings, Custom Views, Health Connect & Security

### 1. Views & List Customization (`SettingsController`, `TrackController`)
- **Built-in views:** `Today View`, `All Habits`, `All Tasks`, plus user-created **Custom Views** (`customViewMap`, `customViewOrder`) and configurable `defaultViewId`.
- **Per-view completion modes:** `ordered` (keep in place), `bottom` (move completed to bottom), `hidden` (hide completed).
- **Per-view custom ordering** (`viewOrderMap`) and **per-habit increment step** (`trackerIncrementAmountMap`, e.g., +1, +250, +5).
- **Color overrides:** Per-habit light color + dark-mode color override (`trackerDarkModeColorMap`).

### 2. Preferences & Security
- **Appearance:** `System`, `Light Mode`, `Dark Mode`.
- **Calendar:** Configurable `startDayOfWeek` (affects week strip, calendar grid, and heatmap rows).
- **Localization:** Optional `localeCode` override.
- **App Lock:** Biometric / Fingerprint / Device Credential support (`USE_BIOMETRIC`, `USE_FINGERPRINT`).

### 3. Health Connect (`7_health_mobile.png`)
- Auto-synced habits (`TrackingType.HEALTH_CONNECT`) for steps, hours standing, distance/walk, workout minutes, flights climbed, calories burned, and body weight.
- Cards display a sync `↻` action button instead of `+` and strike through the habit pill when the daily goal is met.

### 4. Habitus Sync & Backup (Replacing Hello Habit Cloud)
- No Firebase/RevenueCat/paywall: all features unlocked.
- Automatic sync via Google Drive `appDataFolder` (ADR-0001) + manual local JSON export/import.

## Next Phase
- Decide Android `applicationId` / package name.
- Convert `.scratch/re-hellohabit/spec.md` into implementation tickets (`/to-tickets`) and scaffold the Kotlin + Jetpack Compose project at repo root upon explicit user confirmation.
- **Session 2:** GitHub-style activity heatmap, calendar, and metrics (`HabitReportDrawing`, `HabitReportGridLayout`, `HabitReportHistory`, `HabitReportProgress`, onboarding screenshots).
- **Session 3:** Timers, tasks, journal/notes, reminders, and quit/since mechanics.
- **Session 4:** Settings, export/backup, and remaining parity details.
