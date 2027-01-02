---
title: Week schedule test plan  
spec: schedule/week-schedule.md  
spec_version: 1.3  
area: schedule  
area_code: SCHED  
status: approved  
version: 1.5  
coverage_target: 80  
created: 2026-12-24  
updated: 2027-01-02  
approved: 2027-01-02  

---

# Week schedule test plan

## Summary

The plan tests the Schedule screen's ViewModel with fakes, the schedule rules in `core:domain`, the Room repository, the launch-time default schedule and the push from Settings. The project has no UI test library, so the layout, animation and screen reader rules are checked by hand, and the state behind each of them is tested in the ViewModel. The plan is approved against spec v1.1, with no open questions or spec problems.

| Level | must | should | could | Total |
|---|---|---|---|---|
| unit | 52 | 7 | 0 | 59 |
| integration | 4 | 0 | 1 | 5 |
| e2e | 0 | 0 | 0 | 0 |

Spec ID coverage: 99 of 99 (18 only by hand, 17 partly by hand). Line coverage target: 80% of new or changed code. The project has no coverage tool, so coverage is reviewed by reading the tests against the code.

## Spec problems

None. The four problems found in spec v1.0 (REQ-SCHED-006 unreachable, no tie rule, UI-SCHED-010 rounding, copying invalid days) were fixed in spec v1.1.

## Open questions

- [x] UI tests, raised 2026-12-24. Answered 2026-12-24: keep the UI and accessibility rules by hand for now; UI testing is planned as separate work.
- [x] REQ-SCHED-002 and REQ-SCHED-006, raised 2026-12-24. Answered 2026-12-24 and written into spec v1.1 (REQ-SCHED-001, 002, 006, 043).
- [x] UI-SCHED-010, raised 2026-12-24. Answered 2026-12-24 and written into spec v1.1.
- [x] REQ-SCHED-011, raised 2026-12-24. Answered 2026-12-24: invalid days cannot be copied; spec v1.1 adds REQ-SCHED-042.

## Project test setup

- **Libraries:** `kotlin-test`, `kotlinx-coroutines-test`, `koin-test`. No mocking library, Turbine, Robolectric, UI test or screenshot library, and no `room-testing` (docs/06-testing.md, DEV-56, DEV-61).
- **Where tests go:** rules in `core/domain/src/commonTest`; the ViewModel in `feature/settings/impl/src/commonTest`, package `...feature.settings.impl.schedule`; process-death restore in `feature/settings/impl/src/iosTest`, because `encodeToSavedState` is a stub on Android host tests (ARCH-69, docs/06-testing.md); Room in `core/data/src/iosTest` against `Room.inMemoryDatabaseBuilder<BareMinimumDatabase>().build(Dispatchers.IO)` (DEV-64); navigation in `shared/src/commonTest/.../NavigatorTest` (DEV-69); the Today hint in `feature/timer/impl/src/commonTest`.
- **Fakes:** hand-written fakes implementing the real interfaces, state in a `MutableStateFlow` updated only with `update { }` (DEV-61, DEV-85), in each feature's `Fakes.kt`. `FakeTimeProvider` gives a fixed instant and a named zone (DEV-68).
- **ViewModel tests** follow DEV-65: `Dispatchers.setMain(UnconfinedTestDispatcher())`, `state` and `events` collected in `backgroundScope`, `SavedStateHandle()` by default (ARCH-69).
- **Naming:** `<ClassUnderTest>Test` classes, camelCase behaviour sentences (DEV-20). The test-writing step adds the test ID and spec IDs to each test's KDoc.
- **Results:** repository methods that can fail return `Result<D, E>` from `core:common` and never throw (DEV-86). So `saveSchedule` returns `Result.Error` with a schedule error type for an invalid working day and for a storage error, and `ensureDefaultSchedule` returns `Result.Error` for a storage error. Tests assert on those results, not on exceptions.
- **Existing tests:** on `feature/schedule-week-view` the Schedule ViewModel already has tests (`ScheduleViewModelTest`, `...LoadTest`, `...SaveTest`, `...BackTest`). The test-writing step works on that branch and tags or extends the matching tests instead of duplicating them; it never weakens one (DEV-67).
- **Commands:** `./gradlew testAndroidHostTest` for unit tests; `./gradlew iosSimulatorArm64Test` for iOS tests, including Room and process death (needs full Xcode, DEV-70).

### Shared test data

Unless a test says otherwise: zone `Europe/Berlin`; now is Thursday 2026-12-10 10:00; week start Monday, so the effective date is Monday 2026-12-07. "Default week" is Monday to Friday 09:00–17:00 with a 30 minute break (7h 30m each, 37h 30m total), Saturday and Sunday off. "Short week" is a version effective 2026-11-02: Monday to Thursday 08:00–12:00 with a 15 minute break, Friday off with day hours 08:00–11:00 and a 15 minute break, weekend off.

### Fakes used across the plan

- `FakeWorkScheduleRepository` (settings feature): versions in a `MutableStateFlow`, keeping the real repository's rules (DEV-61): validates working days, stores 09:00–17:00 with a 30 minute break for a day off with no hours, or with hours that would fail on a working day (VAL-SCHED-004, VAL-SCHED-005), updates or adds the version and drops later ones. It also has `saveCalls` (a count), `holdLoad` (`getScheduleOnDate` never emits), `saveGate` (a `CompletableDeferred` that a save waits on) and `nextSaveError` (the next save returns that `Result.Error`).
- `FakeSettingsRepository`: settings in a `MutableStateFlow`; `setWeekStart` changes the week start.
- `FakeTimeProvider`: `current` instant and a named zone; tests move time by setting `current`.

## Tests

### Loading

#### T-SCHED-001 Opens with the version in force today, day-off hours included
- **Covers:** REQ-SCHED-001, STATE-SCHED-008
- **Level:** unit · **Priority:** must
- **Given** versions: the default from 2000-01-01, the short week from 2026-11-02, and the default week again from 2027-01-04
- **When** the ViewModel loads
- **Then** loading is false, the working days are Monday to Thursday with 08:00–12:00 and a 15 minute break, and turning Friday on gives it 08:00–11:00 with a 15 minute break (its stored day-off hours)
- **Fakes:** `FakeWorkScheduleRepository` with the three versions; settings and time fakes
- **Data:** a version starting after today (2027-01-04) must not apply
- **Notes:** the Friday check proves the draft holds day-off hours, the second half of REQ-SCHED-001

#### T-SCHED-002 Opens with the default schedule when nothing is stored
- **Covers:** REQ-SCHED-002
- **Level:** unit · **Priority:** must
- **Given** no stored version
- **When** the ViewModel loads
- **Then** Monday to Friday are working days with 09:00–17:00 and a 30 minute break, Saturday and Sunday are days off, and the weekly total is 37h 30m
- **Fakes:** `FakeWorkScheduleRepository` with an empty list
- **Data:** none

