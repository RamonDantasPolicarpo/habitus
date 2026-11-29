# 03: GitHub-style activity heatmap & Habit Reports

**What to build:** Habit Reports screen accessible from the Today View top bar with `Week | Month | Year` timeframe toggle, `< Today >` period navigation, per-**Habit** completion percentage, and a 7-row GitHub-style rounded-square heatmap grid ordered by `startDayOfWeek` with color intensity levels driven by **HabitEntry** goal progress.

**Blocked by:** 02

**Status:** ready-for-agent

- [ ] Tapping the Reports icon opens Habit Reports with `Week`, `Month`, and `Year` views
- [ ] `<`, `Today`, and `>` controls navigate periods and recalculate completion percentages
- [ ] Each **Habit** card renders a 7-row rounded-square heatmap grid in the habit's color with intensity levels matching daily/period completion
- [ ] Skipped/failed/empty states are visually distinct in the heatmap grid
- [ ] Unit tests verify grid date alignment for different `startDayOfWeek` settings and intensity level mapping
