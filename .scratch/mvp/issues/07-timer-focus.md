# 07: Timer (Stopwatch & Countdown) linked to Habit Focus

**What to build:** Timer screen accessible from the Today View top bar with `Stopwatch` and `Countdown` modes, a `Focus` **Habit** selector, circular progress ring, `Start`/`Pause`/`Resume`/`Stop` controls, timestamped session event log, optional completion chime notification, and automatic **HabitEntry** duration logging.

**Blocked by:** 02

**Status:** ready-for-agent

- [ ] User can switch between `Stopwatch` and `Countdown` modes and select a **Habit** in Focus
- [ ] Timer runs accurately across backgrounding/screen-off and plays/notifies on countdown completion when enabled
- [ ] Event log records `Start`, `Pause`, and `Resume` timestamps for the active session
- [ ] Stopping or completing a session logs the elapsed duration as a **HabitEntry** on the focused **Habit**
- [ ] Unit tests verify timer state transitions and duration-to-**HabitEntry** conversion