#### T-SCHED-003 A change in storage does not replace the draft
- **Covers:** REQ-SCHED-003
- **Level:** unit · **Priority:** must
- **Given** the default week is loaded and the user turned Monday off
- **When** the short week is saved to the fake from outside the screen
- **Then** the working days are still Tuesday to Friday, with their 09:00–17:00 hours
- **Fakes:** `FakeWorkScheduleRepository`, written directly by the test
- **Data:** none

#### T-SCHED-004 Shows loading until the schedule is read, and Back still closes
- **Covers:** STATE-SCHED-001
- **Level:** unit · **Priority:** should
- **Given** the schedule flow has not emitted
- **When** the state is collected, then Back is tapped
- **Then** loading is true, and Back sends one `Close` event with no discard dialog
- **Fakes:** `FakeWorkScheduleRepository` with `holdLoad`
- **Data:** none

#### T-SCHED-005 Nothing is written before Save
- **Covers:** REQ-SCHED-032
- **Level:** unit · **Priority:** must
- **Given** the default week is loaded
- **When** the user toggles Saturday on, changes Monday's end to 16:00, copies Monday to Sunday and taps Back, then Keep editing
- **Then** `saveCalls` is 0 and the fake still holds only the default version
- **Fakes:** `FakeWorkScheduleRepository` counting saves
- **Data:** none

### Working days

#### T-SCHED-006 A weekday toggle switches working and day off without opening the sheet
- **Covers:** REQ-SCHED-004
- **Level:** unit · **Priority:** must
- **Given** the default week is loaded
- **When** the user toggles Saturday on, then Monday off
- **Then** the working days are Tuesday to Saturday, and no day sheet is open
- **Fakes:** standard
- **Data:** none

#### T-SCHED-007 A day turned off and on again keeps its day hours
- **Covers:** REQ-SCHED-005
- **Level:** unit · **Priority:** must
- **Given** the default week, with Friday's end changed to 13:00
- **When** the user toggles Friday off, then on
- **Then** Friday is 09:00–13:00 with a 30 minute break, and its expected time is 3h 30m
- **Fakes:** standard
- **Data:** none

#### T-SCHED-008 A day with no day hours gets the hours shared by the most working days
- **Covers:** REQ-SCHED-006, REQ-SCHED-001
- **Level:** unit · **Priority:** must
- **Given** only the default version (2000-01-01) is stored, so Saturday and Sunday load with no day hours, and the user changed Monday, Tuesday and Wednesday to 08:00–12:00 with no break
- **When** the user toggles Saturday on
- **Then** Saturday is 08:00–12:00 with no break (three days share it, two share 09:00–17:00)
- **Fakes:** `FakeWorkScheduleRepository` with the default version only
- **Data:** tie case, week start Monday: Monday and Tuesday at 08:00–12:00, Wednesday off, Thursday and Friday at 09:00–17:00 → Saturday gets 08:00–12:00; the same draft with week start Thursday → Saturday gets 09:00–17:00
- **Notes:** also proves the default version's day-off times are ignored on load (second sentence of REQ-SCHED-001)

#### T-SCHED-009 With no working day, a day with no day hours gets 09:00–17:00
- **Covers:** REQ-SCHED-006
- **Level:** unit · **Priority:** must
- **Given** nothing is stored, and the user turned Monday to Friday off
- **When** the user toggles Saturday on
- **Then** Saturday is 09:00–17:00 with a 30 minute break
- **Fakes:** `FakeWorkScheduleRepository` with an empty list
- **Data:** none

### Day order

#### T-SCHED-010 Weekday lists start from the week start
- **Covers:** REQ-SCHED-034
- **Level:** unit · **Priority:** must
- **Given** the default week, and the week start set to each case below
- **When** the ViewModel loads
- **Then** the toggle and timeline day list is in the order shown, and the copy dialog targets for Wednesday are the same order without Wednesday
- **Fakes:** `FakeSettingsRepository` with the week start
- **Data:** Monday: Mo Tu We Th Fr Sa Su; Sunday: Su Mo Tu We Th Fr Sa; Saturday: Sa Su Mo Tu We Th Fr
- **Notes:** the two-letter labels themselves are UI-SCHED-006, checked by hand

#### T-SCHED-011 A week start change while open reorders and moves the date, keeping the draft
- **Covers:** REQ-SCHED-038
- **Level:** unit · **Priority:** must
- **Given** the default week is loaded with week start Monday, and the user turned Saturday on
- **When** the week start changes to Sunday
- **Then** the order starts with Sunday, the effective date is 2026-12-06, and Saturday is still a working day
- **Fakes:** `FakeSettingsRepository.setWeekStart` during the test
- **Data:** none

### Day hours

#### T-SCHED-012 Tapping a working row opens its day sheet
- **Covers:** REQ-SCHED-007, STATE-SCHED-011, UI-SCHED-011
- **Level:** unit · **Priority:** must
- **Given** the default week is loaded
- **When** the user taps Wednesday's row
- **Then** the day sheet is open for Wednesday with 09:00–17:00 and a 30 minute break
- **Fakes:** standard
- **Data:** none
- **Notes:** the highlight and ring are drawn from this state; their look is checked by hand

#### T-SCHED-013 Tapping a day off opens nothing
- **Covers:** UI-SCHED-009
- **Level:** unit · **Priority:** should
- **Given** the default week is loaded
- **When** the row tap intent is sent for Sunday
- **Then** no day sheet is open
- **Fakes:** standard
- **Data:** none

#### T-SCHED-014 Setting Start or End changes the draft
- **Covers:** REQ-SCHED-008
- **Level:** unit · **Priority:** must
- **Given** Tuesday's sheet is open
- **When** the user sets Start to 08:00, then End to 16:30
- **Then** the sheet and the draft show Tuesday 08:00–16:30 with a 30 minute break, 8h expected, and the weekly total is 38h
- **Fakes:** standard
- **Data:** none
- **Notes:** opening the picker at the current value and cancelling it are composable behaviour, checked by hand

#### T-SCHED-015 Setting the break changes the draft, and 0 is stored as no break
- **Covers:** REQ-SCHED-009, REQ-SCHED-010
- **Level:** unit · **Priority:** must
- **Given** Thursday's sheet is open
- **When** the user sets the break to 45 minutes, then to 0, then saves
- **Then** after 45 Thursday expects 7h 15m; after 0 the draft holds no break and Thursday expects 8h; the saved Thursday has a break of 0 minutes
- **Fakes:** standard
- **Data:** 45, 0
- **Notes:** cancelling the break dialog is composable behaviour, checked by hand

#### T-SCHED-016 Dismissing the day sheet closes it
- **Covers:** STATE-SCHED-012
- **Level:** unit · **Priority:** must
- **Given** Monday's sheet is open with no edits
- **When** the sheet is dismissed
- **Then** no sheet is open and the draft has no changes
- **Fakes:** standard
- **Data:** none

