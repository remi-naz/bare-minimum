---
title: Today test plan  
spec: timer/today.md  
spec_version: 1.7  
tech_specs:  
  - timer/today.kmp.tech.md 1.7  
area: timer  
area_code: TODAY  
status: approved  
version: 1.4  
coverage_target: 80  
created: 2026-12-25  
updated: 2027-01-02  
approved: 2027-01-02  

---

# Today test plan

## Summary

The plan tests `TodayViewModel` with fakes, the new time functions in `core:domain`, the Room repository, the duration formatters and the start destination. The project has no UI test library, so layout, colour, motion and screen reader rules are checked by hand, and the state behind each of them is tested in the ViewModel. The plan is written against spec v1.7 and tech spec v1.7, with no open questions or spec problems.

| Level | must | should | could | Total |
|---|---|---|---|---|
| unit | 68 | 12 | 0 | 80 |
| integration | 8 | 1 | 0 | 9 |
| e2e | 0 | 0 | 0 | 0 |

Spec ID coverage: 142 of 142 (30 only by hand, 16 partly by hand). Line coverage target: 80% of new or changed code. The project has no coverage tool, so coverage is reviewed by reading the tests against the code.

## Spec problems

None. The two found in spec v1.1 (REQ-TODAY-056 against REQ-TODAY-060, and a failing note save before the editor opens) were fixed in spec v1.2.

## Open questions

- [x] 1. Which ways into the editor save a waiting note first? Raised 2026-12-25. Answered 2026-12-25: all three that open the running entry; written into spec v1.2 (REQ-TODAY-056, 060) and tech spec v1.1 (TECH-TODAY-001).
- [x] 2. If the waiting note fails to save, does the editor open? Raised 2026-12-25. Answered 2026-12-25: yes, after the error; written into REQ-TODAY-060.
- [x] UI tests. Answered 2026-12-24 for the Schedule plan, and it holds here: UI and accessibility rules stay checked by hand; UI testing is planned as separate work.

## Project test setup

- **Libraries:** `kotlin-test`, `kotlinx-coroutines-test`, `koin-test`. No mocking library, Turbine, Robolectric, UI test or screenshot library, and no `room-testing` (docs/06-testing.md, DEV-56, DEV-61).
- **Where tests go:** time functions in `core/domain/src/commonTest` (DEV-63); the ViewModel in `feature/timer/impl/src/commonTest`, package `...feature.timer.impl.today` (DEV-65); restoring after process death in `feature/timer/impl/src/iosTest`, because saved state is a stub in Android host tests (ARCH-69, docs/06-testing.md); Room in `core/data/src/iosTest` against `Room.inMemoryDatabaseBuilder<BareMinimumDatabase>().build(Dispatchers.IO)` (DEV-64); formatters in `core/designsystem/src/iosTest`; the start destination in `shared/src/commonTest/.../NavigatorTest` (DEV-69).
- **ViewModel tests** follow DEV-65 and the Schedule tests (ARCH-103): `Dispatchers.setMain(UnconfinedTestDispatcher())`, `state` and `events` collected in `backgroundScope`, `SavedStateHandle()` by default. Typing goes through `noteState.setTextAndPlaceCursorAtEnd(...)`, then `Snapshot.sendApplyNotifications()` and `runCurrent()` (docs/06-testing.md, ARCH-105). Time moves only by setting `FakeTimeProvider.current` and advancing virtual time (DEV-68).
- **Results:** repository writes return `Result<D, TimeEntryError>` (TECH-TODAY-008, DEV-86). Tests assert on results and on `TodayEvent.SaveFailed(action)`, not on exceptions.
- **Existing tests:** `TodayViewModelTest` has ten tests on the old state. The test-writing step moves them to the new state, intents and constructor (tech spec, "Changes to existing code") and tags the ones that match a test here, never weakening one (DEV-67). `tSched053...` already covers REQ-TODAY-031. `RoomRepositoriesTest` clock in, clock out and note tests change to `Result`. `NavigatorTest.startsOnTimerWithOnlyItsStackInUse` covers REQ-TODAY-032.
- **Naming:** `<ClassUnderTest>Test` classes, camelCase behaviour sentences (DEV-20). The test-writing step puts the test ID and spec IDs in each test's KDoc. A large ViewModel suite may split by topic as Schedule does (`TodayViewModelBreakTest`, `TodayViewModelNoteTest`, ...).
- **Commands:** `./gradlew testAndroidHostTest --continue` for unit tests; `./gradlew iosSimulatorArm64Test --continue` for iOS tests, including Room and process death (needs full Xcode, DEV-70).

### Shared test data

Unless a test says otherwise: zone `Europe/Berlin`; now is Wednesday 2026-12-09 14:00; week start Monday, so the current week is Monday 2026-12-07 to Sunday 2026-12-13. "Default week" is Monday to Friday 09:00–17:00 with a 30 minute break (7h 30m a day, 37h 30m a week), weekend off, effective 2000-01-01. Calculation tests also use `Asia/Kolkata`, as DEV-63 asks.

### Fakes used across the plan

- `FakeTimeEntryRepository` (timer feature): entries with their breaks in a `MutableStateFlow`, keeping the real repository's rules (DEV-61): one running entry, one open break. Writes return `Result` as TECH-TODAY-008 says. It records every write in order in `calls` (for example `UpdateRunningNote("X")`, `ClockOut(end, note)`). `nextError[operation]` makes the next call of that operation return that error. `gate` is a `CompletableDeferred` a write waits on. `holdRunning` keeps `observeRunning` from emitting. `restore(id)` clears a delete.
- `FakeWorkScheduleRepository`: versions in a `MutableStateFlow`, default week unless a test says otherwise.
- `FakeSettingsRepository`: settings in a `MutableStateFlow`; week start Monday.
- `FakeTimeProvider`: `current` instant and a zone that a test can change. It counts calls to `now()` for T-TODAY-047.

## Tests

### Clocking in and out

#### T-TODAY-001 Clock in stores a running entry with the trimmed note
- **Covers:** REQ-TODAY-001, REQ-TODAY-009, STATE-TODAY-009, STATE-TODAY-011
- **Level:** unit · **Priority:** must
- **Under test:** `TodayViewModel.onIntent(OnClockInClick)`, `noteState`, state `clockStatus`, `runningSinceTime`
- **Given** off the clock, and "  Planning  " typed in the note field
- **When** Clock in is tapped
- **Then** the fake holds one running entry starting 2026-12-09 14:00 in `Europe/Berlin` with note "Planning"; `clockStatus` is `OnTheClock`, `runningSinceTime` is 14:00 and `runningSinceDay` is `Today`
- **Fakes:** all four shared fakes
- **Data:** leading and trailing spaces must be trimmed
- **Notes:** the note typed off the clock is saved with the clock in (REQ-TODAY-009)

#### T-TODAY-002 Clock out ends the running entry at the tap and empties the note field
- **Covers:** REQ-TODAY-002, REQ-TODAY-013, STATE-TODAY-010, STATE-TODAY-012
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnClockOutClick)`, `noteState`, state `clockStatus`
- **Given** on the clock since 09:00 with stored note "Planning", shown in the field
- **When** Clock out is tapped at 14:00
- **Then** the fake records `ClockOut(14:00, ...)`, the entry ends at 14:00, `clockStatus` is `OffTheClock` and `noteState` is empty
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

#### T-TODAY-003 Clock out after 24 hours opens the editor instead of saving
- **Covers:** REQ-TODAY-056, REQ-TODAY-060, STATE-TODAY-021
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnClockOutClick)`, `events`
- **Given** a running entry with id 7
- **When** Clock out is tapped
- **Then** with the entry started exactly 24 hours ago, it is saved as in T-TODAY-002. With it started 24 hours and 1 second ago, `OpenEntry(7)` is sent, the entry is still running and the fake records no `ClockOut`. With "Draft" typed 200 ms before, the fake records `UpdateRunningNote("Draft")` before `OpenEntry(7)`
- **Fakes:** shared fakes
- **Data:** start 2026-12-08 14:00:00 (exactly 24 h, saves) and 2026-12-08 13:59:59 (opens the editor)
- **Notes:** none

