# 09: Calendar / Schedule time-blocking & Reminder notifications

**What to build:** Schedule/Calendar tab with an hourly week time-blocking grid displaying scheduled **Habit**s and Tasks with reminder bell badges, plus local reminder notifications featuring `Complete`, `Log Entry`, `Snooze 15 min`, and `Snooze 1 hr` quick actions that survive device reboot.

**Blocked by:** 02, 05

**Status:** resolved

- [x] Schedule tab renders an hourly week grid with `< Today >` navigation and colored time blocks for scheduled **Habit**s and Tasks
- [x] Users can configure reminder times/days on **Habit**s and Tasks
- [x] Reminder notifications fire on schedule (and reschedule after `BOOT_COMPLETED`) with working `Complete`, `Log Entry`, `Snooze 15 min`, and `Snooze 1 hr` actions
- [x] Unit tests verify reminder schedule computation and notification action handlers