### Copy to

#### T-SCHED-017 "Copy to…" opens the copy dialog for the sheet's day, even an invalid one
- **Covers:** REQ-SCHED-011
- **Level:** unit · **Priority:** must
- **Given** Wednesday's sheet is open
- **When** the user taps "Copy to…"
- **Then** the copy dialog is open with Wednesday as its source
- **Fakes:** standard
- **Data:** none
- **Notes:** an invalid day is T-SCHED-055

#### T-SCHED-018 The copy dialog offers the other six days in week order
- **Covers:** REQ-SCHED-012
- **Level:** unit · **Priority:** must
- **Given** week start Sunday and Monday's copy dialog open
- **When** the state is read
- **Then** the targets are Sunday, Tuesday, Wednesday, Thursday, Friday, Saturday
- **Fakes:** `FakeSettingsRepository` with Sunday
- **Data:** none
- **Notes:** "none picked when it opens" is T-SCHED-061

#### T-SCHED-019 Copy gives the picked days the source hours and makes them working days
- **Covers:** REQ-SCHED-013
- **Level:** unit · **Priority:** must
- **Given** Monday changed to 08:00–16:30 with a 45 minute break, and Monday's copy dialog open
- **When** the user copies to Tuesday and Saturday
- **Then** Tuesday and Saturday are working days with 08:00–16:30 and a 45 minute break; Wednesday to Friday keep 09:00–17:00; Sunday stays off
- **Fakes:** standard
- **Data:** none

#### T-SCHED-020 After Copy the dialog and the sheet close
- **Covers:** REQ-SCHED-014
- **Level:** unit · **Priority:** must
- **Given** Monday's copy dialog is open
- **When** the user copies to Friday
- **Then** neither the copy dialog nor a day sheet is open
- **Fakes:** standard
- **Data:** none

#### T-SCHED-021 Cancel closes the copy dialog and changes nothing
- **Covers:** REQ-SCHED-015
- **Level:** unit · **Priority:** must
- **Given** Monday's break changed to 60 minutes, and Monday's copy dialog open
- **When** the copy dialog is dismissed
- **Then** the copy dialog is closed, Monday's sheet is still open, and Tuesday still has a 30 minute break
- **Fakes:** standard
- **Data:** none

### Totals

#### T-SCHED-022 Expected time of one day, at its boundaries
- **Covers:** REQ-SCHED-017
- **Level:** unit · **Priority:** must
- **Given** a day's hours
- **When** its expected time is computed
- **Then** it matches the table
- **Fakes:** none
- **Data:** 09:00–17:00 break 30 → 7h 30m; 09:00–17:00 break 479 → 1m; 09:00–17:00 break 480 → 0; break 500 → 0; 09:00–09:00 → 0; 09:00–08:00 → 0; 09:00–17:00 no break → 8h
- **Notes:** a pure rule on the day-hours model in `core:domain` (DEV-63); the total test below only checks the sum

#### T-SCHED-023 The weekly total sums the draft, invalid days counting 0
- **Covers:** REQ-SCHED-016, REQ-SCHED-017, UI-SCHED-008
- **Level:** unit · **Priority:** must
- **Given** the default week is loaded
- **When** the user sets Friday's end to 13:00, then Monday's end to 08:00
- **Then** the total is 37h 30m at first, 33h 30m after Friday, and 26h after Monday; Monday's expected time is 0
- **Fakes:** standard
- **Data:** none

#### T-SCHED-024 The working-day count follows the draft
- **Covers:** REQ-SCHED-018
- **Level:** unit · **Priority:** must
- **Given** the default week is loaded
- **When** the user toggles Saturday on, then Monday and Tuesday off
- **Then** the count is 5, then 6, then 4
- **Fakes:** standard
- **Data:** none

#### T-SCHED-025 A week with no working days totals 0 and can be saved
- **Covers:** REQ-SCHED-035
- **Level:** unit · **Priority:** must
- **Given** the default week is loaded
- **When** the user turns all seven days off and taps Save
- **Then** the total is 0, the count is 0, Save is enabled, and the saved version has seven days off
- **Fakes:** standard
- **Data:** none
- **Notes:** the "0h" and "0 working days" text is checked by hand

### Saving

#### T-SCHED-026 Save stores the draft from the start of this week and closes
- **Covers:** REQ-SCHED-019, REQ-SCHED-023, STATE-SCHED-013, STATE-SCHED-014
- **Level:** unit · **Priority:** must
- **Given** the default week, with Tuesday's end changed to 15:00
- **When** the user taps Save
- **Then** the fake holds a version effective 2026-12-07 with Tuesday ending 15:00 and Saturday off, the 2000-01-01 version is unchanged, and one `Close` event is sent
- **Fakes:** standard
- **Data:** none

#### T-SCHED-027 The effective date is the first day of the week containing today
- **Covers:** REQ-SCHED-020
- **Level:** unit · **Priority:** must
- **Given** a date and a week start
- **When** `scheduleEditEffectiveFrom` is called
- **Then** it returns the date in the table
- **Fakes:** none
- **Data:** Thu 2026-12-10, Monday → 2026-12-07; Mon 2026-12-07, Monday → 2026-12-07; Sun 2026-12-13, Monday → 2026-12-07; Thu 2026-12-10, Sunday → 2026-12-06; Sat 2026-12-12, Saturday → 2026-12-12; Fri 2026-12-11, Saturday → 2026-12-05; Fri 2027-01-01, Monday → 2026-12-28
- **Notes:** a pure rule in `core:domain` (DEV-63); `SchedulesTest` already has cases to extend

#### T-SCHED-028 The effective date uses today in the device zone
- **Covers:** REQ-SCHED-020, UI-SCHED-004
- **Level:** unit · **Priority:** must
- **Given** now is 2026-12-06T20:00Z, which is Sunday 21:00 in Berlin and Monday 01:30 in Kolkata, week start Monday
- **When** the ViewModel loads in each zone
- **Then** the effective date is 2026-11-30 in `Europe/Berlin` and 2026-12-07 in `Asia/Kolkata`
- **Fakes:** `FakeTimeProvider` with each zone
- **Data:** two named zones (DEV-68)
- **Notes:** the chip text "From Mon 14 Dec" is checked by hand

#### T-SCHED-029 Save works the date out again at the tap
- **Covers:** REQ-SCHED-037
- **Level:** unit · **Priority:** must
- **Given** the default week is loaded on Sunday 2026-12-13 23:50, with Monday's break changed to 60 minutes
- **When** time moves to Monday 2026-12-14 00:10 and the user taps Save
- **Then** the effective date in the state is still 2026-12-07, and the saved version is effective 2026-12-14
- **Fakes:** `FakeTimeProvider.current` changed during the test
- **Data:** none
- **Notes:** checks both halves: the chip does not update on its own, the save does

