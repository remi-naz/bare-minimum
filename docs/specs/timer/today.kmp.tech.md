---
title: Today on Kotlin Multiplatform  
type: tech-spec  
platform: kmp  
spec: timer/today.md  
spec_version: 1.7  
area: timer  
area_code: TODAY  
status: approved  
version: 1.7  
created: 2026-12-25  
updated: 2027-01-02  
approved: 2027-01-02  

---

# Today on Kotlin Multiplatform

## Overview

One tech spec covers Android and iOS, because the whole screen is common code (`commonMain`). `TodayViewModel` and its screen are rewritten to the shape of `ScheduleViewModel` (ARCH-103): saved inputs in a `SavedStateHandle`, one `state`, one `onIntent`, and one-off events (ARCH-104). Business rules are pure functions in `core:domain`. The clock ticker stays as it is today (ARCH-68).

Break storage (the table, its migration and queries) is designed in a separate tech spec for `timer/breaks.md`, because Timesheet and the entry editor use it too. This file fixes only what Today calls. Today can be built first without breaks, which follow once both specs are approved.

```mermaid
flowchart LR
  Handle[SavedStateHandle] --> VM[TodayViewModel]
  Ticker[TimeProvider.ticker] --> VM
  Repos[TimeEntryRepository, WorkScheduleRepository, SettingsRepository] -- Flow --> VM
  VM -- state, events --> Route[TodayRoute]
  Route -- onIntent --> VM
  VM -- Result --> Repos
  Calc[core:domain calc] --- VM
```

## Files

`timer` is `feature/timer/impl/src/commonMain/kotlin/dev/ridill/bareminimum/feature/timer/impl`. `domain`, `model`, `data`, `database` and `designsystem` are the matching package folders of the `core` modules.

| Path | New or changed | Holds |
|---|---|---|
| `timer/today/TodayViewModel.kt` | Changed | TECH-TODAY-001, TECH-TODAY-018 |
| `timer/today/TodayState.kt` | New, replaces `TodayUiState.kt` | TECH-TODAY-002 to 007, TECH-TODAY-027, 028 |
| `timer/today/TodayScreen.kt` | Changed | TECH-TODAY-019, TECH-TODAY-020 |
| `timer/navigation/TimerEntry.kt` | Changed | TECH-TODAY-024 |
| `timer/di/TimerModule.kt` | Unchanged | TECH-TODAY-025 |
| `feature/timer/impl/src/commonMain/composeResources/values/strings.xml` | Changed | TECH-TODAY-026 |
| `domain/repository/TimeEntryRepository.kt` | Changed | TECH-TODAY-008, TECH-TODAY-009 |
| `domain/calc/ExtraTime.kt` | New | TECH-TODAY-010, TECH-TODAY-011 |
| `domain/calc/Summaries.kt` | Changed | TECH-TODAY-012 |
| `domain/calc/TimeEntries.kt` | Changed | TECH-TODAY-013, TECH-TODAY-015 |
| `model/TimeEntry.kt` | Changed | TECH-TODAY-014 |
| `data/repository/OfflineTimeEntryRepository.kt` | Changed | TECH-TODAY-016 |
| `database/dao/TimeEntryDao.kt` | Changed | TECH-TODAY-017 |
| `designsystem/component/EntryRow.kt` | Changed | TECH-TODAY-021 |
| `designsystem/component/ProgressMeter.kt` | Changed | TECH-TODAY-022 |
| `designsystem/component/animation/AnimatedClockDuration.kt` | Changed | TECH-TODAY-023 |
| `shared/.../ui/BareMinimumApp.kt` | Changed | Stops passing the app's `SnackbarHostState` to `timerEntries` |

## State holders

### TECH-TODAY-001 `TodayViewModel`

Turns stored entries, schedules, settings and the clock into the Today screen's state, and saves what the user does there.

```kotlin
internal class TodayViewModel(
    savedStateHandle: SavedStateHandle,
    private val entryRepository: TimeEntryRepository,
    scheduleRepository: WorkScheduleRepository,
    settingsRepository: SettingsRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    val state: StateFlow<TodayState>
    val events: Flow<TodayEvent>
    val noteState: TextFieldState
    fun onIntent(intent: TodayIntent)
}
```

`noteState` holds the note field's text (ARCH-105). The ViewModel reads it with `snapshotFlow` for the 500 ms save, and empties or replaces it with `setTextAndPlaceCursorAtEnd` (REQ-TODAY-010, 013, 014, 054, 055).

`onIntent` is an action with no return value. What it does shows in `state`, in `events` or in the repository. The ticker runs only while `state` is collected, through `toStateFlow` and `toSharedFlow` (REQ-TODAY-048).

Behaviour the ViewModel owns:

- On `OnEntryClick` for the running entry, `OnFixEndTimeClick`, and `OnClockOutClick` after 24 hours, a note waiting for its 500 ms save is saved before `OpenEntry` is sent (REQ-TODAY-060). If that save fails, `SaveFailed(SaveNote)` is sent and `OpenEntry` still follows.
- A `BreakAlreadyOpen`, `NoOpenBreak` or `NotRunning` result is dropped: nothing is shown, as with `AlreadyRunning`. The screen catches up from the repository's flows (REQ-TODAY-061, ERR-TODAY-001).
- The note autosave is triggered by the running entry's id appearing as well as by typing: when it goes from none to an id and the field holds text the user typed off the clock, the save is scheduled 500 ms later, as after a keystroke. An empty field schedules nothing (REQ-TODAY-063).
- The earlier clock-out time and the break start are turned into `LocalTime` in `TimeProvider`'s current zone (REQ-TODAY-062, UI-TODAY-040).
- The note autosave runs without the busy flag, so the clock buttons stay enabled while the user types (see Exceptions to standards).

