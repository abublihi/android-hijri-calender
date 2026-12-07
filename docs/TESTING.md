# Testing

Two automatic walks through the app run on every push to `main`.

## Screens (Robolectric, about 3 minutes)

`app/src/test/.../ScreensTour.kt`, run by `.github/workflows/screens.yml`. Draws every screen and widget on
one phone size (393 × 851 dp) in light and dark and pushes the pictures to the `screens` branch. It checks
nothing; it is for comparing the app with `docs/design`.

## E2E (Android emulator, about 20–30 minutes)

`app/src/androidTest/.../E2eTour.kt`, run by `.github/workflows/e2e.yml` and `.github/e2e/run.sh`.

For every screen below and every font size, it opens the real app on an emulator, walks every screen
(month and the months around it, event, editor, pickers, layers, year, agenda, stars, a star, day
timeline, settings, onboarding, widget settings) and draws every widget at the sizes that device's home
screen gives. On each step it checks the text with `LayoutCheck.kt`:

| Problem | Meaning |
|---|---|
| `cut-vertical` | the letters are cut at the top or bottom |
| `cut-horizontal` | the text is cut at the side with no «…» |
| `text-dropped` | lines were dropped with no «…» |
| `word-split` | a line break inside a word |
| `overlap` | two texts drawn over each other |
| `shortened` | shortened with «…»: listed, does not fail |
| `maybe-cut` | looks cut in a dialog that is not full screen, where the picture cannot confirm it: listed, does not fail |

A cut found from the text layout counts only when the picture confirms it: the letters reach the edge of
their box and nothing is drawn just outside it (letters drawn past a box that does not clip are fine).

Screens (size in dp) and font sizes:

| Name | Size | Fonts | What it stands for |
|---|---|---|---|
| tiny | 320 × 568 | 1.0, 1.3, 1.5 | very small phone |
| flip-cover | 360 × 380 | 1.0, 1.3 | flip phone cover screen (no widgets) |
| small | 360 × 640 | 1.0, 1.3, 1.5 | small phone |
| fold-cover | 344 × 882 | 1.0, 1.3, 1.5 | foldable, folded |
| phone | 393 × 851 | 1.0, 1.3, 1.5 | usual phone (also the design's widget sizes) |
| large | 430 × 932 | 1.0, 1.3, 1.5 | large phone |
| phone-land | 851 × 393 | 1.0, 1.3 | phone on its side |
| fold-open | 690 × 829 | 1.0, 1.3 | foldable, unfolded |
| fold-open-land | 829 × 690 | 1.0, 1.3 | unfolded, on its side |
| tablet | 800 × 1280 | 1.0, 1.3 | tablet |
| tablet-land | 1280 × 800 | 1.0, 1.3 | tablet on its side |
| tablet-large | 1024 × 1366 | 1.0, 1.3 | large tablet |

After the walk, on the same screen and font size, `DayHeaderCheck.kt` draws the day card for every day
of the next 366 days (so every day of every Hijri and Gregorian month, whatever today is), with an event,
the school calendar and the star chip, and checks every text in it the same way (the title «الاثنين ٢٧
جمادى الآخرة», the date line under it, the chips, holiday and season lines), a cut confirmed on a picture
of that day. It uses the
narrowest width the card gets on that screen (260 dp, the side pane's minimum, on wide screens; the whole
width on phones), Hijri-first and Gregorian-first, Arabic and English, and the app's own text size at 100 %
and 160 %. A shortened title («…») fails here too. The report says, per setting, how many days needed the short month name or more lines. Results go to `days/` in the screen's folder:
`report.txt`, a picture of the longest title in each setting (blue box) and of each day that failed (red).

Widgets are drawn on a launcher-like grid: 4 columns on phones, 6 on foldables and tablets in portrait,
8 on wide tablets, with the usual spans of each widget (for example the month at 4×3 … 4×6 and full width).

Results go to the `e2e` branch: `README.md` has one row per screen and font size, each folder has
`report.txt` and one picture per step with the problems boxed (red fails, amber is «…»). A run fails when
any problem is found or a step could not run.

To add a screen: add a line to the `case` in `.github/e2e/run.sh` and its name to the matrix in
`.github/workflows/e2e.yml`.