#### T-SCHED-030 A day off is saved with its day hours
- **Covers:** REQ-SCHED-022
- **Level:** unit · **Priority:** must
- **Given** the default week, with Friday's end changed to 13:00 and Friday then turned off
- **When** the user taps Save
- **Then** the saved Friday is a day off with 09:00–13:00 and a 30 minute break
- **Fakes:** standard
- **Data:** none

#### T-SCHED-031 A day off with invalid hours does not block Save
- **Covers:** REQ-SCHED-036, VAL-SCHED-006
- **Level:** unit · **Priority:** must
- **Given** the default week, with Friday's end changed to 08:00 and Friday then turned off
- **When** the state is read, then the user taps Save
- **Then** Friday has no problem, Save is enabled, the save succeeds, and the saved Friday is a day off with 09:00–17:00 and a 30 minute break
- **Fakes:** `FakeWorkScheduleRepository` storing default hours for a day off with invalid hours, like the real one
- **Data:** none

#### T-SCHED-032 A second Save while saving starts no second save
- **Covers:** REQ-SCHED-024, STATE-SCHED-007
- **Level:** unit · **Priority:** must
- **Given** the default week with one change, and `saveGate` holding the save
- **When** the user taps Save twice, then the gate opens
- **Then** `saveCalls` is 1 and exactly one `Close` event is sent
- **Fakes:** `FakeWorkScheduleRepository` with `saveGate`
- **Data:** none

#### T-SCHED-033 Back while saving does nothing
- **Covers:** REQ-SCHED-028
- **Level:** unit · **Priority:** must
- **Given** the default week with one change, and a save held by `saveGate`
- **When** the user taps Back, then the gate opens
- **Then** while held, no event is sent and no discard dialog opens; after the gate opens, one `Close` event is sent
- **Fakes:** `FakeWorkScheduleRepository` with `saveGate`
- **Data:** none

#### T-SCHED-034 A storage error keeps the draft, reports it, and Save can be tried again
- **Covers:** STATE-SCHED-015, ERR-SCHED-002
- **Level:** unit · **Priority:** must
- **Given** the default week with Monday's break changed to 60 minutes, and the next save returning a storage `Result.Error`
- **When** the user taps Save, then taps Save again
- **Then** the first tap sends `SaveFailed`, keeps Monday's 60 minute break and the changes, and leaves the screen open; the second tap saves and sends `Close`
- **Fakes:** `FakeWorkScheduleRepository.nextSaveError`
- **Data:** none
- **Notes:** the snackbar text "Couldn’t save the schedule. Try again." is checked by hand (UI-28 controller)

#### T-SCHED-035 A rejected working day reports the same failure
- **Covers:** ERR-SCHED-001
- **Level:** unit · **Priority:** should
- **Given** the next save returning the invalid-schedule `Result.Error`
- **When** the user taps Save
- **Then** `SaveFailed` is sent and the draft is kept
- **Fakes:** `FakeWorkScheduleRepository.nextSaveError`
- **Data:** none
- **Notes:** the real rejection is tested in Room (T-SCHED-049); here the fake returns it because VAL-SCHED-006 stops the ViewModel from sending an invalid day

### Leaving

#### T-SCHED-036 Back with no changes closes
- **Covers:** REQ-SCHED-025
- **Level:** unit · **Priority:** must
- **Given** the default week is loaded, no edits
- **When** the user taps Back
- **Then** one `Close` event is sent and no discard dialog opens
- **Fakes:** standard
- **Data:** none

#### T-SCHED-037 Back with changes asks; Keep editing keeps, Discard closes without saving
- **Covers:** REQ-SCHED-026, REQ-SCHED-027
- **Level:** unit · **Priority:** must
- **Given** the default week, with Sunday turned on
- **When** the user taps Back, then Keep editing, then Back, then Discard
- **Then** the first Back opens the discard dialog; Keep editing closes it and Sunday is still a working day; Discard sends one `Close` event and `saveCalls` is 0
- **Fakes:** standard
- **Data:** none

### Has changes

#### T-SCHED-038 Has changes follows working days and their day hours only
- **Covers:** REQ-SCHED-033, STATE-SCHED-009, STATE-SCHED-010, UI-SCHED-002
- **Level:** unit · **Priority:** must
- **Given** the short week is loaded
- **When** each step below runs in order
- **Then** has changes is as listed: start false; Saturday on → true; Saturday off → false; Monday's break 30 → true; Monday's break back to 15 → false; Friday on, Friday's end to 12:00, Friday off → false
- **Fakes:** standard
- **Data:** none
- **Notes:** the last step changes a day off's hours with the working days back as saved. The Save button's slide and fade are checked by hand

### Validations

#### T-SCHED-039 Invalid working days are listed as problems and block Save
- **Covers:** VAL-SCHED-004, VAL-SCHED-005, VAL-SCHED-006, UI-SCHED-026
- **Level:** unit · **Priority:** must
- **Given** the default week is loaded
- **When** each change in the data is made on its own
- **Then** the problem map and Save are as listed; fixing the day removes it from the map and enables Save
- **Fakes:** standard
- **Data:** Monday end 09:00 (equal to start) → end-before-start, Save disabled; Monday end 08:59 → end-before-start; Monday break 0 and end 09:01 → none (a break must be shorter than the shift, VAL-SCHED-005); Tuesday break 480 on 8h → break-too-long; break 479 → none; Wednesday end 08:00 then turned off → none
- **Notes:** the map is a separate `Map<DayOfWeek, Problem>` in the state, never in `DayTiming` (spec implementation notes). The inline messages, outlines and "Check hours" text are checked by hand

#### T-SCHED-040 Save with an invalid working day stores nothing
- **Covers:** VAL-SCHED-006
- **Level:** unit · **Priority:** must
- **Given** Tuesday's end changed to 05:00
- **When** the Save intent is sent
- **Then** `saveCalls` is 0 and no event is sent
- **Fakes:** standard
- **Data:** none
- **Notes:** the button is disabled, but the intent can still arrive; the guard keeps ERR-SCHED-001 unreachable

#### T-SCHED-041 The typed break keeps digits only, three at most, empty as 0
- **Covers:** VAL-SCHED-001
- **Level:** unit · **Priority:** must
- **Given** the break text field's input filter
- **When** each input is typed
- **Then** the kept text and the break are as listed
- **Fakes:** none
- **Data:** "45" → "45", 45m; "4a5-" → "45"; "1234" → "123"; "" → "", 0; "007" → "007", 7m
- **Notes:** needs the break dialog's rules in plain internal functions in the settings feature, so they can be tested without a UI

#### T-SCHED-042 OK in the break dialog needs a positive expected time
- **Covers:** VAL-SCHED-002, ERR-SCHED-003
- **Level:** unit · **Priority:** must
- **Given** a shift and a break
- **When** the break dialog checks them
- **Then** OK is enabled only when shift minus break is more than 0, and an invalid shift gives the end-before-start note
- **Fakes:** none
- **Data:** 8h shift: 0 → OK, 479 → OK, 480 → disabled with "Break must be shorter than the shift.", 481 → disabled; 09:00–09:00 → disabled with "End must be after start."; 09:00–08:00 → disabled with "End must be after start."
- **Notes:** same pure functions as T-SCHED-041; the note texts are string keys chosen by the function, shown by hand

