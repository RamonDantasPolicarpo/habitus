# Session Context

Persistent handoff between sessions. Keep this file updated after major milestones or decisions.

## Current State

- **Phase:** `v0.2.0` ready (6 Jetpack Glance home-screen widgets + timer/journal/reminder logging fixes + 16-color palette). Private GitHub remote created (`RamonDantasPolicarpo/habitus`), release keystore (`habitus-release.jks`) generated locally, Google Drive API OAuth Android client configured, and GitHub Actions Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) configured.
- **Implementation status:**
  - Tickets `01`–`13` complete (`988f149`).
  - `7bf7b20`..`2b400ca`: PT-BR/EN localization, redesigned `HabitDetailScreen`, neutral graphite theme, custom `HabitusIcons` (*Tiny Bold*), `PathMeasure` `SegmentedProgressBorder`, and ripple `.clip` audit.
  - `ad1c386`..`915c452`: UI proportion fixes, entry time edit (`HH:mm`), language dropdown, GitHub About link, `hapticEnabled` setting, lightweight animations, delete confirmations, and `v0.1.0-mvp`.
  - `477dccd`..`074b628`: Full-app audit fixes (`BackHandler`, `weekStart`, App Lock fallback, `entries` backup/restore, `00:00–23:59` schedule, default custom view, `Vibrator`), white emerald logo, `QuitHabitDetailScreen`, Timer laps/custom/chime + active pill, Task date/time pickers, and Drive tombstones + debounced auto-sync.
  - `9ec856c`..`0dedba3`: Fixed repeating tasks in "Todas as tarefas" (`observeAllTasksWithCompletions`) and replaced `OnConflictStrategy.REPLACE` with `@Upsert` in Room DAOs to prevent `ON DELETE CASCADE` from wiping `task_completions` and `habit_entries`.
  - `50be5a5`..`3f60f92`: Tracked `gradle-wrapper.jar`, marked `gradlew` executable, and fixed `KEYSTORE_BASE64` validation in `.github/workflows/release.yml`.
- **Verification:** `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon` passing locally (`0dedba3`).

## Decisions Made

- **UI Direction:** Inspired by Hello Habit's simple layout, **not** an identical visual clone — improve color palette and visual polish.

- **Repository & Project Layout:** Git initialized on `main`; Kotlin/Gradle Android project will live directly at the repo root (`settings.gradle.kts`, `app/`, `docs/`, `.scratch/`).
- **Issue Tracker & Docs:** Local markdown under `.scratch/<feature>/` (`docs/agents/issue-tracker.md`); default triage labels (`docs/agents/triage-labels.md`); single-context domain docs (`GLOSSARY.md` + `docs/adr/`).
- **Instructions:** `AGENTS.md` is the source of truth; `CLAUDE.md` references `AGENTS.md`.
- **Reverse Engineering Workflow:** Thematic cleanroom sessions on `hellohabit.apk` using Craft Anything:
  1. Overview, navigation, and Habit/HabitEntry model
  2. GitHub-style activity heatmap, calendar, and metrics
  3. Timers, goals, notes, and reminders
  4. Settings, export/backup, and remaining features
  Consolidated into `.scratch/re-hellohabit/spec.md` before creating the Android project.
- **Google Drive Sync (ADR-0001):** Hidden `appDataFolder`, automatic sync on app open and local changes (debounced when online) + periodic `WorkManager` (~6h) + manual "Sync now" trigger; additive UUID+timestamp merge for `HabitEntry`, LWW for `Habit` fields, and `deletedAt` tombstones for deletions.
- **Release Automation:** GitHub Actions workflow triggered by `v*` tags and `workflow_dispatch` to build, sign (via GitHub Secrets keystore), and publish a GitHub Release with the `.apk` attached.
- **Scope Boundary:** MVP = full Hello Habit feature parity (no paywall) + offline-first + Google Drive sync. Post-MVP = Home-screen widgets (e.g., configurable per-habit activity heatmap) and new custom features.
- **Android `applicationId`:** `dev.ramondantas.habitus`.
- **Localization Scope:** Personal use — PT-BR primary (max PT-BR + EN), no complex in-app language-override machinery needed.
- **Craft Anything:** Verified up to date by the user.

- **Visual Identity & UI Direction (Defined via `/grill-me`):**
  - **Palette:** Neutral graphite (Dark `#141416` bg / `#1E1E22` surface / `#26262B` surfaceVariant; Light `#F7F7F8` bg / `#FFFFFF` surface / `#ECECEF` surfaceVariant) with monochrome accent (white on dark, graphite on light) and explicit `surfaceContainer*` tokens so dialogs/navigation bars never inherit Material 3 pinkish/purple defaults.
  - **Icons:** Custom cleanroom Compose `ImageVector` icon set (`HabitusIcons`) inspired by Icons8 *Tiny Bold* (thick ~2.2dp stroke, rounded caps and joins) for consistent navigation, header, and action icons.
  - **Surfaces & Shapes:** Continuous surface (header and bottom bar integrated into background without heavy dividers), tonal card elevation instead of heavy borders, medium corners (`14–16dp` cards, `12dp` buttons) with generous padding.
  - **Tracker Header:** Individual tonal squircle buttons (`38dp`, `12dp` radius, `surfaceVariant`) for View Menu, Reports, and Timer.
  - **Progress Ring:** Reusable `PathMeasure`-based segmented rounded-square border (`N = target / step`, capped at 12 visual segments for large targets) shared between the habit card `+` button and `HabitDetailScreen` central counter.

