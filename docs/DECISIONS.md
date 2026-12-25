# Decisions and history

What was tried, changed or removed, and why. Check here before bringing something back.

## Removed on purpose

| What | Why |
|---|---|
| "Newer backup found" dialog | The Drive modified time gave false alarms, and a content hash fixed the false alarms, but the owner still found the dialog confusing. Only the `.ics` import dialog remains. |
| Widget theme row (light, dark, follow system) | The system look is the default and the row added a decision with no value. |
| Widget text-size setting | The widgets scale their own text to the space. |
| Many preset widget colors | Four per group plus "System" first and "Custom". |
| Vertical lines and outer border in the Month widget | Felt sharp. Now only soft horizontal lines, like the Google widget. |

## Backup and restore

- Link a file through the Android file picker (SAF, persistable permission). No Google Cloud.
- The picker can only dim files that do not match a type filter. It cannot hide them, so the JSON filter is used plus a tip to search "ahilla" and a "Show all files" fallback.
- The first-run wizard offers restore as its last step: create new, use existing (JSON), or show all files.
- Content is compared with a SHA-256 hash (`K.lastHash`), not the modified time.

## Screens

- Settings slide over the calendar; each screen has an opaque background so nothing shows through.
- The FAB and the bottom bar animate in and out. The Today button in the top bar is a small calendar-page icon showing today's day number.
- A new event starts at the next half hour and lasts one hour (capped at 23:59).

## Widgets

- Widget previews in the picker had to be rebuilt as real grids, because a drawing that looked different from the widget was a complaint.
- Agenda, Next event and Month rows open the day of the event, not just the app.
- The Month widget moved from a plain number grid to the app-style grid: numbers at the top of each cell, the other calendar's day number under it, rounded event bars, a corner "+" button.
- The Today widget day number was too small and too far from the month. It is now large and centred in the free space.
- Foldable and tablet sizes: only the Month widget is responsive today. Making Today, Moon, Next event and Agenda responsive is open work.

## Large text and foldables (December 2026)

