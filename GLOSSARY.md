# Habitus

Personal offline-first Android habit tracker inspired by Hello Habit, with multi-device synchronization via Google Drive.

## Language

**Habit**:
A recurring behavior or goal configured by the user with its own name, color, schedule, and target.
_Avoid_: Activity, task, routine

**HabitEntry**:
A single dated record representing that a **Habit** was performed or progressed on a given date.
_Avoid_: Activity log, check-in, completion, record

**Task**:
A one-off or scheduled to-do item with an optional due date and time, tracked independently from a **Habit**.
_Avoid_: Reminder, habit, event

**CustomView**:
A named, user-defined filter grouping a subset of **Habit**s for focused tracking.
_Avoid_: Folder, category, playlist