### TECH-TODAY-002 `TodayState`

| Field | Type | Initial value | Spec IDs |
|---|---|---|---|
| `isLoading` | `Boolean` | `true` | STATE-TODAY-001 |
| `clockStatus` | `ClockStatus` | `ClockStatus.OffTheClock` | STATE-TODAY-002, 003, 017, UI-TODAY-003, 006, 024, 025 |
| `runningSinceTime` | `LocalTime?` (`null` off the clock) | `null` | UI-TODAY-003, 004, 021 |
| `runningSinceDay` | `SinceDay` | `SinceDay.Today` | UI-TODAY-004, 021 |
| `runningSinceDate` | `LocalDate?` (set only for `SinceDay.Earlier`) | `null` | UI-TODAY-004, 021 |
| `breakSinceTime` | `LocalTime?` (`null` when not on break) | `null` | UI-TODAY-003 |
| `breakSinceDay` | `SinceDay` | `SinceDay.Today` | UI-TODAY-003, 004 |
| `breakSinceDate` | `LocalDate?` (set only for `SinceDay.Earlier`) | `null` | UI-TODAY-003, 004 |
| `workedClock` | `Duration` | `Duration.ZERO` | REQ-TODAY-053 |
| `todayWorked` | `Duration` | `Duration.ZERO` | REQ-TODAY-015, UI-TODAY-010 |
| `todayExpected` | `Duration` | `Duration.ZERO` | UI-TODAY-010 |
| `todayDifference` | `Duration` (whole minutes, never negative) | `Duration.ZERO` | UI-TODAY-011, 039 |
| `todayMeterStatus` | `MeterStatus` | `MeterStatus.NotScheduled` | UI-TODAY-010, 011, 012 |
| `isTodayMeterWavy` | `Boolean` | `false` | UI-TODAY-029 |
| `weekWorked` | `Duration` | `Duration.ZERO` | REQ-TODAY-018, UI-TODAY-010 |
| `weekExpected` | `Duration` | `Duration.ZERO` | REQ-TODAY-019, UI-TODAY-010 |
| `weekDifference` | `Duration` (whole minutes, never negative) | `Duration.ZERO` | UI-TODAY-011, 039 |
| `weekMeterStatus` | `MeterStatus` | `MeterStatus.NotScheduled` | UI-TODAY-010, 011, 012 |
| `isWeekMeterWavy` | `Boolean` | `false` | UI-TODAY-029 |
| `extraTime` | `Duration?` (`null` hides it) | `null` | REQ-TODAY-042, 043, 047 |
| `earlyClockOut` | `EarlyClockOutDisplay` | `EarlyClockOutDisplay.Hidden` | REQ-TODAY-044, 045, 047, 057 |
| `earlyClockOutTime` | `LocalTime?` (set only for `At`) | `null` | REQ-TODAY-044, UI-TODAY-027 |
| `earlyClockOutBanked` | `Duration` | `Duration.ZERO` | UI-TODAY-027 |
| `entries` | `List<TodayEntryUi>` | `emptyList()` | REQ-TODAY-025 |
| `emptyListText` | `TodayEmptyListText?` (`null` while there are entries) | `null` | UI-TODAY-020 |
| `isNoteCounterVisible` | `Boolean` | `false` | UI-TODAY-009 |
| `isLongRunningBannerVisible` | `Boolean` | `false` | REQ-TODAY-028, 030 |
| `isScheduleHintVisible` | `Boolean` | `false` | REQ-TODAY-031 |
| `areClockButtonsEnabled` | `Boolean` (`false` while a clock in, clock out, break or resume is saved) | `false` | REQ-TODAY-004, STATE-TODAY-005 |

The state is flat (ARCH-108) and holds only values the ViewModel worked out (ARCH-107). The composables branch on one field at a time and never compare or combine fields. `isNoteCounterVisible` comes from `snapshotFlow` on `noteState` (ARCH-105); the counter's number is the field's own length. The busy flag behind `areClockButtonsEnabled` stays a private `MutableStateFlow` (ARCH-64, ARCH-65).

### TECH-TODAY-003 `TodayIntent`

A `sealed interface` (ARCH-102). None returns a value.

| Signature | Called when | Spec IDs |
|---|---|---|
| `OnClockInClick` | Clock in is tapped | REQ-TODAY-001, 003, 004 |
| `OnClockOutClick` | Clock out is tapped | REQ-TODAY-002, 004, 011, 037, 056 |
| `OnBreakClick` | Break is tapped | REQ-TODAY-004, 035 |
| `OnResumeClick` | Resume is tapped | REQ-TODAY-004, 036 |
| `OnEntryClick(id: Long)` | An entry row is tapped | REQ-TODAY-026 |
| `OnAddManuallyClick` | "Add manually" is tapped | REQ-TODAY-027 |
| `OnFixEndTimeClick` | Fix end time is tapped | REQ-TODAY-029 |
| `OnKeepRunningClick` | Keep running is tapped | REQ-TODAY-030 |

### TECH-TODAY-004 `TodayEvent`

A `sealed interface`, sent through a channel with no buffer (ARCH-104):

```kotlin
private val eventChannel = Channel<TodayEvent>()
val events = eventChannel.receiveAsFlow()
```

Events are sent only with `send`, inside `viewModelScope.launch`.
A save sends its result as the `OnSaveClick` branch of `onIntent` in `ScheduleViewModel` does (ARCH-65, ARCH-103).

| Event | Carries | Spec IDs |
|---|---|---|
| `OpenEntry` | `id: Long` | REQ-TODAY-026, 029, 056 |
| `AddEntry` | Nothing | REQ-TODAY-027 |
| `SaveFailed` | `action: TodayAction` | ERR-TODAY-002 to 006 |

