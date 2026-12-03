# Widgets

All widget code is in `Widgets.kt` (Jetpack Glance 1.1.0) and `WidgetConfigActivity.kt`.

## Kinds

| Kind | Size | Shows | Default corner button |
|---|---|---|---|
| Strip | 4×1 | Weekday and date line, Hijri date | Moon |
| Today | 2×2 | Weekday, big day number, month and year, other-calendar line, special day | Moon |
| Next event | 2×2 | Next event, time, "+n more" | Moon |
| Agenda | 4×2 | Today's header and a list of events | + (new event) |
| Month | 4×3 | Month grid with event bars | + (new event) |
| Moon phase | 2×2 | Moon drawing, Hijri day and month | none |

## Per-widget settings

Stored in SharedPreferences `widget_cfg`, keyed by the appWidgetId (`WCfg`, loaded by `WidgetCfg`):

- `label`: 0 = name and number, 1 = number only, 2 = name only.
- `greg`: show the other calendar (the Gregorian line and the small day numbers in the Month grid).
- `holidays`, `events`: what to show.
- `bg`, `accent`: `1` = system (Material You, Android 12+), `0` = the old app colors, any other value = a custom ARGB colour. Defaults are `1`.
- `opacity`: card opacity in percent.
- `action`: `-1` = the kind's default, `0` = none, `1` = new event, `2` = moon phase.

Widgets are reconfigurable (`android:widgetFeatures="reconfigurable"`). The settings screen finds the widget kind from the provider class name. Saving calls `WidgetUpdater.refreshKind`.

## Intents

- `com.hijricalendar.OPEN`: open the app.
- `NEW_EVENT`: open the new-event editor.
- `OPEN_DAY` with data `ahilla://day/<epochDay>`: open that day. Used by event rows and Month cells.

`MainActivity` is `singleTop` and handles these in `handleShared`.

## Month widget

- `SizeMode.Exact`; layout is computed from `LocalSize`.
- Grid: horizontal hairlines only, no vertical lines and no outer frame. Today is a filled circle in the accent colour. Under each number sits the other calendar's day number (when `greg` is on). Events are rounded bars with titles; if they do not fit, the last line is `+n`. When the cell is too narrow, bars become a coloured dot.
- Header: month label with year, a line with the weekday and the other-calendar date, and the corner button.
- Wide sizes (about 380dp and above) add an agenda panel next to the grid.

## Moon phase

Approximated from the Hijri day: with `d` the day and `len` the month length, `p = (d-1)/14 × 0.5` for `d ≤ 15`, else `0.5 + (d-15)/(len-15) × 0.5`. It is drawn with an Android `Canvas` bitmap and mirrored when waning. It is a visual approximation, not an astronomical calculation.

## Pitfalls (each one caused a real bug)

1. A Glance container (`Column`, `Row`) keeps about 10 children. More are silently dropped, which showed as missing weeks. Group children into nested containers.
2. Glance reuses the previous view on update. A modifier that is only applied in some cases (for example the "today" background) leaves the old value behind. Always set it, using `Color.Transparent` when off.
3. Glance sessions are reused, so state must be reloaded on update: collect `WidgetBus.version` and reload in `LaunchedEffect`. Without it, settings needed several saves to apply.
4. In a `Row`, use `fillMaxHeight()` for weighted cells, not `fillMaxSize()`.
5. `luminance()` needs `import androidx.compose.ui.graphics.luminance`.
6. Picker preview layouts are `RemoteViews`: only `FrameLayout`, `LinearLayout`, `ImageView`, `TextView` and similar. A plain `View` makes the preview fail with "can't load".
7. Midnight refresh uses `WidgetTick` (an alarm). The boot receiver reschedules it.
8. Widgets update through `WidgetUpdater.all` when events or settings change.
