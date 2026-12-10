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
| Settings | §4 Schedule and §5 Settings | `SettingsRoute` |

Routes are `@Serializable` `NavKey`s in each feature's api module. Planned: `EntryEditor(entryId: Long?, date: String?)`. Timer shows the Today screen (§1). Timesheet, Calendar and Settings show placeholder screens for now.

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
- Tapping an entry or Fix end time sends `TodayEffect.OpenEntry(id)`; nothing opens until the entry editor is built.
- Not built (design-only, see the design conflicts): browsing other dates, pause/resume, projected finish times, "+ Add manually" (comes with the editor).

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
sealed interface TodayEvent { ClockIn, ClockOut, NoteChanged(text), OpenEntry(id), FixLongRunning, DismissLongRunning }
sealed interface TodayEffect { OpenEntry(id) }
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

## 4. Schedule

Purpose: set expected hours per weekday.

Content:
- Seven rows, ordered from the chosen week start. Each row: a switch (working or off), start time, end time, break minutes, and the resulting hours.
- Total scheduled per week at the bottom.
- Quick action: "Copy Monday to all weekdays".
- Footnote: "Changes apply from today. Past days keep the hours that applied then."

Validation: end must be after start, break shorter than the working span.

## 5. Settings (Milestone 2)

- First day of week.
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