`enum class TodayAction { ClockIn, ClockOut, StartBreak, Resume, SaveNote }` names the save that failed. The screen picks the message for it.

## Interfaces and services

### TECH-TODAY-008 `TimeEntryRepository`

Only the methods Today calls. The others keep their signatures.

```kotlin
fun observeRunning(): Flow<TimeEntry?>                                                        // unchanged
fun observeEntriesBetween(from: LocalDate, toInclusive: LocalDate): Flow<List<TimeEntry>>     // unchanged

suspend fun clockIn(start: Instant, zone: TimeZone, note: String = ""): Result<Long, TimeEntryError>
suspend fun clockOut(end: Instant, note: String?): Result<TimeEntry, TimeEntryError>
suspend fun updateRunningNote(note: String): Result<Unit, TimeEntryError>
suspend fun startBreak(start: Instant): Result<Unit, TimeEntryError>                          // new
suspend fun endBreak(end: Instant): Result<Unit, TimeEntryError>                              // new
```

`clockOut` takes the note, so the note, the open break and the end are saved together or not at all (ARCH-24, ERR-TODAY-003). A `null` note leaves the stored note as it is. All writes return `Result` (DEV-86).

Implemented by `OfflineTimeEntryRepository`, called by `TodayViewModel`. Tests replace it with `FakeTimeEntryRepository`, which every feature that uses the interface has in its own `commonTest`.

### TECH-TODAY-009 `TimeEntryError`

`sealed interface TimeEntryError : RootError`, in the same file as the interface (DEV-86).

| Member | Returned by |
|---|---|
| `AlreadyRunning` | `clockIn` |
| `NotRunning` | `clockOut`, `startBreak`, `endBreak` |
| `BreakAlreadyOpen` | `startBreak` |
| `NoOpenBreak` | `endBreak` |
| `InvalidEntry(problems: List<EntryProblem>)` | `clockIn`, `clockOut`, `updateRunningNote` (ARCH-23) |
| `Storage` | All of them |

### TECH-TODAY-016 `OfflineTimeEntryRepository`

Implements TECH-TODAY-008. It turns database failures into `TimeEntryError.Storage` and turns every failure into `Storage` (DEV-86, DEV-87). Its `storing` helper rethrows only the caller's own cancellation, checked with `ensureActive()`. Any other `CancellationException`, such as one from a closed database, becomes `Error(Storage)`. This is an approved exception (see Exceptions to standards).

### TECH-TODAY-010 Extra time functions

Public, pure functions in `core:domain` `calc` (ARCH-50). `week` is the `PeriodSummary` of the current week.

```kotlin
fun bankedTime(week: PeriodSummary, today: LocalDate): Duration
fun extraTime(week: PeriodSummary, today: LocalDate): Duration
fun earlyClockOut(running: TimeEntry, week: PeriodSummary, today: LocalDate, now: Instant): EarlyClockOut?
```

They carry out REQ-TODAY-042, 044, 045, 046, 052 and 057. Whether the banner hides them (REQ-TODAY-047) is up to the ViewModel, which knows if it shows.

### TECH-TODAY-012 `wholeMinuteDifference`

```kotlin
fun wholeMinuteDifference(worked: Duration, expected: Duration): Duration   // negative: still to go; positive: over
```

### TECH-TODAY-013 `exceedsMaxDuration`

```kotlin
fun TimeEntry.exceedsMaxDuration(now: Instant): Boolean   // against EntryRules.MaxDuration
```

### TECH-TODAY-015 Break-aware time functions

```kotlin
val TimeEntry.openBreak: EntryBreak?
fun TimeEntry.breakTime(now: Instant): Duration
fun TimeEntry.workedDuration(now: Instant): Duration
```

`workedTime(entries, now)`, `summarizeDay` and `summarizePeriod` keep their signatures and leave breaks out of their totals. `duration(now)` stays the length with breaks included, which `isRunningTooLong` needs. How breaks count when entries overlap is decided in `timer/breaks.md`.

## Types

- **TECH-TODAY-005** `enum class ClockStatus { OffTheClock, OnTheClock, OnBreak }` and `enum class SinceDay { Today, Yesterday, Earlier }`. `SinceDay` replaces the old sealed type with `Earlier(date)`; the date is now its own state field. `RunningEntryUi` and `SinceUi` are not used (ARCH-108).
- **TECH-TODAY-006** `enum class MeterStatus { ToGo, Over, Met, NotScheduled }`, which picks the meter's difference text (UI-TODAY-011, 012) and whether the "of" part shows (UI-TODAY-010). The ViewModel sets it and the difference with TECH-TODAY-012. `MeterUi` is not used (ARCH-107, ARCH-108).
- **TECH-TODAY-007** `TodayEntryUi`: `id: Long`, `start: LocalTime`, `end: LocalTime?`, `endsNextDay: Boolean`, `worked: Duration`, `note: String`, `breakCount: Int`, `breakTime: Duration`, `isEdited: Boolean`.
- **TECH-TODAY-011** `EarlyClockOut`: a public `sealed interface` in `ExtraTime.kt` with `At(time: Instant, early: Duration)` and `Now`.
- **TECH-TODAY-027** `enum class EarlyClockOutDisplay { Hidden, At, Now }`, with the time in `earlyClockOutTime` as a `LocalTime`, because composables get no time zone (ARCH-64, UI-11). It replaces the sealed `EarlyClockOutUi` (ARCH-108).
- **TECH-TODAY-028** `enum class TodayEmptyListText { ClockInToStart, NoneStartedToday }` picks the empty list's text (UI-TODAY-020).
- **TECH-TODAY-014** `TimeEntry` gets `breaks: List<EntryBreak> = emptyList()`, ordered by start. `EntryBreak` is a public `data class` in `core:model` with `start: Instant` and `end: Instant?`. The default keeps existing constructor calls valid.

