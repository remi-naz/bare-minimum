---
title: Week schedule  
type: feature-flow  
area: schedule  
area_code: SCHED  
status: approved  
version: 1.3  
owner: Remijius  
related: []  
created: 2026-12-24  
updated: 2027-01-02  
approved: 2027-01-02  

---

# Week schedule

## Purpose

The user sets the hours they are expected to work on each weekday, once, so Today and Timesheet can say whether they are over or under. The Schedule screen shows the whole week at a glance: which days are working days, each day's start, end and break, and the weekly total. A save applies from the first day of the current week, so this week's totals match the new hours and earlier weeks keep the hours that applied then.

## Scope

- The Schedule screen, opened from the "Work schedule" row on the Settings tab.
- Turning weekdays into working days or days off.
- Editing a working day's start, end and break in the day sheet.
- Copying one day's hours to other days.
- The weekly total, the working-day count and the date the changes apply from.
- Saving a new schedule version, and discarding unsaved edits.
- Storing the default schedule on first launch.
- Keeping edits across process death.

## Out of scope

- How Today, Timesheet and the entry editor use the stored schedule (product spec F3, F4, F5).
- The week start setting on the Settings tab. This spec only reads it.
- How versions are stored and looked up (ADR 0009, `docs/03-data-model.md`).
- Flat daily or weekly targets, the keypad sheet and 12-hour times from the design (design conflict 1).
- Days off on specific dates and holidays (Calendar tab, design conflict 3).
- Shifts that cross midnight.

## Glossary

| Term | Meaning |
|---|---|
| Weekday | One of the seven days of the week, Monday to Sunday. |
| Working day | A weekday the user is expected to work. It has a start, an end and a break. |
| Day off | A weekday with no expected hours. It expects 0. |
| Day hours | A weekday's start time, end time and break. |
| Shift | The time from a day's start to its end. |
| Expected hours | For a working day: shift minus break. For a day off: 0. |
| Weekly total | The sum of the expected hours of all seven weekdays. |
| Week start | The first day of the week, from Settings (Monday by default). |
| Schedule version | A stored set of seven weekdays with the date it takes effect from. |
| Effective date | The date a save takes effect: the first day of the week containing today. |
| Draft | The edits on screen that are not saved yet. |
| Saved schedule | The schedule version in force today. |
| Day sheet | The bottom sheet that edits one working day's hours. |
| Break dialog | The dialog that edits one working day's break. |
| Copy dialog | The dialog that copies one day's hours to other days. |

## Requirements

### Loading

- **REQ-SCHED-001** On open, the draft starts from the saved schedule, the version in force today, including the stored day hours of its days off. When the saved schedule is the default version effective 2000-01-01 (REQ-SCHED-039), its days off load with no day hours, because their stored times are only placeholders.
- **REQ-SCHED-002** When no version is stored, the draft starts from the default schedule: Monday to Friday working, 09:00 to 17:00 with a 30 minute break, Saturday and Sunday off with no day hours.
- **REQ-SCHED-003** A change to the stored schedule while the screen is open does not replace the draft.

### Working days

- **REQ-SCHED-004** Tapping a weekday's toggle in the week card turns it into a working day or a day off in the draft, without opening the day sheet.
- **REQ-SCHED-005** A day turned off and back on in the same draft keeps the day hours it had.
- **REQ-SCHED-006** A day turned on that has no day hours in the draft (neither stored nor set in this visit) gets the day hours shared by the most working days in the draft. When two or more sets of day hours are shared by the same, highest number of working days, it gets the day hours of the first of those days in week order, starting from the week start setting. With no working day in the draft, it gets 09:00 to 17:00 with a 30 minute break.
  Example: with week start Monday, Monday and Tuesday at 08:00 to 12:00 and Thursday and Friday at 09:00 to 17:00, a day turned on gets 08:00 to 12:00.

### Day order

