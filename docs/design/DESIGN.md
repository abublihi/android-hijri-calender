# Ahilla design system

The source of truth for how the app looks. Read this before changing any screen, widget or colour.
Screens were drawn first on a design canvas; the code must match them by eye (see PRINCIPLES.md).

## Where things are
- `tokens.json` – colours (light and dark), event colours, fonts, radii.
- `screens/*.dc.html` – every screen, light and `-D` dark (Month, Year, Agenda, Day, Stars, Season, Nawh, Settings, Editor, pickers, Onboarding, large-screen `L*` boards, widgets).
- `generators/*.py` – the scripts that produce the screens (`lib.py` holds tokens and icons, `bands.py` the general-event bands).
- `canvas.json` – board layout of the canvas.

## Colour
Warm paper light theme, green-charcoal dark theme. Accent emerald `#0E7C66` (dark `#5FD0B4`).
One colour per meaning, never reused:
- green: the app, today, Ramadan
- amber: seasons (star calendar)
- blue: stars (nawh)
- gold: occasions and official holidays
- teal: school calendar
- rose: exams
- red (`wk`): weekend day names and numbers
Event colours are the six in `tokens.json` plus the user's own choices.
Dynamic colour (Material You) stays an option in Settings; the tokens above are the default.

## Type
- Amiri for display titles and big numbers (month title, day number, widget numbers).
- IBM Plex Sans Arabic for all UI text. Both are OFL fonts, bundled in `res/font`.
- Numbers go through `s.num(...)`, text through `s.t(en, ar)`. Layouts are RTL first.

## Shape
Radii 14 / 18 / 26 / 32 / 36 dp (chips and cells, cards, sheets, nav pill, widgets). Soft shadows only on floating things (nav pill, FAB, sheets).

## Navigation
Floating pill bar at the bottom (Month, Year, Agenda, Stars) with a side FAB for adding an event. App bar: title with the other calendar as subtitle, layers button, today button (calendar page with the day number), settings gear. On wide screens (foldable, tablet) the pill becomes a rail and Month/Agenda/Stars use two panes.

## Month
- Cell: Hijri number large, Gregorian small on the same line as the event dots; today is a filled circle; weekend numbers red.
- General events (holidays, school, exams, Ramadan) are bands across the row, built by grouping consecutive days with the same label (`Specials.kt`). Months without any general event show no band space; personal events then appear as title pills. The user's events come before general events everywhere: a day with personal events shows their title pill and the band breaks around it, and in the day card, agenda, day view and widget lists the personal events come first.
- Tapping a day selects it and opens the bottom sheet for that day; tapping the sheet header (or the day again) opens Day. Today stays marked when another day is selected.
- Year: twelve mini months tinted by the bands, legend chips above. Columns follow the width and the text size: four on foldables and tablets (LYear: 22 dp cells, 11.5 sp numbers, 14 sp titles), three on a phone, two on a phone with large text. Cards in a row share one height.
- Weekday names in the month header are full when all seven fit their column; otherwise short without the article («أحد», «اثنين»), then single letters «ح ن ث ر خ ج س» (never the first letter, which repeats «أ»).
- Wide screens: the month keeps about 60 % of the width; the day pane takes 40 % within 260–380 dp.
- Layers sheet toggles: occasions, holidays, school, stars, white days.

## In code
`Design.kt` holds the shared pieces, so screens do not restyle them by hand:
- `Ic`: the canvas line icons (24 grid, 1.8 stroke); arrows mirror in Arabic.
- `tones()`: season, star, occasion, school, exam and weekend colours for light and dark.
- `DCard`, `DRow`, `DSwitchRow`, `IconTile`, `SectionLabel`: settings-style cards and rows (rows draw their own inset divider).
- `Seg` (pill segmented control), `DChip` (season/star/occasion chips), `DSwitch`, `BarTile` (44 dp app-bar buttons).
- Pickers: `PickSheet` (choices), `CalendarPickerDialog` (date sheet), the wheel time sheet in `Editor.kt`.

## Checking screens against the design
`app/src/test/.../ScreensTour.kt` opens the real app in Robolectric, walks every screen in light and dark
and saves pictures. The `Screens` workflow runs it on each push to `main` and force-pushes the pictures
to the `screens` branch. Widgets are drawn from their real `RemoteViews` at the design's sizes (`widget-<mode>-<name>.png`); Robolectric does not draw rounded corners.

