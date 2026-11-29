# AGENTS.md

## Project Overview

- **Project:** Habitus — personal Android habit-tracker app inspired by Hello Habit.
- **Approach:** Cleanroom reverse engineering of `hellohabit.apk` using **Craft Anything** MCP (analyze behavior, flows, and features cleanly; never copy decompiled source code).
- **Scope:**
  1. Feature parity with the current Hello Habit app (without paywall restrictions).
  2. Data persistence and sync via **Google Drive**.
  3. Future custom features after parity is reached.
- **Tech Stack:** Kotlin + Jetpack Compose.
  - **Widgets:** Pending decision between Jetpack Glance and `RemoteViews` (evaluate flexibility before implementing).
- **Local Tooling:** ADB tools and Android Studio are installed on the machine.

## Working Rules

- **Direct & Objective:** Be direct and straightforward in responses and code. Do not pad, hedge, or over-explain. Direct is *not* summarized: maintain best practices, full quality, and clean idioms, writing concise code instead of thousands of unnecessary lines.
- **No Premature Implementation:** Never implement application code before the user explicitly confirms it should be implemented.
- **Atomic Conventional Commits:** Commit changes atomically using Conventional Commits (`feat:`, `fix:`, `docs:`, `chore:`, etc.) as work progresses. No bureaucratic multi-step commit rituals.
- **Skills Hygiene:** Do not commit unnecessary skill packages that pollute the repository; keep only essential skills.
- **Session Context:** Read `docs/session-context.md` at the start of a session and update it whenever key decisions, reverse-engineering milestones, or next steps change.

## Agent skills

### Issue tracker

Issues and specs live as local markdown files under `.scratch/<feature>/`. See `docs/agents/issue-tracker.md`.

### Triage labels

Default triage labels (`needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`). See `docs/agents/triage-labels.md`.

### Domain docs

Single-context layout (`GLOSSARY.md` and `docs/adr/` at the repo root). See `docs/agents/domain.md`.