#### T-TODAY-004 Clock in while another entry is already running creates nothing
- **Covers:** REQ-TODAY-003, ERR-TODAY-001, STATE-TODAY-011
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnClockInClick)`, `events`, state `clockStatus`
- **Given** off the clock on screen, while the fake already holds a running entry from 13:00 that `observeRunning` has not sent yet, and `clockIn` returns `AlreadyRunning`
- **When** Clock in is tapped and the fake then sends the running entry
- **Then** no event is sent, the fake still holds one entry, and `clockStatus` is `OnTheClock` with `runningSinceTime` 13:00
- **Fakes:** `FakeTimeEntryRepository` with `nextError[clockIn] = AlreadyRunning` and the running entry held back
- **Data:** none
- **Notes:** the race the repository guards against; the screen shows the running entry

#### T-TODAY-005 The clock and break buttons ignore taps while saving
- **Covers:** REQ-TODAY-004, STATE-TODAY-005
- **Level:** unit · **Priority:** must
- **Under test:** state `areClockButtonsEnabled`, `onIntent`
- **Given** off the clock, with the fake's `gate` holding writes
- **When** Clock in is tapped, then Clock in and Break are tapped again before the gate opens, then the gate opens
- **Then** while held, `areClockButtonsEnabled` is false and the fake records one `ClockIn`; after the gate opens it is true and `clockStatus` is `OnTheClock`
- **Fakes:** `FakeTimeEntryRepository.gate`
- **Data:** the same check on the clock with Break held, and with Clock out held
- **Notes:** none

#### T-TODAY-006 Clocking in works on a day off
- **Covers:** REQ-TODAY-005
- **Level:** unit · **Priority:** should
- **Under test:** `onIntent(OnClockInClick)`, state `todayMeterStatus`
- **Given** now is Saturday 2026-12-12 10:00, a day off in the default week
- **When** Clock in is tapped
- **Then** a running entry starts at 10:00, `clockStatus` is `OnTheClock`, and `todayMeterStatus` is `NotScheduled`
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

#### T-TODAY-007 The app never ends a running entry by itself
- **Covers:** REQ-TODAY-006
- **Level:** unit · **Priority:** should
- **Under test:** state `clockStatus`, `isLongRunningBannerVisible`
- **Given** on the clock since 09:00
- **When** time moves on to Thursday 2026-12-10 15:00, 30 hours later, with the ticker running
- **Then** `clockStatus` is still `OnTheClock`, the long-running banner shows, and the fake records no write
- **Fakes:** shared fakes
- **Data:** past both the 16 hour and the 24 hour limits
- **Notes:** the banner check makes the test fail before the feature exists

#### T-TODAY-008 The worked clock starts from the stored start
- **Covers:** REQ-TODAY-007, REQ-TODAY-023
- **Level:** unit · **Priority:** must
- **Under test:** state `workedClock`
- **Given** an entry running since 09:00, and no ViewModel until 09:05
- **When** the ViewModel is created at 09:05
- **Then** the first state after loading has `workedClock` 5m, before any tick
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** proves nothing counts in memory

#### T-TODAY-009 A start after the device's clock counts as 0
- **Covers:** REQ-TODAY-008
- **Level:** unit · **Priority:** should
- **Under test:** state `workedClock`, `todayWorked`
- **Given** an entry running since 15:00 while the device's clock reads 14:00
- **When** the ViewModel loads
- **Then** `workedClock` and `todayWorked` are 0, not negative
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** what the stored end becomes is T-TODAY-075

#### T-TODAY-086 A stale Clock out does nothing
- **Covers:** REQ-TODAY-061
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnClockOutClick)`, `events`, `state`
- **Given** the screen still shows "On the clock", but the entry was ended elsewhere, so `clockOut` returns `NotRunning`
- **When** Clock out is tapped
- **Then** no event and no message are sent, and `state` follows the repository: "Off the clock"
- **Fakes:** shared fakes; `nextError[clockOut] = NotRunning`
- **Data:** none
- **Notes:** T-TODAY-013 covers Break and Resume

### Breaks

#### T-TODAY-010 Break starts a break at the tap
- **Covers:** REQ-TODAY-035, STATE-TODAY-019, UI-TODAY-003
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnBreakClick)`, state `clockStatus`, `breakSinceTime`
- **Given** on the clock since 13:10
- **When** Break is tapped at 15:12
- **Then** the fake records `StartBreak(15:12)`, `clockStatus` is `OnBreak` and `breakSinceTime` is 15:12
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** the pill's colour and text are checked by hand

#### T-TODAY-011 Resume ends the break and the same entry keeps running
- **Covers:** REQ-TODAY-036, STATE-TODAY-020
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnResumeClick)`
- **Given** entry 4 on break since 15:12
- **When** Resume is tapped at 15:20
- **Then** the fake records `EndBreak(15:20)`, `clockStatus` is `OnTheClock`, `breakSinceTime` is null, and entry 4 is still the running entry
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

#### T-TODAY-012 Clock out on break is one save
- **Covers:** REQ-TODAY-037, STATE-TODAY-010
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnClockOutClick)`
- **Given** on break since 15:12
- **When** Clock out is tapped at 15:30
- **Then** the fake records only `ClockOut(15:30, ...)`, no `EndBreak`, and `clockStatus` is `OffTheClock`
- **Fakes:** shared fakes; the fake's `clockOut` closes the open break at the same moment
- **Data:** none
- **Notes:** that storage ends both together is T-TODAY-077

#### T-TODAY-013 A repeated Break or Resume tap stores nothing and shows nothing
- **Covers:** REQ-TODAY-061
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnBreakClick)`, `onIntent(OnResumeClick)`, `events`
- **Given** a break was started by tapping Break at 15:12, and the fake returns `BreakAlreadyOpen` for the next `startBreak`
- **When** Break is tapped again
- **Then** no event is sent, `clockStatus` stays `OnBreak` with `breakSinceTime` 15:12. Likewise, after Resume, a second Resume that returns `NoOpenBreak` sends nothing and leaves `OnTheClock`
- **Fakes:** `nextError[startBreak] = BreakAlreadyOpen`, `nextError[endBreak] = NoOpenBreak`
- **Data:** none
- **Notes:** the Given needs a working Break first, so the test fails before the feature exists

#### T-TODAY-014 Break time is not worked time
- **Covers:** REQ-TODAY-039, REQ-TODAY-038
- **Level:** unit · **Priority:** must
- **Under test:** `TimeEntry.workedDuration(now)`, `breakTime(now)`, `workedTime`, `summarizeDay` (TECH-TODAY-015)
- **Given** an entry 13:10–15:20 with one break of 8 minutes, and another with two closed breaks of 5 and 10 minutes
- **When** the functions run
- **Then** the first entry's worked time is 2h 2m and `summarizeDay` counts 2h 2m for the day; the second's break time is 15m
- **Fakes:** none
- **Data:** the spec's example; both test zones
- **Notes:** none

#### T-TODAY-015 Worked time stands still on break
- **Covers:** REQ-TODAY-040, STATE-TODAY-017
- **Level:** unit · **Priority:** must
- **Under test:** state `workedClock`, `todayWorked`, `weekWorked`
- **Given** on break since 15:12, with `workedClock` 2h 2m
- **When** 10 minutes pass with the ticker running
- **Then** `workedClock`, `todayWorked` and `weekWorked` have not changed
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

#### T-TODAY-016 An open break counts from its stored start
- **Covers:** REQ-TODAY-041
- **Level:** unit · **Priority:** must
- **Under test:** `TimeEntry.breakTime(now)`; state `workedClock`
- **Given** an entry running since 13:00 with a break open since 15:00, and no ViewModel until 15:10
- **When** the ViewModel is created at 15:10
- **Then** `workedClock` is 2h and `clockStatus` is `OnBreak` with `breakSinceTime` 15:00; `breakTime(15:10)` is 10m
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

#### T-TODAY-017 The scheduled break never changes worked time
- **Covers:** REQ-TODAY-049
- **Level:** unit · **Priority:** must
- **Under test:** `summarizeDay`, `expectedOn`
- **Given** a default-week Wednesday and one entry 09:00–17:00 with no recorded break
- **When** the day is summarised
- **Then** worked is 8h and expected is 7h 30m: the scheduled 30 minutes come off the expected time only
- **Fakes:** none
- **Data:** none
- **Notes:** none

#### T-TODAY-018 A break longer than the scheduled one changes nothing
- **Covers:** REQ-TODAY-050
- **Level:** unit · **Priority:** should
- **Under test:** state `clockStatus`, `events`
- **Given** on break since 12:00 on a day with a 30 minute scheduled break
- **When** time moves to 12:45
- **Then** `clockStatus` is still `OnBreak` with `breakSinceTime` 12:00, and no event is sent
- **Fakes:** shared fakes
- **Data:** 45 minutes, past the scheduled 30
- **Notes:** none

#### T-TODAY-019 A break that is not recorded counts as worked
- **Covers:** REQ-TODAY-051
- **Level:** unit · **Priority:** should
- **Under test:** `summarizeDay`; state `todayWorked`
- **Given** today's entry 09:00–13:00 with no breaks
- **When** Today loads
- **Then** `todayWorked` is 4h, and the fake records no `StartBreak`
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

### Extra time

#### T-TODAY-020 Extra time adds banked time and today's time over
- **Covers:** REQ-TODAY-042
- **Level:** unit · **Priority:** must
- **Under test:** `bankedTime`, `extraTime` (TECH-TODAY-010)
- **Given** Monday worked 7h 25m and Tuesday 7h 30m of the default week, and today 8h 5m
- **When** the functions run for Wednesday
- **Then** `bankedTime` is −5m and `extraTime` is 30m
- **Fakes:** none
- **Data:** the spec's example; both test zones
- **Notes:** none

#### T-TODAY-021 Extra time shows from 1 minute
- **Covers:** REQ-TODAY-043, UI-TODAY-028
- **Level:** unit · **Priority:** must
- **Under test:** state `extraTime`
- **Given** entries that give an extra time of 59 seconds, then exactly 1 minute, then −10 minutes
- **When** Today loads
- **Then** `extraTime` is null, then 1m, then null
- **Fakes:** shared fakes
- **Data:** 0m 59s, 1m 0s, negative
- **Notes:** the pill's look is checked by hand

#### T-TODAY-022 The earlier clock-out time rounds up to a whole minute
- **Covers:** REQ-TODAY-044
- **Level:** unit · **Priority:** must
- **Under test:** `earlyClockOut` (TECH-TODAY-010, 011)
- **Given** at 15:30, on the clock, today 5h 48m of 7h 30m worked (1h 42m left)
- **When** it runs with 17m banked, then with 16m 40s banked
- **Then** `At(16:55, 17m)`, then `At(16:56, 16m 40s)`: 16:55:20 rounds up
- **Fakes:** none
- **Data:** the spec's example and one with seconds
- **Notes:** none

