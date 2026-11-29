# 11: Health Connect auto-synced Habits

**What to build:** Health Connect permissions flow and automatic data synchronization for `HEALTH_CONNECT` and `WEIGHT` **Habit**s (steps, distance, workout minutes, calories burned, flights climbed, body weight) with a sync `↻` action on habit cards.

**Blocked by:** 02

**Status:** resolved

- [x] User can create `HEALTH_CONNECT` or `WEIGHT` **Habit**s and grant Health Connect permissions
- [x] Habit cards for Health Connect habits display a sync `↻` action and update **HabitEntry** values from Health Connect
- [x] App degrades gracefully when Health Connect is unavailable or permissions are denied
- [x] Unit tests verify Health Connect metric aggregation into **HabitEntry** values
