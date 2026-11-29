# Session Context

Persistent handoff between sessions. Keep this file updated after major milestones or decisions.

## Current State

- **Phase:** Initial repository and agent configuration complete. Ready to start cleanroom reverse engineering of `hellohabit.apk` via Craft Anything when requested.
- **Implementation status:** Not started (awaiting explicit user confirmation before any code implementation).

## Decisions Made

- **Repository:** Git initialized on `main` (`ab08183`).
- **Issue Tracker:** Local markdown under `.scratch/<feature>/` (`docs/agents/issue-tracker.md`).
- **Triage Labels:** Default roles (`needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`) in `docs/agents/triage-labels.md`.
- **Domain Docs:** Single-context layout (`GLOSSARY.md` + `docs/adr/` at root) in `docs/agents/domain.md`.
- **Instructions:** `AGENTS.md` is the source of truth; `CLAUDE.md` references `AGENTS.md`.
- **Craft Anything:** Verified up to date by the user.

## Open Decisions

- **Widgets:** Jetpack Glance vs `RemoteViews` (evaluate flexibility vs simplicity before implementation).
- **Google Drive Sync:** Exact format/sync strategy (e.g., AppData folder vs user-visible Drive file, conflict resolution).
- **App Architecture:** Package/module structure, local DB (Room/SQLite), and scheduling/notifications design.

## Available Assets & Tools

- `hellohabit.apk` in repo root.
- ADB tools and Android Studio installed locally.
- Craft Anything MCP server configured and ready (Cleanroom mode).
