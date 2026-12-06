# AGENTS.md

Instructions for any AI coding agent working in this repository.

## Rules about authorship (must follow)

- Never add yourself as a co-author. Do not write `Co-Authored-By`, `Generated with`, `Created by`, or any similar line in commit messages, pull request descriptions, code comments, or documentation.
- Never mention an AI tool, assistant, or agent anywhere in the repository: not in the app's text, the README, comments, commit messages, or release notes.
- Commit as the repository owner (`abublihi`). Commit messages are one short line describing the change, in plain English.
- Never commit keystores, signing keys, passwords, tokens, or any other secret.

## Project

Ahilla (أهلّة) is an Android calendar that puts the Hijri date first. Package `com.hijricalendar`.

- Kotlin, Jetpack Compose (Material 3), Room, DataStore, Jetpack Glance 1.1.0 for widgets.
- `minSdk` 26, `targetSdk` 34. There is no Gradle wrapper; CI uses the installed `gradle`.
- Sources are in `app/src/main/java/com/hijricalendar`.

| File | What it holds |
|---|---|
| `Core.kt` | Hijri engine, calendar modes, month and cell models, date formatting |
| `Data.kt` | Room database, DataStore settings, backup and restore |
| `App.kt`, `Screens.kt`, `DayView.kt`, `Details.kt`, `Editor.kt` | The screens |
| `SettingsScreen.kt`, `Onboarding.kt` | Settings and the first-run wizard |
| `Reminders.kt` | Alarms, notifications, boot receiver |
| `Specials.kt` | Official holidays and the school calendar |
| `Ics.kt` | `.ics` import |
| `Widgets.kt`, `WidgetConfigActivity.kt` | Home-screen widgets and their settings |

## Build

```bash
gradle :app:assembleRelease
```

Pushing to `main` runs `.github/workflows/build.yml`, which builds the APK and publishes it as a GitHub release named `build-N`.

## Read these first

- [docs/PRINCIPLES.md](docs/PRINCIPLES.md): how the owner thinks about the product, what matters to them, and how precise to be.
- [docs/WIDGETS.md](docs/WIDGETS.md): the widget system in detail (kinds, settings, sizing, pitfalls).
- [docs/TESTING.md](docs/TESTING.md): the screens walk and the end-to-end walk on every screen size and font size. When the owner says E2E failed, read the `e2e` branch (README.md, then the failing folder's report.txt and pictures) and fix the cause.
- [docs/DECISIONS.md](docs/DECISIONS.md): what was tried, changed or removed, and why. Check it before reintroducing anything.

## How to work with the owner

- The owner writes in Arabic and tests every build on a real phone, then sends screenshots or short videos. Reply in Arabic unless they write English. Keep replies short and concrete: what changed, and what is not yet verified.
- For anything visual, show the design first and agree on it, then build. They compare the phone screenshot with the design and notice spacing, size and proportion differences, so match the design, not just its idea.
- Say plainly when something was not tested on a device. Never claim a visual result you have not seen.
- After each change: commit, push, wait for the CI build, and report if it failed. A green build is not proof the screen looks right.
- When something is unclear, offer a recommendation with the reason instead of an open question.

## Conventions

- The app is bilingual. Every user-visible string needs an Arabic and an English version: `values/strings.xml` and `values-ar/strings.xml`, or `s.t("English", "عربي")` in code.
- Use `s.num(...)` for numbers shown to the user, so the digits follow the chosen digit style.
- Layouts must work right-to-left.
- Glance widgets: a container can hold about 10 children, so group rows into a `Column`. Always set a background explicitly (use `Color.Transparent`), because the system reuses old views on update. Reload state through `WidgetBus.version`.
- Widget picker previews are XML layouts (`res/layout/preview_*.xml`) and cannot use plain `View`. Keep them in step with the real widgets.
- Keep the README in step with real features, in both Arabic and English.

- The visual design lives in `docs/design/DESIGN.md` (tokens, components, screens). Read it before touching UI and keep it in step with the code.
