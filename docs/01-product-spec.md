# Product spec

## Summary

BareMinimum answers one question quickly: "Have I worked the hours I'm supposed to today and this week?" It does that with as little input as possible: a schedule you set once, and one button to clock in and out.

It borrows the familiar timer-and-timesheet mechanics of tracker apps, but stays personal and minimal. It has no projects, clients, billing or teams. What it adds is a first-class **work schedule**, so every number is shown against what you were expected to work.

## Who it is for

- An employee or contractor with set working hours who wants to know if they are over or under.
- Someone who forgets to clock in or out and needs fixing an entry to be easy.
- One person, one device, used several times a day for a few seconds.

## Goals

1. Clocking in or out takes one tap from the moment the app opens.
2. Worked time and the gap to the schedule are visible on the first screen, for today and this week.
3. Fixing a wrong or missing entry takes under 15 seconds.
4. History is never lost and is never silently rewritten.

## Non-goals for v1

- Accounts, cloud sync, or multiple devices.
- Projects, tasks, clients, tags, billable rates or invoices.
- Team features, approvals or manager views.
- Desktop or web targets (the architecture should not block them later).

## Features

### F1. Work schedule

- For each weekday the user sets: working or not, start time, end time, and unpaid break in minutes.
- Expected hours for a day = (end − start) − break. A day that is off expects 0.
- Default on first launch: Monday to Friday, 09:00 to 17:00, 30 min break. Saturday and Sunday off.
- Changing the schedule applies from the first day of the current week onward (per the week start setting), so this week's expected total matches the new schedule. Earlier weeks keep the schedule that was in force at the time (see versioned schedules in the data model). Decided 2026-12-12: applying from today gave a confusing mixed total after a mid-week edit.
- The user chooses the first day of the week (Monday by default).
- Any working day with valid hours can be copied to other chosen days in one step (times and break; the chosen days become working days), so days that share hours are set once. Changed 2026-12-16 with the schedule redesign: before, only the first working day of the week could be copied.

### F2. Clock in and clock out

- One primary button toggles between **Clock in** and **Clock out**.
- Clocking in creates a running entry that starts now. Clocking out sets its end to now.
- Only one entry can be running at a time.
- An optional short note can be added when clocking in or while running.
- The running timer keeps counting if the app is closed or the phone restarts, because the start time is stored, not a counter.

### F3. Tracked time

- Today: worked time, expected time, and the difference (remaining, or overtime).
- This week: the same totals, plus a per-day breakdown.
- A running entry counts toward totals live.
- Worked time per day = sum of its entries' durations (see day attribution rules below).

### F4. Edit entries

- Any entry can be opened to change its date, start time, end time and note.
- A missed entry can be added by hand with a date, start and end.
- An entry can be deleted, with an Undo option shown right after.
- Manually created or edited entries are marked as edited, so the user can tell them apart from punched ones.

### F5. History

- All entries grouped by day, newest day first, each day showing its total and its expected hours.
- Week and month summaries: total worked, total expected, difference.
- Days with a schedule but no entries show as "No time tracked" so gaps are visible.
- History is paged and loads further back as the user scrolls.

### F6. Export (Milestone 2)

- Export a date range as CSV: date, start, end, duration in hours, note, edited flag.
- Shared through the platform share sheet.

### F7. Reminders (Milestone 2)

- Optional notification if not clocked in N minutes after the scheduled start.
- Optional notification if still clocked in N minutes after the scheduled end.

## Rules and edge cases

| Case | Rule |
|---|---|
| Entry crosses midnight | Counts entirely toward the day it started on. Shown with "+1 day" on its end time. |
| Validation | End must be after start. An entry cannot be longer than 24 hours. A running entry cannot start in the future. |
| Overlapping entries | Allowed to save, but the editor shows a warning naming the overlapping entry. Totals count overlapping time once (see calculations). |
| Clock out while app was killed | Not possible: clocking out always needs a tap. If an entry has been running longer than 16 hours, the Today screen asks the user to confirm or fix the end time. |
| Time zone change | Times are stored as instants with the zone they were recorded in. A day is the local date in the zone where the entry started. |
| Schedule changed mid-week | The whole current week, including its earlier days, uses the new schedule. Earlier weeks use the version that was active then. |
| Deleting | Deleted entries are soft-deleted, then purged after the Undo window. |

## Milestones

**Milestone 1, core loop:** F1 schedule, F2 clock in/out, F3 today and week totals, F4 edit/add/delete, F5 day-grouped history. Local database. Android and iOS.

**Milestone 2, quality of life:** F6 CSV export, F7 reminders, month summary, home screen widget for clock in/out (Android first).

**Later, if wanted:** backup and restore to a file, cloud sync, desktop target.

## Open questions

1. The original brief mentions functionality that differs from other trackers. Beyond the schedule-first approach, what else should be different?
2. Should breaks be tracked as their own entries (clock out and in again), or only as the fixed break minutes in the schedule? This spec assumes both: the schedule break lowers expected time, and gaps between entries are simply untracked time.
3. Are paid holidays or sick days needed (a day marked as off that still counts as worked hours)?
4. Should overtime carry over between weeks as a running balance?