- **MVP Refinement Package (`v0.1.0-mvp`, defined via `/grill-me`):**
  - **App Icon & Splash:** Use updated `Logo Habitus.svg` (`#131313` background + emerald `#10B981` H + 2x2 grid) scaled cleanly for adaptive icon safe zone and splash screen.
  - **Optional Haptics:** Subtle haptic feedback only when logging a habit entry, toggleable in Settings (`hapticEnabled`, default `true`).
  - **Lightweight Animations:** Short `Crossfade` between tabs/detail screen, `animateFloatAsState` on card fill & segmented progress, subtle scale pulse on `🔥` streak badge when streak increases, and `animateItem()` on History list deletion.
  - **Destructive Confirmations:** Confirmation dialog for "Delete habit" and "Delete task"; direct deletion for individual History entries.
  - **Release Prep:** `versionName = "0.1.0-mvp"` and request `POST_NOTIFICATIONS` (Android 13+) only when creating/enabling a reminder in Schedule.

- **Audit & UX Closure Plan (Defined via `/grill-me`, ready for implementation):**
  1. **Quit (`SINCE`) Detail Screen:** Dedicated detail view with live elapsed counter, milestone progress, reset history list, `...` menu (Edit/Delete), and confirmation dialog on card `↻` reset.
  2. **Timer Enhancements:** Custom countdown duration (min/sec), Stopwatch Lap/Split button & list, real completion chime/notification (`chime_1.wav`/ToneGenerator + local notification), and compact active-timer pill at top of `TrackerScreen` when running in background.
  3. **Tasks Date & Time Pickers:** Native `DatePickerDialog` on custom due date chip + optional `TimePickerDialog` for `dueTimeMinutes` in `TaskEditorDialog`.
  4. **Destructive Confirmations & Modal Consistency:** Confirmation dialogs when deleting Journal Notes, Schedule Reminders, and Custom Views; standardize `Delete` button placement on the left next to `Cancel`.
  5. **Drive Sync Tombstones:** Include soft-deleted tombstones in `DriveSyncManager.readLocalPayload()` and trigger `triggerDebouncedSync()` on local mutations (Health Connect UI/manual sync and Journal consolidated summary remain in post-Drive backlog).

  - **Widgets (Implemented & Verified):** Jetpack Glance + `Bitmap` Canvas rendering (`android.graphics.PathMeasure`) for pixel-exact heatmaps and `SegmentedProgressBorder`. 6 picker presets: `Hábito · Compacto (2x1)`, `Hábito · Barra Heatmap (4x1)` (Opção A), `Hábito · Card Heatmap (2x2+)`, `Lista de Hábitos (4x2+)`, `Lista de Tarefas (4x2+)`, and `Próximo Hábito · Focus (2x1)`. Borderless Neutral Graphite cards with ~8% goal-met tint, `WidgetConfigActivity` (`Auto / Dark / Light / Translucent`), direct background logging bypassing App Lock (Quit opens app confirmation), midnight rollover `WorkManager`, and post-Drive-sync refresh. Spec at `.scratch/widgets/spec.md`.
  - **Voice / Assistant Integration:** Evaluated and discarded (`wontfix` — too much overhead/device lag for personal use).

## Open Decisions

- **Future Features / Backlog:**
  - **Modals & Dialogs UI/UX Polish:** Review and improve layout, spacing, and ergonomics of app modals/dialogs.
  - **Triple Heatmap Bar Widget (`4x1` — 3 hábitos lado a lado):** Excalidraw concept from user: 3 habits side-by-side in a single `4x1` bar (Name + `X/Y` + 3x5 rounded-square heatmap each, separated by subtle dividers, tap to log/open).
  - **Custom Icons for Tasks (`TaskItem`):** Allow selecting a custom icon per task (matching Habits' customizability).
  - **Journal Consolidated Activity Summary:** Design a summarized daily/habit progress view in Journal (avoiding noisy per-tap entry clutter).
  - **Google Calendar Sync:** Evaluate syncing scheduled habits/tasks with Google Calendar.
  - **Health Connect Manual Sync Button:** Add manual "Sync Health Connect now" trigger in Settings (and/or Health Connect status panel).
  - **README Screenshots:** Add 2–3 real device screenshots once final UI tweaks settle.

## Available Assets & Tools

- `hellohabit.apk` in repo root.
- ADB tools and Android Studio installed locally.
- Craft Anything MCP server configured and ready (Cleanroom mode).