#### T-TODAY-023 The earlier clock-out time uses the phone's current zone
- **Covers:** REQ-TODAY-062
- **Level:** unit · **Priority:** must
- **Under test:** state `earlyClockOutTime`
- **Given** the running entry was recorded in `Asia/Kolkata`, the phone is now in `Europe/Berlin`, and the earlier clock-out instant is 16:55 Berlin time
- **When** Today loads
- **Then** `earlyClockOutTime` is 16:55, not 21:25
- **Fakes:** shared fakes
- **Data:** two zones 4h 30m apart
- **Notes:** none

#### T-TODAY-024 When the earlier clock-out time shows
- **Covers:** REQ-TODAY-045, UI-TODAY-027
- **Level:** unit · **Priority:** must
- **Under test:** state `earlyClockOut`, `earlyClockOutTime`, `earlyClockOutBanked`
- **Given** each case below
- **When** Today loads
- **Then** on the clock with 17m banked and today's time not met: `At`, 16:55, 17m. Hidden: off the clock; banked 59 seconds; today's expected time met; the running entry started yesterday
- **Fakes:** shared fakes
- **Data:** banked 0m 59s (hidden) and 1m (shown)
- **Notes:** the text is checked by hand

#### T-TODAY-025 "You can clock out now" when the banked time covers the rest
- **Covers:** REQ-TODAY-057
- **Level:** unit · **Priority:** must
- **Under test:** `earlyClockOut`; state `earlyClockOut`
- **Given** at 15:30 on the clock with 1h 42m of today left
- **When** banked time is 1h 41m, then 1h 42m, then 2h
- **Then** `At(15:31, ...)`, then `Now`, then `Now`
- **Fakes:** shared fakes for the state part
- **Data:** banked one minute short of, equal to and over what is left
- **Notes:** none

#### T-TODAY-026 Extra time counts the current week only
- **Covers:** REQ-TODAY-052
- **Level:** unit · **Priority:** must
- **Under test:** `bankedTime`, `extraTime`
- **Given** now is Monday 2026-12-07 10:00 and the previous Friday was worked 3 hours over
- **When** the functions run
- **Then** `bankedTime` is 0 and `extraTime` is 0
- **Fakes:** none
- **Data:** also with week start Sunday, where Sunday 2026-12-06 starts the week
- **Notes:** none

#### T-TODAY-027 On break, the earlier time moves later by a minute each minute
- **Covers:** REQ-TODAY-046
- **Level:** unit · **Priority:** must
- **Under test:** state `earlyClockOutTime`
- **Given** on break at 15:30 with `earlyClockOutTime` 16:55
- **When** time moves to 15:31, then 15:35
- **Then** `earlyClockOutTime` is 16:56, then 17:00
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** on the clock the time stays put, because worked time grows as fast as now

#### T-TODAY-028 The long-running banner hides extra time and the earlier time
- **Covers:** REQ-TODAY-047
- **Level:** unit · **Priority:** must
- **Under test:** state `extraTime`, `earlyClockOut`
- **Given** the entry started 17 hours ago on today's date, so REQ-TODAY-045 alone would not hide the earlier clock-out time, with the banner showing and 30m extra this week
- **When** Today loads, then Keep running is tapped
- **Then** first `extraTime` is null and `earlyClockOut` is `Hidden`; after Keep running `extraTime` is 30m again and `earlyClockOut` is not `Hidden`
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

### Note

#### T-TODAY-029 The note is saved 500 ms after the last keystroke, trimmed
- **Covers:** REQ-TODAY-010
- **Level:** unit · **Priority:** must
- **Under test:** `noteState`, the autosave
- **Given** on the clock
- **When** "Fix" is typed, then 300 ms later "Fix bug " is typed, then time passes
- **Then** 499 ms after the last keystroke nothing is saved; at 500 ms the fake records one `UpdateRunningNote("Fix bug")`; the field still shows "Fix bug " with its space
- **Fakes:** shared fakes
- **Data:** 499 and 500 ms; a keystroke inside the 500 ms restarts the wait
- **Notes:** none

#### T-TODAY-030 Clock out saves the note's current text at once
- **Covers:** REQ-TODAY-011
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnClockOutClick)`
- **Given** on the clock with stored note "Planning", and "Wrap up" typed 100 ms ago
- **When** Clock out is tapped
- **Then** the fake records `ClockOut(14:00, "Wrap up")`, and no `UpdateRunningNote` follows later
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

#### T-TODAY-031 The field shows the stored note or newer typed text
- **Covers:** REQ-TODAY-014
- **Level:** unit · **Priority:** must
- **Under test:** `noteState`
- **Given** on the clock with stored note "Planning"
- **When** Today loads; then "Planning v2" is typed; then, before 500 ms pass, the stored note changes elsewhere
- **Then** the field shows "Planning", then "Planning v2", and still "Planning v2" after the outside change, because the typed text is newer
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

#### T-TODAY-032 The latest note change wins
- **Covers:** REQ-TODAY-054
- **Level:** unit · **Priority:** must
- **Under test:** `noteState`, `onIntent(OnClockOutClick)`
- **Given** on the clock; "A" typed and saved
- **When** the editor changes the stored note to "B", then Clock out is tapped
- **Then** the field shows "B" after the change, and the fake records `ClockOut(14:00, "B")` or a `null` note, never "A"
- **Fakes:** shared fakes; the outside change is `entries.update { ... }`
- **Data:** also: after "B", the user types "C" and "C" is saved
- **Notes:** none

#### T-TODAY-033 The note field empties when the entry ends elsewhere
- **Covers:** REQ-TODAY-055, STATE-TODAY-015
- **Level:** unit · **Priority:** must
- **Under test:** `noteState`, state `clockStatus`
- **Given** on the clock with "Draft" typed
- **When** the entry is ended in the editor; in a second run it is deleted
- **Then** `clockStatus` is `OffTheClock` and the field is empty, both times
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

#### T-TODAY-034 A waiting note is saved before the editor opens
- **Covers:** REQ-TODAY-060, ERR-TODAY-006
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnEntryClick(id))`, `events`
- **Given** running entry 4, and "Draft" typed 200 ms ago
- **When** the row of entry 4 is tapped
- **Then** the fake records `UpdateRunningNote("Draft")` before `OpenEntry(4)` is sent. In a second run, where that save returns `Storage`, `SaveFailed(SaveNote)` is sent, then `OpenEntry(4)`, and the field keeps "Draft"
- **Fakes:** shared fakes; `nextError[updateRunningNote] = Storage` in the second run
- **Data:** none
- **Notes:** Fix end time and Clock out after 24 hours do the same, in T-TODAY-057 and T-TODAY-003

#### T-TODAY-035 The note counter shows from 120 characters
- **Covers:** UI-TODAY-009
- **Level:** unit · **Priority:** should
- **Under test:** state `isNoteCounterVisible`
- **Given** off the clock
- **When** 119, then 120 characters are typed
- **Then** `isNoteCounterVisible` is false, then true
- **Fakes:** shared fakes
- **Data:** 119 and 120
- **Notes:** the counter's text is checked by hand

#### T-TODAY-082 Text typed off the clock is saved when an entry appears
- **Covers:** REQ-TODAY-063, REQ-TODAY-014
- **Level:** unit · **Priority:** must
- **Under test:** `noteState`, `entryRepository.updateRunningNote`
- **Given** off the clock, "Plan" typed 600 ms ago, and no entry running
- **When** a running entry 7 with an empty note appears (an Undo of a clock out)
- **Then** 500 ms later the fake records `UpdateRunningNote("Plan")` once, and the field shows "Plan"
- **Fakes:** shared fakes; the fake emits the running entry through `observeRunning`
- **Data:** text with spaces around it, " Plan ", is saved as "Plan"
- **Notes:** none

#### T-TODAY-083 An empty field saves nothing when an entry appears
- **Covers:** REQ-TODAY-063
- **Level:** unit · **Priority:** must
- **Under test:** `noteState`, `entryRepository.updateRunningNote`
- **Given** off the clock and an empty note field
- **When** a running entry 7 with the stored note "Standup" appears
- **Then** no `UpdateRunningNote` is recorded, and the field shows "Standup"
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

#### T-TODAY-084 A failed save does not bring back an older note
- **Covers:** REQ-TODAY-054
- **Level:** unit · **Priority:** must
- **Under test:** saved value `NOTE_FAILED_TEXT`, `onIntent(OnClockOutClick)`
- **Given** running entry 4 with the note "Old", the user typed "New" and that save failed with `Storage`
- **When** the stored note is changed elsewhere to "Edited" and Clock out is tapped
- **Then** the fake records `clockOut` with `null` or the stored "Edited" as the note, never "New", and the stored note ends as "Edited". In a second run, with nothing changed elsewhere, it records `clockOut(end, "New")`
- **Fakes:** shared fakes; `nextError[updateRunningNote] = Storage` in the first step
- **Data:** none
- **Notes:** the failed text is compared with the stored note at the moment of clock out