## Floating navigation
On phones in portrait the pill and the round + float over the content: lists run underneath, a soft fade (background colour, 0 → 80%) sits behind the bar, and every scrolling screen adds `LocalBarInset` (the bar's measured height, so it follows font size and the system navigation area) at its end. Wide screens (600dp and up) use the navigation rail instead and are not affected.

## Widgets
Sizes small, wide, tall, large, full-screen month, season + star (boards Widgets, WidgetsAll, MonthWidget). Every month title carries the month number: «جمادى الآخرة (٦) ١٤٤٨». The app's colours are the default; Material You is an option per widget. Layouts in `res/layout/preview_*.xml` must match the real widgets (see WIDGETS.md). Every widget carries today's date in both calendars. Revision 3 (date strip beside the date, the moon's night names, Next event with the date on top, the occasion box) is described in WIDGETS.md and DECISIONS.md.

## Revision 2 (built on the former `redesign` branch, now in `main`)
Artboards in the section «المراجعة الثانية» and «الانتقالات» of the canvas (`gen_h.py`, `canvas_rev2.py`).
- **Day card:** part of the page under the grid, a 1 px line above it; no box, border, shadow or handle. Events are rows with a 4 px colour bar, separated by inset lines. General events and a season entry are 38 px tinted lines.
- **Card header:** tapping the date opens the Agenda tab on that day, outlined in the accent; Back returns to the month. A 40 px button beside it opens the day's timeline. The date gets smaller to fit (18 → 12 sp). Only when even 12 sp is too wide (a narrow pane with large text): the four long month names get their short form, «ربيع ١», «ربيع ٢», «جمادى ١», «جمادى ٢» (Rabi' I … Jumada II), down to 10 sp; then the weekday goes on its own line above the date, again from 18 sp; with the largest text sizes a third line (down to 10 sp). Never cut, never «…», never broken inside a word.
- **Add button:** a 64 px circle beside the pill on every tab (Year and Stars too), so the pill never changes width. On wide screens it heads the navigation rail (56 dp), above the tabs; only the day view, which has no rail, keeps it floating. The rail runs the full height of the screen, beside the app bar; on low screens (under 500 dp, a phone on its side) the button is 48 dp, only the chosen tab shows its label, and the rail scrolls if needed.
- **Agenda title:** the month of the days shown, in full with its year and number (the title rules below). The layers button is there too.
- In code: `DaySheet`/`DayCardContent` (Screens.kt), `PillNav` with the sliding capsule, `How` picks the screen transition (App.kt), `rememberReveal`/`reveal` grow the event page and the editor from the tapped point (Design.kt). The screen walk-through also saves frames part way through the transitions (`motion-*`).
- **Transitions:** tabs slide the indicator 300 ms and fade through the content (out 90, in 210 with an 8 px rise); choosing a day glides the mint square 220 ms and cross-fades the card; card → agenda, event → event page, year → month and + → editor are container transforms (380, 320, 400 and 350 ms).

## Screen readers
- Day cells (month, year, date picker) speak the full date in both calendars, «today», the occasion and holidays, and the day's events (`daySpoken`, Screens.kt). The month and picker cells also say which day is selected.
- The tab pill and `Seg` are announced as tabs, with the chosen one marked. A switch row is one control (`DRow(toggled = …)`), not a row plus a separate switch.
- Colour dots have names (`eventColorName`, `accentName`) and say which one is chosen.
- Counts with a noun go through `arCount` / `eventCount` (Core.kt): «حدث واحد», «حدثين», «٥ أحداث», «١٥ حدثًا», «قبل ١٠ دقائق».

## Rules
- The title always shows the month's full name with its year and details; it shrinks to fit, never shortens.
- The month's number follows its name in brackets: «جمادى الآخرة (٦) ١٤٤٨», «نوفمبر (١١) – ديسمبر (١٢) ٢٠٢٦», and small in the year's cards. On by default; Settings › Display › Month number hides it.
- Layers apply to the month, the year and the agenda; the layers button is on all three.
1. Hijri first; one date naming style everywhere.
2. Fewer choices: no new setting without a reason in DECISIONS.md.
3. Every visible string bilingual, every number via `s.num`.
4. Sample dates in the mock screens are for illustration only.
5. Change a screen: update the screen source here first, then the code.
