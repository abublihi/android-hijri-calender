# Product principles

How the owner thinks about this app. Use it to make the many small decisions no spec covers. Each rule below came from a real correction, so treat them as firm.

## 1. Hijri first, Arabic first

- The Hijri date is the main date everywhere. The Gregorian date is secondary: smaller, and it can be switched off.
- Arabic and right-to-left are the default experience, not a translation. Check every screen in RTL first.
- Every user-visible string exists in Arabic and English. Digits follow the user's digit style (Arabic-Indic or Latin), always through `s.num(...)`. Mixed digit styles in one line look broken.
- Every screen title that names a month shows it in full, with its year and details (for example «جمادى الآخرة ١٤٤٨» over «نوفمبر – ديسمبر ٢٠٢٦»), so the owner knows the date at a glance. Never shorten it to the month alone; if it does not fit, the type gets smaller.
- Hijri months have 29 or 30 days. Never assume 30, and never let a 30-day event vanish in a 29-day month.

## 2. Fewer choices, strong defaults

The owner removes options that make the user think. Examples already removed: a "newer backup found" dialog, a widget theme row, a widget text-size slider, a long list of preset colors.

- Prefer one good default over a setting. Add a setting only when users really differ.
- The default for colors is the system look (Material You on Android 12+). Custom colors are a second choice.
- Never show a dialog the user cannot act on confidently. If they ask "what is this for?", remove it.
- Where a choice is needed, offer two or three clear options, with the recommended one first.

## 3. One naming style everywhere

Dates and months use one format across the app and widgets: day, month name, month number in parentheses, year. Example: `٢٢ جمادى الآخرة (٦) ١٤٤٨` and `2 December (12) 2026`. The same rule applies to the Gregorian date. The widget setting "month label" chooses between name plus number, number only, or name only, and every place that shows a date follows it.

## 4. What you see before you add must equal what you get

The widget picker preview, the design board, and the real widget must look the same. A mismatch was one of the first complaints. When a widget changes, update its preview layout in `res/layout/preview_*.xml` in the same change.

## 5. Design fidelity is judged by eye, in detail

The owner compares screenshots from the phone against the design. They notice:

- A day number that is too small, or too far from the month name under it.
- Borders that feel sharp. Prefer soft, light lines, close to the Google Calendar widget.
- A highlight that stays behind after the day changes.
- Clipped text, off-centre buttons, uneven spacing.

Aim for pixel-level care. Numbers must be large and clear. When the design and the phone differ, the design wins unless there is a technical reason, and then say so.

## 6. Actions should go where the user expects

- Tapping an event or a day in a widget opens that day in the app.
- The "+" button is the main action on the Month and Agenda widgets. The moon phase is the default corner button on the others. The user can change or hide it.
- Moving between screens must feel smooth: settings slide over the calendar, nothing flashes, backgrounds are opaque.

## 7. Works offline, owns its data

- No account, no Google Cloud setup, no server.
- Backup is one JSON file the user picks (Google Drive, Dropbox, any folder) through the Android file picker. It updates itself. Restore is the same file.
- Do not add dependencies on Google services.

## 8. Adapts to the device

Widgets should resize their text, numbers and event bars to the space they get, including foldables. Smart watches (Wear OS) need a separate app and are not supported.

## 9. Honest about verification

The owner is the tester. Tell them what you changed and what you could not check. Do not claim "fixed" for something that only compiles.