- **REQ-SCHED-034** Every list of weekdays on the screen starts from the week start setting and runs through the next six days. This covers the week card's toggles, the timeline rows and the copy dialog's toggles. Example: with Monday as the week start the order is Mo Tu We Th Fr Sa Su; with Sunday it is Su Mo Tu We Th Fr Sa; with Saturday it is Sa Su Mo Tu We Th Fr.
- **REQ-SCHED-038** When the week start setting changes while the screen is open, the order and the effective date follow it at once, and the draft is kept.

### Day hours

- **REQ-SCHED-007** Tapping a working day's row in the timeline opens the day sheet for that day.
- **REQ-SCHED-008** In the day sheet, tapping Start or End opens the 24-hour time picker at the current value. Confirming sets that time in the draft; cancelling changes nothing.
- **REQ-SCHED-009** In the day sheet, tapping Break opens the break dialog. Confirming sets the break in the draft; cancelling changes nothing.
- **REQ-SCHED-010** A break of 0 minutes is stored as no break.

### Copy to

- **REQ-SCHED-011** The day sheet of a working day shows a "Copy to…" button that opens the copy dialog for that day.
- **REQ-SCHED-042** The "Copy to…" button is disabled while the day fails VAL-SCHED-004 or VAL-SCHED-005, so invalid day hours are never copied.
- **REQ-SCHED-012** The copy dialog lists the other six weekdays as toggles, with none picked when it opens.
- **REQ-SCHED-013** Copy copies the source day's start, end and break to every picked day in the draft, and makes each picked day a working day.
- **REQ-SCHED-014** After Copy, the copy dialog and the day sheet both close.
- **REQ-SCHED-015** Cancel, or dismissing the copy dialog, closes it and changes nothing.

### Totals

- **REQ-SCHED-016** The weekly total is the sum of the draft's expected hours, updated on every change to the draft.
- **REQ-SCHED-017** A working day whose end is at or before its start, or whose break is as long as its shift or longer, counts 0 toward the weekly total.
- **REQ-SCHED-018** The working-day count is the number of working days in the draft.
- **REQ-SCHED-035** A draft with no working days can be saved. Its weekly total is 0h and the count reads "0 working days".

### Saving

- **REQ-SCHED-019** Save stores the draft as a schedule version that takes effect from the effective date.
- **REQ-SCHED-020** The effective date is the first day of the week that contains today, using the current week start setting.
- **REQ-SCHED-037** Save works the effective date out again from the current date and week start at the moment of the tap, and stores the version from that date. If a new week began while the screen was open, the save applies from the new week's first day. The screen does not update the chip on its own when the date changes.
- **REQ-SCHED-021** A save updates the version with the effective date, or adds one, and removes every version that starts after it. Versions that start before it are never changed.
- **REQ-SCHED-022** Save stores the day hours of days off too, so a day turned on later gets them back.
- **REQ-SCHED-036** A day off whose day hours fail VAL-SCHED-004 or VAL-SCHED-005 does not block Save. Its day hours are stored as 09:00 to 17:00 with a 30 minute break.
- **REQ-SCHED-043** A day off with no day hours in the draft (REQ-SCHED-002) is stored with 09:00 to 17:00 and a 30 minute break.
- **REQ-SCHED-023** After a successful save the screen closes.
- **REQ-SCHED-024** A second tap on Save while a save is running starts no second save.

### Leaving

- **REQ-SCHED-025** Back (the arrow or system back) with no unsaved changes closes the screen.
- **REQ-SCHED-026** Back with unsaved changes opens the discard dialog.
- **REQ-SCHED-027** Discard closes the screen without saving. Keep editing closes the dialog and keeps the draft.
- **REQ-SCHED-028** Back while a save is running does nothing.

### Process death