## Storage

Today reads and writes the Room database `BareMinimumDatabase`, version 1, and one DataStore preference. This file changes no table, column or key, so it needs no migration. How breaks are stored, with their table, migration and queries, belongs to the tech spec of `timer/breaks.md` (see Overview). The schema below is version 1 as committed in `core/database/schemas/.../1.json`.

### TECH-TODAY-029 Table `time_entry`

One row per work entry, running or finished. Entity `TimeEntryEntity`, mapped to `TimeEntry` by `TimeEntryMapper`.

| Column | Type | Holds |
|---|---|---|
| `id` | `INTEGER` primary key, autoincrement | The entry's id, used by `OpenEntry` and the entry editor |
| `start_epoch_ms` | `INTEGER NOT NULL`, indexed | Start, UTC epoch milliseconds |
| `end_epoch_ms` | `INTEGER`, null while running | End, UTC epoch milliseconds |
| `zone_id` | `TEXT NOT NULL` | Time zone id the entry was recorded in, such as `Europe/Berlin` (UI-TODAY-018) |
| `local_date` | `TEXT NOT NULL`, indexed | ISO date (`2026-12-25`) of the start in `zone_id`: the day the entry counts on (REQ-TODAY-016). Worked out again on every write |
| `note` | `TEXT NOT NULL`, default `''` | The note, at most 140 characters (VAL-TODAY-001) |
| `source` | `TEXT NOT NULL` | `PUNCH` for clock in, `MANUAL` for an entry added by hand |
| `edited_at_epoch_ms` | `INTEGER`, null if never edited | When it was last changed in the editor; set means "Edited by hand" (UI-TODAY-019). Today's note save leaves it alone (REQ-TODAY-012) |
| `deleted_at_epoch_ms` | `INTEGER`, null unless deleted | Soft delete for Undo; such rows are purged on the next launch. Every query below skips them |

At most one row may be running: `end_epoch_ms IS NULL` and `deleted_at_epoch_ms IS NULL`. The DAO checks it inside a transaction, because Room cannot declare a partial unique index (REQ-TODAY-003).

| What Today does | DAO call | SQL, in short | Spec IDs |
|---|---|---|---|
| Watch the running entry | `observeRunning()` | `WHERE end_epoch_ms IS NULL AND deleted_at_epoch_ms IS NULL LIMIT 1` | STATE-TODAY-006, 007, 015, 016 |
| Watch this week's entries | `observeBetween(fromDate, toDate)` | `WHERE local_date BETWEEN :from AND :to AND deleted_at_epoch_ms IS NULL ORDER BY start_epoch_ms, id`, both dates inclusive. Today's change: `, id` is added, so equal starts keep the order they were added | REQ-TODAY-015, 018, 020, 025 |
| Clock in | `insertKeepingOneRunning(entry)` | Inserts a `PUNCH` row with no end and the note field's trimmed text as `note`, unless one is running | REQ-TODAY-001, 003, 009 |
| Clock out | `stopRunningIfValid(endEpochMs, note, isValid)` (TECH-TODAY-017) | Sets `end_epoch_ms`, never before the start, and the note | REQ-TODAY-002, 008, 011 |
| Save the note | `updateRunningNote(note)` | `UPDATE time_entry SET note = :note` on the running row | REQ-TODAY-010, 012 |

### TECH-TODAY-030 Tables `work_schedule` and `work_day`

Schedule versions, read only by Today. Entities `WorkScheduleEntity` and `WorkDayEntity`, read together as `ScheduleWithDays`.

| `work_schedule` column | Type | Holds |
|---|---|---|
| `id` | `INTEGER` primary key, autoincrement | The version's id |
| `effective_from` | `TEXT NOT NULL`, unique index | ISO date from which this version applies. The default version is `2000-01-01` |

| `work_day` column | Type | Holds |
|---|---|---|
| `schedule_id` | `INTEGER NOT NULL`, foreign key to `work_schedule.id`, deleted with it | The version this day belongs to |
| `day_of_week` | `INTEGER NOT NULL` | ISO day number, 1 = Monday to 7 = Sunday |
| `is_working` | `INTEGER NOT NULL` (0 or 1) | Whether the day has expected time |
| `start_minute` | `INTEGER NOT NULL` | Start, minutes after midnight |
| `end_minute` | `INTEGER NOT NULL` | End, minutes after midnight |
| `break_minutes` | `INTEGER NOT NULL` | Scheduled break, taken off the expected time (REQ-TODAY-049) |

The primary key is (`schedule_id`, `day_of_week`), and every version has 7 rows. A day's expected time comes from the version with the latest `effective_from` on or before that day, so past days keep their old hours.

| What Today does | DAO call | Spec IDs |
|---|---|---|
| Watch all versions, for each day's expected time and the schedule hint | `observeAll()`, ordered by `effective_from` | REQ-TODAY-019, 020, 031 |

### TECH-TODAY-031 Preference `week_start`

DataStore Preferences, read through `SettingsRepository`. `week_start` is an `Int`, the ISO day number of the first day of the week, Monday when not set. Today reads it to pick the current week (REQ-TODAY-018, 052) and never writes it.

### TECH-TODAY-017 `TimeEntryDao`

```kotlin
@Transaction
open suspend fun stopRunningIfValid(
    endEpochMs: Long,
    note: String?,
    isValid: (TimeEntryEntity) -> Boolean,
): TimeEntryEntity?
```