#### T-TODAY-085 A failed note save still opens the editor for Fix end time and Clock out after 24 hours
- **Covers:** REQ-TODAY-060, ERR-TODAY-006
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnFixEndTimeClick)`, `onIntent(OnClockOutClick)`, `events`
- **Given** a long-running entry 4 with "Draft" typed 200 ms ago, and that save returns `Storage`
- **When** Fix end time is tapped, then in a second run Clock out is tapped
- **Then** in each run `SaveFailed(SaveNote)` is sent, then `OpenEntry(4)`, and the field keeps "Draft"
- **Fakes:** shared fakes; `nextError[updateRunningNote] = Storage`
- **Data:** none
- **Notes:** T-TODAY-034 covers the same for the row tap

### Totals

#### T-TODAY-036 Today's worked time includes the running entry up to now
- **Covers:** REQ-TODAY-015
- **Level:** unit · **Priority:** must
- **Under test:** state `todayWorked`
- **Given** today's entries 09:00–12:30 and a running one since 13:10
- **When** Today loads at 14:00
- **Then** `todayWorked` is 4h 20m
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

#### T-TODAY-037 An entry that crosses midnight counts on its start day
- **Covers:** REQ-TODAY-016, REQ-TODAY-053
- **Level:** unit · **Priority:** must
- **Under test:** state `todayWorked`, `weekWorked`, `workedClock`
- **Given** an entry Tuesday 22:00 to Wednesday 02:00, now Wednesday 03:00; separately, an entry running since Tuesday 22:00, now Wednesday 01:00
- **When** Today loads
- **Then** first: `todayWorked` 0 and `weekWorked` 4h. Second: `workedClock` 3h and `todayWorked` 0
- **Fakes:** shared fakes
- **Data:** the spec's examples
- **Notes:** `attributedDate` keeps its own tests in `core:domain`

#### T-TODAY-038 Overlapping entries count their shared time once
- **Covers:** REQ-TODAY-017
- **Level:** unit · **Priority:** must
- **Under test:** `workedTime`; state `todayWorked`
- **Given** today's entries 09:00–12:00 and 11:00–13:00
- **When** Today loads
- **Then** `todayWorked` is 4h
- **Fakes:** shared fakes
- **Data:** the spec's example
- **Notes:** `WorkedTimeTest` already covers the function; this checks the screen uses it

#### T-TODAY-039 The week adds up its days
- **Covers:** REQ-TODAY-018
- **Level:** unit · **Priority:** must
- **Under test:** state `weekWorked`
- **Given** Monday 7h, Tuesday 8h, today 4h 20m, and an entry last Sunday
- **When** Today loads
- **Then** `weekWorked` is 19h 20m
- **Fakes:** shared fakes
- **Data:** the entry outside the week must not count
- **Notes:** none

#### T-TODAY-040 The week's expected time includes the days still to come
- **Covers:** REQ-TODAY-019
- **Level:** unit · **Priority:** must
- **Under test:** state `weekExpected`
- **Given** the default week; separately, a version from Thursday 2026-12-10 that makes Thursday and Friday 4h each
- **When** Today loads on Wednesday
- **Then** `weekExpected` is 37h 30m, then 30h 30m
- **Fakes:** shared fakes
- **Data:** a version that starts later in the week
- **Notes:** none

#### T-TODAY-041 Changes to entries, the schedule or the week start update the totals
- **Covers:** REQ-TODAY-020, REQ-TODAY-033
- **Level:** unit · **Priority:** must
- **Under test:** state `todayWorked`, `todayExpected`, `weekWorked`
- **Given** Today loaded with `todayWorked` 4h 20m
- **When** an entry of 1h is added today; then the schedule makes Wednesday 6h; then the week start becomes Sunday with a 3h entry on Sunday 2026-12-06
- **Then** without a new ViewModel: `todayWorked` 5h 20m; `todayExpected` 6h; `weekWorked` grows by 3h
- **Fakes:** changes through the fakes' flows
- **Data:** none
- **Notes:** shows the screen reads entries, schedule versions and the week start (REQ-TODAY-033); breaks are read in T-TODAY-016

#### T-TODAY-042 Each meter's status and difference
- **Covers:** UI-TODAY-010, UI-TODAY-011, UI-TODAY-012, UI-TODAY-039
- **Level:** unit · **Priority:** must
- **Under test:** state `todayMeterStatus`, `todayDifference`, `weekMeterStatus`, `weekDifference`
- **Given** each case below
- **When** Today loads
- **Then** 5h 48m of 7h 30m: `ToGo`, 1h 42m. 8h 5m: `Over`, 35m. 7h 30m 20s: `Met`. 7h 29m 40s: `ToGo`, 1m. Week 38h of 37h 30m: `Over`, 30m. Saturday with 1h worked: `NotScheduled`. A week with no expected time: `NotScheduled`
- **Fakes:** shared fakes
- **Data:** the spec's examples and the whole-minute boundaries
- **Notes:** the texts are checked by hand

#### T-TODAY-043 `wholeMinuteDifference` compares whole minutes
- **Covers:** UI-TODAY-011, UI-TODAY-039
- **Level:** unit · **Priority:** must
- **Under test:** `wholeMinuteDifference(worked, expected)` (TECH-TODAY-012)
- **Given** the pairs below
- **When** it runs
- **Then** (7h 29m 40s, 7h 30m) gives −1m; (7h 30m 20s, 7h 30m) gives 0; (8h 5m, 7h 30m) gives 35m; (0, 0) gives 0
- **Fakes:** none
- **Data:** as listed
- **Notes:** none

#### T-TODAY-044 A bar waves only while on the clock and below the expected time
- **Covers:** UI-TODAY-029
- **Level:** unit · **Priority:** should
- **Under test:** state `isTodayMeterWavy`, `isWeekMeterWavy`
- **Given** each case below
- **When** Today loads
- **Then** on the clock at 5h 48m of 7h 30m: both true. Today met at 7h 30m: today false, week true. On break: both false. Off the clock: both false. On the clock on Saturday (no expected time today): today false
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** the wave itself is checked by hand

### Time passing

#### T-TODAY-045 The screen ticks every second while on the clock
- **Covers:** REQ-TODAY-021
- **Level:** unit · **Priority:** must
- **Under test:** state `workedClock`
- **Given** on the clock since 13:00, now 14:00:05
- **When** one second of virtual time passes, with `current` at 14:00:06
- **Then** `workedClock` is 1h 0m 6s
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** the existing ticker test moves here

#### T-TODAY-046 Off the clock, the screen moves to the new day and week at midnight
- **Covers:** REQ-TODAY-022
- **Level:** unit · **Priority:** must
- **Under test:** state `todayWorked`, `todayExpected`, `weekWorked`
- **Given** off the clock on Wednesday 23:59:30 with 8h worked today
- **When** time moves to 23:59:59, then to Thursday 00:00:00
- **Then** at 23:59:59 `todayWorked` is still 8h; at 00:00 it is 0 and `todayExpected` is Thursday's 7h 30m. From Sunday 23:59:30 to Monday 00:00, `weekWorked` becomes 0
- **Fakes:** shared fakes
- **Data:** the last second before the minute
- **Notes:** none

#### T-TODAY-047 Ticking stops at most 5 seconds after the screen stops collecting
- **Covers:** REQ-TODAY-048
- **Level:** unit · **Priority:** must
- **Under test:** `state` sharing and the ticker
- **Given** on the clock, `state` collected, then the collector cancelled at 14:00:00
- **When** virtual time advances to 14:00:04.900, then to 14:00:05.100, then 10 more seconds
- **Then** `now()` calls still grow up to 4.9 s, and do not grow after 5.1 s
- **Fakes:** `FakeTimeProvider` counting `now()` calls
- **Data:** 4.9 s and 5.1 s
- **Notes:** the 5 seconds come from `toStateFlow`'s `WhileSubscribed(5_000)`, which `FlowSharingTest` also covers

#### T-TODAY-048 Coming back recalculates from the stored data first
- **Covers:** REQ-TODAY-023
- **Level:** unit · **Priority:** must
- **Under test:** state `workedClock`
- **Given** on the clock since 09:00, `state` collected until 09:05, then not collected
- **When** `current` moves to 09:20 and `state` is collected again
- **Then** the first value received after collecting again shows `workedClock` 20m; no value with 5m arrives
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

#### T-TODAY-049 A time zone change moves today at the next tick, and rows keep their times
- **Covers:** REQ-TODAY-024, UI-TODAY-018
- **Level:** unit · **Priority:** must
- **Under test:** state `todayExpected`, `entries`
- **Given** the phone in `Europe/Berlin` on Wednesday 23:30; separately, Thursday 10:00 with an entry 09:00–09:30 recorded in Berlin
- **When** the phone's zone becomes `Asia/Kolkata` and the next tick comes
- **Then** first: today becomes Thursday 2026-12-10 (04:00 there). Second: the row still shows 09:00–09:30, not 13:30–14:00
- **Fakes:** `FakeTimeProvider` with a zone the test can change
- **Data:** two zones 4h 30m apart
- **Notes:** the fake's zone becomes a `var`

### Today's entries

#### T-TODAY-050 The list shows today's entries in start order
- **Covers:** REQ-TODAY-025
- **Level:** unit · **Priority:** must
- **Under test:** state `entries`
- **Given** today's entries 09:00–12:30 and a running one since 13:10, a Tuesday entry ending Wednesday 01:00, and Monday entries
- **When** Today loads
- **Then** `entries` holds exactly the 09:00 and 13:10 entries, in that order, the running one included
- **Fakes:** shared fakes
- **Data:** the entry ending today belongs to Tuesday
- **Notes:** none

#### T-TODAY-051 Entries with the same start keep the order they were added
- **Covers:** REQ-TODAY-025
- **Level:** integration · **Priority:** must
- **Under test:** `OfflineTimeEntryRepository.observeEntriesBetween` and `observeBetween` (TECH-TODAY-029)
- **Given** an in-memory database, with entry "first" 10:00–11:00 added, then entry "second" 10:00–10:30
- **When** today's entries are read
- **Then** "first" comes before "second"
- **Fakes:** none
- **Data:** the second has the earlier end, so sorting by end would get it wrong
- **Notes:** needs the real database to prove the `ORDER BY start_epoch_ms, id`

#### T-TODAY-052 Each row's values
- **Covers:** UI-TODAY-016, UI-TODAY-017, UI-TODAY-018, UI-TODAY-019, UI-TODAY-032
- **Level:** unit · **Priority:** must
- **Under test:** `TodayEntryUi` in state `entries`
- **Given** now 21:00, and today's entries: a `PUNCH` entry 09:02–12:30 with note "Planning", edited in the editor; a `MANUAL` entry 13:00–13:30, never edited; a `PUNCH` entry recorded in `Asia/Kolkata` from 23:00 on 2026-12-09 to 00:30 on 2026-12-10 there; an entry running since 20:00 with a closed 8 minute break and a break open since 20:50
- **When** Today loads
- **Then** row 1: 09:02, 12:30, 3h 28m, "Planning", edited. Row 2: edited, though never changed. Row 3: 23:00, 00:30, `endsNextDay` true. Row 4: no end, 2 breaks, 18m of breaks, 42m worked
- **Fakes:** shared fakes
- **Data:** an open break counts up to now
- **Notes:** a `PUNCH` entry with no edit is not edited; the row's text and layout are checked by hand

#### T-TODAY-053 The empty list's text
- **Covers:** UI-TODAY-020
- **Level:** unit · **Priority:** must
- **Under test:** state `emptyListText`
- **Given** no entries; then an entry running since Tuesday 22:00, now Wednesday 09:00, and nothing else today; then one entry today
- **When** Today loads
- **Then** `ClockInToStart`, then `NoneStartedToday`, then null
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

#### T-TODAY-054 Tapping an entry opens the editor for it
- **Covers:** REQ-TODAY-026
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnEntryClick(3))`, `events`
- **Given** off the clock with finished entry 3 today
- **When** its row is tapped
- **Then** `OpenEntry(3)` is sent and the fake records no write
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

