# Widgets

All widget code is in `Widgets.kt` (Jetpack Glance 1.1.0) and `WidgetConfigActivity.kt`.

## Kinds

| Kind | Sizes (design: WidgetsAll) | Shows | Default corner button |
|---|---|---|---|
| Strip | 4×1, 2×1 | Moon, other-calendar line, the date large; on 4×1, beside it, what `side` asks for | Moon |
| Today | 2×2, 4×2 | Big Amiri day number, month and year, other-calendar line; 4×2 adds the season chip | Moon |
| Next event | 2×2, 4×2 | Today's date (both calendars), a line, then the event with its colour bar: when, title, time and place; nothing coming: «لا أحداث قادمة» and the next occasion; 4×2 lists the next three under the date | none |
| Agenda | 4×3, 4×4 | «الأجندة» header with a round +, today in full in both calendars, days with events and tinted occasion boxes; room left at the bottom shows the next occasion | + (new event) |
| Month | 4×3, 4×4, 6×4, full height | See below | + (new event) |
| Moon phase | 1×1, 2×1, 2×2 | Moon drawing; 2×2: the nights' name over it («ليالي البِيض»), the Hijri date with its year, the other calendar, and the days to the full moon or the next month | none |
| Season | 2×1, 4×1, 2×2, 4×2 | Night sky: season, progress, star of the day | none |

Every widget uses `SizeMode.Exact` and picks its layout from `LocalSize`. The card is the design's glass card:
radius 22 for one row, 28 otherwise, 36 for the full-height month. Titles and big numbers are drawn as bitmaps
(`BmpText`, `textImg`) so they can use Amiri and IBM Plex Sans Arabic; a title that is too wide is drawn smaller,
never cut short. Month titles carry the month number unless the app's «رقم الشهر» is off or the widget label is
"name only".

Widget text is sized in dp: `txt()` divides by the system font scale, because every layout is worked out in dp
from the space the widget gets, and a large system font made text taller than its row and cut it (weekday names,
band labels, the second calendar's numbers, range cards). Weekday headers use `weekNames()`: full names when they
fit the column, short names otherwise, single letters «ح ن ث ر خ ج س» last.

## Per-widget settings

Stored in SharedPreferences `widget_cfg`, keyed by the appWidgetId (`WCfg`, loaded by `WidgetCfg`):

- `label`: 0 = name and number, 1 = number only, 2 = name only.
- `greg`, `holidays`: kept in storage but no longer shown. What a widget shows follows the app's settings: holidays, school, occasions and Ramadan (layers), the other calendar (`showSecondary`, `titleSub`), the season chip (`starsSeason`), the star chip (`starsNawh`), season-start boxes (`starsCard`). The widget's own settings are about looks: month label, my events, corner button, colours, opacity.
- `events`: the user's own events.
- `bg`, `accent`: `0` = the app's colours (the design tokens), `1` = system (Material You, Android 12+), any other value = a custom ARGB colour. Defaults are `0`. Widgets saved earlier with `1` keep Material You until changed in their settings.
- `opacity`: card opacity in percent.
- `action`: `-1` = the kind's default, `0` = none, `1` = new event, `2` = moon phase.
- `side` (date strip only): what shows beside the date. `0` = auto (default): the next event of today that has not ended, else the next occasion; `1` = the season and its day; `2` = a countdown to the next occasion; `3` = nothing. With something beside it the date takes at most two thirds of the width (a long month name is drawn a little smaller), so the strip looks the same every month; it is left out when less than 64 dp remain. Next event 2×2 gives a long title a second line when the widget is tall enough.

Widgets are reconfigurable (`android:widgetFeatures="reconfigurable"`). The settings screen finds the widget kind from the provider class name. Saving calls `WidgetUpdater.refreshKind`.

## Intents

- `com.hijricalendar.OPEN`: open the app.
- `NEW_EVENT`: open the new-event editor.
- `OPEN_DAY` with data `ahilla://day/<epochDay>`: open the app's month with that day selected (not the day view; the day card's timeline button opens that). Used by event rows and Month cells.