- **REQ-SCHED-029** After process death the screen restores the draft's working days and day hours, the open day sheet, and whether the copy dialog and the discard dialog were open. The break dialog is covered by REQ-SCHED-044 to 046, and the days picked in the copy dialog by REQ-SCHED-047.
- **REQ-SCHED-030** After process death the effective date is worked out again from today, not restored.
- **REQ-SCHED-044** After process death the break dialog is open again when it was open, for the same day. The day sheet is open under it (REQ-SCHED-029).
- **REQ-SCHED-045** After process death the break dialog restores whether it was in the wheels or the typing mode, and the typed minutes exactly as typed, including text that was never confirmed. The wheels open at the break the draft has for that day, not at a value spun to and not confirmed.
- **REQ-SCHED-046** What the break dialog holds is not part of the draft until OK (REQ-SCHED-009). Restoring an open break dialog does not change whether the screen has unsaved changes (STATE-SCHED-009, STATE-SCHED-010). Cancelling or dismissing a restored dialog changes nothing and drops the typed text.
- **REQ-SCHED-047** After process death the copy dialog, when it was open, comes back with the same days picked. The picks are not part of the draft until Copy (REQ-SCHED-013): restoring them does not change whether the screen has unsaved changes (STATE-SCHED-009, STATE-SCHED-010), and Cancel drops them (REQ-SCHED-015).

## Preconditions

- **REQ-SCHED-031** The screen opens from the "Work schedule" row on the Settings tab, pushed on the Settings tab's stack, full screen without the navigation bar.

## Flow

1. The user taps "Work schedule" on the Settings tab. The screen shows a loading indicator, then the week card and the timeline from the saved schedule.
2. The user turns days on or off in the week card. The total, the count and the timeline update.
3. The user taps a working day's row. The day sheet opens with Start, End and Break.
4. The user changes a time or the break. The sheet, the timeline row and the total update.
5. Optionally, the user taps "Copy to…", picks days and taps Copy. The sheet closes and the picked days take the hours.
6. The user taps Save. The draft is stored from the effective date and the screen closes.

```mermaid
flowchart TD
  A[Settings: Work schedule] --> B[Loading]
  B --> C[Viewing: no changes]
  C -- toggle day / edit hours / copy --> D[Editing: has changes]
  D -- edits back to saved --> C
  D -- tap row --> E[Day sheet]
  E -- Copy to --> F[Copy dialog]
  F -- Copy --> D
  F -- Cancel --> E
  E -- dismiss --> D
  D -- Save --> G[Saving]
  G -- success --> H[Closed]
  G -- failure --> I[Snackbar: Couldn't save] --> D
  C -- Back --> H
  D -- Back --> J[Discard dialog]
  J -- Discard --> H
  J -- Keep editing --> D
```

## States

| ID | State | Shown to the user | Allowed actions |
|---|---|---|---|
| STATE-SCHED-001 | Loading | Top app bar with Back, a loading indicator in the centre. | Back |
| STATE-SCHED-002 | Viewing (no changes) | Week card, timeline, hint. No Save button. | Toggle days, tap a working row, Back |
| STATE-SCHED-003 | Editing (has changes) | As Viewing, plus Save in the top app bar, disabled while VAL-SCHED-006 fails. | As Viewing, plus Save when enabled |
| STATE-SCHED-004 | Day sheet open | The sheet over the screen; the day's row highlighted. | Start, End, Break, Copy to, dismiss |
| STATE-SCHED-005 | Copy dialog open | The dialog over the sheet. | Pick days, Copy, Cancel |
| STATE-SCHED-006 | Discard dialog open | "Discard changes?" with Discard and Keep editing. | Discard, Keep editing |
| STATE-SCHED-007 | Saving | As Editing. | None that start a second save |

## Transitions

| ID | From | Event | Condition | To | Side effects |
|---|---|---|---|---|---|
| STATE-SCHED-008 | Loading | Saved schedule read | | Viewing | Draft set from it |
| STATE-SCHED-009 | Viewing | Any draft change | Draft differs from saved | Editing | Save shown |
| STATE-SCHED-010 | Editing | Any draft change | Draft equals saved | Viewing | Save hidden |
| STATE-SCHED-011 | Viewing or Editing | Tap a working row | | Day sheet open | Row highlighted |
| STATE-SCHED-012 | Day sheet open | Drag down, scrim tap, system back | | Previous state | Highlight removed |
| STATE-SCHED-013 | Editing | Save | | Saving | Version written |
| STATE-SCHED-014 | Saving | Write succeeds | | Closed | Settings and Today update from storage |
| STATE-SCHED-015 | Saving | Write fails | | Editing | Snackbar, draft kept |

