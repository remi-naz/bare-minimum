---
title: Today  
type: feature-flow  
area: timer  
area_code: TODAY  
status: approved  
version: 1.7  
owner: Remijius  
related:  
  - schedule/week-schedule.md  
created: 2026-12-24  
updated: 2027-01-02  
approved: 2027-01-02  

---

# Today

## Purpose

The user clocks in or out with one tap, and sees whether they have worked the hours they are supposed to today and this week. Today is the first screen of the app and the start of the Timer tab.

This spec started from the screen as built and follows the developer's design of 2026-12-24, which adds breaks, extra time and an earlier clock-out time. The app has extra time and the earlier clock-out time. Breaks are on the screen, but their storage is not built yet.

## Scope

- The Today screen, the start destination of the Timer tab.
- Clocking in and out.
- Taking a break and resuming.
- Extra time this week, and the earlier clock-out time it allows.
- The note of the running entry.
- Worked against expected time for today and for the current week.
- The list of today's entries, and the ways into the entry editor.
- The prompt for an entry that has run longer than 16 hours.
- The hint to set work hours.

## Out of scope

- The entry editor itself: its fields, validation, delete and Undo (`docs/04-screens.md` §3).
- Setting the schedule and choosing which version applies (`schedule/week-schedule.md`).
- The per-day breakdown of the week, which is on the Timesheet tab (`docs/04-screens.md` §2).
- The tab bar and back behaviour between tabs (ARCH-48).
- How breaks are stored, how other screens count them, and adding or changing a break in the entry editor. These get their own spec, `timer/breaks.md`, which is a draft. It must be approved before breaks are built. Until then the Break and Resume buttons cannot store a break; the gap is tracked as BACK-27 in `BACKLOG.md`.
- Browsing other dates and 12-hour times. The design of 2026-12-24 leaves them out.
- Adding the Geist and Geist Mono fonts to the app. The design is drawn with them, but the app does not include them yet.
- Reminders and the home screen widget (Milestone 2).

## Glossary

| Term | Meaning |
|---|---|
| Entry | One stretch of worked time, with a start, an end and a note. |
| Running entry | The one entry that has no end yet. |
| On the clock | A running entry exists and it has no open break. |
| Off the clock | No running entry exists. |
| Entry's day | The local date the entry started on, in the time zone it was recorded in. |
| Today | The current local date in the device's time zone. |
| Current week | The seven days containing today, starting from the week start setting. |
| Worked time | The time covered by a day's entries, without their breaks. Overlapping time counts once. |
| Expected time | The hours the schedule version in force on a day expects. A day off expects 0. |
| Break | A stretch of time inside an entry that does not count as worked. It has a start, and an end once the user resumes. |
| Scheduled break | The unpaid break in the day's schedule. It only lowers the expected time. |
| On break | The running entry has a break with no end yet. |
| Entry's worked time | The entry's time from start to end, or to now while running, minus its breaks. |
| Finished days | The days of the current week before today. |
| Banked time | Worked time minus expected time over the finished days. It can be negative. |
| Extra time | Banked time, plus any time worked over today's expected time. |
| Meter | A card that compares worked time with expected time. |
| Worked clock | The large time in the clock card. |
| Clock card | The top card, with the status, the worked clock, the clock and break buttons, and the note. |
| Long-running entry | A running entry that started more than 16 hours ago. Breaks are not taken off. |

## Requirements

### Clocking in and out

- **REQ-TODAY-001** Tapping Clock in while off the clock creates a running entry. It starts at the moment of the tap, in the device's time zone, with the trimmed text of the note field.
- **REQ-TODAY-002** Tapping Clock out while on the clock or on break sets the running entry's end to the moment of the tap, when the entry started 24 hours ago or less.
- **REQ-TODAY-056** Tapping Clock out on an entry that started more than 24 hours ago opens the entry editor for it. The end is not saved until the user saves there. A waiting note is saved first (REQ-TODAY-060).
- **REQ-TODAY-003** Only one entry can be running. Clocking in while one is already running creates nothing, shows no message, and the screen shows the running entry.
- **REQ-TODAY-004** While a clock in, clock out, break or resume is being saved, tapping the clock button or the break button does nothing.
- **REQ-TODAY-005** Clocking in works on a day with no expected time.
- **REQ-TODAY-006** An entry only ends by a user action. The app never clocks the user out on its own.
- **REQ-TODAY-007** The running time is worked out from the stored start, so it stays right after the app is closed or the phone restarts.
- **REQ-TODAY-008** If the device's clock is before the running entry's start, the entry counts as 0. Clocking out then sets its end equal to its start.

