# 04: Quit / Since habits with live counter & milestones

**What to build:** Support for `SINCE` (quit/abstinence) **Habit**s showing a live elapsed counter (`Xd, Xh, Xm, Xs`), milestone progress bar, `⊘` badge, and a reset action that records a **HabitEntry** reset timestamp and restarts the elapsed timer.

**Blocked by:** 02

**Status:** ready-for-agent

- [ ] User can create a `SINCE` **Habit** with an optional start date/time and milestone target
- [ ] Habit card displays live ticking elapsed time (`Xd, Xh, Xm, Xs`) and milestone progress bar
- [ ] User can reset the **Habit**, persisting a reset **HabitEntry** and restarting the counter from zero
- [ ] Unit tests verify elapsed duration and milestone progress calculations