#### T-TODAY-055 "Add manually" opens the editor for a new entry
- **Covers:** REQ-TODAY-027
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnAddManuallyClick)`, `events`
- **Given** Today loaded
- **When** "Add manually" is tapped
- **Then** `AddEntry` is sent
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

### Long-running entry

#### T-TODAY-056 The banner shows after more than 16 hours
- **Covers:** REQ-TODAY-028, STATE-TODAY-004, STATE-TODAY-008, STATE-TODAY-013
- **Level:** unit · **Priority:** must
- **Under test:** state `isLongRunningBannerVisible`, `clockStatus`
- **Given** an entry running since Tuesday 22:00
- **When** Today loads at Wednesday 14:00:00, then ticks to 14:00:01; separately, it loads at 14:00:01
- **Then** at exactly 16 hours the banner is hidden; at 14:00:01 it shows, with `clockStatus` still `OnTheClock`. Loaded at 14:00:01, the first state already shows it
- **Fakes:** shared fakes
- **Data:** 16 h exactly and 16 h 1 s
- **Notes:** the same with a break open gives `OnBreak` and the banner

#### T-TODAY-057 Fix end time opens the editor, and the banner stays until the entry is fixed
- **Covers:** REQ-TODAY-029, REQ-TODAY-060
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnFixEndTimeClick)`, `events`, state `isLongRunningBannerVisible`
- **Given** long-running entry 7 with the banner showing
- **When** Fix end time is tapped; then the editor moves its start to Wednesday 00:00
- **Then** `OpenEntry(7)` is sent and the banner still shows; after the change, 14 hours, it is hidden. With "Draft" typed 200 ms before the tap, the fake records `UpdateRunningNote("Draft")` before `OpenEntry(7)`
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

#### T-TODAY-058 Keep running hides the banner for that entry only
- **Covers:** REQ-TODAY-030, STATE-TODAY-014
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnKeepRunningClick)`, state `isLongRunningBannerVisible`
- **Given** long-running entry 7 on break, with the banner showing
- **When** Keep running is tapped; later entry 7 ends and a new entry running for 17 hours appears
- **Then** the banner hides and `clockStatus` stays `OnBreak`; for the new entry the banner shows again
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

### Schedule hint

#### T-TODAY-059 The hint shows only while the default schedule is the only version
- **Covers:** REQ-TODAY-031
- **Level:** unit · **Priority:** must
- **Under test:** state `isScheduleHintVisible`
- **Given** only the default version from 2000-01-01
- **When** Today loads, then a version is saved
- **Then** the hint shows, then hides
- **Fakes:** `FakeWorkScheduleRepository`
- **Data:** none
- **Notes:** `tSched053TodayShowsTheScheduleHintOnlyWhileTheDefaultIsTheOnlyVersion` already covers this; the test-writing step moves it to the new state and tags it

### States

#### T-TODAY-060 The screen loads until the data is read
- **Covers:** STATE-TODAY-001
- **Level:** unit · **Priority:** must
- **Under test:** state `isLoading`
- **Given** `observeRunning` held back
- **When** the ViewModel starts, then the fake releases it
- **Then** `isLoading` is true while held, then false with `clockStatus` `OffTheClock`
- **Fakes:** `FakeTimeEntryRepository.holdRunning`
- **Data:** none
- **Notes:** none

#### T-TODAY-061 The screen opens in the state the stored data says
- **Covers:** STATE-TODAY-002, STATE-TODAY-003, STATE-TODAY-006, STATE-TODAY-007, STATE-TODAY-017, STATE-TODAY-018, UI-TODAY-003
- **Level:** unit · **Priority:** must
- **Under test:** state `clockStatus`, `runningSinceTime`, `breakSinceTime`
- **Given** no running entry; then one running since 09:02 with no break; then one with a break open since 12:00
- **When** Today loads
- **Then** `OffTheClock`; `OnTheClock` since 09:02; `OnBreak` since 12:00
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** none

#### T-TODAY-062 Undo of a deleted running entry puts it back on the clock
- **Covers:** STATE-TODAY-016
- **Level:** unit · **Priority:** should
- **Under test:** state `clockStatus`
- **Given** the running entry was deleted in the editor, so Today shows `OffTheClock`
- **When** Undo restores it
- **Then** `clockStatus` is `OnTheClock` with its old start
- **Fakes:** `FakeTimeEntryRepository.restore`
- **Data:** none
- **Notes:** none

#### T-TODAY-063 Start times say today, yesterday or the date
- **Covers:** UI-TODAY-004, UI-TODAY-021, UI-TODAY-040
- **Level:** unit · **Priority:** must
- **Under test:** state `runningSinceDay`, `runningSinceDate`, `breakSinceDay`, `breakSinceTime`
- **Given** entries running since 09:02 today; since Tuesday 18:40; since Monday 2026-12-07 18:40; and since Tuesday 22:00 with a break from Tuesday 23:50, now Wednesday 00:30
- **When** Today loads
- **Then** `Today` 09:02; `Yesterday` 18:40; `Earlier` with date 2026-12-07 and 18:40; break `Yesterday` 23:50
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** the banner uses the same running fields; its text is checked by hand

### Error cases

#### T-TODAY-064 A failed clock in keeps everything as it was
- **Covers:** ERR-TODAY-002, STATE-TODAY-022
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnClockInClick)`, `events`
- **Given** off the clock with "Planning" typed, and the next `clockIn` returns `Storage`
- **When** Clock in is tapped, then tapped again with no error
- **Then** first `SaveFailed(ClockIn)` is sent, `clockStatus` is `OffTheClock`, the field keeps "Planning" and the buttons are enabled; the second tap clocks in
- **Fakes:** `nextError[clockIn] = Storage`
- **Data:** none
- **Notes:** none

#### T-TODAY-065 A failed clock out keeps the entry and its break running
- **Covers:** ERR-TODAY-003, STATE-TODAY-022
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnClockOutClick)`, `events`
- **Given** on break, "Wrap up" typed, and the next `clockOut` returns `Storage`
- **When** Clock out is tapped
- **Then** `SaveFailed(ClockOut)` is sent, `clockStatus` stays `OnBreak`, the field keeps "Wrap up" and the buttons are enabled
- **Fakes:** `nextError[clockOut] = Storage`
- **Data:** none
- **Notes:** none

#### T-TODAY-066 A failed Break stays on the clock
- **Covers:** ERR-TODAY-004, STATE-TODAY-022
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnBreakClick)`, `events`
- **Given** on the clock, and the next `startBreak` returns `Storage`
- **When** Break is tapped
- **Then** `SaveFailed(StartBreak)` is sent and `clockStatus` stays `OnTheClock`
- **Fakes:** `nextError[startBreak] = Storage`
- **Data:** none
- **Notes:** none