### Breaks

- **REQ-TODAY-035** Tapping Break while on the clock starts a break in the running entry at the moment of the tap.
- **REQ-TODAY-036** Tapping Resume ends the break at the moment of the tap. The same entry keeps running.
- **REQ-TODAY-037** Clocking out while on break ends the break and the entry at the same moment.
- **REQ-TODAY-038** An entry can have any number of breaks. Only one can be open at a time.
- **REQ-TODAY-061** A tap that no longer applies stores nothing and shows no message, and the screen shows the real state: a Break tap while already on break, a Resume tap while not on break, and a Clock out, Break or Resume tap after the running entry was already ended or deleted. Examples: Break tapped twice quickly starts one break; Clock out tapped twice quickly ends the entry once, and the second tap does nothing.
- **REQ-TODAY-039** Break time does not count as worked in the worked clock, the meters or the entry's duration. Example: 13:10 to 15:20 with an 8 minute break counts 2h 2m.
- **REQ-TODAY-040** While on break, the running entry adds no worked time.
- **REQ-TODAY-041** An open break is worked out from its stored start, so it stays right after the app is closed or the phone restarts.
- **REQ-TODAY-049** The scheduled break never changes worked time. It is already taken off the expected time, so no break is taken off twice.
- **REQ-TODAY-050** The length of a break counts up from its start. Nothing counts down to the scheduled break, and nothing happens when a break grows longer than it.
- **REQ-TODAY-051** A break the user does not record counts as worked time. The app never adds a break on its own.

Examples for a day scheduled 09:00 to 17:00 with a 30 minute break, which expects 7h 30m. The user is clocked in from 09:00 to 17:00:

| Breaks recorded | Worked | Today meter |
|---|---|---|
| 30m | 7h 30m | Target met |
| 45m | 7h 15m | 15m to go |
| None | 8h | 30m over |

### Extra time

- **REQ-TODAY-042** Extra time is banked time plus any time worked over today's expected time. Example: 5 minutes short over the finished days and 35 minutes over today give 30m.
- **REQ-TODAY-043** Extra time shows only when it is 1 minute or more.
- **REQ-TODAY-044** The earlier clock-out time is now, plus what is left of today's expected time, minus the banked time. It rounds up to a whole minute. Example: at 15:30 with 1h 42m left and 17m banked, it is 16:55.
- **REQ-TODAY-062** The earlier clock-out time is shown in the phone's current time zone, because the user compares it with the phone's clock.
- **REQ-TODAY-045** The earlier clock-out time shows only while on the clock or on break, when banked time is 1 minute or more and today's expected time is not met yet. It is hidden while the running entry started on an earlier day.
- **REQ-TODAY-057** When the banked time covers all that is left of today's expected time, "You can clock out now" shows in place of the earlier clock-out time, under the same conditions (REQ-TODAY-045, REQ-TODAY-047).
- **REQ-TODAY-052** Extra time counts the current week only. It starts from zero on the first day of each week.
- **REQ-TODAY-046** While on break, the earlier clock-out time moves later by one minute each minute.
- **REQ-TODAY-047** Extra time and the earlier clock-out time are both hidden while the long-running banner shows.

### Note

- **REQ-TODAY-009** The note is optional. A note typed while off the clock is saved with the next clock in.
- **REQ-TODAY-059** A note typed while off the clock is still in the field after the system ends the app in the background.
- **REQ-TODAY-010** A note edited while on the clock or on break is saved to the running entry 500 ms after the last keystroke, with leading and trailing spaces removed.
- **REQ-TODAY-011** Clocking out saves the note field's current text, even when the 500 ms have not passed.
- **REQ-TODAY-012** Changing the note on Today does not mark the entry as edited by hand.
- **REQ-TODAY-013** The note field is empty after a successful clock out.
- **REQ-TODAY-014** While on the clock or on break, the note field shows the running entry's stored note, or the user's newer text that is not saved yet.
- **REQ-TODAY-054** The latest change to the running entry's note wins, whether it was made on Today or in the entry editor. Clocking out never brings back an older note.
- **REQ-TODAY-055** The note field also empties when the running entry is ended or deleted outside Today.
- **REQ-TODAY-063** Text typed off the clock that is still in the note field when a running entry appears without a Clock in on Today (an Undo of a clock out, or a Clock in that finds an entry already running, ERR-TODAY-001) is saved to that entry 500 ms after it appears, with leading and trailing spaces removed, and replaces its stored note. An empty field saves nothing, and the field shows the entry's stored note (REQ-TODAY-014).
- **REQ-TODAY-060** Opening the running entry in the entry editor while a note save is still waiting saves the note first, so the editor shows the latest text. This applies to tapping its row, Fix end time and Clock out after 24 hours. If that save fails, the error of ERR-TODAY-006 shows, the field keeps the typed text, and the editor still opens. The error shows on Today and goes away when Today leaves the screen: where the editor replaces Today, on a phone, it is no longer shown once the editor opens; where the editor is a dialog over Today, in a wide window, it stays for its full time. The typed text stays in the field either way.

