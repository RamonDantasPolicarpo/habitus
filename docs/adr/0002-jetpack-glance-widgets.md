# Use Jetpack Glance with Bitmap Canvas Rendering for Widgets

We chose **Jetpack Glance** (`androidx.glance:glance-appwidget`) paired with offscreen `Bitmap` rendering (`android.graphics.Canvas` / `PathMeasure`) for dense activity heatmaps and segmented progress borders, instead of building raw `RemoteViews` XML layouts.

## Considered Options

- **Jetpack Glance + `Bitmap` Canvas:** Compose-like Kotlin API for widget cards, `LazyColumn` lists, theming, and `ActionCallback`s, using `Bitmap`s sized to `LocalSize.current` for custom heatmaps and `SegmentedProgressBorder`.
- **Raw `RemoteViews` XML:** Full manual XML + `RemoteViewsService` boilerplate for lists, harder to keep Neutral Graphite theming and responsive layouts in sync with Compose.

## Consequences

- Custom heatmaps and `SegmentedProgressBorder` must be rendered into exact-pixel `Bitmap`s rather than native Glance composables, because Glance/`RemoteViews` does not expose a `Canvas` primitive.