`stopRunningIfValid` reads the running entry, ends it only if `isValid` accepts it with the new end, and returns the ended entry, or `null` when nothing was ended (nothing running, or `isValid` said no). The check and the write are one transaction (ARCH-24). `OfflineTimeEntryRepository.clockOut` calls it with an `isValid` that turns the entity into a `TimeEntry` and finds no blocking problem in `validateEntry` (an entry running over 24 hours, or a note over 140 characters, ARCH-23, REQ-TODAY-056). When it returns `null`, the repository reads the running entry once more: none means `NotRunning`, and one means `InvalidEntry` with the problems found. The repository no longer reads the entry and validates it before the write. The breaks tech spec makes it also end the open break in the same transaction (REQ-TODAY-037). The DAO stays an `abstract class` for now ([BACK-09](../../../BACKLOG.md#back-09)).

### Preferences, files and cache

- **TECH-TODAY-018** Inputs kept in the ViewModel's `SavedStateHandle` (ARCH-69). `NOTE_STATE` is saved with `saveable` and `TextFieldState.Saver` (ARCH-105). The others are a `Long?` or `String?`, which the handle stores natively, so they use `getStateFlow(key, null)` and are written with `savedStateHandle[key] = value`.

| Key | Type | Holds | Kept until |
|---|---|---|---|
| `NOTE_STATE` | `TextFieldState` | The note field's text, cursor and selection | The app is closed by the user (REQ-TODAY-059) |
| `NOTE_ENTRY_ID` | `Long?` | The running entry the field's text belongs to, `null` off the clock | The field empties (REQ-TODAY-013, 055) |
| `NOTE_BASE` | `String?` | The stored note the field's text started from, to tell which change is the latest | As `NOTE_ENTRY_ID` (REQ-TODAY-054) |
| `NOTE_FAILED_TEXT` | `String?` | The text whose last save failed, until it is saved or the entry ends | If the stored note changes elsewhere while the field still holds only this text, the stored note wins, so a failed draft can never overwrite a newer note (REQ-TODAY-054) |
| `KEPT_RUNNING_ENTRY_ID` | `Long?` | The entry Keep running was tapped for | That entry ends (REQ-TODAY-030, 058) |

The saving flag is a plain `MutableStateFlow`, not saved (ARCH-64).

## Navigation

- **TECH-TODAY-024** `timerEntries` no longer takes the app's snackbar host, because Today hosts its own messages (TECH-TODAY-019). It calls `koinViewModel()` and passes the ViewModel to `TodayRoute` (UI-27). `TimerRoute` is unchanged. `BareMinimumApp` stops passing the host to `timerEntries`; it keeps the controller for the entry editor's Undo.

```kotlin
fun EntryProviderScope<NavKey>.timerEntries(
    onOpenEntry: (Long) -> Unit,
    onAddEntry: () -> Unit,
)
```

## Screen

- **TECH-TODAY-019** `TodayRoute(viewModel, onOpenEntry, onAddEntry, modifier)`, `internal`. Collects `state` and `events`, creates its own controller with `rememberSnackbarController()` (UI-28), and passes it to `TodayScreenContent`, which gives it to `AppScaffold` (UI-29). The scaffold hosts Today's messages in an `AppSnackbarHost`. It shows `SaveFailed` and every other Today error with that controller, so a message goes away with Today (REQ-TODAY-060). `TodayScreenContent` holds the `AppScaffold` and passes `fullScreenLoading = state.isLoading`. The state starts loading, so the scaffold shows the loading until the first state arrives, and Today has no loading branch of its own.
- **TECH-TODAY-020** `TodayScreenContent(state, noteState, snackbarController, onIntent, modifier)`, `private` (UI-26). Its sections are private composables in the same file, below it (UI-16). They take single state fields and make no checks on them (ARCH-107). It replaces the stateless `TodayScreen`. The clock and break buttons are one private `ClockButtons` composable: a custom `Layout` holding a Material 3 `ToggleButton` for Clock in and Clock out and a `SplitButtonDefaults.TrailingButton` for Break and Resume. Break slides in from the end of the row while the clock button shrinks to make room. A `SubcomposeLayout` around it first measures two sizing buttons that are never placed. When the longest word of Clock out and the wider of Break and Resume do not fit in the row, the buttons are stacked: both are pills of the same height, Clock out on top, and the layout grows downwards to uncover Break (UI-TODAY-024, 025, 033, 037). The decision comes before the buttons are composed, because their shapes depend on it. The two `MeterCard`s sit in a custom `Layout` in `TodayScreenContent`: side by side at the same height, or stacked when the minimum intrinsic width of either is more than half the row (UI-TODAY-001). The `ProgressMeter` does not count in that width, because the wavy bar asks for 240 dp by default. The clock button is read as one plain button with its label, and Break is read by its own spoken label. Amber is the theme's `tertiary`, and Resume uses `primaryContainer`.

## Shared components

All new parameters are optional.

- **TECH-TODAY-021** `EntryRow` becomes a Material 3 `SegmentedListItem`: the time range is its content, the note, breaks and "Edited by hand" its supporting content, and the duration and chevron its trailing content. It gets `shapes: ListItemShapes` and `colors: ListItemColors` parameters, `breaks: String = ""` (already formatted, shown after the note), `breaksSpoken: String = breaks` (its spoken form, A11Y-TODAY-002) and `showsChevron: Boolean = false`. Today passes `ListItemDefaults.segmentedShapes(index, count)` for each entry and spaces them by `ListItemDefaults.SegmentedGap`. `EntryRow` defaults `shapes` to a rectangle in every state (rest, pressed, focused, hovered, dragged and selected), because `ListItemDefaults.shapes(shape = ...)` replaces only the resting shape and the library's rounded pressed shape would show the swipe-to-delete background behind Timesheet's rows. Timesheet keeps flat rows with the default shapes and passes its own container colour.
- **TECH-TODAY-022** `ProgressMeter` gets `isWavy: Boolean = false`. Only Today passes `true`. The gap and minimum width of the red segment change for every caller.
- **TECH-TODAY-023** `AnimatedClockDuration` gets `unitStyle: TextStyle = style` and `unitColor: Color = color` for the letters, and `scalesToFit: Boolean = false`. When true, it measures its row at full size and, if that is wider than the space it is given, draws the row scaled down to that width, with its height following, so the clock stays on one line (A11Y-TODAY-010). Only Today passes `true`. Today uses it in place of `ClockDurationText`.

## Wiring

- **TECH-TODAY-025** `timerModule` keeps `viewModelOf(::TodayViewModel)`. Koin supplies the `SavedStateHandle`, which `KoinModulesVerifyTest` already lists. Time and zone come only from `TimeProvider`, so tests control them with `FakeTimeProvider`. No random values and no new dispatchers are used.
- **TECH-TODAY-026** The keys marked "(new)" in the spec's Copy table are added to the feature's strings. `today_entry_breaks` is a plural. The spoken texts for A11Y-TODAY-007 and 008 get their own keys, `today_break_spoken` and `today_extra_spoken`, and the earlier clock-out time's spoken form gets `today_earlier_clock_out_spoken`.

## New dependencies

None.

## Changes to existing code

- **Entry editor and Timesheet:** only their test fakes change, to match the new repository signatures. The same goes for the fake in `InitializeAppDataUseCaseTest`.
- **Timesheet's bar:** it gets the 4 dp gap and 8 dp minimum before the red segment too, because it is the same component. It stays flat (UI-TODAY-030).
- **`TimeEntryRepository` and `Result`:** only the methods Today calls return `Result` now (TECH-TODAY-008). The others still throw and move with the entry editor and Timesheet; they stay in [BACK-04](../../../BACKLOG.md#back-04).
- **`observeBetween`:** sorts by `start_epoch_ms, id` (TECH-TODAY-029). Timesheet gets the same order.
- **`RoomRepositoriesTest`:** its clock in, clock out and note tests expect a `Result` instead of an exception or `null`.
- **Note field:** `TodayScreenContent` takes `noteState` besides `state` (UI-26). The text field is Material 3's filled `TextField` with the Expressive default shape and colours, and gets `InputTransformation.maxLengthTrim(EntryRules.MAX_NOTE_LENGTH)` directly, built in the UI (ARCH-105, VAL-TODAY-001).
- **`TodayEvent` changes meaning:** today it is the name of the input. The input becomes `TodayIntent` before, or together with, `TodayEffect` becoming `TodayEvent`.
- **`RunningEntryUi`, `MeterUi` and `SinceDay`:** the first two go away and `SinceDay` becomes an enum (ARCH-108). Timesheet keeps its own types.
- **`TodayViewModelTest`:** moves to the new state, intents and constructor.
- **Backlog items closed for Today** in [BACKLOG.md](../../../BACKLOG.md), in part (BACK-01, 02, 03, 12, 14, 15, 20 and 27): uncaught save failures, no `SavedStateHandle`, direct `value` writes, the extra `TodayScreen` level, the note as a `String` (ARCH-105), `running` as a UI class (ARCH-108) and `Difference` worked out in a composable (ARCH-107).

## Where each rule lives

| Spec ID | Carried out by |
|---|---|
| REQ-TODAY-001 | TECH-TODAY-001, 008 |
| REQ-TODAY-002 | TECH-TODAY-001, 008, 013 |
| REQ-TODAY-003 | TECH-TODAY-008, 009; the existing `insertKeepingOneRunning` |
| REQ-TODAY-004 | TECH-TODAY-001, 002 |
| REQ-TODAY-005 | TECH-TODAY-001 |
| REQ-TODAY-006 | TECH-TODAY-001; nothing else ends an entry |
| REQ-TODAY-007 | TECH-TODAY-001, 015 |
| REQ-TODAY-008 | TECH-TODAY-015, 017 |
| REQ-TODAY-009 | TECH-TODAY-001, 018 |
| REQ-TODAY-010 | TECH-TODAY-001, 008, 018 |
| REQ-TODAY-011 | TECH-TODAY-001, 008, 017 |
| REQ-TODAY-012 | TECH-TODAY-008; the existing `updateRunningNote` query |
| REQ-TODAY-013 | TECH-TODAY-001, 018 |
| REQ-TODAY-014 | TECH-TODAY-001, 018 |
| REQ-TODAY-015 | TECH-TODAY-015; the existing `summarizeDay` |
| REQ-TODAY-016 | The existing `attributedDate` |
| REQ-TODAY-017 | The existing `workedTime` |
| REQ-TODAY-018 | The existing `summarizePeriod` |
| REQ-TODAY-019 | The existing `summarizePeriod` |
| REQ-TODAY-020 | TECH-TODAY-001 |
| REQ-TODAY-021 | TECH-TODAY-001 |
| REQ-TODAY-022 | TECH-TODAY-001 |
| REQ-TODAY-023 | TECH-TODAY-001 |
| REQ-TODAY-024 | TECH-TODAY-001 |
| REQ-TODAY-025 | TECH-TODAY-001, 002, 029 |
| REQ-TODAY-026 | TECH-TODAY-003, 004, 024 |
| REQ-TODAY-027 | TECH-TODAY-003, 004, 024 |
| REQ-TODAY-028 | The existing `isRunningTooLong`; TECH-TODAY-001 |
| REQ-TODAY-029 | TECH-TODAY-001, 003, 004 |
| REQ-TODAY-030 | TECH-TODAY-001, 018 |
| REQ-TODAY-031 | TECH-TODAY-001 |
| REQ-TODAY-032 | Existing code: `TimerRoute` is the app's start destination |
| REQ-TODAY-033 | TECH-TODAY-001, 008, 014, 029, 030, 031 |
| REQ-TODAY-034 | TECH-TODAY-001, 029 |
| REQ-TODAY-035 | TECH-TODAY-001, 008; storage in the breaks tech spec |
| REQ-TODAY-036 | TECH-TODAY-001, 008; storage in the breaks tech spec |
| REQ-TODAY-037 | TECH-TODAY-008, 017; storage in the breaks tech spec |
| REQ-TODAY-038 | TECH-TODAY-009, 014; storage in the breaks tech spec |
| REQ-TODAY-039 | TECH-TODAY-015 |
| REQ-TODAY-040 | TECH-TODAY-015 |
| REQ-TODAY-041 | TECH-TODAY-014, 015 |
| REQ-TODAY-042 | TECH-TODAY-010 |
| REQ-TODAY-043 | TECH-TODAY-001 |
| REQ-TODAY-044 | TECH-TODAY-010 |
| REQ-TODAY-045 | TECH-TODAY-010 |
| REQ-TODAY-046 | TECH-TODAY-010 |
| REQ-TODAY-047 | TECH-TODAY-001 |
| REQ-TODAY-048 | TECH-TODAY-001 |
| REQ-TODAY-049 | TECH-TODAY-015; the existing `expectedOn` |
| REQ-TODAY-050 | TECH-TODAY-015 |
| REQ-TODAY-051 | TECH-TODAY-001; nothing else adds a break |
| REQ-TODAY-052 | TECH-TODAY-010 |
| REQ-TODAY-053 | TECH-TODAY-001, 002, 015 |
| REQ-TODAY-054 | TECH-TODAY-001, 018 |
| REQ-TODAY-055 | TECH-TODAY-001, 018 |
| REQ-TODAY-056 | TECH-TODAY-001, 004, 013 |
| REQ-TODAY-057 | TECH-TODAY-010, 011, 027 |
| REQ-TODAY-058 | TECH-TODAY-018 |
| REQ-TODAY-059 | TECH-TODAY-018 |
| REQ-TODAY-060 | TECH-TODAY-001, 018, 019, 024 |
| REQ-TODAY-061 | TECH-TODAY-001, 009 |
| REQ-TODAY-062 | TECH-TODAY-001, 027 |
| REQ-TODAY-063 | TECH-TODAY-001, 018 |
| STATE-TODAY-001 to 005, 017 | TECH-TODAY-002, 020 |
| STATE-TODAY-006 to 016, 018 to 022 | TECH-TODAY-001 |
| VAL-TODAY-001 | TECH-TODAY-020 (the note field's `maxLengthTrim` transformation); the existing `EntryRules.MAX_NOTE_LENGTH` |
| ERR-TODAY-001 | TECH-TODAY-001, 009 |
| ERR-TODAY-002 to 006 | TECH-TODAY-001, 004, 009, 016, 019 |
| UI-TODAY-001, 002 | TECH-TODAY-020 |
| UI-TODAY-003 | TECH-TODAY-002, 005, 020 |
| UI-TODAY-004 | TECH-TODAY-002, 005, 020 |
| UI-TODAY-005 | TECH-TODAY-020, 023 |
| UI-TODAY-006 to 009 | TECH-TODAY-002, 020 |
| UI-TODAY-010 | TECH-TODAY-002, 006, 020 |
| UI-TODAY-011 | TECH-TODAY-002, 006, 012, 020 |
| UI-TODAY-012 | TECH-TODAY-002, 006, 020 |
| UI-TODAY-013, 014 | TECH-TODAY-022 |
| UI-TODAY-015 | TECH-TODAY-020 |
| UI-TODAY-016 to 019 | TECH-TODAY-007, 021 |
| UI-TODAY-020 | TECH-TODAY-002, 020, 028 |
| UI-TODAY-021 | TECH-TODAY-002, 020 |
| UI-TODAY-022 | TECH-TODAY-020 |
| UI-TODAY-023 | The existing `formatDuration` |
| UI-TODAY-024 to 026 | TECH-TODAY-020 |
| UI-TODAY-027 | TECH-TODAY-020, 027 |
| UI-TODAY-028 | TECH-TODAY-020 |
| UI-TODAY-029 | TECH-TODAY-002, 022 |
| UI-TODAY-030 | TECH-TODAY-022 |
| UI-TODAY-031 | TECH-TODAY-020, 021 |
| UI-TODAY-032 | TECH-TODAY-007, 021, 026 |
| UI-TODAY-033, 034 | TECH-TODAY-020 |
| UI-TODAY-035 | TECH-TODAY-023 |
| UI-TODAY-036 to 038 | TECH-TODAY-020 |
| UI-TODAY-039 | TECH-TODAY-012 |
| UI-TODAY-040 | TECH-TODAY-001, 002, 005, 020 |
| A11Y-TODAY-001 | TECH-TODAY-020 |
| A11Y-TODAY-002 | TECH-TODAY-023; the existing `DurationText` |
| A11Y-TODAY-003 to 006 | TECH-TODAY-020 |
| A11Y-TODAY-007, 008 | TECH-TODAY-020, 026 |
| A11Y-TODAY-009 | TECH-TODAY-020, 022, 023 |
| A11Y-TODAY-010 | TECH-TODAY-020, 021, 023 |

## Exceptions to standards

- **Exception to ARCH-65, approved by the developer on 2026-12-25:** the note autosave (REQ-TODAY-010) does not take the busy flag. It runs by itself while the user types, and the flag would disable the clock buttons each time. It still catches failures and sends `SaveFailed(SaveNote)`.
- **Exception to DEV-86 and DEV-87, approved by the developer on 2026-12-28:** the repository's `storing` helper catches a `CancellationException` and, once `ensureActive()` shows the caller is still active, returns `Error(Storage)` instead of rethrowing it. A closed database throws a `CancellationException` that is not the caller's own cancellation, and rethrowing it would skip the `SaveFailed` message. The caller's own cancellation still propagates.
- **Exception to ARCH-61, approved by the developer on 2026-12-25:** the ticker's shared `now` flow stops the moment its last collector leaves (`SharingStarted.WhileSubscribed(stopTimeoutMillis = 0, replayExpirationMillis = 0)`, set through `toSharedFlow`). With the default 5 s delay on both `state` and `now`, ticking would run up to 10 s after the screen stops collecting, and REQ-TODAY-048 allows 5 s. Ticking is cheap to restart, because coming back recalculates from the stored data first.

- **Exception to ARCH-65, approved by the developer on 2026-12-25:** opening the running entry in the editor (REQ-TODAY-060) saves the waiting note without the busy flag, like the autosave, so the buttons do not flicker as the editor opens.
- **Exception to ARCH-18, approved by the developer on 2026-12-25:** the break buttons and the break tests are built before `timer/breaks.md` is approved, because Today's spec defines them. Break storage waits for the breaks spec, and until then the repository's break writes return `Storage`.

## Open questions

None.

## Changelog

| Version | Date | Spec version | Change | IDs added / changed / removed |
|---|---|---|---|---|
| 0.1 | 2026-12-25 | 1.0 | First draft | TECH-TODAY-001 to 027 |
| 0.2 | 2026-12-25 | 1.0 | One-off output is an event, sent through an unbuffered channel (ARCH-104, which replaces ARCH-63) | Changed TECH-TODAY-001, 004, 019 |
| 0.3 | 2026-12-25 | 1.0 | The note field is a `TextFieldState` in the ViewModel (ARCH-105) | Changed TECH-TODAY-001, 002, 003, 018 |
| 0.4 | 2026-12-25 | 1.0 | Flat state with plain values (ARCH-106 to ARCH-108) | Added TECH-TODAY-028. Changed TECH-TODAY-002, 005, 006, 020, 027 |
| 0.5 | 2026-12-25 | 1.0 | The note's length limit is built in the UI, not the ViewModel (ARCH-105) | Changed TECH-TODAY-001, 020 |
| 0.6 | 2026-12-25 | 1.0 | Describes the tables and preference Today uses, so this file is the source for them | Added TECH-TODAY-029 to 031 |
| 1.0 | 2026-12-25 | 1.1 | Approved by the developer. Open questions answered: break storage in its own tech spec, `Result` for Today's methods only, ARCH-65 exception for the note save, spec v1.1 rules | TECH-TODAY-001 to 031 |
| 1.1 | 2026-12-25 | 1.2 | Every way into the editor for the running entry saves a waiting note first, and the editor opens even if that save fails | Changed TECH-TODAY-001 |
| 1.1 | 2026-12-25 | 1.2 | Approved by the developer | TECH-TODAY-001 |
| 1.2 | 2026-12-25 | 1.2 | Records the approved ARCH-61 exception for the ticker, found while implementing | Exceptions to standards |
| 1.3 | 2026-12-25 | 1.2 | Adds the `NOTE_FAILED_TEXT` saved value found while fixing REQ-TODAY-054, and records three more approved exceptions | TECH-TODAY-018, Exceptions to standards |
| 1.4 | 2026-12-26 | 1.3 | The note field is the filled Expressive `TextField` (with `maxLengthTrim`). Entries use `SegmentedListItem` through `EntryRow`, whose default shape is a rectangle in every state, so Timesheet's rows stay flat. The UI-06 exception for the entry gap and corner sizes is gone, because the screen takes both from the component's defaults (UI-30). The split button's corner animation is not final | TECH-TODAY-021, Exceptions to standards |
| 1.5 | 2026-12-28 | 1.5 | For spec v1.5 (REQ-TODAY-060, 061, 063, A11Y-TODAY-010) and the verification: Today uses `AppScaffold` with its own `SnackbarController` and `timerEntries` takes no host; `AnimatedClockDuration` gets `scalesToFit`; clock out checks and ends the entry in one DAO transaction (`stopRunningIfValid`, ARCH-24); a stale `NotRunning` is dropped; the autosave starts when an entry appears; `breaksSpoken`, `today_earlier_clock_out_spoken` and `maxLengthTrim` are listed | TECH-TODAY-001, 016, 017, 019, 021, 023, 024, 026 |
| 1.5 | 2026-12-28 | 1.5 | Approved by the developer | TECH-TODAY-001, 016, 017, 019, 021, 023, 024, 026 |
| 1.6 | 2026-12-28 | 1.6 | Matches the built code: the clock and break buttons are a custom `ClockButtons` layout, not `SplitButtonLayout`; `storing` rethrows only the caller's own cancellation and turns any other `CancellationException` into `Storage` (approved exception to DEV-86 and DEV-87); `stopRunning` is gone, only `stopRunningIfValid` remains; `TodayScreenContent` holds `AppScaffold` with `fullScreenLoading = state.isLoading` and takes `noteState` and the controller | TECH-TODAY-016, 017, 019, 020, Exceptions to standards |
| 1.6 | 2026-12-28 | 1.6 | Approved by the developer | TECH-TODAY-016, 017, 019, 020 |
| 1.7 | 2027-01-02 | 1.7 | For spec v1.7: the clock buttons and the meter cards are stacked when their text does not fit side by side. Matches the built code; waits for the developer's approval | TECH-TODAY-020 |
| 1.7 | 2027-01-02 | 1.7 | Approved by the developer | TECH-TODAY-020 |