#### T-SCHED-043 The break wheels fit the shift and hold the current break
- **Covers:** VAL-SCHED-003
- **Level:** unit · **Priority:** should
- **Given** a shift and the current break
- **When** the wheel values are worked out
- **Then** the hour and minute values are as listed
- **Fakes:** none
- **Data:** 8h shift → hours 0 to 7; 7h 30m → 0 to 7; 1h → 0; 1h 05m → 0 to 1; minutes 0, 5 … 55; current break 32 → minutes include 32 between 30 and 35; current break 30 → no extra value; the wheel positions: break 32 → hour index 0 and minute index of 32; break 90 → hour index 1, minute index 6
- **Notes:** same pure functions as T-SCHED-041

### Timeline scale

#### T-SCHED-044 The timeline covers 06 to 22 and widens to fit every working day
- **Covers:** UI-SCHED-010
- **Level:** unit · **Priority:** should
- **Given** the working days in the data
- **When** the timeline range is read from the state
- **Then** it is as listed, with five whole-hour labels
- **Fakes:** standard
- **Data:** default week → 06–22; a day 05:00–17:00 → 04–24; a day 07:00–22:30 → 06–22 widened to 06–26, moved to 04–24; a day off at 03:00–23:00 → 06–22; a working day failing VAL-SCHED-004 at 03:00–02:00 → 06–22
- **Notes:** values from UI-SCHED-010's rules and examples. `TimelineRange.labels` and `fractionOf` keep their own small cases

### Process death

#### T-SCHED-045 The draft, sheet and dialogs come back after process death
- **Covers:** REQ-SCHED-029
- **Level:** unit · **Priority:** must
- **Given** a `SavedStateHandle` pre-filled with the ViewModel's encoded keys: working days Monday to Saturday, Saturday's hours 10:00–14:00 with no break, Saturday's sheet open, the copy dialog open, and the discard dialog open
- **When** a new ViewModel is built on that handle and the stored schedule is the default week
- **Then** the state shows Monday to Saturday, Saturday 10:00–14:00 with no break, Saturday's sheet, the copy dialog and the discard dialog
- **Fakes:** standard; the handle is filled with `encodeToSavedState` values
- **Data:** two cases: all three open, and all three closed
- **Notes:** in `feature/settings/impl/src/iosTest`, because saved-state encoding is a stub in Android host tests (ARCH-69, docs/06-testing.md)

#### T-SCHED-046 The effective date is worked out again after process death
- **Covers:** REQ-SCHED-030
- **Level:** unit · **Priority:** must
- **Given** a handle restored from a visit on Thursday 2026-12-10, and now is Tuesday 2026-12-15
- **When** a new ViewModel is built on that handle
- **Then** the effective date is 2026-12-14, and the restored draft is kept
- **Fakes:** `FakeTimeProvider` at the new date
- **Data:** none
- **Notes:** in `iosTest` with T-SCHED-045

#### T-SCHED-057 The break dialog opens and closes with the day sheet
- **Covers:** REQ-SCHED-044, REQ-SCHED-046
- **Level:** unit · **Priority:** must
- **Given** Thursday's sheet is open
- **When** the break dialog is opened, then cancelled; then opened again and the sheet dismissed
- **Then** the dialog shows after the first open, is gone after the cancel, shows again, and is gone with the sheet; "has changes" stays false throughout
- **Fakes:** standard
- **Data:** none

#### T-SCHED-058 The typed break is kept as typed until OK
- **Covers:** REQ-SCHED-045, REQ-SCHED-046
- **Level:** unit · **Priority:** must
- **Given** Thursday's sheet and break dialog are open, Thursday's break is 30 minutes
- **When** the dialog is switched to typing, then "0" is typed, then the dialog is switched back to the wheels
- **Then** the typing field starts at "30", then holds "0" as typed, and "has changes" is false; after typing "45" and OK the draft's break is 45 minutes, the dialog is closed and the field is empty
- **Fakes:** standard
- **Data:** also cancelling with "45" typed: the draft keeps 30 minutes and the field is empty

#### T-SCHED-059 The break dialog and its typed minutes come back after process death
- **Covers:** REQ-SCHED-044, REQ-SCHED-045, REQ-SCHED-046
- **Level:** unit · **Priority:** must
- **Given** a `SavedStateHandle` as left by a visit with Thursday's sheet open, the break dialog open in typing mode, and "7" typed
- **When** a new ViewModel is built on that handle
- **Then** the state shows Thursday's sheet and the break dialog in typing mode, the field holds "7", and "has changes" is false
- **Fakes:** standard; the handle is filled through the first ViewModel and saved the way the system does
- **Data:** also the wheels mode (typing off): the dialog is open and the field is empty
- **Notes:** in `feature/settings/impl/src/iosTest` with T-SCHED-045

#### T-SCHED-061 Copy picks start empty, form one connected run, and enable Copy only when a day is picked
- **Covers:** REQ-SCHED-012, UI-SCHED-017
- **Level:** unit · **Priority:** must
- **Given** Monday's copy dialog is open
- **When** Tuesday, Wednesday and Thursday are picked, then Wednesday is unpicked
- **Then** at first no day is picked and Copy is disabled; after the picks Copy is enabled, Tuesday is Leading, Wednesday Middle, Thursday Trailing; after the unpick Thursday is still Trailing and Wednesday Unchecked
- **Fakes:** standard
- **Data:** none

#### T-SCHED-062 Copy with no pick does nothing, and a cancelled dialog reopens empty
- **Covers:** REQ-SCHED-012, REQ-SCHED-015
- **Level:** unit · **Priority:** must
- **Given** Monday's copy dialog is open with no day picked
- **When** Copy is sent; then Friday is picked, the dialog is cancelled and opened again
- **Then** the first Copy leaves the dialog open and changes nothing; the reopened dialog has no day picked; nothing is a change
- **Fakes:** standard
- **Data:** none
- **Notes:** the button is disabled, but the intent can still arrive

#### T-SCHED-063 The week total is split into hours and minutes as the text shows it
- **Covers:** UI-SCHED-005
- **Level:** unit · **Priority:** must
- **Given** a weekly total
- **When** its parts are worked out
- **Then** 37h 30m is 37 hours and 30 minutes; 8h is 8 hours; 35m is 35 minutes; 30 seconds is 0 minutes; zero or a negative total is 0 hours
- **Fakes:** none
- **Data:** the five totals above
- **Notes:** the rolling digits themselves are checked by hand