#### T-TODAY-067 A failed Resume stays on break
- **Covers:** ERR-TODAY-005, STATE-TODAY-022
- **Level:** unit · **Priority:** must
- **Under test:** `onIntent(OnResumeClick)`, `events`
- **Given** on break, and the next `endBreak` returns `Storage`
- **When** Resume is tapped
- **Then** `SaveFailed(Resume)` is sent and `clockStatus` stays `OnBreak`
- **Fakes:** `nextError[endBreak] = Storage`
- **Data:** none
- **Notes:** none

#### T-TODAY-068 A failed note save keeps the typed text
- **Covers:** ERR-TODAY-006
- **Level:** unit · **Priority:** must
- **Under test:** the autosave, `events`, `noteState`
- **Given** on the clock, and the next `updateRunningNote` returns `Storage`
- **When** "Draft" is typed and 500 ms pass
- **Then** `SaveFailed(SaveNote)` is sent, the field keeps "Draft", and the clock buttons stay enabled
- **Fakes:** `nextError[updateRunningNote] = Storage`
- **Data:** none
- **Notes:** the buttons check follows the approved exception to ARCH-65 in the tech spec

### Data

#### T-TODAY-069 Nothing is written except by the five actions
- **Covers:** REQ-TODAY-034
- **Level:** unit · **Priority:** should
- **Under test:** the fake's `calls`
- **Given** a long-running entry with the banner showing
- **When** an hour passes, Keep running is tapped, a finished entry's row is tapped and "Add manually" is tapped
- **Then** the banner is hidden, and the fake records no write at all
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** the banner check makes it fail before the feature exists

### Process death

#### T-TODAY-070 A note typed off the clock survives process death
- **Covers:** REQ-TODAY-059
- **Level:** unit · **Priority:** must
- **Under test:** `noteState`, saved with `saveable` and `TextFieldState.Saver` under `NOTE_STATE` (TECH-TODAY-018)
- **Given** a `SavedStateHandle` holding the saved field with "Standup notes", off the clock
- **When** a new ViewModel is created with it
- **Then** the field shows "Standup notes"
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** in `feature/timer/impl/src/iosTest`, because saved state is a stub on Android host tests

#### T-TODAY-071 A note typed on the clock comes back only for the same entry
- **Covers:** REQ-TODAY-014, REQ-TODAY-055
- **Level:** unit · **Priority:** must
- **Under test:** `NOTE_STATE`, `NOTE_ENTRY_ID`, `NOTE_BASE` (TECH-TODAY-018)
- **Given** a handle with "Draft" for entry 5, based on stored note "Planning"
- **When** a new ViewModel starts with entry 5 still running; separately, with entry 5 ended and nothing running
- **Then** first the field shows "Draft" and it is saved after 500 ms; second the field is empty
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** in `iosTest`, as T-TODAY-070

#### T-TODAY-072 Keep running survives process death, but not a fresh start
- **Covers:** REQ-TODAY-058, STATE-TODAY-008
- **Level:** unit · **Priority:** must
- **Under test:** `KEPT_RUNNING_ENTRY_ID` (TECH-TODAY-018)
- **Given** long-running entry 7, and a handle holding `KEPT_RUNNING_ENTRY_ID` 7 encoded with `encodeToSavedState`
- **When** a ViewModel starts with that handle; separately, with an empty handle
- **Then** with the handle the banner is hidden; with the empty one it shows
- **Fakes:** shared fakes
- **Data:** none
- **Notes:** in `iosTest`, as T-TODAY-070

### Storage (Room)

#### T-TODAY-073 Clock in stores a punch entry, and only one can run
- **Covers:** REQ-TODAY-001, REQ-TODAY-003
- **Level:** integration · **Priority:** must
- **Under test:** `OfflineTimeEntryRepository.clockIn`
- **Given** an empty in-memory database
- **When** `clockIn(2026-12-09 14:00, Europe/Berlin, "Planning")` runs, then `clockIn` again
- **Then** the first returns `Success` with the id; the row has no end, source `PUNCH`, zone `Europe/Berlin`, local date 2026-12-09 and note "Planning". The second returns `Error(AlreadyRunning)` and adds no row
- **Fakes:** none
- **Data:** none
- **Notes:** the existing clock-in test changes to `Result`; needs the real database for the one-running rule

#### T-TODAY-074 Clock out stores the end and the note together
- **Covers:** REQ-TODAY-002, REQ-TODAY-011
- **Level:** integration · **Priority:** must
- **Under test:** `OfflineTimeEntryRepository.clockOut`, `TimeEntryDao.stopRunningIfValid` (TECH-TODAY-017)
- **Given** an entry running since 09:00 with note "Planning"
- **When** `clockOut(14:00, "Wrap up")` runs; separately, `clockOut(14:00, null)`
- **Then** the first stores end 14:00 and note "Wrap up"; the second keeps "Planning". With nothing running, `clockOut` returns `Error(NotRunning)`
- **Fakes:** none
- **Data:** none
- **Notes:** the existing clock-out test changes to `Result`

#### T-TODAY-075 A clock out before the start stores an end equal to the start
- **Covers:** REQ-TODAY-008
- **Level:** integration · **Priority:** should
- **Under test:** `TimeEntryDao.stopRunningIfValid`
- **Given** an entry running since 15:00
- **When** `clockOut(14:00, null)` runs
- **Then** the stored end is 15:00
- **Fakes:** none
- **Data:** none
- **Notes:** none

#### T-TODAY-076 Saving the note does not mark the entry as edited
- **Covers:** REQ-TODAY-012
- **Level:** integration · **Priority:** must
- **Under test:** `OfflineTimeEntryRepository.updateRunningNote`
- **Given** a running entry that was never edited
- **When** `updateRunningNote("Fix bug")` runs
- **Then** it returns `Success`, the note is "Fix bug" and `edited_at_epoch_ms` is still null
- **Fakes:** none
- **Data:** none
- **Notes:** none

#### T-TODAY-077 Breaks start and end, one is open at a time, and clock out ends it
- **Covers:** REQ-TODAY-035, REQ-TODAY-036, REQ-TODAY-037, REQ-TODAY-038
- **Level:** integration · **Priority:** must
- **Under test:** `OfflineTimeEntryRepository.startBreak`, `endBreak`, `clockOut`
- **Given** an entry running since 13:00
- **When** `startBreak(14:00)`, `startBreak(14:05)`, `endBreak(14:10)`, `endBreak(14:12)`, `startBreak(15:00)`, then `clockOut(15:30, null)` run
- **Then** the second `startBreak` returns `BreakAlreadyOpen` and the second `endBreak` returns `NoOpenBreak`. The entry reads back with breaks 14:00–14:10 and 15:00–15:30, in order, and end 15:30
- **Fakes:** none
- **Data:** none
- **Notes:** can only be written once the breaks tech spec adds the table (tech spec Overview); needs the real database for the one-open-break rule

#### T-TODAY-087 Clock out is refused for an entry over 24 hours, in one step
- **Covers:** REQ-TODAY-056
- **Level:** integration · **Priority:** must
- **Under test:** `OfflineTimeEntryRepository.clockOut`, `TimeEntryDao.stopRunningIfValid`
- **Given** an in-memory database with an entry running since 25 hours before the end
- **When** `clockOut(end, null)` runs
- **Then** it returns `InvalidEntry` with the too-long problem, and the entry is still running with no end. With an entry running 23 hours it returns the ended entry
- **Fakes:** none
- **Data:** 25h and 23h
- **Notes:** the check and the write are one DAO transaction (ARCH-24)

#### T-TODAY-088 Clock in refuses a note over 140 characters
- **Covers:** VAL-TODAY-001
- **Level:** integration · **Priority:** must
- **Under test:** `OfflineTimeEntryRepository.clockIn`
- **Given** an empty in-memory database
- **When** `clockIn` runs with a note of 141 characters, then of 140
- **Then** the first returns `InvalidEntry(NoteTooLong)` and stores nothing; the second stores the entry
- **Fakes:** none
- **Data:** 140 and 141 characters
- **Notes:** none

#### T-TODAY-089 A database failure comes back as a `Storage` error
- **Covers:** ERR-TODAY-002, ERR-TODAY-003, ERR-TODAY-006
- **Level:** integration · **Priority:** must
- **Under test:** `OfflineTimeEntryRepository.clockIn`, `clockOut`, `updateRunningNote`
- **Given** an in-memory database that is closed
- **When** each of the three writes runs
- **Then** each returns `Error(Storage)` and none throws
- **Fakes:** none
- **Data:** none
- **Notes:** the caller's own `CancellationException` is rethrown (`ensureActive`), but the one a closed database throws is turned into `Error(Storage)` (TECH-TODAY-016, an approved exception to DEV-86 and DEV-87)

### Formats

#### T-TODAY-078 Durations show whole hours and minutes
- **Covers:** UI-TODAY-023
- **Level:** unit · **Priority:** should
- **Under test:** `formatDuration` in `core:designsystem`
- **Given** the durations below
- **When** formatted
- **Then** 5h 48m 59s gives "5h 48m"; 8h gives "8h"; 35m gives "35m"; 59s gives "0m"
- **Fakes:** none
- **Data:** rounds down, leaves out a zero part
- **Notes:** none