`MainActivity` is `singleTop` and handles these in `handleShared`.

## Month widget

- 4×3: Amiri title with the month number and a round +, weekday letters, the grid; today is a filled pill, days with events get a dot, and holidays, school terms and Ramadan a short coloured line under the day.
- 4×4: the same, larger, with the season and star chips under the grid.
- 6×4 and wider (400dp and up): the grid on one side, today's date, events and the season chip on the other.
- Full height (inner height 360dp and up, design: MonthWidget). Launchers report less height than they draw, so this starts low. The grid keeps the design's 64dp cells when it can; the general-event cards and today's list only show when there is room, otherwise the cells grow. Below 62dp the cells use a tighter number circle and pill: title and other-calendar subtitle, a round + of 48dp (no "today" button: the widget always shows this month), season and star chips, full weekday names, the app's cells (number, second-calendar number, up to three dots, or the first event's title as a pill), bands of holidays and school terms across each row (labelled when a run is two days or more), cards for the month's general events, and today's events (or the next day's) at the bottom. On wide widgets (unfolded foldables, tablets) the grid's text, number circle, dots, pills and bands grow with the cell, up to 1.5× at a cell of 84 dp and more, as far as the height allows; a band broken by the user's events keeps its label even when one day long.

## Moon phase

The name over the moon is the Arabs' name for the three nights it falls in (al-Jawaliqi, «تكملة إصلاح ما تغلط
فيه العامة»): الغُرَر ١–٣، النُّفَل ٤–٦، التُّسَع ٧–٩، العُشَر ١٠–١٢، البِيض ١٣–١٥، الدُّرَع ١٦–١٨، الظُّلَم ١٩–٢١،
الحَنادِس ٢٢–٢٤، الدَّآدِئ ٢٥–٢٧، المِحاق ٢٨ to the end (`nightsName`). The last line counts to the full moon
(the 14th) up to the 13th, «البدر غدًا» on the 13th, and from the 14th to the first of the next month
(`moonCountdown`).


Approximated from the Hijri day: the age at midday is about `d + 0.8` days, so `p = (d + 0.8) / 29.53`. It is drawn with an Android `Canvas` bitmap (`moonBitmap`), mirrored when waning and tilted 40°. The lit side is pale blue-grey with craters; the dark side is a plain disc in `#2F4F4F`, or the card darkened when the card itself is a mid tone (`moonShade`). Crescents keep at least a tenth of the radius, so the first and last days still show and still grow day by day. The picker preview `wp_moon.xml` draws the same moon on the 5th. It is a visual approximation, not an astronomical calculation.

## Pitfalls (each one caused a real bug)

1. A Glance container (`Column`, `Row`) keeps about 10 children. More are silently dropped, which showed as missing weeks. Group children into nested containers.
2. Glance reuses the previous view on update. A modifier that is only applied in some cases (for example the "today" background) leaves the old value behind. Always set it, using `Color.Transparent` when off.
3. Glance sessions are reused, so state must be reloaded on update: collect `WidgetBus.version` and reload in `LaunchedEffect`. Without it, settings needed several saves to apply.
4. In a `Row`, use `fillMaxHeight()` for weighted cells, not `fillMaxSize()`.
5. `luminance()` needs `import androidx.compose.ui.graphics.luminance`.
6. Picker preview layouts are `RemoteViews`: only `FrameLayout`, `LinearLayout`, `ImageView`, `TextView` and similar. A plain `View` makes the preview fail with "can't load".
7. Refresh uses `WidgetTick` (an alarm): when one of today's timed events starts or ends, at most every 30 minutes while events remain today, and after midnight. `WidgetUpdater.all` reschedules it; so does the boot receiver.
9. Lists show what is left: a timed event of today disappears once it has ended (`ended`), and "next" means the nearest event that has not ended. Grid cells still show the whole day.
8. Widgets update through `WidgetUpdater.all` when events or settings change.
