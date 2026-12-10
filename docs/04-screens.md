# Screens and navigation

Material 3 Expressive, light and dark themes, following the system setting. Layouts adapt to phone and tablet widths with window size classes.

## Navigation

Four tabs, following the design (decided 2026-12-10, replacing the spec's three tabs with Settings behind a gear). Each tab keeps its own back stack. Back pops the current tab's stack, then returns to Timer, then leaves the app. Phones show a short bottom bar; wide windows show a navigation rail. The entry editor opens on top of any tab.

```
[ Timer ]   [ Timesheet ]   [ Calendar ]   [ Settings ]
     \            |
      '---> Entry editor (add / edit) <---'
```

| Tab | Covers | Route |
|---|---|---|
| Timer (start) | §1 Today | `TimerRoute` |
| Timesheet | §2 History | `TimesheetRoute` |
| Calendar | Days off (scope open, design conflict 3) | `CalendarRoute` |
| Settings | §5 Settings, with §4 Schedule pushed on top | `SettingsRoute`, `ScheduleRoute` |

Routes are `@Serializable` `NavKey`s in each feature's api module. `EntryEditorRoute(entryId: Long?, date: String?)` (feature `entry`) is pushed on top of the selected tab: Timer opens it for an entry tap, Fix end time and Add manually; Timesheet will open it later the same way. Timer shows the Today screen (§1). Settings shows the Settings screen (§5), whose "Work schedule" row pushes `ScheduleRoute` (§4) onto the Settings tab's stack. Timesheet and Calendar show placeholder screens for now.

## 1. Today (start destination)

Purpose: clock in or out in one tap, and see today and this week at a glance.

Content, top to bottom:
1. **Status line**: "Off the clock" or "On the clock since 09:02".
2. **Large worked-today time**, for example `5h 48m`, ticking every second while running.
3. **Primary button**: `Clock in` (primary colour) or `Clock out` (error/attention colour). Full width on phones, at least 56 dp tall.
4. **Note field**: "What are you working on?" Optional. Saved on clock in, and updated on the running entry when edited.
5. **Today meter**: worked vs expected, with "2h 12m to go" or "35m over".
6. **This week meter**: same for the week.
7. **Today's entries**: compact list (start, end or "Running", duration). Tap opens the editor.

States:
- First launch: default schedule already set. A one-line hint under the button: "Set your work hours in Settings." (the schedule lives under the Settings tab).
- Running more than 16 hours: a banner "Still clocked in since yesterday 18:40?" with **Fix end time** (opens editor) and **Keep running**.
- Day off with no hours scheduled: meter reads "No hours scheduled today". Clocking in still works.

Built 2026-12-10 (`feature/timer/impl`, package `today`). How it works:
- Layout follows the design's Timer tab in the spec's order: a hero card (status pill, worked today, clock button, schedule hint, note field), then Today and This week meter cards side by side, then "Today’s entries" in a list card. Content is at most 600 dp wide and centred on wide windows.
- Worked today shows as `5h 48m` (the spec), not the design's `HH:MM:SS`. The totals are recomputed every second while running, so the minute changes on time.
- The status pill is a polite live region, so screen readers hear clock in and clock out; the ticking time is not announced. Durations are read in words.
- Meter text: "2h 12m to go", "35m over", "Target met" (compared in whole minutes), or "No hours scheduled today / this week". The bar is ink below expected, primary once met, and overtime is a segment in the attention (error) colour.
- Clock out is in the error colour, clock in in primary (the spec, where the design uses ink for both).
- Note: typed before clocking in, it is saved with the new entry. While running, edits are saved to the entry 0.5 s after typing pauses (and right before clocking out) with `updateRunningNote`, which does not mark the entry edited. Capped at 140 characters, with a counter from 120.
- The schedule hint ("Set your work hours in Settings.") shows while only the default schedule version exists.
- The long-running banner names the start ("since yesterday 18:40"). Keep running hides it for that entry until the next clock out. An entry that started yesterday counts on yesterday, so today's total does not include it.
- Tapping an entry or Fix end time sends `TodayEffect.OpenEntry(id)`, which opens the entry editor (§3) for that entry. "+ Add manually" (a text button beside the "Today’s entries" heading, as in the design's sessions header) sends `TodayEffect.AddEntry`, which opens the editor to add an entry for today.
- Not built (design-only, see the design conflicts): browsing other dates, pause/resume, projected finish times.

UiState:
```kotlin
data class TodayUiState(
    val isLoading: Boolean = true,
    val running: RunningEntryUi?,          // id, since: LocalTime, sinceDay: Today | Yesterday | Earlier(date)
    val todayWorked: Duration,
    val todayExpected: Duration,
    val weekWorked: Duration,
    val weekExpected: Duration,
    val todayEntries: List<TodayEntryUi>,  // id, start, end?, endsNextDay, duration, note, isEdited
    val note: String,
    val showLongRunningPrompt: Boolean,
    val showScheduleHint: Boolean,
    val isBusy: Boolean,                   // a clock in/out is being saved
)
sealed interface TodayEvent { ClockIn, ClockOut, NoteChanged(text), OpenEntry(id), AddEntry, FixLongRunning, DismissLongRunning }
sealed interface TodayEffect { OpenEntry(id), AddEntry }
```

## 2. History

Purpose: review and correct past time.

Content:
1. **Period switcher**: Week or Month, with previous/next arrows and the date range, for example "Dec 1 to 7, 2026".
2. **Period summary**: worked, expected, difference.
3. **Per-day bars** for the period: a scheduled outline and a worked fill; overtime in the attention colour.
4. **Day list**, newest first: a sticky header per day ("Monday, Dec 8", "6h 10m of 7h 30m"), then its entries. Scheduled days with no entries show "No time tracked".
5. **Floating action button**: Add entry (prefills the selected day).

Interactions: tap an entry to edit it. Swipe an entry to delete it, with a snackbar Undo. Load older days as the list scrolls.

Empty state: "No entries yet. Clock in on Today, or add time you already worked."

## 3. Entry editor

Opens as a full screen on phones and a dialog on wide screens. Title "Add entry" or "Edit entry".

Fields:
- Date (date picker)
- Start time, end time (time pickers). End is empty and optional only for the running entry.
- Note (max 140 characters)
- A read-only line "Edited by hand" when relevant.

Validation is shown inline as the user types (from `validateEntry`):
- End before start: if the end time is earlier than the start, offer "Ends next day" toggle instead of an error.
- Longer than 24 hours: error.
- Overlaps another entry: warning naming its times, saving still allowed.

Actions: **Save** (disabled while there are errors), **Cancel**, and **Delete** (edit only, with Undo snackbar after returning). Back with unsaved changes asks to discard.

Built 2026-12-10 (`feature/entry/impl`, package `editor`, route `EntryEditorRoute`). How it works:
- Layout follows the design's Edit entry sheet, but full screen on phones (a dialog on wide windows, 560 dp at most) as the spec says: a centred top bar with **Cancel**, the title and **Save**; a list card with Date, Start and End rows (each opens a Material date or 24-hour time picker; the value sits in a small field on the right); the note field; "Worked 5h 15m"; "Edited by hand" when the entry was added by hand or changed after punching; and **Delete entry** in the error container colour (edit only). The design's breaks are not built (design conflict 2).
- Edit: the entry is loaded once and shown in its own zone (an entry recorded in another zone keeps it). Times keep their seconds until changed, so saving without touching a time does not move it. Save calls `update`, which marks the entry edited and moves it to the day of its new start.
- Add: the date comes from the route (today when none), in the device zone. Start and end are prefilled with that weekday's scheduled hours from the version in force on that date (09:00 to 17:00 when nothing applies). Save calls `addManual` (`source = MANUAL`).
- Running entry (an entry tap while running, or Fix end time): End reads "Running" until a time is picked; **Keep running** clears it again. Worked counts up to when the editor opened. A finished entry cannot be made running.
- Validation runs on every change with `validateEntry` against the entries from the day before to the day after the date (anything it could overlap). Blocking problems show under the card in the error colour and the field involved turns red: "End is before start. If it ended after midnight, turn on Ends next day.", "An entry can’t be longer than 24 hours.", "A running entry can’t start in the future." Overlaps are a warning in the tertiary colour naming the other entry's times ("Overlaps the entry 09:00 – 12:30. Overlapping time counts once.", with "Dec 8" in front when it is on another day), and saving is still allowed.
- **Ends next day** is a switch row shown when the end is not after the start; it adds a day to the end. It turns itself off once the end is after the start again.
- Save is enabled when there are no blocking problems, something changed (or it is a new entry), and the entry has an end (or is the running one).
- Delete soft-deletes the entry and closes the editor; the screen underneath shows "Entry deleted" with **Undo** (long snackbar). Undo restores it; if the deleted entry was running and another one has started since, a snackbar says it could not be restored. Deleted entries are purged on the next launch.
- Back (Cancel or system back) with unsaved changes asks "Discard changes?" (Discard, Keep editing). A failed save or delete shows a snackbar and keeps the edits.
- An entry that no longer exists shows "This entry no longer exists." with Cancel.

UiState:
```kotlin
data class EntryEditorUiState(
    val isLoading: Boolean = true,
    val isNew: Boolean,
    val notFound: Boolean,
    val date: LocalDate,
    val start: LocalTime,
    val end: LocalTime?,                // null while running
    val endsNextDay: Boolean,
    val canBeRunning: Boolean,          // editing the running entry
    val note: String,
    val worked: Duration,
    val isEdited: Boolean,
    val problems: List<EntryProblem>,   // blocking only
    val overlaps: List<OverlapUi>,      // id, start, end?, date? (when on another day)
    val hasChanges: Boolean,
    val isSaving: Boolean,
    val showDiscardDialog: Boolean,
) { val showEndsNextDay: Boolean; val canSave: Boolean }
sealed interface EntryEditorEvent { SetDate, SetStart, SetEnd, ClearEnd, SetEndsNextDay, NoteChanged, Save, Delete, Back, ConfirmDiscard, DismissDiscard }
sealed interface EntryEditorEffect { Close, SaveFailed, DeleteFailed }
```

## 4. Schedule

Purpose: set expected hours per weekday.

Content:
- Seven rows, ordered from the chosen week start. Each row: a switch (working or off), start time, end time, break minutes, and the resulting hours.
- Total scheduled per week at the bottom.
- Quick action: "Copy Monday to all weekdays".
- Footnote: "Changes apply from today. Past days keep the hours that applied then."

Validation: end must be after start, break shorter than the working span.

Built 2026-12-10 (`feature/settings/impl`, package `schedule`, route `ScheduleRoute`). How it works:
- Opens from the "Work schedule" row on the Settings tab, pushed on the Settings tab's stack. A top app bar has Back and **Save**; Save is enabled only when something changed and every row is valid.
- Starts from the schedule version in force today (`scheduleOn`). Edits are a draft in the ViewModel until saved. Save calls `saveSchedule(days, today)`, which updates today's version or inserts one effective today, so past days keep their hours. Then the editor closes and the Settings summary and the Today meters update from the stored schedule.
- Rows (in a list card, ordered from the week start with `daysOfWeekFrom`): the weekday, its resulting hours ("7h 30m") or "Day off", and a switch. The whole header row toggles the day (role Switch, at least 56 dp). Below it, on working days: Start and End (tap opens a 24-hour Material time picker dialog) and Break in minutes (number field, digits only, at most 3; empty counts as 0).
- Problems from `validateWorkDay` show under the row in the error colour, and the fields involved get an error outline: "End must be after start.", "Break must be shorter than the working time." A day switched off keeps its times; if they are out of order the fields stay visible so they can be fixed (the repository checks the times of every day).
- Below the rows: "Total per week" (`weeklyExpected`), the "Copy Monday to all weekdays" button (copies Monday's switch, times and break to Tuesday to Friday; the weekend is untouched), and the footnote.
- Back (arrow or system back) with unsaved changes asks "Discard changes?" (Discard, Keep editing). A failed save shows a snackbar "Couldn’t save the schedule. Try again." and keeps the edits.
- Times are 24-hour (`09:00`), as on Today. The design's flat daily and weekly targets, keypad sheet and 12-hour setting are not built (design conflict 1).

UiState:
```kotlin
data class ScheduleUiState(
    val isLoading: Boolean = true,
    val days: List<ScheduleDayUi>,   // dayOfWeek, isWorking, start, end, breakText, expected, problems; showTimes
    val weekTotal: Duration,
    val hasChanges: Boolean,
    val isSaving: Boolean,
    val showDiscardDialog: Boolean,
) { val canSave: Boolean }           // hasChanges, no problems, not saving
sealed interface ScheduleEvent { SetWorking(day, on), SetStart(day, time), SetEnd(day, time), SetBreak(day, text), CopyMondayToWeekdays, Save, Back, ConfirmDiscard, DismissDiscard }
sealed interface ScheduleEffect { Close, SaveFailed }
```

## 5. Settings

The Settings tab's start screen. Built 2026-12-10 (`feature/settings/impl`, package `home`, route `SettingsRoute`) with the Milestone 1 parts:
- Title "Settings", then sections with small uppercase headers, as in the design's Settings tab.
- **Work hours**: a "Work schedule" row with a summary of the version in force today, "37h 30m a week · 5 working days" (or "No working days"), and a chevron. Tapping it opens Schedule (§4).
- **Week**: "Week starts on" with a chip per weekday (single choice, read as radio buttons). Saved with `setWeekStart`; it reorders the schedule rows and changes the week used on Today.
- State: `SettingsUiState(isLoading, weekStart, workingDays, weeklyExpected)`; events `SetWeekStart(day)`, `OpenSchedule`; effect `OpenSchedule`.

Milestone 2 adds:
- Reminders: remind to clock in N minutes after scheduled start; remind to clock out N minutes after scheduled end.
- Export CSV for a date range (share sheet).
- About and version.

## Shared components (`core:designsystem`)

- `DurationText`: formats `Duration` as `5h 48m`, tabular figures.
- `ProgressMeter`: worked vs expected bar with overtime segment.
- `DayBar`: scheduled outline plus worked fill, used in History.
- `EntryRow`: start, end or Running, duration, note, edited marker.
- `EmptyState`: icon, message, optional action.

## Accessibility

- Touch targets at least 48 dp. All durations have content descriptions in words ("5 hours 48 minutes").
- The live timer does not announce every second; it announces on clock in and clock out only.
- Colour is never the only signal: overtime also shows the word "over".