## Validations

| ID | Field | Rule | When checked | Message on failure |
|---|---|---|---|---|
| VAL-SCHED-001 | Break (typed) | Digits only, at most 3 digits. Empty counts as 0. | On every keystroke | None; other characters are dropped |
| VAL-SCHED-002 | Break | The break must leave a positive expected time: shift minus break is more than 0. OK in the break dialog is disabled otherwise. | On every change in the break dialog | "Break must be shorter than the shift." |
| VAL-SCHED-003 | Break (wheels) | Hours run from 0 to the last whole hour shorter than the shift; minutes run in 5 minute steps. The current break is added to the wheels when it falls between steps. | When the break dialog opens | None |
| VAL-SCHED-004 | Start, End | End must be after start on a working day. | On every change to the day's start or end | "End must be after start." under the day sheet's tiles; Start and End get an error outline |
| VAL-SCHED-005 | Break | The break must be shorter than the shift on a working day. | On every change to the day's start, end or break | "Break must be shorter than the shift." under the day sheet's tiles; Break gets an error outline |
| VAL-SCHED-006 | Whole draft | Save is disabled while any working day fails VAL-SCHED-004 or VAL-SCHED-005. | On every change to the draft | The failing day's row shows "Check hours" (see UI-SCHED-026) |

## Error cases

| ID | Cause | What the user sees | What the system does | Recovery |
|---|---|---|---|---|
| ERR-SCHED-001 | The store rejects a working day whose hours fail VAL-SCHED-004 or VAL-SCHED-005 (only reachable if VAL-SCHED-006 is bypassed) | Error snackbar "Couldn’t save the schedule. Try again." | Stores nothing, keeps the draft | Fix the day and save again |
| ERR-SCHED-002 | Storage error while saving | Error snackbar "Couldn’t save the schedule. Try again." | Stores nothing (one transaction), keeps the draft | Save again |
| ERR-SCHED-003 | Break dialog shows a shift whose end is at or before its start | The note "End must be after start." and OK disabled | Changes nothing | Cancel, fix the times |

## UI

