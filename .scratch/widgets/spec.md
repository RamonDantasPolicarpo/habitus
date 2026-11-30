# Habitus Home-Screen Widgets Spec

Status: `ready-for-agent` (design finalized via `/grill-with-docs`; awaiting explicit user confirmation to implement)

## 1. Architecture & Rendering

- **Framework:** **Jetpack Glance** (`androidx.glance:glance-appwidget`) — see [ADR-0002](../../docs/adr/0002-jetpack-glance-widgets.md).
- **Custom Graphics via `Bitmap`:** Because Glance/`RemoteViews` lacks a native `Canvas`, dense activity heatmaps and the `SegmentedProgressBorder` around `+` buttons are rendered offscreen to exact-pixel `Bitmap`s (sized from `LocalSize.current` in `SizeMode.Exact` / `SizeMode.Responsive`) using `android.graphics.Canvas` and `android.graphics.PathMeasure`, then displayed via Glance `Image(...)`.
- **Visual Grid & Geometry:**
  - **Neutral Graphite palette** matching the app (Dark `#1E1E22` / Light `#FFFFFF` surfaces, habit accent color for progress/heatmap, moderate squircle corners `14–16dp` outer card and `4–6dp` inner cells/buttons — never overly round/pill-shaped).
  - **Zero wasted whitespace:** Heatmap column counts and cell sizes are calculated dynamically from the widget's pixel bounds so the grid fills 100% of its available area with crisp, legible text.
  - **Per-widget configuration:** Theme override (`Auto / Follow App`, `Dark`, `Light`, `Translucent`) and data source/habit selection.

## 2. Widget Catalog (5 Picker Presets)

1. **Hábito · Compacto (`2x1`)**
   - Displays: **Habit** name, today's progress (`3/8` or elapsed time for Quit), streak badge (`🔥 12`), and right-side `+` button with `SegmentedProgressBorder`.
2. **Hábito · Barra Heatmap (`4x1`)**
   - Displays: Full-width horizontal activity heatmap filling the background; **Habit** name + progress/streak overlaid at top-left with a subtle gradient scrim for legibility; right-side `+` button with `SegmentedProgressBorder`.
3. **Hábito · Card Heatmap (`2x2` / responsive)**
   - Displays: Compact top header (**Habit** name + `3/8 · 🔥 12` + `+` button with `SegmentedProgressBorder`) and a large activity heatmap filling the entire lower region (~8–12 weeks in `2x2`/`3x2`, ~18–22 weeks in `4x2`).
4. **Lista de Hábitos (`4x2`+)**
   - Source (configurable): **All Today's Habits**, a **CustomView**, or **Manually selected Habits**.
   - Scrollable `LazyColumn`; each full-width row shows a left accent bar in the **Habit** color, name, today's progress + streak, and a right-side square-rounded `+` button with `SegmentedProgressBorder`.
5. **Lista de Tarefas (`4x2`+)**
   - Source (configurable): **Today's + Overdue Tasks** (default) or **All Pending Tasks** (completed hidden).
   - Header shows title + `+` quick-add button (opens Habitus directly to the New Task dialog).
   - Scrollable `LazyColumn`; each row shows a square-rounded checkbox, **Task** title, and due date/time badge (overdue highlighted).

## 3. Interaction, App Lock & Refresh

- **Direct Background Logging:**
  - Tapping `+` on a Build **Habit** logs a `+step` **HabitEntry** immediately in the background (Room DB -> widget refresh -> debounced Drive sync), **bypassing App Lock**.
  - Tapping the checkbox on a **Task** marks it completed immediately in the background, **bypassing App Lock**.
  - **Quit (`SINCE`) Habits:** Tapping the card or reset (`↻`) icon opens the Habit's detail/confirmation flow inside Habitus (respecting App Lock) to prevent accidental streak loss from a single home-screen tap.
  - Tapping a card body/title opens Habitus to that **Habit** or screen (respecting App Lock).
- **Automatic Refresh Triggers:**
  - Immediate on widget action or in-app mutation (`Habit`, `HabitEntry`, `Task`, `CustomView`).
  - **Midnight (`00:00`) rollover** scheduled update so daily counters reset cleanly without opening the app.
  - **Google Drive sync completion** so changes from other devices appear on the home screen.