### Totals

- **REQ-TODAY-015** Today's worked time is the worked time of the entries whose day is today. The running entry counts up to now.
- **REQ-TODAY-016** An entry that crosses midnight counts whole on the day it started. Example: clocked in yesterday at 22:00 and out today at 02:00 adds 4h to yesterday and 0 to today.
- **REQ-TODAY-017** Overlapping entries on the same day count their shared time once. Example: 09:00 to 12:00 and 11:00 to 13:00 give 4h.
- **REQ-TODAY-018** The week's worked time is the sum of the worked time of each day in the current week.
- **REQ-TODAY-019** The week's expected time is the sum of the expected time of all seven days, including the days still to come.
- **REQ-TODAY-020** A change to the entries, the schedule or the week start setting updates the totals without reopening the screen.
- **REQ-TODAY-053** The worked clock shows today's worked time. While the running entry started on an earlier day, it shows that entry's own worked time instead. Example: clocked in yesterday at 22:00 with no breaks, at 01:00 it shows `03h:00m:00s` and the Today meter shows 0m.

### Time passing

- **REQ-TODAY-021** While on the clock or on break, and visible, the screen recalculates its times every second.
- **REQ-TODAY-022** While off the clock and visible, the screen recalculates its times on every whole minute. At midnight it moves to the new day, and to the new week when one begins.
- **REQ-TODAY-048** Nothing ticks in the background. The recalculation in REQ-TODAY-021 and REQ-TODAY-022 stops at most 5 seconds after the screen is no longer visible: another screen or tab is open, or the app is in the background or closed. The 5 seconds keep it running through a screen rotation.
- **REQ-TODAY-023** When the screen opens or becomes visible again, it first works out today's date and all times from the stored entries, their breaks and the current moment. During a running entry it then ticks every second while it stays visible. Example: clocked in at 09:00 with no breaks and the app closed at 09:05, opening it at 11:30 shows `02h:30m:00s` at once.
- **REQ-TODAY-024** A change of the device's time zone changes which date is today at the next recalculation. Existing entries keep their day and their shown times.

### Today's entries

- **REQ-TODAY-025** The list shows every entry whose day is today, ordered by start time, earliest first. Entries with the same start are listed in the order they were added. The running entry is included.
- **REQ-TODAY-026** Tapping an entry opens the entry editor for it.
- **REQ-TODAY-027** Tapping "Add manually" opens the entry editor to add an entry for today.

### Long-running entry

- **REQ-TODAY-028** The long-running banner shows while the running entry has run for more than 16 hours. At exactly 16 hours it does not show.
- **REQ-TODAY-029** Fix end time opens the entry editor for the running entry. The banner stays until the entry is ended or changed to 16 hours or less.
- **REQ-TODAY-030** Keep running hides the banner for that entry until it ends. The entry keeps running.
- **REQ-TODAY-058** The banner stays hidden after the system ends the app in the background. It may show again after the user closes the app and reopens it.

### Schedule hint

- **REQ-TODAY-031** The schedule hint shows while the default schedule from 2000-01-01 is the only version (REQ-SCHED-040, `schedule/week-schedule.md`). It goes away once the user saves a schedule.

## Preconditions

- **REQ-TODAY-032** Today opens when the app starts, with no sign-in, permission or set-up needed first.

## Flow

