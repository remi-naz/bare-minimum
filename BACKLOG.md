# BareMinimum backlog

The single list of everything to change later: code that breaks a rule, code that does not match its spec yet, and missing tooling. Other docs never list these gaps themselves; they cite the item's ID (DEV-91). Read [CLAUDE.md](CLAUDE.md) first.

## How the backlog works

- Each item has a stable ID: `BACK-` and a number padded to at least two digits (`BACK-07`, `BACK-100`).
- A new item takes the number in "Next free ID" below, which then goes up by one. IDs are never renumbered or reused, so a removed item's ID stays unused.
- An item is listed twice: a row in the table of open items, and its details under "Details". The details are headed by the bare ID, so the table links to them (`#back-07`).
- A change that fixes an item removes both its row and its details in the same branch (DEV-92). The commit says which IDs it closes. A fix of part of an item updates its text to say what is left.
- An item that will not be done is removed the same way, with the reason in the commit body.
- Status is `Open`, or `In progress` with the branch that works on it.
- Kind is `Rule gap` (code breaks a rule), `Spec gap` (code does not match its spec yet) or `Tooling`.
- Existing code that breaks a rule is changed only when a task asks for it (AGENT-08, AGENT-09). New code follows the rules anyway.
- Approved exceptions (DEV-76) are not backlog items, because nothing is meant to change. They stay in the commit body, a code comment and the tech spec.

**Next free ID:** BACK-37

## Open items

