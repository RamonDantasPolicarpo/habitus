# 10: Settings, appearance, biometric lock & local JSON export/import

**What to build:** Settings tab with theme selector (`System`/`Light`/`Dark`), `startDayOfWeek`, biometric/device-credential app lock, and manual local JSON export/import of all user data. (Personal scope: PT-BR / system locale only, no custom language-override picker.)

**Blocked by:** 01

**Status:** ready-for-agent

- [ ] Settings tab lets user switch theme (`System`, `Light`, `Dark`) and `startDayOfWeek`
- [ ] Enabling App Lock prompts biometric/device credential on app launch/resume
- [ ] User can export all **Habit**s, **HabitEntry** records, Tasks, Journal notes, and Settings to a JSON file and import/restore from it
- [ ] Unit tests verify JSON export/import round-trip serialization and schema compatibility