- With a large system font, text was cut in the month grid (Gregorian numbers), the widgets (weekday names, band labels, range cards) and the star page (one letter per line). The grid's small numbers now use the tight text style; widget text is sized in dp; the sky card puts the star names under the label.
- Weekday letters were the first letter of each name, so Sunday and Wednesday were both «أ». They are now «ح ن ث ر خ ج س», as in the widget previews.
- The two-pane month gave the day pane a fixed 360 dp, leaving the grid too narrow on an unfolded phone. Now about 40 %, within 260–380 dp.
- The year switched to a two-column list at large text sizes even on a foldable. Columns now follow the width (LYear: four).
- The first-run wizard keeps a 560 dp column in the middle of wide screens.
- Phone on its side: a light grey strip showed above and below the side rail (the window's background where the rail did not paint), and a black strip by the camera cut-out. The app's background now fills the whole window, the rail paints under the bars, and the app draws beside the cut-out (content kept clear of it).
- The day card's title («الاثنين ٢٧ جمادى الآخرة») was cut on the unfolded foldable with large text, only on days with a long weekday and month, so the walk passed one day and failed the next. It still gets smaller down to 12 sp; when even that is too wide, the owner's choice is short month names first («جمادى ١», «جمادى ٢», «ربيع ١», «ربيع ٢», down to 10 sp), then the weekday on its own line above the date, then (system 130 % × app 160 %, or English) a third line, down to 10 sp. Never cut. `DayHeaderCheck` now checks the whole day card (title, date line, chips, holiday and season lines) for every day of a year on every screen and font size. The date line, chips and tinted lines likewise get smaller, then take two lines, instead of being cut or losing «اليوم».
- Star labels in the sky diagram no longer overlap: a label that would cover another moves below its star or higher up, or is left out.

## Star calendar

- Its own bottom tab, not mixed with holidays: some people care about it much more than others.
- Source is the Umm al-Qura annual reference (ummulqura.org.sa/ar/annual-reference, years 1448 and 1449). There is no public API for it, so the 28-star table is stored in `Stars.kt`.
- A season is a group of stars (Al-Wasm is four, Al-Murabba'aniya is three), so there is one list of 28 stars and the seasons are derived from it. Separate tracks were dropped.
- Start dates are fixed Gregorian days. Only Saad al-Suud moves in a leap year (7 March instead of 8 March). Al-Jabha is 14 days every year.
- The reference page shows Al-Wasm on "day 40 of 52" on 4 December, which does not match its own table (Al-Wasm starts 16 October, so it is day 50). The app follows the table.
- The season and star lists keep the fixed order of the cycle (Al-Thurayya first) with this cycle's dates; passed ones are muted and marked "Passed". They used to start at the current one, which moved the order around and did not make sense to the owner.
- Not done yet: other references (Al-Zaaq, Kuwait Ajairi centre), the sky diagram and rise/set of stars, and per-star descriptions. Only Al-Murabba'aniya has a description (from Al-Zaaq).

## App icon

- A calendar page with a gold header, a crescent, and a grid of day dots with one larger dot for today. Background `ic_bg` stays `#0E7C66`. A monochrome layer (`ic_mono`) serves themed icons on Android 13 and later. `app/src/main/ic_launcher-playstore.png` is the 512 px store icon.
- The old icon showed a fixed "15". A launcher icon cannot change with the day, so a fixed number reads as the wrong date. It was replaced by the day grid, which says "calendar" without a date.
- Reminder notifications use `ic_notification`, the icon as a white silhouette. They used the platform's `ic_menu_my_calendar`, which Android drew as a shapeless blob.
- A live date in the icon (one `activity-alias` per day, switched daily) was rejected: on many launchers the icon can disappear, duplicate or update late. The widgets show today's date instead.

## Widgets, revision 3

- Every widget keeps today's date in both calendars: people usually add one widget, the one they like, and a calendar widget must say what day it is. Next event and the moon widget gained the date; the agenda's first line is today in full.
- The date strip had half its width empty. Beside the date it now shows, by default, the next event of today, else the next occasion. The owner asked for the other choices (season, countdown, nothing) as a setting (`side`); it is the only new widget setting.
- The moon widget read «الهلال · ١٤٤٨»: the phase name glued to the year. The modern phase names (هلال، تربيع، أحدب) were dropped for the Arabs' names of each three nights (ليالي الغُرَر … ليالي المِحاق), centred over the moon. The year sits with the date.
- Next event 2×2: «م» sat alone under the time and the bottom was empty. Its first redesign looked unaligned to the owner; the kept one puts the date on top and the event under a line, with a colour bar.
- A gold box with the next occasion fills the room left in the agenda and stands in for an empty Next event. It never pushes an event out.
- The moon was an accent-coloured shape on a faint grey disc: the lit and dark sides were hard to tell apart, and the first and last nights drew nothing. Tried and turned down: a navy disc with an ivory moon, a gold ring, an outline icon, a lit-only moon, a month strip, and a green moon with craters on both sides and a rim. Kept (from the owner's reference): a pale blue-grey lit side with craters only on it, a plain dark disc with no rim, tilted 40°, with a minimum crescent width.
- Personal events now come before general events (holidays, school, Ramadan, occasions): in the month grid a day with the owner's events shows their pill instead of the band, and every list (day card, agenda, day view, widgets, screen reader) puts them first. Defaults are Saudi Arabia for official holidays, whatever the phone's region, and a week starting on Sunday, whatever the language.

## Not supported, on purpose or for now

- Wear OS: needs its own app.
- Two-way Google Calendar sync: needs an OAuth client and a stable signing key (see `ROADMAP.md`).
- Merge-based sync of two devices: the backup file is overwritten, not merged.

## Redesign (version 0.2.0, merged into `main`)
New look: warm paper / green-charcoal themes, Amiri + IBM Plex Sans Arabic, floating pill navigation, general-event bands in Month and Year, day sheet in Month. Full spec in `docs/design/DESIGN.md`.
