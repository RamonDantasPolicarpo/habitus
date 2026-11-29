# Session Context

Persistent handoff between sessions. Keep this file updated after major milestones or decisions.

## Current State

- **Phase:** MVP complete — Tickets `01`–`13` implemented and verified (`testDebugUnitTest` + `assembleDebug`). Ready for device testing via ADB, Google Cloud OAuth setup, GitHub remote + Secrets setup for Release CI, and post-MVP planning (Widgets).
- **Implementation status:** Tickets `01`–`13` complete.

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

## Open Decisions

- **Visual Identity & UI Polish (Next: `/grill-me` before implementing):**
  - Replace bluish dark/light theme with neutral gray tones.
  - Proper segmented/ticked rounded-square progress ring (both on the habit card action button and on the `HabitDetailScreen` central counter box — replace simple `dashPathEffect` with real per-step segments).
  - Complete PT-BR localization across all remaining screens/dialogs (Tasks, Journal, Schedule, Reports, Timer, HabitEditor, ViewSwitcher, Health Connect, etc. still have English strings).
  - Audit and fix ripple clipping (`.clip(shape)` before `.clickable`) across all remaining clickable components (segmented buttons, chips, calendar cells, dialogs, bottom bar items, etc.).
  - Review overall UI consistency and polish across all screens.
- **Widgets (Post-MVP):** Jetpack Glance vs `RemoteViews` (evaluate flexibility vs simplicity after MVP).
- **GitHub Remote & Release Keystore Secrets:** Needed when configuring CI/CD.

## Available Assets & Tools

- `hellohabit.apk` in repo root.
- ADB tools and Android Studio installed locally.
- Craft Anything MCP server configured and ready (Cleanroom mode).
