# Screens and navigation

Material 3 Expressive, light and dark themes, following the system setting. Layouts adapt to phone and tablet widths with window size classes.

## Navigation

Four tabs, following the design (decided 2026-12-10, replacing the spec's three tabs with Settings behind a gear). Each tab keeps its own back stack. Back pops the current tab's stack, then returns to Timer, then leaves the app. Phones show a short bottom bar; wide windows show a navigation rail. The bar or rail shows only on the four tab screens (Timer, Timesheet, Calendar, Settings). Every screen pushed on a tab (Schedule, the entry editor on phones) is full screen: the bar slides away when it opens and comes back on return. The entry editor opens on top of any tab; on wide windows it is a dialog and the rail stays under it.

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

Routes are `@Serializable` `NavKey`s in each feature's api module. `EntryEditorRoute(entryId: Long?, date: String?)` (feature `entry`) is pushed on top of the selected tab: Timer opens it for an entry tap, Fix end time and Add manually; Timesheet opens it for an entry tap and Add entry (with the selected day as `date`). Timer shows the Today screen (§1), Timesheet the History screen (§2). Settings shows the Settings screen (§5), whose "Work schedule" row pushes `ScheduleRoute` (§4) onto the Settings tab's stack. Calendar shows a placeholder screen for now.

## 1. Today (start destination)

Purpose: clock in or out in one tap, and see today and this week at a glance.

The rules, states, texts and edge cases are in the spec, [today.md](specs/timer/today.md). It is the single source of truth for this screen; this section only describes the code.

Code: `feature/timer/impl`, package `today`. How it is built (state, intents, events, repository calls, tables, saved values) is in the tech spec, [today.kmp.tech.md](specs/timer/today.kmp.tech.md), and the tests are planned in [today.testplan.md](specs/timer/today.testplan.md). Open parts are in [BACK-27](../BACKLOG.md#back-27).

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

Built 2026-12-10 (`feature/timesheet/impl`, package `history`, route `TimesheetRoute`, the Timesheet tab). How it works:
- Layout follows the design's Timesheet tab: the title "Timesheet", a Week / Month segmented button, previous and next arrows around the range ("Dec 1 to 7, 2026", or "December 2026"), then a summary card, then the day list. Content is at most 600 dp wide and centred on wide windows. The design's Day range, drill-down and Export Excel are not built (design-only, and export is Milestone 2).
- Summary card: "Worked" with the period total and "of 37h 30m", a `ProgressMeter`, and the difference as on Today ("2h 12m to go", "35m over", "Target met", or "No hours scheduled"). Expected is the whole period's schedule, including days still to come, as on Today's week meter.
- Per-day bars (`DayBar`, below the summary in the same card): one per day of the period, the scheduled time as an outline and the worked time as a fill (ink below expected, primary once met, overtime in the error colour), all on one scale (the tallest day, at least 1 h). Weeks label each bar with its weekday ("Mo"), months label the 1st, 8th, 15th, 22nd and 29th. Each bar reads as "Monday, Dec 8: 6 hours 10 minutes of 7 hours 30 minutes". Tapping a bar selects that day (its label turns bold and primary) and scrolls the list to it.
- Day list: from the end of the period (or today, if the period is the current one) back in time, newest first. Each day has a sticky header ("Monday, Dec 8", with the year when it is not the selected year; "6h 10m of 7h 30m", or only the worked time on a day with no hours) and a list card with its entries (`EntryRow`: times in the entry's own zone, "Running", "+1 day", note, "Edited by hand"). A day with hours scheduled and no entries shows "No time tracked"; days off with no entries are left out. The list never goes before the oldest entry.
- Paging: the list starts with the selected period's days and loads 28 more days each time its end comes near (4 items from the bottom), until the oldest entry. Moving to another period starts over from that period.
- Previous and next: previous is disabled once the period starts on or before the oldest entry; next is disabled at the current week or month. Switching Week and Month keeps the date being looked at (the month or week that contains it).
- Live: totals recompute every second while an entry runs, every minute otherwise (so the day rolls over at midnight).
- Add entry (an extended floating action button) opens the entry editor to add an entry on the selected day: the tapped bar's day, else today in the current period, else the period's last day. Tapping an entry opens the editor for it.
- Swipe an entry from the end to delete it (an error-container background with a delete icon). It is soft-deleted, and the app's snackbar shows "Entry deleted" with **Undo** (long); Undo restores it, or says "Couldn’t restore the entry because another one is running." A failed delete shows "Couldn’t delete the entry. Try again." Screen readers get a "Delete entry" action on each row instead of the swipe.
- Empty state: with no entries at all, the summary still shows the week's scheduled hours and the list is replaced by "No entries yet. Clock in on Today, or add time you already worked." A period with nothing to list shows "No time tracked in this period."

State:
```kotlin
data class TimesheetUiState(
    val isLoading: Boolean = true,
    val periodType: PeriodType,             // WEEK or MONTH
    val periodStart: LocalDate?,
    val periodEnd: LocalDate?,
    val canGoBack: Boolean,
    val canGoForward: Boolean,
    val worked: Duration,                   // the whole period
    val expected: Duration,
    val bars: List<DayBarUi>,               // date, worked, expected, isToday, isFuture
    val barScale: Duration,
    val days: List<HistoryDayUi>,           // date, worked, expected, entries: List<HistoryEntryUi>
    val canLoadMore: Boolean,
    val hasNoEntries: Boolean,
    val selectedDate: LocalDate?,           // what Add entry prefills
)
sealed interface TimesheetEvent { SelectPeriodType(type), PreviousPeriod, NextPeriod, SelectDay(date), LoadMore, OpenEntry(id), AddEntry, DeleteEntry(id), UndoDelete(id) }
sealed interface TimesheetEffect { OpenEntry(id), AddEntry(date), ScrollToDay(date), EntryDeleted(id), DeleteFailed, RestoreFailed }
```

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

State:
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

The rules, states, texts and edge cases are in the spec, [week-schedule.md](specs/schedule/week-schedule.md). It is the single source of truth for this screen; this section only describes the code.

Built 2026-12-10 (`feature/settings/impl`, package `schedule`, route `ScheduleRoute`), redesigned 2026-12-16 and finished to the spec on 2026-12-24. How the code works:
- The draft lives in the ViewModel and is kept through process death. It starts from `getScheduleOnDate` for today.
- Save works out the date with `scheduleEditEffectiveFrom(today, weekStart)` and calls `saveSchedule(workingDays, timings, effectiveFrom)`.
- The week card's total uses `AnimatedCounter`, and its weekday toggles are a connected group of `ToggleButton`s.
- `TimelineRange` works out the timeline's hour scale and labels.
- The day sheet is a `ModalBottomSheet`. Start and End open `AppTimePicker`.
- The break dialog's wheels are built with `ScrollField`, and `checkBreak` (in `core:domain` `calc`) decides whether the break fits the shift.
- The break dialog is open or closed in the state (`isBreakDialogVisible`, `isBreakTyping`), and the minutes typed in it are the ViewModel's `breakState`, a `TextFieldState` saved with the handle. All three come back after process death, as typed. The wheels reopen at the draft's break, and nothing in the dialog counts as a change until OK.

State:
```kotlin
data class ScheduleState(
    val isLoading: Boolean = true,
    val effectiveFrom: LocalDate?,                       // scheduleEditEffectiveFrom(today, weekStart), shown on the chip
    val weekTotal: Duration,
    val weekTotalParts: List<DurationPart>,               // the total as hours and minutes for the rolling digits
    val weekDays: List<DayOfWeek>,                       // from the week start
    val workingDayCount: Int,
    val dayTiming: Map<DayOfWeek, DayTiming>,
    val dayProblems: Map<DayOfWeek, WorkDayProblem>,     // working days with a problem only
    val dayStatus: Map<DayOfWeek, DayStatus>,            // Working, Off or Problem, for each timeline row
    val dayTogglePosition: Map<DayOfWeek, DayTogglePosition>, // Unchecked, Leading, Middle or Trailing, for each weekday toggle
    val dayTimingRange: TimelineRange,                   // startHour, endHour; labels, fractionOf(time)
    val editingDayTimingEntry: Map.Entry<DayOfWeek, DayTiming?>?,   // the day whose sheet is open, and its hours
    val editingDayProblem: WorkDayProblem?,
    val isCopyAllowed: Boolean,
    val copyTargetDays: List<DayOfWeek>,
    val copyTogglePosition: Map<DayOfWeek, DayTogglePosition>, // where each target day sits in the copy toggles
    val isCopyConfirmEnabled: Boolean,                    // at least one day is picked
    val isCopyDialogVisible: Boolean,                    // only while the sheet is open
    val isBreakDialogVisible: Boolean,                   // only while the sheet is open
    val isBreakTyping: Boolean,                          // the break dialog shows its minutes field
    val hasChanges: Boolean,
    val isSaveEnabled: Boolean,
    val isDiscardDialogVisible: Boolean,
)
sealed interface ScheduleIntent { OnBackClick, OnDiscardConfirm, OnDiscardDismiss, OnSaveClick, OnWorkingDayToggle(day, checked), OnDayTimingClick(day), OnDayTimingEditDismiss, OnTimeChange(field, time), OnBreakChange(minutes), OnCopyToClick, OnCopyDialogDismiss, OnCopyConfirm(targetDays) }
sealed interface ScheduleEvent { Close, SaveFailed }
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
- `ProgressMeter`: worked vs expected bar with overtime segment. With `isWavy` (Today, while the clock runs) the fill below the expected time is a moving wave that settles flat and rises again instead of switching at once.
- `DayBar`: scheduled outline plus worked fill, used in History. Built: ink fill below expected, primary once met, overtime in the error colour, drawn against a shared scale; a short stub for a day with nothing.
- `EntryRow`: a Material 3 segmented list item with start, end or Running, duration, note, edited marker, the entry's breaks ("1 break, 8m", with a spoken form) and an optional chevron (Today shows it). Today stacks the rows as separate cards; Timesheet keeps them flat.
- `KeyedViewModelStoreProvider`: gives the content its own `ViewModelStoreOwner` scoped to a key, so a reusable component (a list item, sheet or dialog) can hold its own ViewModel. Changing the key clears the old store.
- `SnackbarController` (from `rememberSnackbarController`): shows a message without suspending the caller. The newest message replaces the one showing. A message with an action shows for Long, others for Short.
- `AppScaffold`: the scaffold for screens (UI-29; screens not on it yet are in BACK-30). It hosts the messages of the screen's `SnackbarController` in an `AppSnackbarHost`, and while `fullScreenLoading` is true it shows a loading indicator in place of the content, with the bottom bar and FAB hidden.
- `AppSnackbarHost`: shows the controller's messages, styled by `SnackbarType`: `Error` (failures) in the error container colours, `Default` in the standard ones.
- `VerticalNumberSpinnerContent`: shows a value that slides up when it rises and down when it falls, using the theme's motion. The content must show the value it is given, not the outer one.
- `AnimatedCounter`: shows an `Int` or `Long` with each digit spinning on its own, in tabular figures, and reads it out as the whole number. `minDigits` pads with zeros. A new leading digit appears without an animation.
- `AnimatedClockDuration`: the text of `ClockDurationText` (`05h:48m:12s`) with each digit spinning. It reads out like `ClockDurationText` and is not a live region. With `scalesToFit`, a clock wider than the space it is given is drawn smaller so it stays on one line (Today, at large font sizes).
- `CollectFlowEffect`: collects a flow while the screen is started and handles its values one at a time, in order.
- `EmptyState`: icon, message, optional action. Not built yet: Today and History show their empty messages in a list card.

## Accessibility

- Touch targets at least 48 dp. All durations have content descriptions in words ("5 hours 48 minutes").
- The live timer does not announce every second; it announces on clock in, clock out, break and resume only: Today's status text is a polite live region that changes with each of them.
- Colour is never the only signal: overtime also shows the word "over".
