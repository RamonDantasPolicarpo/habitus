# 01: Walking skeleton — App shell, theme & basic Count Habit check-in

**What to build:** A buildable Kotlin + Jetpack Compose Android app at the repository root with Habitus's refined light/dark color palette, 4-tab bottom navigation (Tracker, Journal, Schedule, Settings), local persistence, and an end-to-end flow to create a basic `COUNT` **Habit** (name, color, daily target) and tap `+1` on Today View to record a **HabitEntry** and see updated progress.

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] App compiles, launches on Android (API 28+), and renders the 4-tab bottom bar with Habitus light/dark theme
- [ ] User can create a `COUNT` **Habit** with name, color, and daily target count
- [ ] Today View displays the **Habit** card with progress bar, name pill, and `+` action button
- [ ] Tapping `+` persists a **HabitEntry** locally and survives app restart
- [ ] Unit tests cover **Habit** creation and **HabitEntry** daily progress calculation