| ID | Item | Status | Rules |
|---|---|---|---|
| [BACK-01](#back-01) | Some writes do not catch failures | Open | ARCH-65 |
| [BACK-02](#back-02) | Most ViewModels take no `SavedStateHandle` | Open | ARCH-69 |
| [BACK-03](#back-03) | Direct `MutableStateFlow.value` writes | Open | DEV-85 |
| [BACK-04](#back-04) | Two repositories throw instead of returning `Result` | Open | DEV-86 |
| [BACK-05](#back-05) | No database constraint for one running entry | Open | ARCH-25 |
| [BACK-06](#back-06) | Launch housekeeping failures are ignored | Open | ARCH-58, ARCH-94, DEV-87 |
| [BACK-07](#back-07) | Test fakes are copied into each feature | Open | DEV-61 |
| [BACK-09](#back-09) | The DAOs are abstract classes | Open | ARCH-87 |
| [BACK-10](#back-10) | Inputs are `XxxEvent` with action names, not `XxxIntent` | Open | ARCH-102 |
| [BACK-11](#back-11) | One-off outputs are buffered `XxxEffect` channels | Open | ARCH-104 |
| [BACK-12](#back-12) | Text fields keep their text as a `String` | Open | ARCH-105 |
| [BACK-13](#back-13) | `EntryEditorUiState` holds logic | Open | ARCH-107 |
| [BACK-14](#back-14) | State classes group fields in UI classes of our own | Open | ARCH-108 |
| [BACK-15](#back-15) | Composables check or combine state fields | Open | ARCH-107 |
| [BACK-16](#back-16) | State is named `XxxUiState` and `uiState` | Open | ARCH-60, ARCH-106 |
| [BACK-17](#back-17) | Spacing written as `dp` literals | Open | UI-06, UI-07 |
| [BACK-18](#back-18) | Wrong vertical padding on two screens | Open | UI-06 |
| [BACK-19](#back-19) | Only Schedule and Today have `XxxScreenContent` and their previews | Open | UI-18, UI-26 |
| [BACK-20](#back-20) | Screens have a level between route and content | Open | UI-27 |
| [BACK-21](#back-21) | Routes get their ViewModel from a default parameter | Open | UI-27 |
| [BACK-22](#back-22) | `DeletedEntryUndo` gets its own ViewModel | Open | UI-11, DEV-22 |
| [BACK-23](#back-23) | Private sections take the whole state or `onEvent` | Open | UI-16 |
| [BACK-24](#back-24) | Entry editor top app bar has no scroll behaviour | Open | UI-17 |
| [BACK-25](#back-25) | Some private composables have no `modifier` | Open | UI-08 |
| [BACK-26](#back-26) | Directional padding instead of `spacedBy` | Open | UI-25 |
| [BACK-27](#back-27) | Today is missing breaks and reduced motion | Open | [today.md](docs/specs/timer/today.md) |
| [BACK-28](#back-28) | Geist fonts are not in the theme | Open | [design](docs/design/README.md) |
| [BACK-29](#back-29) | No UI or screenshot tests | Open | DEV-62 |
| [BACK-30](#back-30) | Two screens use Material's `Scaffold` | Open | UI-29 |
| [BACK-31](#back-31) | `when` statements that act have branches without braces | Open | DEV-93 |
| [BACK-32](#back-32) | Some Today calculations have thin tests | Open | DEV-63 |
| [BACK-33](#back-33) | Today's clock buttons may not fit at 200% font size | Open | A11Y-TODAY-010 |
| [BACK-34](#back-34) | Today's clock buttons may not match the spec's motion | Open | UI-TODAY-033, UI-TODAY-037 |
| [BACK-35](#back-35) | Destructuring uses parentheses instead of square brackets | Open | DEV-94 |
| [BACK-36](#back-36) | Schedule and Today have helpers used once or twice | Open | DEV-95, ARCH-110 |

## Details

### BACK-01

**Some writes do not catch failures**

- **Kind:** Rule gap
- **Rules:** ARCH-65, "Errors and validation" in [docs/02-architecture.md](docs/02-architecture.md)
- **Added:** 2026-12-25

`SettingsViewModel`'s `SetWeekStart` write does not catch exceptions. A storage failure there crashes the app.

### BACK-02

**Most ViewModels take no `SavedStateHandle`**

- **Kind:** Rule gap
- **Rules:** ARCH-69
- **Added:** 2026-12-25

Timesheet, Settings, Entry editor and Entry undo do not take a `SavedStateHandle`. They lose drafts and selections on process death. Only Schedule and Today follow the rule.

### BACK-03

**Direct `MutableStateFlow.value` writes**

- **Kind:** Rule gap
- **Rules:** DEV-85
- **Added:** 2026-12-25

These files assign `MutableStateFlow.value` directly instead of using `update { }`: `EntryEditorViewModel`, and the tests `FlowSharingTest`, `EntryEditorViewModelTest`, `SettingsViewModelTest`, and the Today tests `Fakes.kt` (`holdRunning`) and `TodayViewModelTotalsTest`.

### BACK-04

**Two repositories throw instead of returning `Result`**

- **Kind:** Rule gap
- **Rules:** DEV-86
- **Added:** 2026-12-25

The methods of `TimeEntryRepository` and `SettingsRepository` still throw, or let storage errors through, instead of returning `Result`. The Today tech spec moves only the methods Today calls (TECH-TODAY-008); the rest move with the entry editor and Timesheet.

### BACK-05

**No database constraint for one running entry**

- **Kind:** Rule gap
- **Rules:** ARCH-25
- **Added:** 2026-12-25

Only the DAO transactions keep at most one entry running. Room's `@Index` cannot express a partial `WHERE` index, so adding one is a schema change with a migration (ARCH-82).

### BACK-06

**Launch housekeeping failures are ignored**

- **Kind:** Rule gap
- **Rules:** ARCH-58, ARCH-94, DEV-87
- **Added:** 2026-12-25

`initKoin` runs `initializeAppData()` inside `runCatching` and records nothing. `runCatching` also catches cancellation.

### BACK-07

**Test fakes are copied into each feature**

- **Kind:** Rule gap
- **Rules:** DEV-61
- **Added:** 2026-12-25

Each feature has its own copy of the fakes in its `commonTest`, because features cannot share test code yet. The formatters in ARCH-110 follow the same pattern.

### BACK-09

**The DAOs are abstract classes**

- **Kind:** Rule gap
- **Rules:** ARCH-87
- **Added:** 2026-12-25

`TimeEntryDao` and `WorkScheduleDao` in `core:database` are `abstract class`es with `@Transaction open suspend fun` transactions. Converting them changes no schema or stored data.

### BACK-10

**Inputs are `XxxEvent` with action names, not `XxxIntent`**

- **Kind:** Rule gap
- **Rules:** ARCH-102
- **Added:** 2026-12-25

Every ViewModel, screen, preview and test except Schedule's and Today's still uses `onEvent` and `XxxEvent`. Members are named after the action (`ClockIn`, `SetStart`, `Save`) instead of the interaction. [docs/02-architecture.md](docs/02-architecture.md) and [docs/04-screens.md](docs/04-screens.md) describe the code as it is until then. Do this before BACK-11 in each screen.

### BACK-11

**One-off outputs are buffered `XxxEffect` channels**

- **Kind:** Rule gap
- **Rules:** ARCH-104
- **Added:** 2026-12-25

Every ViewModel except Schedule's and Today's still names its one-off output `XxxEffect`, `effectChannel` and `effects`. The channels use `Channel.BUFFERED`, and some sends use `trySend`. `XxxEvent` is still the name of the input there, so rename it to `XxxIntent` first (BACK-10).

### BACK-12

**Text fields keep their text as a `String`**

- **Kind:** Rule gap
- **Rules:** ARCH-105
- **Added:** 2026-12-25

These text fields take their text as a `String`, not a `TextFieldState` owned by the ViewModel: the entry editor note, and Schedule's break field. The break field keeps it in a `remember` in `BreakTextField`. None of them survives process death through `TextFieldState.Saver`.

### BACK-13

**`EntryEditorUiState` holds logic**

- **Kind:** Rule gap
- **Rules:** ARCH-107
- **Added:** 2026-12-25

`EntryEditorUiState` has the `get()` properties `showEndsNextDay` and `canSave`. The other state classes hold none, apart from the approved exception `TimelineRange` in `ScheduleState`.

### BACK-14

**State classes group fields in UI classes of our own**

- **Kind:** Rule gap
- **Rules:** ARCH-108
- **Added:** 2026-12-25

In `TimesheetUiState`, each `HistoryDayUi` row holds its own list of `HistoryEntryUi`.

### BACK-15

**Composables check or combine state fields**

- **Kind:** Rule gap
- **Rules:** ARCH-107
- **Added:** 2026-12-25

Every screen except the Calendar placeholder works out values from state in composables. Examples: `day in workingDays` and the timeline rows' status (Schedule), `Difference` (Timesheet), `endError` (entry editor), `days.isEmpty()` (Timesheet) and `workingDays.size` (Settings).

### BACK-16

**State is named `XxxUiState` and `uiState`**

- **Kind:** Rule gap
- **Rules:** ARCH-60, ARCH-106
- **Added:** 2026-12-25

Every state class except `ScheduleState` and `TodayState` is still named `XxxUiState`, in `XxxUiState.kt`. Every other ViewModel, screen, preview and test still uses `uiState`. [docs/02-architecture.md](docs/02-architecture.md) and [docs/04-screens.md](docs/04-screens.md) keep the old names until then.

### BACK-17

**Spacing written as `dp` literals**

- **Kind:** Rule gap
- **Rules:** UI-06, UI-07
- **Added:** 2026-12-25

Screens and shared components still write spacing as `dp` literals, mostly 4, 8, 12, 16 and 20 dp, and a few 2 and 6 dp. They need `MaterialTheme.spacing` instead.

### BACK-18

**Wrong vertical padding on two screens**

- **Kind:** Rule gap
- **Rules:** UI-06
- **Added:** 2026-12-25

Settings and Timesheet put 16 dp above their content, and Settings also below it. They need `screenVerticalPadding` (8 dp), which Schedule and the entry editor already use.

### BACK-19

**Only Schedule and Today have `XxxScreenContent` and their previews**

- **Kind:** Rule gap
- **Rules:** UI-18, UI-26
- **Added:** 2026-12-25

Only Schedule and Today have an `XxxScreenContent` and an `XxxScreenContentPreview`. `EntryEditorContent` is the closest of the others and still needs the new name and parameters.

### BACK-20

**Screens have a level between route and content**

- **Kind:** Rule gap
- **Rules:** UI-27, UI-26
- **Added:** 2026-12-25

Timesheet, Settings and the entry editor still have a stateless `XxxScreen` between the route composable and the body. It holds the `Scaffold`, top app bar and dialogs where the screen has them. Calendar, a placeholder with no ViewModel, has only a `CalendarScreen` that its navigation entry calls.

### BACK-21

**Routes get their ViewModel from a default parameter**

- **Kind:** Rule gap
- **Rules:** UI-27
- **Added:** 2026-12-25

The route composables of Timesheet, Settings and the entry editor get their ViewModel through `= koinViewModel()` instead of from the navigation entry.

### BACK-22

**`DeletedEntryUndo` gets its own ViewModel**

- **Kind:** Rule gap
- **Rules:** UI-11, DEV-22
- **Added:** 2026-12-25

`DeletedEntryUndo`, which the shell calls and which has no navigation entry, calls `koinViewModel()` itself.

### BACK-23

**Private sections take the whole state or `onEvent`**

- **Kind:** Rule gap
- **Rules:** UI-16
- **Added:** 2026-12-25

These private sections take the whole `uiState`, `onEvent` or both: `WorkedRow` (entry editor), `PeriodSwitcher`, `SummaryCard` and `DayCard` (Timesheet), and `ScheduleRow` (Settings).

### BACK-24

**Entry editor top app bar has no scroll behaviour**

- **Kind:** Rule gap
- **Rules:** UI-17
- **Added:** 2026-12-25

The entry editor's `CenterAlignedTopAppBar` has no `scrollBehavior`.

### BACK-25

**Some private composables have no `modifier`**

- **Kind:** Rule gap
- **Rules:** UI-08
- **Added:** 2026-12-25

Some private composables have no `modifier` parameter.

### BACK-26

**Directional padding instead of `spacedBy`**

- **Kind:** Rule gap
- **Rules:** UI-25
- **Added:** 2026-12-25

Some children push their siblings away with directional padding instead of `Arrangement.spacedBy` or a `Spacer`: the title and second section header in `SettingsScreen.kt`, and the title item in `TimesheetScreen.kt`.

### BACK-27

**Today is missing breaks and reduced motion**

- **Kind:** Spec gap
- **Rules:** [docs/specs/timer/today.md](docs/specs/timer/today.md)
- **Added:** 2026-12-25

The Today screen follows its spec and tech spec, [today.kmp.tech.md](docs/specs/timer/today.kmp.tech.md), except:

- Breaks have no storage yet, so Break shows the save error in the real app (T-077 is not written). They need their own spec, `timer/breaks.md`, first.
- The wave does not stand still when the user asks for reduced motion (A11Y-TODAY-009). It needs a setting for each platform.

### BACK-28

**Geist fonts are not in the theme**

- **Kind:** Spec gap
- **Rules:** [docs/design/README.md](docs/design/README.md)
- **Added:** 2026-12-25

The design's typography, Geist and Geist Mono, is not wired into the theme.

### BACK-29

**No UI or screenshot tests**

- **Kind:** Tooling
- **Rules:** DEV-62
- **Added:** 2026-12-25

The project has no UI or screenshot test library, so the layout, colour, motion and screen reader rules in the specs are checked by hand. The developer chose this on 2026-12-24 and planned UI testing as separate work. Adding a library needs the developer's approval (AGENT-12, DEV-56).

### BACK-30

**Two screens use Material's `Scaffold`**

- **Kind:** Rule gap
- **Rules:** UI-29
- **Added:** 2026-12-27

The Schedule editor and the entry editor still use `Scaffold` with their own `AppSnackbarHost`. They need `AppScaffold`, passing their `SnackbarController` to it instead of passing its `snackbarHostState` down to the content. Decide then whether their loading indicators move to `fullScreenLoading`.

### BACK-31

**`when` statements that act have branches without braces**

- **Kind:** Rule gap
- **Rules:** DEV-93
- **Added:** 2026-12-27

12 `when` statements in 9 files do something but have branches without braces:

- Entry editor: `EntryEditorScreen` (3), `EntryEditorViewModel` and `DeletedEntryUndo`.
- Settings: `SettingsScreen`, `SettingsViewModel` and `ScheduleScreen`, which is a reference file (ARCH-103).
- Timesheet: `TimesheetScreen` (2) and `TimesheetViewModel`.
- Design system: `DayBar`.

### BACK-32

**Some Today calculations have thin tests**

- **Kind:** Rule gap
- **Rules:** DEV-63
- **Added:** 2026-12-26

In `core:domain` `calc`, `exceedsMaxDuration` and `openBreak` have no tests of their own. `earlyClockOut` is tested in one time zone only. Worked time with breaks inside overlapping entries is not tested, and the breaks spec has to decide that rule first.

### BACK-33

**Today's clock buttons may not fit at 200% font size**

- **Kind:** Spec gap
- **Rules:** A11Y-TODAY-010 ([today.md](docs/specs/timer/today.md))
- **Added:** 2026-12-28

In `ClockButtons`, Break takes the width its label needs first, and Clock out gets what is left, which may be very little. On a narrow phone (320 to 360 dp) at 200% font size, "Clock out" may break inside a word or lose its text, both on the clock and on a break. Check it on a device, then decide how the two buttons share the row, for example Break at most half of it.

### BACK-34

**Today's clock buttons may not match the spec's motion**

- **Kind:** Spec gap
- **Rules:** UI-TODAY-033, UI-TODAY-037 ([today.md](docs/specs/timer/today.md))
- **Added:** 2026-12-28

In `ClockButtons`, Clock out probably keeps the toggle button's own pressed shape, so all four corners change when pressed, not only the inner ones. Material's `ToggleButton` does not animate its container colour, so the change to red is probably instant. Check both on a device, then animate the colour or drop the rule from the spec.

### BACK-35

**Destructuring uses parentheses instead of square brackets**

- **Kind:** Rule gap
- **Rules:** DEV-94
- **Added:** 2026-12-28

24 destructurings in 17 files still use parentheses (`val (a, b)`, `{ (a, b) -> }`, `for ((a, b) in ...)`):

- Design system and domain: `DurationText` (3), `WorkedTime` (3) and `NavigationState`.
- Today: `TodayViewModel` (3) and `TodayScreen` (2).
- Timesheet: `TimesheetViewModel` and `TimesheetScreen`.
- Tests: `SpacingTest`, `SchedulesTest`, `ScheduleViewModelTest`, `ScheduleViewModelTotalsTest`, `BreakRulesTest`, `EntryEditorViewModelTest`, `TodayViewModelEntriesTest`, `TodayViewModelNoteTest`, `TodayViewModelLongRunningTest` and `TodayViewModelClockTest`.

### BACK-36

**Schedule and Today have helpers used once or twice**

- **Kind:** Rule gap
- **Rules:** DEV-95, ARCH-110
- **Added:** 2026-12-31

34 functions have only one or two call sites and should be inlined:

| File | Used once | Used twice |
|---|---|---|
| `ScheduleViewModel` | `initState`, `onWorkingDayToggle`, `mostSharedTiming`, `onCopyConfirm`, `onBackClick`, `onSaveClick`, `toDayTiming` | `daysOrDefault`, `toTimings` |
| `ScheduleScreen` | `animateTrackBarAsState`, `breakFractionOf`, `dashedPill`, `fadeVerticalEdges`, `copySummary`, `problemText` | `connectedShapes`, `grownBy`, `collapsed` |
| `TodayViewModel` | `onClockInClick`, `onClockOutClick`, `onBreakClick`, `onResumeClick`, `autosaveNote`, `syncNote`, `buildState`, `toTodayEntryUi` | `finishSave`, `openEntry`, `saveWaitingNote`, `storeNote`, `meterOf`, `sinceDay` |
| `TodayScreen` | `failureMessage` | `rememberLastWhile` |

Inlining `finishSave` and `storeNote` repeats their error handling in two places each. Ask the developer whether they stay as exceptions (DEV-76). ARCH-103 points to `initState()` and `onSaveClick()`, so update its table in the same change.

`TimeFormat` is copied in `entry`, `settings`, `timesheet` and `timer`, and the short month names in the first three. They belong in `core:designsystem` (ARCH-110). The other features have not been checked for helpers used once or twice.
