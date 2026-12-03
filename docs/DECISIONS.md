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

## Not supported, on purpose or for now

- Wear OS: needs its own app.
- Two-way Google Calendar sync: needs an OAuth client and a stable signing key (see `ROADMAP.md`).
- Merge-based sync of two devices: the backup file is overwritten, not merged.