- Design: "week at a glance" settled in Claude Design on 2026-12-15 ([canvas](https://claude.ai/artifact/BcUHuBw3tyKZUDKvKiSjCe)).

### Top app bar

- **UI-SCHED-001** The top app bar shows Back and the title "Work schedule".
- **UI-SCHED-002** Save is a filled button in the top app bar. It shows only while the draft has changes, sliding in from the end and fading out when it goes, and it is disabled while VAL-SCHED-006 fails.

### Week card

- **UI-SCHED-003** The week card shows, top to bottom: "Expected every week" with the effective-date chip; the weekly total in display size with the working-day count ("5 working days"); and one toggle per weekday.
- **UI-SCHED-004** The effective-date chip reads "From Mon 14 Dec", with the effective date. It is not interactive.
- **UI-SCHED-005** The weekly total rolls to its new value, digit by digit, when it changes.
- **UI-SCHED-006** The weekday toggles are one connected button group with a two-letter name per weekday ("Mo Tu We Th Fr Sa Su"), so Saturday and Sunday can be told apart. A working day is filled; a day off is an outline.

### Timeline

- **UI-SCHED-007** The timeline card shows five hour labels on top, then one row per weekday, then a legend with Working, Break and Day off.
- **UI-SCHED-008** A working day's row shows its short name, a bar from start to end on the shared scale with a break mark when it has a break, and its expected hours ("7h 30m").
- **UI-SCHED-026** A working day whose hours fail VAL-SCHED-004 or VAL-SCHED-005 shows an error outline in place of the bar, and "Check hours" in the error colour in place of its hours. Its row can still be tapped.
- **UI-SCHED-009** A day off's row shows a dashed outline in place of the bar, and "Day off". It cannot be tapped.
- **UI-SCHED-010** The scale always covers 06 to 22. It widens to whole hours so the start and end of every working day that passes VAL-SCHED-004 and VAL-SCHED-005 fit; days off and failing days are ignored. An end that is not on the hour rounds up (22:30 counts as 23). The span is then rounded up so the five labels fall on whole hours, the added hours going at the end, and the scale moves earlier when it would end after 24. Examples: a day 05:00 to 17:00 gives 04 to 24; a day 07:00 to 22:30 gives 04 to 24.
- **UI-SCHED-011** While a day's sheet is open, its row is highlighted and its bar has a ring.
- **UI-SCHED-012** "Tap a day to change its hours." shows under the timeline card.

### Day sheet

- **UI-SCHED-013** The day sheet shows the day's full name and "7h 30m expected", then three connected tiles: Start, End and Break. Break shows "None" when there is no break.
- **UI-SCHED-014** The day sheet has no close button. It closes when dragged down, when the scrim is tapped, or with system back.

### Break dialog

- **UI-SCHED-015** The break dialog shows "Break" with the day and its shift ("Wednesday · 09:00 – 17:00"), hour and minute wheels, and a note "You work 7h 30m that day." ("No break. You work 8h." for 0).
- **UI-SCHED-016** A keyboard button switches the wheels to a minutes text field ("Type the break instead"), and back ("Pick the break instead"). The value carries over.

### Copy dialog

- **UI-SCHED-017** The copy dialog shows "Copy Wednesday to", the source hours ("09:00 – 17:00 · 30m break", or "· No break"), one connected row of toggles for the other six days in week order (REQ-SCHED-034) with two-letter names ("Mo", "Tu"), and Cancel and Copy. Copy is enabled only while at least one day is picked.

### Discard dialog

- **UI-SCHED-018** The discard dialog shows "Discard changes?", "Your changes to the schedule will be lost.", Discard and Keep editing.

### Layout

- **UI-SCHED-019** Content is at most 600 dp wide, centred on wide windows, and scrolls under a pinned top app bar.
- **UI-SCHED-020** Times show in 24-hour format (`09:00`) and durations as `7h 30m`.

## Data

- **REQ-SCHED-032** The screen reads the schedule version in force today and the week start setting, and writes one schedule version on save. It writes nothing before Save.
- **REQ-SCHED-039** On every app launch, when no schedule version is stored at all, the app stores the default schedule (REQ-SCHED-002) as a version effective from 2000-01-01. When any version exists, it stores nothing.
- **REQ-SCHED-040** The default schedule's effective date is always 2000-01-01, early enough to cover any entry the user can add. Today's "Set your work hours in Settings." hint relies on it: the hint shows while that is the only version.
- **REQ-SCHED-041** Storing the default schedule does not block launch. If it fails, the app keeps running and tries again on the next launch.
- **REQ-SCHED-033** "Has changes" compares the draft's working days and their day hours with the saved schedule. Edits to the day hours of days off do not count.

## Copy

| Key | Text | Final? |
|---|---|---|
| `schedule_title` | Work schedule | Yes |
| `schedule_save` | Save | Yes |
| `schedule_expected_every_week` | Expected every week | Yes |
| `schedule_effective_from` | From %1$s %2$d %3$s | Yes |
| `schedule_working_days` | %d working day / %d working days | Yes |
| `schedule_tap_hint` | Tap a day to change its hours. | Yes |
| `schedule_day_off` | Day off | Yes |
| `schedule_day_expected` | %1$s expected | Yes |
| `schedule_break_none` | None | Yes |
| `schedule_break_work_note` | You work %1$s that day. | Yes |
| `schedule_break_work_note_none` | No break. You work %1$s. | Yes |
| `schedule_copy_to` | Copy to… | Yes |
| `schedule_copy_title` | Copy %1$s to | Yes |
| `schedule_error_end_before_start` | End must be after start. | Yes |
| `schedule_check_hours` | Check hours | Yes |
| `schedule_error_break_too_long` | Break must be shorter than the shift. | Yes |
| `schedule_discard_title` | Discard changes? | Yes |
| `schedule_discard_text` | Your changes to the schedule will be lost. | Yes |
| `schedule_save_failed` | Couldn’t save the schedule. Try again. | Yes |

## Implementation notes

These are the developer's decisions on how this screen's code is shaped. They carry no spec IDs, because they are not behaviour a user can see; the test plan and reviewers still follow them.

- The default schedule is stored at launch by `InitializeAppDataUseCase` (started from `initKoin`), which calls `WorkScheduleRepository.ensureDefaultSchedule()`; the DAO's `insertIfEmpty` checks for no versions and inserts in one transaction (REQ-SCHED-039 to REQ-SCHED-041).
- The day problems from VAL-SCHED-004 and VAL-SCHED-005 are a separate map in the screen's state, `Map<DayOfWeek, Problem>` (a day with no problem is left out). They are never a property of the day-hours model (`DayTiming`).

## Non-functional

### Performance

- Not applicable, because the screen holds seven days and one schedule version, and no work grows with the user's data.

### Accessibility

- **A11Y-SCHED-001** Each weekday toggle is read by the day's full name and its on or off state.
- **A11Y-SCHED-002** Each timeline row is one touch target at least 48 dp tall, read as "Monday, 09:00 to 17:00, 7 hours 30 minutes", or "Monday, day off".
- **A11Y-SCHED-006** A timeline row whose hours fail VAL-SCHED-004 or VAL-SCHED-005 is read as "Monday, check hours".
- **A11Y-SCHED-007** At 200% font size no label on the screen is cut off: the week card, the toggles and the timeline rows grow taller instead.
- **A11Y-SCHED-003** The weekly total is read as "Expected every week, 37 hours 30 minutes".
- **A11Y-SCHED-004** The effective-date chip is read as "Changes apply from Monday 14 December. Earlier weeks keep the hours that applied then."
- **A11Y-SCHED-005** Each break wheel value is read in words ("1 hour", "30 minutes").

### Security and privacy

- Not applicable, because the schedule holds no personal data beyond working hours, stays on the device, and is never sent anywhere.

### Translations and locales

- Not applicable, because the app is English only. All text, including day and month names, comes from the app's string resources, so a later language means updating this spec first.

### Analytics and logging

- Not applicable, because the app has no analytics and no network calls (ARCH-04).

### Offline and sync

- Not applicable, because the app is local only, with no backend or sync.

## Open questions

None.

## Accepted risks

None yet.

## Changelog

| Version | Date | Change | IDs added / changed / removed |
|---|---|---|---|
| 0.1 | 2026-12-24 | First draft, from the code on `feature/schedule-week-view` | |
| 1.0 | 2026-12-24 | Approved by the developer | REQ-SCHED-001 to 041, STATE-SCHED-001 to 015, VAL-SCHED-001 to 006, ERR-SCHED-001 to 003, UI-SCHED-001 to 020 and 026, A11Y-SCHED-001 to 007 |
| 1.1 | 2026-12-24 | Approved by the developer. Gaps found while designing the test plan: default weekend without day hours, tie rule, timeline rounding, no copying of invalid days | Added REQ-SCHED-042, REQ-SCHED-043. Changed REQ-SCHED-001, REQ-SCHED-002, REQ-SCHED-006, UI-SCHED-010 |
| 1.2 | 2026-12-31 | Approved by the developer, for BACK-12: the break dialog and its typed minutes survive process death | Added REQ-SCHED-044, REQ-SCHED-045, REQ-SCHED-046. Changed REQ-SCHED-029 (by reference) |
| 1.3 | 2027-01-02 | Approved by the developer, for the Schedule cleanup: the copy dialog's picked days are kept by the screen's state and survive process death | Added REQ-SCHED-047. Changed REQ-SCHED-029 (by reference) |
