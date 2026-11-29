# 12: Google Drive Sync (`appDataFolder` additive merge & tombstones)

**What to build:** Google Sign-In and Google Drive `appDataFolder` synchronization per ADR-0001: additive UUID+timestamp merge for **HabitEntry** and Journal records, timestamped last-write-wins for **Habit**, Task, and Settings fields, `deletedAt` tombstones for deletions, automatic sync on app open and local changes (debounced when online), periodic `WorkManager` sync (~6h), and manual "Sync now" trigger with status in Settings.

**Blocked by:** 04, 05, 08, 10

**Status:** ready-for-agent

- [ ] User can sign in with Google and connect/disconnect Drive sync in Settings
- [ ] Sync stores and reads data in Drive `appDataFolder` without cluttering visible Drive folders
- [ ] Merging two offline devices preserves all **HabitEntry** records, resolves **Habit**/Task edits by timestamp, and propagates `deletedAt` tombstones
- [ ] Sync triggers automatically on app open, debounced local edits (when online), ~6h periodic `WorkManager` job, and manual "Sync now"
- [ ] Unit tests verify deterministic two-device merge, LWW conflict resolution, and tombstone propagation