#### T-SCHED-064 The days picked in the copy dialog come back after process death
- **Covers:** REQ-SCHED-047
- **Level:** unit · **Priority:** must
- **Given** a `SavedStateHandle` as left by a visit with Thursday's sheet and the copy dialog open and Friday and Saturday picked
- **When** a new ViewModel is built on that handle
- **Then** the copy dialog is open, Copy is enabled, Friday is Leading and Saturday Trailing, and nothing is a change
- **Fakes:** standard; the handle is filled through the first ViewModel and saved the way the system does
- **Data:** none
- **Notes:** in `feature/settings/impl/src/iosTest` with T-SCHED-045

#### T-SCHED-060 Checked days form one connected run
- **Covers:** UI-SCHED-006, UI-SCHED-017
- **Level:** unit · **Priority:** must
- **Given** a list of days in the order shown and the set of checked days
- **When** the toggle positions are worked out
- **Then** the first checked day is Leading, the last Trailing, the ones between Middle, and the others Unchecked; a single checked day is Leading; no checked day gives all Unchecked
- **Fakes:** none
- **Data:** Monday to Wednesday checked; only Friday; none; a week starting on Sunday with Saturday, Sunday and Monday checked
- **Notes:** the same function gives the week toggles and the copy dialog's toggles; the look is checked by hand

### Storage (Room)

