# Design reference

`prototype/` holds a clickable phone prototype made in Claude, exported as-is on 2026-12-08. It is a **starting reference**: it will be changed later, and the specs still decide behaviour where they differ from it (see [Gaps and conflicts](#gaps-and-conflicts)). A screen's own spec in [specs/](../specs/) comes first, then the product spec.

The design system is **Material 3 Expressive**. The prototype is being revised in Claude Design to match the spec; until then the spec wins on behaviour.

## How to open it

- `prototype/Clock In Overview.dc.html`: all screens side by side (11 phone frames, the first one is interactive). Start here.
- `prototype/Clock In Out.dc.html`: the interactive app alone, full screen on a phone-sized window.
- `prototype/TimeTracker.dc.html`: the source of every screen (markup plus a logic script). Read this for exact sizes, colours and behaviour.
- Double-click a page to open it. If it looks empty, run `python3 -I -m http.server` inside `prototype/` and open the page through `http://localhost:8000`.
- `prototype/_runtime/` only makes the pages run in a browser. It is not part of the design.
- `prototype/ios-app/` and `Clock App.html` are a Capacitor web wrapper of the same prototype (app name "Clock", id `qa.applab.clock`). They are **not** used: the real app is Compose Multiplatform. Kept only so the export stays complete.

## What the design shows

A light, calm phone UI named "Clock". Four bottom tabs: **Timer, Timesheet, Calendar, Settings**. Edits happen in bottom sheets.

| # | Frame | What it shows |
|---|---|---|
| 1a | Timer, interactive | Working prototype with seeded history (Aug to Oct 2026). |
| 1b | Timer, on break | Amber "On break" pill, "Break since 14:20", Resume + Clock out. |
| 1c | Timer, clocked out | Grey "Clocked out" pill, Clock in button. |
| 1d | Edit entry sheet | Date, Clock in, Clock out (or "Running"), list of breaks with add/remove, live Worked total, Delete entry. |
| 1e | Timesheet, week | Total vs weekly target, 7 day bars with a dashed daily-target line, one row per day. |
| 1f | Timesheet, month | Total, days tracked, average per day, bars per week (W1 to W5), one row per week. |
| 1g | Timesheet, day | Day total vs daily target, one row per entry with its breaks, "+ Add entry". |
| 1h | Calendar | Month grid. Each cell shows hours tracked; days off are tinted by type; legend; "Days off in October" list. |
| 1i | Mark a day off sheet | Working day, Public holiday, Vacation, Sick leave, Personal day. |
| 1j | Settings | Daily and weekly target hours, 24/12-hour clock, week start day, working days, "Days off lower targets", Manage holidays. |
| 1k | Edit target keypad | Number pad sheet with presets (6, 7, 7.5, 8, 9 h daily; 30 to 45 h weekly) and limits (24 h a day, 168 h a week). |

### Screen details

**Timer** (replaced for the Today screen by the design linked in [today.md](../specs/timer/today.md); kept as a record of the prototype)
- Date header with previous/next buttons and a date picker. Kicker reads Today, Yesterday, Tomorrow or the weekday. Any day can be opened.
- Hero card: status pill (Clocked in, On break, Clocked out, a day-off type, Day total, Upcoming), worked time for the day as `HH:MM:SS` in a monospace font, a subline ("Since 08:47 · 35m break"), and a progress bar "6h 12m of 8h daily target" with "1h 48m left", "Target met" or "+25m overtime".
- Buttons: today and not running: **Clock in**. Running: **Pause** + **Clock out**. On break: **Resume** + **Clock out**. Any other day: **Add entry**.
- Two stat cards: Today and Week, each with worked, remaining or overtime, and a **projected finish time** ("Ends 17:12"; for the week, "Thu 16:40"). The projection uses the remaining target and the user's usual start time.
- Sessions list for the day: time range, break count and length, worked duration. "+ Add manually".

**Timesheet**
- Segmented Day / Week / Month, previous/next, and **Export Excel** (`Timesheet_<range>.xlsx` with Date, Clock in, Clock out, Total hours, plus a total row). Shared through the share sheet.
- Tapping a bar or row drills down (month → week → day → Timer for that day).

**Calendar**
- Month grid starting on the chosen week start. Working days have a light fill, non-working days are greyed, today has an outline.
- Tapping a day opens the "Mark a day off" sheet, which also shows hours tracked and whether it is a working day.

**Settings**
- Target hours: Daily (default 8 h) and Weekly (default 40 h), edited with the keypad sheet.
- Time format: 24-hour or 12-hour.
- Week starts on: chips for each day (prototype default Sunday).
- Working days: toggle chips (prototype default Sunday to Thursday).
- Days off lower targets: when on, a day off on a working day sets that day's target to 0 and removes its share from the weekly target.

### Behaviour and data in the prototype

- Entry: `{ start, end | null, breaks: [{ start, end | null }] }`, stored per date in seconds since midnight. No notes, no time zone.
- Worked = (end or now) − start − sum of breaks.
- Pause adds an open break to the running entry; Resume closes it; Clock out closes any open break and the entry.
- Day target = daily target on a working day, 0 on a non-working day or (if the toggle is on) a day off.
- Week target = weekly target minus (days off on working days × weekly ÷ number of working days).
- A monthly target (176 h) exists in the prototype's state but has no setting and is not shown. The month view shows average per day instead.
- Stored in the browser's local storage.

## Design tokens

Values are taken from `TimeTracker.dc.html`. The Compose theme built from them is described in [Compose theme](#compose-theme).

### Colour

| Token | Hex | Used for |
|---|---|---|
| `background` | `#F4F3EF` | Screen background |
| `surface` | `#FFFFFF` | Cards, sheets, round icon buttons |
| `surfaceVariant` | `#E8E6E0` | Segmented control track |
| `track` | `#EEEDE8` | Progress track, dividers, neutral pill |
| `outline` | `#E6E4DE` | Borders, tab bar top line, empty bar |
| `onBackground` / ink | `#16181D` | Text, primary buttons (Clock in / out), unmet progress |
| `onSurfaceVariant` / muted | `#6B6E76` | Secondary text |
| `textSecondary` | `#4A4D55` | Legend and body copy |
| `chevron` | `#A3A5AB` | Disclosure chevrons, inactive tab `#9A9CA2` |
| `primary` / green | `#1F7A55` | Accent, links, Save, "Clocked in", target met, today's bar |
| `primaryContainer` | `#DCEFE5` on `#165C40` | Clocked-in pill, Resume, Export, working-day chips (border `#B9DEC9`) |
| `break` / amber | `#B4690E` | On-break status |
| `breakContainer` | `#F7EBDA` on `#8A4F06` | Pause button, on-break pill |
| `error` | `#B42318` on `#FCEBEA` | Delete, invalid keypad value |
| Public holiday | `#2F5BD3` on `#E3EAFB` | Day-off type |
| Vacation | `#0B7A75` on `#DAF0EE` | Day-off type |
| Sick leave | `#C2410C` on `#FBE6DA` | Day-off type |
| Personal day | `#7C4DCC` on `#EDE5FA` | Day-off type |
| Scrim | `#16181D` at 32 % | Behind bottom sheets |

No dark theme is designed yet. The app has a derived one; see [Compose theme](#compose-theme).

### Type

- Families: **Geist** (UI) and **Geist Mono** (clock times and time inputs). Both are open source (SIL OFL) and on Google Fonts; bundle them in `composeResources/font`.
- Big timer: Geist Mono 60 sp, medium, letter-spacing −2.
- Keypad value: Geist Mono 56 sp. Timesheet total: Geist 38 sp semibold.
- Screen title: 32 sp bold, letter-spacing −0.8. Section title: 20 sp semibold.
- Sheet title and date header: 17 sp semibold. Body: 15 to 16 sp. Secondary: 13 to 14 sp. Small labels: 11 to 12 sp.
- Section headers in Settings are 13 sp uppercase with tracking. All numbers use tabular figures.

### Shape and spacing

- Screen padding 20 dp; vertical gap between blocks 16 dp.
- Corner radius: hero and summary cards 28, list cards 22, stat cards 18, inner input groups 18, segmented control 12 (selected segment 9), chips 12, inputs 10, pills fully round.
- Primary buttons 56 dp tall, fully round. Round icon buttons 44 dp. List rows about 50 to 56 dp.
- Bottom sheet: top radius 30, grab handle 38 × 5, max height 88 %.
- Bottom tab bar 86 dp, translucent `#FAF9F6` at 88 % with blur, 4 items with 26 dp line icons.
- Progress bar 8 dp, radius 4. Chart area 150 dp; bars max 30 dp wide, radius 7; target line dashed `#C9C7C0`.

### Icon

`prototype/app-icon.png`: white stopwatch on green `#1F7A55`. Usable as a starting point for adaptive and iOS icons.

## Compose theme

Implemented in the `core:designsystem` module, in `core/designsystem/src/commonMain/kotlin/dev/ridill/bareminimum/core/designsystem/theme/`. Feature UI uses `BareMinimumTheme` and reads colours through `MaterialTheme.colorScheme` and `MaterialTheme.extendedColors`, never raw hex values. The palette is shown in light and dark, with contrast ratios, on the [colour roles sheet](https://claude.ai/artifact/PDrbUhKcNFgsD8Djm77dvV).

| File | Holds |
|---|---|
| `Theme.kt` | `BareMinimumTheme`: wraps `MaterialExpressiveTheme`, follows the system dark setting, uses `MotionScheme.expressive()`. Also the `MaterialTheme.extendedColors` accessor. |
| `ColorScheme.kt` | Light and dark `ColorScheme`, every M3 role including the fixed roles. |
| `ExtendedColors.kt` | Day-off type colours (public holiday, vacation, sick leave, personal day), each a `ColorFamily` of color, onColor, container and onContainer, light and dark. |
| `Shape.kt` | Corner radii on the M3 shape scale. |

### Colour roles

| Design | M3 role |
|---|---|
| Green `#1F7A55`, Clocked in, Save, target met | `primary`; pill, Resume, Export and working-day chips use `primaryContainer` |
| Ink `#16181D` main buttons (Clock in, Clock out) | `secondary` |
| Segmented control track `#E8E6E0` | `secondaryContainer`, `surfaceContainerHighest`, `surfaceVariant` |
| Amber `#B4690E`, On break | `tertiary`; Pause and the On-break pill use `tertiaryContainer` |
| Clocked out pill | `surfaceContainerHigh` with `onSurfaceVariant` |
| Screen `#F4F3EF` | `background` and `surface` |
| White cards and sheets | `surfaceContainerLowest` and `surfaceContainerLow` (sheets and elevated cards use Low) |
| Tab bar `#FAF9F6` | `surfaceContainer` |
| Progress track `#EEEDE8` | `surfaceContainerHigh` |
| Hairlines `#E6E4DE` | `outlineVariant` |
| Field borders | `outline` `#898C93`, darker than the chevron grey so it reaches 3:1 |
| Muted text `#6B6E76` | `onSurfaceVariant` |
| Error `#B42318` on `#FCEBEA` | `error`, `errorContainer` |
| Scrim | `scrim` `#16181D`; sheets apply their own 32 % alpha |

The dark scheme is derived from the same hues (near-black `#111215` surface, lifted cards, light green, amber and day-off tints). Replace it when a dark theme is designed.

Contrast: every text pair reaches 4.5:1 except three kept from the prototype: white on amber (4.2), muted text on the segmented track (4.1) and green on the segmented track (4.2). Vacation and sick-leave text on their tints is slightly darker than the prototype (`#096A66`, `#A9380A`) to reach 4.5:1.

### Shapes

| M3 shape | Radius | Used for |
|---|---|---|
| `extraSmall` | 12 dp | Text inputs, chart day bars |
| `small` | 14 dp | Chips, segmented control |
| `medium` | 20 dp | Stat cards, input groups (default card shape) |
| `large` | 24 dp | List cards |
| `largeIncreased` | 26 dp | |
| `extraLarge` | 30 dp | Hero and summary cards, the entry editor dialog, bottom sheets |
| `extraLargeIncreased` | 34 dp | |
| `extraExtraLarge` | 50 dp | |
| `pill` (extension in `Shape.kt`) | fully round | Status pills, dots, the progress meter |

Each radius is 2 dp rounder than the prototype's (listed under "Shape and spacing"), decided 2026-12-11 so inputs and cards feel a little softer. The chart's day bars take their corners from `extraSmall` instead of the prototype's 7. Buttons are fully round through M3 Expressive's own button shapes.

Feature code and shared components never hard-code a radius or `CircleShape`: they read `MaterialTheme.shapes` (including `MaterialTheme.shapes.pill`). `RectangleShape` is fine where a surface must have no corners, such as the full-screen entry editor.

### Spacing

`MaterialTheme.spacing` (`theme/Spacing.kt`, added 2026-12-17) is a 4 dp scale: `extraSmall` 4, `small` 8, `smallIncreased` 12, `medium` 16, `mediumIncreased` 20, `large` 24, `extraLarge` 32, `extraExtraLarge` 48, with the aliases `screenPadding` (20, the prototype's screen padding), `screenVerticalPadding` (8, the prototype's padding above each screen's content) and `sectionGap` (16, its gap between blocks). The names follow the M3 Expressive shape scale. What each step is for, and the rules for using it, are in [UI_STANDARDS.md](../../UI_STANDARDS.md) (UI-06, UI-07). The screens still use `dp` literals until they move to the scale.

### Motion

`MotionScheme.expressive()`, Material's recommended scheme for Expressive.

### Not done yet

Typography (Geist and Geist Mono) is not wired into the theme yet.

## Mapping to the spec and screens

| Spec / screens doc | Design | Status |
|---|---|---|
| Today screen (04 §1) | Timer tab | Replaced. The Today spec, [today.md](../specs/timer/today.md), and the design it links to decide this screen. |
| History (04 §2) | Timesheet tab | Matches in purpose. Design adds a Day range and drill-down; week chart and per-day rows match. Built 2026-12-10 with the design's segmented switcher, summary card and bars, and the spec's Week and Month only, per-day bars for months too (the design shows per-week bars), day list with sticky headers, "No time tracked", paging, swipe to delete with Undo and an Add entry button; no Day range, drill-down or Export Excel. See 04 §2. |
| Entry editor (04 §3) | Edit entry sheet | Matches, plus breaks; lacks note, validation messages, overlap warning, undo. Built 2026-12-10 with the sheet's rows and Delete button, full screen on phones and a dialog on wide windows (the spec) instead of a bottom sheet, with the spec's note, validation, Ends next day and Undo; no breaks (conflict 2). See 04 §3. |
| Schedule (04 §4) | Settings → Target hours, Working days, Week start | Different model (flat targets instead of per-weekday times). Built 2026-12-10 to the spec: per-weekday start, end and break in an editor opened from Settings; week start chips on the Settings tab as in the design. Redesigned 2026-12-16 to the "week at a glance" design settled in Claude Design on 2026-12-15 ([canvas](https://claude.ai/artifact/BcUHuBw3tyKZUDKvKiSjCe)): a week card with the total, the effective date and working-day toggles, a timeline of the week, a day sheet with Start, End and Break tiles, and a minimal Copy to dialog; see 04 §4. Conflict 1 still open. |
| Settings (04 §5) | Settings tab | Design has week start and time format; reminders and CSV export are not designed. |
| Not in spec | Calendar tab and day-off types | New feature. Answers spec open question 3 (paid days off). |
| F6 CSV export | Export Excel (.xlsx) | Different format. |
| F2 clock in/out | Clock in, Pause, Resume, Clock out | Design adds breaks inside an entry. Adopted 2026-12-25 in the Today spec, [today.md](../specs/timer/today.md). |

## Gaps and conflicts

Decisions needed (the design's choice is listed first):

1. **How work hours are set.** Design: one daily target, one weekly target and a set of working days. Spec: start time, end time and break per weekday, versioned by date. The design is simpler and allows different weekly and daily totals; the spec knows the expected start and end (needed for reminders, F7) and gives a different length per weekday. A blend is possible: per-weekday hours as targets, with optional start/end only for reminders.
2. **Breaks.** Decided 2026-12-25: breaks are recorded inside an entry and subtracted; see the Today spec, [today.md](../specs/timer/today.md). Storage, the entry editor and Timesheet need their own spec, `timer/breaks.md`, before anything is built.
3. **Days off.** Design has typed days off (public holiday, vacation, sick, personal) that can lower targets. The spec has none. Needs a `day_off` table and target rules.
4. **Export format.** Design: Excel `.xlsx`. Spec: CSV. Writing xlsx in Kotlin Multiplatform needs a small writer (xlsx is a zip of XML, as the prototype does) or a library.
5. **Navigation.** Decided 2026-12-10: the design's 4 tabs (Timer, Timesheet, Calendar, Settings). The schedule lives under Settings. What Calendar shows is still tied to conflict 3.
6. **Defaults.** Design: week starts Sunday and works Sunday to Thursday. Spec: Monday and Monday to Friday. Best taken from the device locale with the user able to change it.
7. **Monthly target.** In the prototype's data but not in its UI. Decide whether months have a target or just show average per day.

Spec features missing from the design (keep them, design them later):

- Note per entry.
- Validation messages (end before start, over 24 h), overlap warning, "ends next day" for entries past midnight.
- Undo after delete (the design deletes at once).
- Prompt when an entry has run more than 16 hours.
- "Edited by hand" marker on entries.
- Reminders (F7) and their settings.
- A designed dark theme (the app has a derived one for now), and larger text sizes.
- Empty state for a brand-new user (the prototype always shows seeded data).

Design features missing from the spec (to add if accepted):

- 12/24-hour time format setting.
- Day range in Timesheet and drill-down between ranges.
- Keypad sheet with presets for target hours.

Smaller notes:

- The prototype stores times as seconds since midnight per date, so it cannot represent entries past midnight or time zone changes. Keep the spec's instant-plus-zone model.
- The prototype allows clocking in only on today's date; keep that.
- The name "Clock" and id `qa.applab.clock` in the prototype are placeholders. The app stays BareMinimum, `dev.ridill.bareminimum`.