1. The user opens the app. The screen loads and shows "Off the clock", the worked clock and the two meters.
2. Optionally, the user types a note.
3. The user taps Clock in. The status changes to "On the clock since 09:02", the button splits into Clock out and Break, and the entry appears in the list as Running.
4. The worked clock and the meters count up.
5. Optionally, the user taps Break. The status changes to "On break since 15:12", the worked clock stands still, and Break becomes Resume. Tapping Resume starts the clock again.
6. The user taps Clock out. The status returns to "Off the clock", the entry shows its end, and the note field is empty.

```mermaid
flowchart TD
  A[App opens] --> B[Loading]
  B --> C[Off the clock]
  B --> D[On the clock]
  C -- Clock in --> E[Saving clock in]
  E -- saved --> D
  E -- already running --> D
  D -- Break --> I[On break]
  I -- Resume --> D
  I -- Clock out --> F[Saving clock out]
  D -- Clock out --> F
  F -- saved --> C
  D -- more than 16 h --> G[Long-running]
  G -- Keep running --> D
  G -- Fix end time --> H[Entry editor]
  G -- Clock out --> F
  G -- Clock out after 24 h --> H
  H -- end saved --> C
  H -- cancelled --> G
```

## States

| ID | State | Shown to the user | Allowed actions |
|---|---|---|---|
| STATE-TODAY-001 | Loading | A loading indicator in the centre, nothing else. | Switch tabs |
| STATE-TODAY-002 | Off the clock | Status "Off the clock", Clock in, note field, meters, today's entries. | Clock in, edit the note, open an entry, add an entry |
| STATE-TODAY-003 | On the clock | Status "On the clock since 09:02", Clock out and Break, note field, live totals, today's entries. | Clock out, start a break, edit the note, open an entry, add an entry |
| STATE-TODAY-004 | Long-running | As On the clock or On break, with the banner above the clock card. | As On the clock or On break, plus Fix end time and Keep running |
| STATE-TODAY-005 | Saving | As the state before the tap, with the clock and break buttons disabled. | Everything except those buttons |
| STATE-TODAY-017 | On break | Status "On break since 15:12", Clock out and Resume, note field, totals standing still, today's entries. | Resume, clock out, edit the note, open an entry, add an entry |

## Transitions

| ID | From | Event | Condition | To | Side effects |
|---|---|---|---|---|---|
| STATE-TODAY-006 | Loading | Data read | No running entry | Off the clock | |
| STATE-TODAY-007 | Loading | Data read | Any other running entry, no open break | On the clock | |
| STATE-TODAY-008 | Loading | Data read | Long-running entry, and the banner is not hidden for it (REQ-TODAY-058) | Long-running | |
| STATE-TODAY-009 | Off the clock | Clock in | | Saving | |
| STATE-TODAY-010 | On the clock, On break or Long-running | Clock out | Entry started 24 hours ago or less | Saving | Note saved; an open break ends |
| STATE-TODAY-011 | Saving | Clock in saved, or an entry was already running | | On the clock | |
| STATE-TODAY-012 | Saving | Clock out saved | | Off the clock | Note field emptied |
| STATE-TODAY-013 | On the clock or On break | Time passes | Entry has run more than 16 hours, and Keep running was not tapped for it | Long-running | |
| STATE-TODAY-014 | Long-running | Keep running | | On the clock or On break, as before | |
| STATE-TODAY-015 | On the clock, On break or Long-running | The running entry is ended or deleted elsewhere in the app | | Off the clock | Note field emptied |
| STATE-TODAY-016 | Off the clock | Undo restores a deleted running entry | | On the clock, On break or Long-running | |
| STATE-TODAY-018 | Loading | Data read | Any other running entry, with an open break | On break | |
| STATE-TODAY-019 | On the clock | Break | | On break | Break stored; Saving in between |
| STATE-TODAY-020 | On break | Resume | | On the clock | Break end stored; Saving in between |
| STATE-TODAY-021 | On the clock, On break or Long-running | Clock out | Entry started more than 24 hours ago | Unchanged | Entry editor opens; nothing saved |
| STATE-TODAY-022 | Saving | The save fails | | The state before the tap | Error snackbar |

## Validations

| ID | Field | Rule | When checked | Message on failure |
|---|---|---|---|---|
| VAL-TODAY-001 | Note | At most 140 characters. Typed or pasted text past the limit is cut off. | On every change | None; the counter shows 140/140 (UI-TODAY-009) |

## Error cases