#### T-TODAY-079 The worked clock shows two-digit parts
- **Covers:** UI-TODAY-005
- **Level:** unit · **Priority:** should
- **Under test:** `formatClockDuration`
- **Given** the durations below
- **When** formatted
- **Then** 5h 48m 12s gives "05h:48m:12s"; 105h gives "105h:00m:00s"
- **Fakes:** none
- **Data:** 100 hours or more keeps every digit
- **Notes:** `ClockPartsTest` may already cover part of this; the letters' size and colour are checked by hand

#### T-TODAY-080 Durations are read in words
- **Covers:** A11Y-TODAY-002
- **Level:** unit · **Priority:** should
- **Under test:** `speakDuration`, `speakClockDuration`
- **Given** 5h 48m 12s
- **When** spoken
- **Then** `speakDuration` gives "5 hours 48 minutes" and `speakClockDuration` gives "5 hours 48 minutes 12 seconds"
- **Fakes:** none
- **Data:** the spec's examples
- **Notes:** that the screen uses them is checked by hand

### Navigation

#### T-TODAY-081 Today is the start screen
- **Covers:** REQ-TODAY-032
- **Level:** unit · **Priority:** must
- **Under test:** `NavigationState`
- **Given** a fresh navigation state
- **When** the app starts
- **Then** the selected tab is the Timer tab, showing `TimerRoute`
- **Fakes:** none
- **Data:** none
- **Notes:** `NavigatorTest.startsOnTimerWithOnlyItsStackInUse` already covers this; tag it

## Checked by hand

Run on an Android device or emulator, in light and dark theme, phone and wide width (DEV-72), and on iOS where the platform differs.