#### T-SCHED-047 Saving updates the same date, adds a new one, drops later versions and keeps earlier ones
- **Covers:** REQ-SCHED-021
- **Level:** integration · **Priority:** must
- **Given** an in-memory database with the default version (2000-01-01) and a version effective 2026-12-14
- **When** the schedule is saved effective 2026-12-07, then saved again effective 2026-12-07 with Friday's break 15 minutes
- **Then** the versions are 2000-01-01 (unchanged) and 2026-12-07 (Friday's break 15); 2026-12-14 is gone; each version has seven day rows
- **Fakes:** none; real Room with bundled SQLite
- **Data:** none
- **Notes:** needs the real database to prove the transaction, the cascade and DEV-46's seven rows (DEV-64)

#### T-SCHED-048 Days off keep their hours, and invalid day-off hours are stored as the default
- **Covers:** REQ-SCHED-022, REQ-SCHED-036, REQ-SCHED-010, REQ-SCHED-043
- **Level:** integration · **Priority:** must
- **Given** an in-memory database
- **When** a schedule is saved with Friday off at 10:00–14:00 with a 240 minute break (as long as the shift), Saturday off at 10:00–14:00 with no break, Sunday off at 17:00–09:00, and Monday working with a break of 0
- **Then** reading it back gives Friday 09:00–17:00 with a 30 minute break, Saturday 10:00–14:00 with a break of 0, Sunday 09:00–17:00 with a 30 minute break, and Monday with a break of 0; a second save that passes no day hours for Sunday also stores Sunday as 09:00–17:00 with a 30 minute break
- **Fakes:** none
- **Data:** none

#### T-SCHED-049 An invalid working day is rejected with a result and nothing is stored
- **Covers:** ERR-SCHED-001
- **Level:** integration · **Priority:** must
- **Given** an in-memory database with the default version
- **When** a schedule is saved with Monday working at 09:00–09:00 and Tuesday working with a 480 minute break on an 8h shift
- **Then** the result is `Result.Error` with the invalid-schedule error listing Monday (end not after start) and Tuesday (break too long), nothing throws, and only the default version exists
- **Fakes:** none
- **Data:** none
- **Notes:** DEV-86

#### T-SCHED-050 A storage error while saving returns an error result
- **Covers:** ERR-SCHED-002
- **Level:** integration · **Priority:** could · optional
- **Given** a schedule DAO whose save throws a database error ("Disk full")
- **When** a valid schedule is saved
- **Then** the result is `Result.Error` with the storage error and nothing throws
- **Fakes:** a hand-written DAO that throws when saving and passes every other call to the real in-memory DAO
- **Data:** none
- **Notes:** closing the database can't stand in for a storage error: Room then cancels the call, and a cancellation is always rethrown, never returned as an error (DEV-86, DEV-87)

### Default schedule at launch

#### T-SCHED-051 The default schedule is stored once, only when nothing is stored
- **Covers:** REQ-SCHED-039, REQ-SCHED-040
- **Level:** integration · **Priority:** must
- **Given** an in-memory database, empty in one case and holding only a 2026-12-07 version in the other
- **When** `ensureDefaultSchedule` runs twice
- **Then** in the empty case there is one version, effective 2000-01-01, matching REQ-SCHED-002; in the other case only the 2026-12-07 version exists; both calls return `Result.Success`
- **Fakes:** none
- **Data:** none

#### T-SCHED-052 A failed default-schedule store does not stop launch housekeeping
- **Covers:** REQ-SCHED-041
- **Level:** unit · **Priority:** should
- **Given** a fake schedule repository whose `ensureDefaultSchedule` returns a storage `Result.Error`, and a fake entry repository
- **When** `InitializeAppDataUseCase` runs, then runs again with the error cleared
- **Then** the first run does not throw and still purges deleted entries; the second run stores the default
- **Fakes:** small fakes of both repositories in `core/domain/src/commonTest`
- **Data:** none
- **Notes:** that launch is not blocked (the work runs in a background coroutine from `initKoin`) is checked by hand

#### T-SCHED-053 Today shows the schedule hint only while the default is the only version
- **Covers:** REQ-SCHED-040
- **Level:** unit · **Priority:** should
- **Given** the Today ViewModel with only the 2000-01-01 version, then with a second version added
- **When** the state is read
- **Then** the hint shows with only the default, and hides once the second version exists
- **Fakes:** the timer feature's fakes
- **Data:** none
- **Notes:** `TodayViewModelTest.scheduleHintHidesOnceTheUserSavesHours` covers the second half; this adds the first

### Navigation

#### T-SCHED-054 The schedule opens on the Settings stack without the navigation bar
- **Covers:** REQ-SCHED-031
- **Level:** unit · **Priority:** must
- **Given** the navigator on the Settings tab root
- **When** `ScheduleRoute` is pushed, then Back is pressed
- **Then** `ScheduleRoute` is on top of the Settings stack and the navigation bar is hidden; after Back the Settings root shows with the bar
- **Fakes:** none; plain `NavigationState`
- **Data:** none
- **Notes:** in `NavigatorTest` (DEV-69). That the "Work schedule" row pushes it is checked by hand

### Added in v0.2

#### T-SCHED-055 An invalid day cannot be copied
- **Covers:** REQ-SCHED-042
- **Level:** unit · **Priority:** must
- **Given** Wednesday's sheet is open and Wednesday's end changed to 08:00
- **When** the state is read, then "Copy to…" is tapped
- **Then** copy is not allowed for Wednesday and no copy dialog opens; after Wednesday's end goes back to 17:00, copy is allowed again
- **Fakes:** standard
- **Data:** also a break of 480 on Wednesday's 8h shift (fails VAL-SCHED-005)
- **Notes:** the greyed button is checked by hand

#### T-SCHED-056 A day off with no day hours is saved with 09:00–17:00
- **Covers:** REQ-SCHED-043
- **Level:** unit · **Priority:** must
- **Given** only the default version (2000-01-01) is stored, and Monday's break changed to 45 minutes
- **When** the user taps Save
- **Then** the saved Saturday and Sunday are days off with 09:00–17:00 and a 30 minute break
- **Fakes:** `FakeWorkScheduleRepository` storing those hours for a day off sent with none, like the real one
- **Data:** none

## Checked by hand

Run on an Android device or emulator, light and dark theme, phone and wide width (DEV-72), and on iOS where the platform differs.

| Spec ID | How to check | Why not automated |
|---|---|---|
| REQ-SCHED-008 | Tap Start: the 24-hour picker opens at the day's start; cancel leaves the value; confirm sets it. Same for End | The picker's open value and cancel live in the composable; no UI test library |
| REQ-SCHED-009 | Tap Break: the break dialog opens; Cancel leaves the break | Same |
| REQ-SCHED-042 | On a day showing "End must be after start.", "Copy to…" is greyed out and does nothing | Look of a disabled button |
| REQ-SCHED-031 | Tap "Work schedule" on Settings: the screen opens full screen, no navigation bar | Needs the running app |
| REQ-SCHED-041 | Launch with storage made to fail (debug build): the app opens normally | Needs the running app and a forced failure |
| UI-SCHED-001 | Top app bar shows Back and "Work schedule" | No UI test library |
| UI-SCHED-002 | Save is filled, slides in from the end on the first change, fades out when edits are undone, disabled while a day shows "Check hours" | Animation and look |
| UI-SCHED-003 | Week card order: label and chip, total and count, toggles | Layout |
| UI-SCHED-004 | Chip reads "From Mon 14 Dec" for a 2026-12-14 date; tapping it does nothing | Text format and interaction |
| UI-SCHED-005 | The total rolls digit by digit on change | Animation |
| UI-SCHED-006 | One connected group, "Mo Tu We Th Fr Sa Su"; working filled, day off outlined | Look |
| UI-SCHED-007 | Five hour labels, seven rows, legend Working, Break, Day off | Layout |
| UI-SCHED-008 | A row shows the short name, bar from start to end, break mark, "7h 30m" | Drawing |
| UI-SCHED-009 | A day off shows a dashed outline and "Day off"; tapping it does nothing | Drawing and interaction |
| UI-SCHED-010 | Labels fall on whole hours for the T-SCHED-044 cases | Drawing (the range is tested) |
| UI-SCHED-011 | The open day's row is highlighted with a ring | Drawing |
| UI-SCHED-012 | "Tap a day to change its hours." under the timeline | Layout |
| UI-SCHED-013 | Sheet: full day name, "7h 30m expected", Start, End, Break tiles; "None" for no break | Layout |
| UI-SCHED-014 | No close button; closes on drag down, scrim tap, system back | Gestures |
| UI-SCHED-015 | Break dialog title "Wednesday · 09:00 – 17:00", wheels, note "You work 7h 30m that day." and "No break. You work 8h." | Layout and text |
| UI-SCHED-016 | Keyboard button switches to "Type the break instead" and back to "Pick the break instead", keeping the value | Interaction |
| UI-SCHED-017 | "Copy Wednesday to", "09:00 – 17:00 · 30m break" or "· No break", six toggles in week order, Copy disabled until a day is picked | Layout and composable state |
| UI-SCHED-018 | Discard dialog title, text, Discard, Keep editing | Layout |
| UI-SCHED-019 | On a wide window the content is at most 600 dp and centred; it scrolls under a pinned bar | Layout |
| UI-SCHED-020 | Times like `09:00`, durations like `7h 30m` | Formatting in composables |
| UI-SCHED-026 | An invalid day shows an error outline and "Check hours" in the error colour, and can be tapped; the sheet shows "End must be after start." or "Break must be shorter than the shift." with outlined tiles | Look (the problem map is tested) |
| ERR-SCHED-002 | A failed save shows the error snackbar "Couldn’t save the schedule. Try again." | Snackbar rendering |
| A11Y-SCHED-001 | TalkBack and VoiceOver read each toggle as the full day name and on or off | Screen reader on a device |
| A11Y-SCHED-002 | Each row is one target at least 48 dp tall, read as "Monday, 09:00 to 17:00, 7 hours 30 minutes" or "Monday, day off" | Same |
| A11Y-SCHED-003 | The total is read as "Expected every week, 37 hours 30 minutes" | Same |
| A11Y-SCHED-004 | The chip is read as "Changes apply from Monday 14 December. Earlier weeks keep the hours that applied then." | Same |
| A11Y-SCHED-005 | Wheel values are read in words ("1 hour", "30 minutes") | Same |
| A11Y-SCHED-006 | An invalid row is read as "Monday, check hours" | Same |
| A11Y-SCHED-007 | At 200% font size no label is cut off; the card, toggles and rows grow taller | Needs the device font setting |

## Coverage

| Spec ID | Tests |
|---|---|
| REQ-SCHED-001 | T-SCHED-001, T-SCHED-008 |
| REQ-SCHED-002 | T-SCHED-002 |
| REQ-SCHED-003 | T-SCHED-003 |
| REQ-SCHED-004 | T-SCHED-006 |
| REQ-SCHED-005 | T-SCHED-007 |
| REQ-SCHED-006 | T-SCHED-008, T-SCHED-009 |
| REQ-SCHED-007 | T-SCHED-012 |
| REQ-SCHED-008 | T-SCHED-014, by hand |
| REQ-SCHED-009 | T-SCHED-015, by hand |
| REQ-SCHED-010 | T-SCHED-015, T-SCHED-048 |
| REQ-SCHED-011 | T-SCHED-017 |
| REQ-SCHED-012 | T-SCHED-018, T-SCHED-061, T-SCHED-062 |
| REQ-SCHED-013 | T-SCHED-019 |
| REQ-SCHED-014 | T-SCHED-020 |
| REQ-SCHED-015 | T-SCHED-021, T-SCHED-062 |
| REQ-SCHED-016 | T-SCHED-023 |
| REQ-SCHED-017 | T-SCHED-022, T-SCHED-023 |
| REQ-SCHED-018 | T-SCHED-024 |
| REQ-SCHED-019 | T-SCHED-026 |
| REQ-SCHED-020 | T-SCHED-027, T-SCHED-028 |
| REQ-SCHED-021 | T-SCHED-047 |
| REQ-SCHED-022 | T-SCHED-030, T-SCHED-048 |
| REQ-SCHED-023 | T-SCHED-026 |
| REQ-SCHED-024 | T-SCHED-032 |
| REQ-SCHED-025 | T-SCHED-036 |
| REQ-SCHED-026 | T-SCHED-037 |
| REQ-SCHED-027 | T-SCHED-037 |
| REQ-SCHED-028 | T-SCHED-033 |
| REQ-SCHED-029 | T-SCHED-045, T-SCHED-059, T-SCHED-064 |
| REQ-SCHED-030 | T-SCHED-046 |
| REQ-SCHED-031 | T-SCHED-054, by hand |
| REQ-SCHED-032 | T-SCHED-005 |
| REQ-SCHED-033 | T-SCHED-038 |
| REQ-SCHED-034 | T-SCHED-010 |
| REQ-SCHED-035 | T-SCHED-025 |
| REQ-SCHED-036 | T-SCHED-031, T-SCHED-048 |
| REQ-SCHED-037 | T-SCHED-029 |
| REQ-SCHED-038 | T-SCHED-011 |
| REQ-SCHED-039 | T-SCHED-051 |
| REQ-SCHED-040 | T-SCHED-051, T-SCHED-053 |
| REQ-SCHED-041 | T-SCHED-052, by hand |
| REQ-SCHED-042 | T-SCHED-055, by hand |
| REQ-SCHED-043 | T-SCHED-048, T-SCHED-056 |
| REQ-SCHED-044 | T-SCHED-057, T-SCHED-059 |
| REQ-SCHED-045 | T-SCHED-058, T-SCHED-059 |
| REQ-SCHED-046 | T-SCHED-057, T-SCHED-058, T-SCHED-059 |
| REQ-SCHED-047 | T-SCHED-064 |
| STATE-SCHED-001 | T-SCHED-004 |
| STATE-SCHED-002 | T-SCHED-038 |
| STATE-SCHED-003 | T-SCHED-038, T-SCHED-039 |
| STATE-SCHED-004 | T-SCHED-012 |
| STATE-SCHED-005 | T-SCHED-017 |
| STATE-SCHED-006 | T-SCHED-037 |
| STATE-SCHED-007 | T-SCHED-032, T-SCHED-033 |
| STATE-SCHED-008 | T-SCHED-001 |
| STATE-SCHED-009 | T-SCHED-038 |
| STATE-SCHED-010 | T-SCHED-038 |
| STATE-SCHED-011 | T-SCHED-012 |
| STATE-SCHED-012 | T-SCHED-016 |
| STATE-SCHED-013 | T-SCHED-026 |
| STATE-SCHED-014 | T-SCHED-026 |
| STATE-SCHED-015 | T-SCHED-034 |
| VAL-SCHED-001 | T-SCHED-041 |
| VAL-SCHED-002 | T-SCHED-042 |
| VAL-SCHED-003 | T-SCHED-043 |
| VAL-SCHED-004 | T-SCHED-039 |
| VAL-SCHED-005 | T-SCHED-039 |
| VAL-SCHED-006 | T-SCHED-031, T-SCHED-039, T-SCHED-040 |
| ERR-SCHED-001 | T-SCHED-035, T-SCHED-049 |
| ERR-SCHED-002 | T-SCHED-034, T-SCHED-050, by hand |
| ERR-SCHED-003 | T-SCHED-042 |
| UI-SCHED-001 | by hand |
| UI-SCHED-002 | T-SCHED-038, T-SCHED-039, by hand |
| UI-SCHED-003 | by hand |
| UI-SCHED-004 | T-SCHED-028, by hand |
| UI-SCHED-005 | T-SCHED-063, by hand |
| UI-SCHED-006 | T-SCHED-010, T-SCHED-060, by hand |
| UI-SCHED-007 | by hand |
| UI-SCHED-008 | T-SCHED-023, by hand |
| UI-SCHED-009 | T-SCHED-013, by hand |
| UI-SCHED-010 | T-SCHED-044, by hand |
| UI-SCHED-011 | T-SCHED-012, by hand |
| UI-SCHED-012 | by hand |
| UI-SCHED-013 | by hand |
| UI-SCHED-014 | T-SCHED-016, by hand |
| UI-SCHED-015 | by hand |
| UI-SCHED-016 | by hand |
| UI-SCHED-017 | T-SCHED-018, T-SCHED-060, T-SCHED-061, by hand |
| UI-SCHED-018 | by hand |
| UI-SCHED-019 | by hand |
| UI-SCHED-020 | by hand |
| UI-SCHED-026 | T-SCHED-039, by hand |
| A11Y-SCHED-001 | by hand |
| A11Y-SCHED-002 | by hand |
| A11Y-SCHED-003 | by hand |
| A11Y-SCHED-004 | by hand |
| A11Y-SCHED-005 | by hand |
| A11Y-SCHED-006 | by hand |
| A11Y-SCHED-007 | by hand |

## Accepted risks

None yet.

## Changelog

| Version | Date | Spec version | Change | Tests added / changed / removed |
|---|---|---|---|---|
| 0.1 | 2026-12-24 | 1.0 | First draft | T-SCHED-001 to T-SCHED-054 added |
| 0.2 | 2026-12-24 | 1.1 | Spec v1.1: default weekend, tie rule, timeline rounding, no copying of invalid days | Added T-SCHED-055, T-SCHED-056. Changed T-SCHED-008, T-SCHED-009, T-SCHED-017, T-SCHED-044, T-SCHED-048 |
| 1.0 | 2026-12-24 | 1.1 | Approved by the developer | |
| 1.1 | 2026-12-24 | 1.1 | Two tests corrected: the one-minute shift has no break, and the storage error comes from a failing DAO instead of a closed database | Changed T-SCHED-039, T-SCHED-050 |
| 1.1 | 2026-12-24 | 1.1 | Approved by the developer | |
| 1.2 | 2026-12-24 | 1.1 | Covers a day off whose break is as long as its shift (REQ-SCHED-036); the settings fake replaces those hours too | Changed T-SCHED-048 |
| 1.2 | 2026-12-24 | 1.1 | Approved by the developer | |
| 1.3 | 2026-12-31 | 1.2 | Spec v1.2: the break dialog and its typed minutes survive process death (BACK-12) | Added T-SCHED-057, T-SCHED-058, T-SCHED-059 |
| 1.3 | 2026-12-31 | 1.2 | Approved by the developer | |
| 1.4 | 2027-01-02 | 1.2 | The break wheels' starting positions come from the pure function (list logic leaves the composable); Schedule state no longer holds the working-day fields, so the tests read the day status | Changed T-SCHED-043 |
| 1.4 | 2027-01-02 | 1.2 | One pure function works out the toggle positions of the week toggles and the copy dialog's toggles | Added T-SCHED-060 |
| 1.4 | 2027-01-02 | 1.2 | Approved by the developer | |
| 1.5 | 2027-01-02 | 1.3 | Spec v1.3: the copy dialog's picks live in the ViewModel and survive process death; the weekly total comes as parts from the ViewModel | Added T-SCHED-061 to T-SCHED-064. Changed T-SCHED-018 |
| 1.5 | 2027-01-02 | 1.3 | Approved by the developer | |