| ID | Cause | What the user sees | What the system does | Recovery |
|---|---|---|---|---|
| ERR-TODAY-001 | An entry is already running when the clock in is saved | The running entry; no message | Creates nothing | None needed |
| ERR-TODAY-002 | Storage error on clock in | Error snackbar "Couldn’t clock in. Try again." | Stores nothing, stays off the clock, keeps the note | Tap Clock in again |
| ERR-TODAY-003 | Storage error on clock out | Error snackbar "Couldn’t clock out. Try again." | The entry and any open break keep running, keeps the note | Tap Clock out again |
| ERR-TODAY-004 | Storage error on Break | Error snackbar "Couldn’t start the break. Try again." | Stays on the clock | Tap Break again |
| ERR-TODAY-005 | Storage error on Resume | Error snackbar "Couldn’t resume. Try again." | Stays on break | Tap Resume again |
| ERR-TODAY-006 | Storage error while saving the note | Error snackbar "Couldn’t save the note. Try again." | Keeps the typed text in the field | Change the note again, or clock out |

## UI

- Design: ["Today screen design"](https://claude.ai/artifact/N7zXTVfY8aaVfcCHNd4aHy) in Claude Design, as of 2026-12-24. Its first two rows are the design, light and dark. The boards named "Your original" are for comparison only. Where the design and this spec differ, this spec wins.
- It replaces the Timer tab of the old prototype (`docs/design/prototype/`) for this screen.

```text
+--------------------------------------+
| Still clocked in since ...?          |  only when long-running
|          Keep running   Fix end time |
+--------------------------------------+
|       (o) On the clock since 09:02   |
|             05h:48m:12s              |
|  [       Clock out      ][  Break ]  |
|  You can clock out at 16:55,         |  only with banked time
|  17m early                           |
|   Set your work hours in Settings.   |  only with the default schedule
|  [ What are you working on?        ] |
+--------------------------------------+
| Today            | This week  (+17m) |
| 5h 48m of 7h 30m | 21h 5m of 37h 30m |
| ======----       | =====-----        |
| 1h 42m to go     | 16h 25m to go     |
+--------------------------------------+
| Today’s entries       + Add manually |
| 09:02 – 12:30               3h 28m > |
| Planning                             |
+--------------------------------------+
| 13:10 – Running             2h 20m > |
| Code review                          |
+--------------------------------------+
```

### Order and layout

- **UI-TODAY-001** The screen shows, top to bottom: the long-running banner when it applies, the clock card, the two meters side by side, or one above the other when a meter's text does not fit in half the width, then today's entries.
- **UI-TODAY-002** The content scrolls, is at most 600 dp wide, and is centred on wider windows. There is no top app bar.

### Clock card

- **UI-TODAY-003** The status pill reads "Off the clock" in grey, "On the clock since 13:10" in green, or "On break since 15:12" in amber.
- **UI-TODAY-004** The start time reads "09:02" when the entry started today, "yesterday 18:40" when it started yesterday, and "2026-12-07 18:40" when earlier.
- **UI-TODAY-040** The break start in the status pill follows UI-TODAY-004: "On break since yesterday 23:50" when the break started yesterday.
- **UI-TODAY-005** The worked clock shows hours, minutes and seconds with at least two digits each, as `05h:48m:12s`. The letters are smaller than the digits and grey. With 100 hours or more, every hour digit shows.
- **UI-TODAY-006** Off the clock, one full-width button reads "Clock in" with a play icon, in the primary colour.
- **UI-TODAY-024** On the clock, a split button of the same width shows "Clock out" with a stop icon, in the error colour, and "Break" with a pause icon, in amber. When the two labels do not fit side by side without breaking a word, the buttons are two full-width pills, Clock out above Break.
- **UI-TODAY-025** On break, "Break" becomes "Resume" with a play icon, in the light green of `primaryContainer`, and is fully round. "Clock out" stays as it is. Where the buttons are stacked (UI-TODAY-024), Resume is a full-width pill below Clock out, as tall as Clock out, and the two stay stacked when a break starts or ends.
- **UI-TODAY-026** The buttons are at least 56 dp tall.
- **UI-TODAY-027** The earlier clock-out time reads "You can clock out at 16:55, 17m early" under the buttons, where "17m" is the banked time.
- **UI-TODAY-007** The schedule hint "Set your work hours in Settings." shows under the buttons while REQ-TODAY-031 applies. It is plain text and cannot be tapped. It comes after the earlier clock-out time when both show.
- **UI-TODAY-008** The note field is a single line labelled "What are you working on?".
- **UI-TODAY-009** A counter such as "120/140" shows under the note field from 120 characters.

### Meters

- **UI-TODAY-010** Each meter shows its title ("Today" or "This week"), the worked time, "of" and the expected time, a bar, and the difference. With no expected time, the "of" part is left out.
- **UI-TODAY-028** Extra time shows as a green pill such as "+17m" in the top corner of the This week meter.
- **UI-TODAY-011** The difference reads "1h 42m to go" below the expected time, "35m over" above it, and "Target met" when both are equal in whole minutes. The same rule holds for both meters: 38h of 37h 30m this week reads "30m over", not "Target met" as drawn.
- **UI-TODAY-039** The difference is the expected time minus the worked time, each in whole minutes, so "0m to go" never shows. Example: 7h 29m 40s of 7h 30m reads "1m to go".
- **UI-TODAY-012** With no expected time, the difference reads "No hours scheduled today" or "No hours scheduled this week", even when time was worked.
- **UI-TODAY-013** The bar fills in ink below the expected time and turns primary once it is met. Time over it shows as a separate red segment after a 4 dp gap, at least 8 dp wide.
- **UI-TODAY-029** While on the clock, the filled part of a bar below the expected time is a moving wave. Off the clock, on break, or once the time is met, it is flat.
- **UI-TODAY-030** The wave is only on Today. The same bar on Timesheet stays flat.
- **UI-TODAY-014** With no expected time, the bar is empty when nothing was worked and full in the error colour when something was.

### Today's entries

- **UI-TODAY-015** The heading "Today’s entries" has the "Add manually" button beside it.
- **UI-TODAY-031** Each entry is its own segmented list item (Material 3 `SegmentedListItem`) in one group, with the list item's own gap and segmented shapes instead of divider lines, and a chevron at the end.
- **UI-TODAY-016** Each row shows the start and end ("09:02 – 12:30"), the note on one line, "Edited by hand" when it applies, and the duration ("3h 28m").
- **UI-TODAY-017** The running entry shows "Running" in place of its end. An end on a later date shows "+1 day" after it.
- **UI-TODAY-032** An entry with breaks shows their number and total length after the note, as "Code review · 1 break, 8m" or "2 breaks, 43m" without a note. An open break counts up to now.
- **UI-TODAY-018** Row times are in the time zone the entry was recorded in.
- **UI-TODAY-019** "Edited by hand" shows on entries added by hand and on entries changed in the editor.
- **UI-TODAY-020** With no entries today, the list reads "Clock in to start tracking." While the running entry started on an earlier day, it reads "No entries started today."

### Long-running banner

- **UI-TODAY-021** The banner reads "Still clocked in since yesterday 18:40?", with the start time as in UI-TODAY-004, and has two buttons of equal width: Keep running, outlined, and Fix end time, filled.

### Motion

- **UI-TODAY-033** On clock in, the button turns red and splits, and Break slides open from the end. Clock out plays the same in reverse. Where the buttons are stacked (UI-TODAY-024), the button turns red but stays a pill, and the row grows downwards to uncover Break below it.
- **UI-TODAY-034** On Break and Resume, the break button changes its shape, colour and label, and the wave settles flat or rises again.
- **UI-TODAY-035** Each digit of the worked clock rolls when it changes. Digits that stay the same do not move.
- **UI-TODAY-036** A new entry slides into the list. The banner and the earlier clock-out time open and fold away.
- **UI-TODAY-037** A pressed button tightens its corners. In the split button, the pressed part's inner corners grow from 4 dp to 12 dp. Where the buttons are stacked (UI-TODAY-024), all four corners of the pressed pill tighten.

### Colour

- **UI-TODAY-038** Cards and entry rows use the `surfaceContainerLow` role, so in the dark theme they are lighter than the screen behind them.

### Format

- **UI-TODAY-022** Times of day use the 24-hour clock (`09:02`).
- **UI-TODAY-023** Durations outside the worked clock show whole hours and minutes, rounded down, and leave out a zero part: `5h 48m`, `8h`, `35m`, `0m`.

## Data

- **REQ-TODAY-033** The screen reads the running entry, the entries of the current week, their breaks, the schedule versions and the week start setting.
- **REQ-TODAY-034** The screen writes only on clock in, on clock out, on break, on resume and when the running entry's note changes.

## Copy

| Key | Text | Final? |
|---|---|---|
| `today_status_off` | Off the clock | Yes |
| `today_status_on` | On the clock since %1$s | Yes |
| `today_status_break` (new) | On break since %1$s | Yes |
| `today_since_yesterday` | yesterday %1$s | Yes |
| `today_since_date` | %1$s %2$s | Yes |
| `today_clock_in` | Clock in | Yes |
| `today_clock_out` | Clock out | Yes |
| `today_break` (new) | Break | Yes |
| `today_resume` (new) | Resume | Yes |
| `today_earlier_clock_out` (new) | You can clock out at %1$s, %2$s early | Yes |
| `today_clock_out_now` (new) | You can clock out now | Yes |
| `today_extra` (new) | +%1$s | Yes |
| `today_entry_breaks` (new) | %1$d break, %2$s / %1$d breaks, %2$s | Yes |
| `today_note_label` | What are you working on? | Yes |
| `today_note_counter` | %1$d/%2$d | Yes |
| `today_schedule_hint` | Set your work hours in Settings. | Yes |
| `today_meter_today` | Today | Yes |
| `today_meter_week` | This week | Yes |
| `today_meter_of_expected` | of %1$s | Yes |
| `today_to_go` | %1$s to go | Yes |
| `today_over` | %1$s over | Yes |
| `today_target_met` | Target met | Yes |
| `today_no_hours_today` | No hours scheduled today | Yes |
| `today_no_hours_week` | No hours scheduled this week | Yes |
| `today_entries_title` | Today’s entries | Yes |
| `today_add_manually` | Add manually | Yes |
| `today_entries_empty` | Clock in to start tracking. | Yes |
| `today_entries_empty_running` (new) | No entries started today. | Yes |
| `today_clock_in_failed` (new) | Couldn’t clock in. Try again. | Yes |
| `today_clock_out_failed` (new) | Couldn’t clock out. Try again. | Yes |
| `today_break_failed` (new) | Couldn’t start the break. Try again. | Yes |
| `today_resume_failed` (new) | Couldn’t resume. Try again. | Yes |
| `today_note_failed` (new) | Couldn’t save the note. Try again. | Yes |
| `today_long_running` | Still clocked in since %1$s? | Yes |
| `today_fix_end_time` | Fix end time | Yes |
| `today_keep_running` | Keep running | Yes |

## Non-functional

### Performance

- Not applicable, because the screen loads one week of entries, and no work grows with the user's history.

### Accessibility

- **A11Y-TODAY-001** A screen reader announces the status when it changes on clock in, clock out, break and resume. It never announces the ticking time by itself.
- **A11Y-TODAY-002** Durations are read in words: "5 hours 48 minutes". The worked clock includes seconds: "5 hours 48 minutes 12 seconds".
- **A11Y-TODAY-003** Each meter is read as one item: its title, worked time, expected time and difference.
- **A11Y-TODAY-004** Every button and entry row is a touch target at least 48 dp tall.
- **A11Y-TODAY-005** The bar's colour is never the only signal: the difference is always written in words.
- **A11Y-TODAY-006** "Today’s entries" is a heading for screen readers.
- **A11Y-TODAY-007** The break button is read as "Start break" or "Resume".
- **A11Y-TODAY-008** The extra time pill is read as "17 minutes extra this week".
- **A11Y-TODAY-009** With the system's reduced motion setting on, every change is instant and the wave stands still.
- **A11Y-TODAY-010** At 200% font size no text on the screen is cut off: cards, buttons and rows grow taller instead. The worked clock is the one exception to growing: it stays on one line and its text scales down until it fits the card's width.

### Security and privacy

- Not applicable, because entries and notes stay on the device and are never sent anywhere (ARCH-04).

### Translations and locales

- Not applicable, because the app is English only. All text comes from the app's string resources.

### Analytics and logging

- Not applicable, because the app has no analytics and no network calls (ARCH-04).

### Offline and sync

- Not applicable, because the app is local only, with no backend or sync.

## Open questions

None.

## Accepted risks

- A user who takes a break and forgets to record it gets extra time they did not earn (REQ-TODAY-051). Accepted 2026-12-25 by the developer ("This is fine. Let it be."), because the app cannot know whether a break was taken.

## Changelog

| Version | Date | Change | IDs added / changed / removed |
|---|---|---|---|
| 0.1 | 2026-12-24 | First draft, from the screen as built | |
| 0.2 | 2026-12-24 | Follows the developer's design of 2026-12-24: breaks, extra time, earlier clock-out time, split button, wavy meters, motion | Added REQ-TODAY-035 to 047, STATE-TODAY-017 to 020, UI-TODAY-024 to 038, A11Y-TODAY-007 to 009. Changed REQ-TODAY-002, 004, 010, 014 and 021, REQ-TODAY-034, STATE-TODAY-003 to 005, 007, 010 and 013 to 016, UI-TODAY-003, 005 to 007, 013 and 021, A11Y-TODAY-001 |
| 0.3 | 2026-12-25 | The developer's rule: no ticking in the background; times are worked out from the stored start on opening | Added REQ-TODAY-048. Changed REQ-TODAY-023 |
| 0.4 | 2026-12-25 | The developer's definition of a break: the timer stops, breaks count up, recorded breaks are not worked time, unrecorded ones are | Added REQ-TODAY-049 to 051. REQ-TODAY-039 confirmed |
| 0.5 | 2026-12-25 | The developer's answers on extra time, the breaks spec, the week meter, clocking out now, entries from an earlier day, failed saves, notes and 24 hours | Added REQ-TODAY-052 to 057, STATE-TODAY-021 and 022, ERR-TODAY-002 to 006. Changed REQ-TODAY-002, 014 and 045, STATE-TODAY-010, UI-TODAY-011 and 020 |
| 0.6 | 2026-12-25 | The developer's answers to the last open questions; none are left | Added REQ-TODAY-058 and 059, UI-TODAY-039, A11Y-TODAY-010. Changed REQ-TODAY-030, 033, 045 and 057, STATE-TODAY-007, 008, 015 and 018, UI-TODAY-007 |
| 1.0 | 2026-12-25 | Approved by the developer | REQ-TODAY-001 to 059, STATE-TODAY-001 to 022, VAL-TODAY-001, ERR-TODAY-001 to 006, UI-TODAY-001 to 039, A11Y-TODAY-001 to 010 |
| 1.1 | 2026-12-25 | Gaps found while writing the tech spec, answered and approved by the developer | Added REQ-TODAY-060 to 062, UI-TODAY-040. Changed REQ-TODAY-025 |
| 1.2 | 2026-12-25 | Gaps found while designing the tests, answered by the developer: every way into the editor saves a waiting note, and the editor opens even if that save fails | Changed REQ-TODAY-056, 060 |
| 1.2 | 2026-12-25 | Approved by the developer | REQ-TODAY-056, 060 |
| 1.3 | 2026-12-26 | Entries use Material 3 segmented list items, so the 2 dp gap is the component's own | Changed UI-TODAY-031 |
| 1.4 | 2026-12-26 | Gaps found by the spec verification, answered by the developer: the note error stays over the editor, typed text is saved when an entry appears another way, stale Clock out, Break and Resume taps do nothing, the worked clock shrinks to fit at large font sizes. UI-TODAY-025, 033, 034 and 037 stay as they are until the custom split button is designed | Added REQ-TODAY-063. Changed REQ-TODAY-060, 061, A11Y-TODAY-010. Out of scope cites BACK-27 for the missing break storage |
| 1.4 | 2026-12-26 | Approved by the developer, together with the v1.3 change to UI-TODAY-031 | REQ-TODAY-060, 061, 063, A11Y-TODAY-010, UI-TODAY-031 |
| 1.5 | 2026-12-28 | The note error belongs to Today's own screen, so it goes away when the editor replaces Today. Decided by the developer when Today moved to the app scaffold | Changed REQ-TODAY-060 |
| 1.5 | 2026-12-28 | Approved by the developer | REQ-TODAY-060 |
| 1.6 | 2026-12-28 | Two stale statements fixed to match the built app: extra time and the earlier clock-out exist, and a draft breaks spec exists | Purpose, Out of scope |
| 1.6 | 2026-12-28 | Approved by the developer | None beyond the 1.6 wording fixes |
| 1.7 | 2027-01-02 | At a narrow width or a large font size, the buttons and the meters are stacked instead of breaking words (A11Y-TODAY-010). Decided by the developer; the spec waits for approval | Changed UI-TODAY-001, 024, 025, 033, 037 |
| 1.7 | 2027-01-02 | Approved by the developer | UI-TODAY-001, 024, 025, 033, 037 |