| Spec ID | How to check | Why not automated |
|---|---|---|
| UI-TODAY-001 | Order top to bottom: banner when it applies, clock card, both meters side by side, entries. At 320 dp and 200% font size the meters are one above the other | Layout; no UI test library |
| UI-TODAY-002 | The content scrolls, stops at 600 dp wide and is centred on a tablet; no top app bar | Layout |
| UI-TODAY-003 | The pill is grey off the clock, green on the clock and amber on break, with the right text | Colour and text on screen |
| UI-TODAY-005 | The letters are smaller and grey; the format itself is T-TODAY-079 | Look |
| UI-TODAY-006 | Off the clock: one full-width "Clock in" button with a play icon, primary colour | Look |
| UI-TODAY-007 | The hint text shows under the buttons, after the earlier clock-out time, and cannot be tapped | Layout |
| UI-TODAY-008 | The note field is one line labelled "What are you working on?" | Look |
| UI-TODAY-009 | The counter reads "120/140" under the field from 120 characters | Text on screen |
| UI-TODAY-010 | Each meter shows title, worked, "of" and expected, bar and difference; no "of" part without expected time | Text on screen |
| UI-TODAY-011 | "1h 42m to go", "35m over" and "Target met" show for the cases in T-TODAY-042 | Text on screen |
| UI-TODAY-012 | "No hours scheduled today" and "No hours scheduled this week" show | Text on screen |
| UI-TODAY-013 | The bar fills in ink, turns primary once met, with a red segment after a 4 dp gap, at least 8 dp wide | Drawing |
| UI-TODAY-014 | With no expected time the bar is empty, or full in the error colour once time is worked | Drawing |
| UI-TODAY-015 | "Add manually" sits beside the "Today’s entries" heading | Layout |
| UI-TODAY-016 | A row shows "09:02 – 12:30", the note on one line, "Edited by hand" and "3h 28m" | Text on screen |
| UI-TODAY-017 | The running row shows "Running"; an end on a later date shows "+1 day" | Text on screen |
| UI-TODAY-020 | "Clock in to start tracking." and "No entries started today." show | Text on screen |
| UI-TODAY-021 | The banner reads "Still clocked in since yesterday 18:40?" with Keep running outlined and Fix end time filled, equal widths | Layout and text |
| UI-TODAY-022 | Every time of day is 24-hour, such as 09:02 and 18:40, with the phone set to 12-hour | Text on screen |
| UI-TODAY-024 | On the clock: a split button, "Clock out" with a stop icon in the error colour and "Break" with a pause icon in amber. At 320 dp and 200% font size: two full-width pills, Clock out above Break, with no broken word | Look |
| UI-TODAY-025 | On break: "Resume" with a play icon, light green, fully round; "Clock out" unchanged. Stacked: Resume is a full-width pill as tall as Clock out, and nothing moves when a break starts or ends | Look |
| UI-TODAY-026 | The buttons are at least 56 dp tall (layout inspector) | Size on screen |
| UI-TODAY-027 | "You can clock out at 16:55, 17m early" and "You can clock out now" show under the buttons | Text on screen |
| UI-TODAY-028 | A green "+17m" pill in the top corner of the This week meter | Look |
| UI-TODAY-029 | The filled part waves while on the clock, and is flat off the clock, on break or once met | Animation |
| UI-TODAY-030 | Timesheet's bar never waves | Animation |
| UI-TODAY-031 | Each entry is its own card, 2 dp gaps, no dividers, a chevron at the end | Look |
| UI-TODAY-032 | "Code review · 1 break, 8m" and "2 breaks, 43m" show as in the spec | Text on screen |
| UI-TODAY-033 | Clock in turns the button red and splits it, with Break sliding open; Clock out reverses it. Stacked: the button stays a pill and the row grows downwards to uncover Break | Animation |
| UI-TODAY-034 | Break and Resume change shape, colour and label, and the wave settles or rises | Animation |
| UI-TODAY-035 | Each worked clock digit rolls when it changes, and unchanged digits stay put | Animation |
| UI-TODAY-036 | A new entry slides in; the banner and the earlier clock-out time open and fold away | Animation |
| UI-TODAY-037 | A pressed button tightens its corners; the split button's inner corners grow from 4 dp to 12 dp. Stacked: all four corners of the pressed pill tighten | Animation |
| UI-TODAY-038 | In dark theme, cards and rows are lighter than the screen | Colour |
| VAL-TODAY-001 | Type and paste past 140 characters: the text stops at 140 and the counter reads 140/140 | The built-in `maxLength` transformation lives in the composable; no UI test library |
| STATE-TODAY-004 | With a long-running entry the banner sits above the clock card | Layout |
| A11Y-TODAY-001 | With TalkBack and VoiceOver: the status is announced on clock in, clock out, break and resume, and the ticking time never is | Needs a screen reader |
| A11Y-TODAY-002 | The worked clock and durations are read in words | Needs a screen reader |
| A11Y-TODAY-003 | Each meter is read as one item with title, worked, expected and difference | Needs a screen reader |
| A11Y-TODAY-004 | Every button and row is at least 48 dp tall | Size on screen |
| A11Y-TODAY-005 | Every meter writes its difference in words, whatever the bar's colour | Look |
| A11Y-TODAY-006 | "Today’s entries" is read as a heading | Needs a screen reader |
| A11Y-TODAY-007 | The break button is read "Start break" or "Resume" | Needs a screen reader |
| A11Y-TODAY-008 | The pill is read "17 minutes extra this week" | Needs a screen reader |
| A11Y-TODAY-009 | With reduced motion on, every change is instant and the wave stands still | System setting and animation |
| A11Y-TODAY-010 | At 200% font size nothing is cut off; cards, buttons and rows grow, and the worked clock stays on one line and scales down to fit | Look |
| REQ-TODAY-060 (the error's time) | After a failed note save the error shows on Today; in a wide window it stays over the editor dialog, and on a phone it is gone once the editor opens, with the typed text still in the field | Needs the app and a failing save |

## Coverage

| Spec ID | Tests |
|---|---|
| REQ-TODAY-001 | T-TODAY-001, T-TODAY-073 |
| REQ-TODAY-002 | T-TODAY-002, T-TODAY-074 |
| REQ-TODAY-003 | T-TODAY-004, T-TODAY-073 |
| REQ-TODAY-004 | T-TODAY-005 |
| REQ-TODAY-005 | T-TODAY-006 |
| REQ-TODAY-006 | T-TODAY-007 |
| REQ-TODAY-007 | T-TODAY-008 |
| REQ-TODAY-008 | T-TODAY-009, T-TODAY-075 |
| REQ-TODAY-009 | T-TODAY-001 |
| REQ-TODAY-010 | T-TODAY-029 |
| REQ-TODAY-011 | T-TODAY-030, T-TODAY-074 |
| REQ-TODAY-012 | T-TODAY-076 |
| REQ-TODAY-013 | T-TODAY-002 |
| REQ-TODAY-014 | T-TODAY-031, T-TODAY-071 |
| REQ-TODAY-015 | T-TODAY-036 |
| REQ-TODAY-016 | T-TODAY-037 |
| REQ-TODAY-017 | T-TODAY-038 |
| REQ-TODAY-018 | T-TODAY-039 |
| REQ-TODAY-019 | T-TODAY-040 |
| REQ-TODAY-020 | T-TODAY-041 |
| REQ-TODAY-021 | T-TODAY-045 |
| REQ-TODAY-022 | T-TODAY-046 |
| REQ-TODAY-023 | T-TODAY-008, T-TODAY-048 |
| REQ-TODAY-024 | T-TODAY-049 |
| REQ-TODAY-025 | T-TODAY-050, T-TODAY-051 |
| REQ-TODAY-026 | T-TODAY-054 |
| REQ-TODAY-027 | T-TODAY-055 |
| REQ-TODAY-028 | T-TODAY-056 |
| REQ-TODAY-029 | T-TODAY-057 |
| REQ-TODAY-030 | T-TODAY-058 |
| REQ-TODAY-031 | T-TODAY-059 |
| REQ-TODAY-032 | T-TODAY-081 |
| REQ-TODAY-033 | T-TODAY-041 |
| REQ-TODAY-034 | T-TODAY-069 |
| REQ-TODAY-035 | T-TODAY-010, T-TODAY-077 |
| REQ-TODAY-036 | T-TODAY-011, T-TODAY-077 |
| REQ-TODAY-037 | T-TODAY-012, T-TODAY-077 |
| REQ-TODAY-038 | T-TODAY-014, T-TODAY-077 |
| REQ-TODAY-039 | T-TODAY-014 |
| REQ-TODAY-040 | T-TODAY-015 |
| REQ-TODAY-041 | T-TODAY-016 |
| REQ-TODAY-042 | T-TODAY-020 |
| REQ-TODAY-043 | T-TODAY-021 |
| REQ-TODAY-044 | T-TODAY-022 |
| REQ-TODAY-045 | T-TODAY-024 |
| REQ-TODAY-046 | T-TODAY-027 |
| REQ-TODAY-047 | T-TODAY-028 |
| REQ-TODAY-048 | T-TODAY-047 |
| REQ-TODAY-049 | T-TODAY-017 |
| REQ-TODAY-050 | T-TODAY-018 |
| REQ-TODAY-051 | T-TODAY-019 |
| REQ-TODAY-052 | T-TODAY-026 |
| REQ-TODAY-053 | T-TODAY-037 |
| REQ-TODAY-054 | T-TODAY-032, T-TODAY-084 |
| REQ-TODAY-055 | T-TODAY-033, T-TODAY-071 |
| REQ-TODAY-056 | T-TODAY-003, T-TODAY-087 |
| REQ-TODAY-057 | T-TODAY-025 |
| REQ-TODAY-058 | T-TODAY-072 |
| REQ-TODAY-059 | T-TODAY-070 |
| REQ-TODAY-060 | T-TODAY-003, T-TODAY-034, T-TODAY-057, T-TODAY-085 |
| REQ-TODAY-061 | T-TODAY-013, T-TODAY-086 |
| REQ-TODAY-062 | T-TODAY-023 |
| REQ-TODAY-063 | T-TODAY-082, T-TODAY-083 |
| STATE-TODAY-001 | T-TODAY-060 |
| STATE-TODAY-002 | T-TODAY-061 |
| STATE-TODAY-003 | T-TODAY-061 |
| STATE-TODAY-004 | T-TODAY-056, partly by hand |
| STATE-TODAY-005 | T-TODAY-005 |
| STATE-TODAY-006 | T-TODAY-061 |
| STATE-TODAY-007 | T-TODAY-061 |
| STATE-TODAY-008 | T-TODAY-056, T-TODAY-072 |
| STATE-TODAY-009 | T-TODAY-001 |
| STATE-TODAY-010 | T-TODAY-002, T-TODAY-012 |
| STATE-TODAY-011 | T-TODAY-001, T-TODAY-004 |
| STATE-TODAY-012 | T-TODAY-002 |
| STATE-TODAY-013 | T-TODAY-056 |
| STATE-TODAY-014 | T-TODAY-058 |
| STATE-TODAY-015 | T-TODAY-033 |
| STATE-TODAY-016 | T-TODAY-062 |
| STATE-TODAY-017 | T-TODAY-015, T-TODAY-061 |
| STATE-TODAY-018 | T-TODAY-061 |
| STATE-TODAY-019 | T-TODAY-010 |
| STATE-TODAY-020 | T-TODAY-011 |
| STATE-TODAY-021 | T-TODAY-003 |
| STATE-TODAY-022 | T-TODAY-064, T-TODAY-065, T-TODAY-066, T-TODAY-067 |
| VAL-TODAY-001 | T-TODAY-088, and by hand |
| ERR-TODAY-001 | T-TODAY-004 |
| ERR-TODAY-002 | T-TODAY-064, T-TODAY-089 |
| ERR-TODAY-003 | T-TODAY-065, T-TODAY-089 |
| ERR-TODAY-004 | T-TODAY-066 |
| ERR-TODAY-005 | T-TODAY-067 |
| ERR-TODAY-006 | T-TODAY-034, T-TODAY-068, T-TODAY-085, T-TODAY-089 |
| UI-TODAY-001 | by hand |
| UI-TODAY-002 | by hand |
| UI-TODAY-003 | T-TODAY-010, T-TODAY-061, partly by hand |
| UI-TODAY-004 | T-TODAY-063 |
| UI-TODAY-005 | T-TODAY-079, partly by hand |
| UI-TODAY-006 | by hand |
| UI-TODAY-007 | by hand |
| UI-TODAY-008 | by hand |
| UI-TODAY-009 | T-TODAY-035, partly by hand |
| UI-TODAY-010 | T-TODAY-042, partly by hand |
| UI-TODAY-011 | T-TODAY-042, T-TODAY-043, partly by hand |
| UI-TODAY-012 | T-TODAY-042, partly by hand |
| UI-TODAY-013 | by hand |
| UI-TODAY-014 | by hand |
| UI-TODAY-015 | by hand |
| UI-TODAY-016 | T-TODAY-052, partly by hand |
| UI-TODAY-017 | T-TODAY-052, partly by hand |
| UI-TODAY-018 | T-TODAY-049, T-TODAY-052 |
| UI-TODAY-019 | T-TODAY-052 |
| UI-TODAY-020 | T-TODAY-053, partly by hand |
| UI-TODAY-021 | T-TODAY-063, partly by hand |
| UI-TODAY-022 | by hand |
| UI-TODAY-023 | T-TODAY-078 |
| UI-TODAY-024 | by hand |
| UI-TODAY-025 | by hand |
| UI-TODAY-026 | by hand |
| UI-TODAY-027 | T-TODAY-024, partly by hand |
| UI-TODAY-028 | T-TODAY-021, partly by hand |
| UI-TODAY-029 | T-TODAY-044, partly by hand |
| UI-TODAY-030 | by hand |
| UI-TODAY-031 | by hand |
| UI-TODAY-032 | T-TODAY-052, partly by hand |
| UI-TODAY-033 | by hand |
| UI-TODAY-034 | by hand |
| UI-TODAY-035 | by hand |
| UI-TODAY-036 | by hand |
| UI-TODAY-037 | by hand |
| UI-TODAY-038 | by hand |
| UI-TODAY-039 | T-TODAY-042, T-TODAY-043 |
| UI-TODAY-040 | T-TODAY-063 |
| A11Y-TODAY-001 | by hand |
| A11Y-TODAY-002 | T-TODAY-080, partly by hand |
| A11Y-TODAY-003 | by hand |
| A11Y-TODAY-004 | by hand |
| A11Y-TODAY-005 | by hand |
| A11Y-TODAY-006 | by hand |
| A11Y-TODAY-007 | by hand |
| A11Y-TODAY-008 | by hand |
| A11Y-TODAY-009 | by hand |
| A11Y-TODAY-010 | by hand |

## Accepted risks

None.

## Changelog

| Version | Date | Spec version | Change | Tests added / changed / removed |
|---|---|---|---|---|
| 0.1 | 2026-12-25 | 1.1 | First draft | T-TODAY-001 to 081 |
| 0.2 | 2026-12-25 | 1.2 | Spec v1.2 and tech spec v1.1 answer the two open questions | Changed T-TODAY-003, 034, 057 |
| 1.0 | 2026-12-25 | 1.2 | Approved by the developer | T-TODAY-001 to 081 |
| 1.0 | 2026-12-25 | 1.2 | Tech spec v1.3 adds recorded exceptions and one saved value; no test changes | None |
| 1.0 | 2026-12-26 | 1.3 | Spec v1.3 and tech spec v1.4 change how the entry rows look, not what is tested | None |
| 1.1 | 2026-12-27 | 1.4 | Spec v1.4 and tech spec v1.5, and the gaps of the second verification: new tests for REQ-TODAY-063, the failed-save note, the other two ways into the editor, a stale Clock out, and three repository tests; T-TODAY-048 and 028 made stricter. | Added T-TODAY-082 to 089. Changed T-TODAY-028, 048 |
| 1.1 | 2026-12-28 | 1.5 | Spec v1.5 changes where the note error is shown, so only its by-hand row changed | None |
| 1.1 | 2026-12-28 | 1.5 | Approved by the developer | T-TODAY-082 to 089 |
| 1.2 | 2026-12-28 | 1.5 | Found while writing the tests, approved by the developer: T-TODAY-048 and 028 are stricter and already pass against the current code, because the state flow gives a collector only the recalculated value; T-TODAY-084 accepts a `null` note or the stored note, never the failed text | Changed T-TODAY-084 |
| 1.3 | 2026-12-28 | 1.6 | Follows spec v1.6 and tech spec v1.6: the frontmatter and summary cite the right versions, the formatter tests are in the design system's `iosTest`, and T-TODAY-089 notes that a closed database's `CancellationException` becomes `Storage` | None |
| 1.3 | 2026-12-28 | 1.6 | Approved by the developer | T-TODAY-089 |
| 1.4 | 2027-01-02 | 1.7 | Spec v1.7 and tech spec v1.7: the by-hand rows of UI-TODAY-001, 024, 025, 033 and 037 cover the stacked buttons and meters. No test changes; waits for the developer's approval | None |
| 1.4 | 2027-01-02 | 1.7 | Approved by the developer | None |
