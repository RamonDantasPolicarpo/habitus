---
status: accepted
---

# Use Google Drive appDataFolder with additive merge and tombstones for sync

Habitus is offline-first and used across multiple personal devices without a custom backend. We store sync data in Google Drive's hidden `appDataFolder` using additive per-record merging (UUID + timestamp) for **HabitEntry** items, timestamped last-write-wins for **Habit** configuration fields, and `deletedAt` tombstones for deletions, rather than overwriting a single snapshot file or exposing a visible Drive folder. This keeps the user's Drive clean and prevents offline edits on different devices from clobbering each other, while still supporting manual local JSON export/import for ad-hoc backups.
