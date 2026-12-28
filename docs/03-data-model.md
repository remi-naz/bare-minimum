# Data model

## Domain models

In the `core:model` module (`dev.ridill.bareminimum.core.model`).

```kotlin
data class TimeEntry(
    val id: Long,
    val start: Instant,
    val end: Instant?,          // null while running
    val zoneId: String,         // IANA zone where the entry started, e.g. "Asia/Kolkata"
    val note: String,
    val source: EntrySource,    // PUNCH or MANUAL
    val editedAt: Instant?,     // set when a punched entry is changed by hand
    val breaks: List<EntryBreak> = emptyList(),  // not stored yet, see BACK-27
)

data class EntryBreak(val start: Instant, val end: Instant?)  // end is null while the break is open

enum class EntrySource { PUNCH, MANUAL }

data class WorkDay(
    val dayOfWeek: DayOfWeek,
    val isWorking: Boolean,
    val start: LocalTime,
    val end: LocalTime,
    val breakMinutes: Int,
)
// Expected time per day, (end - start) - break if working, else ZERO, is a calc function in core:domain.

data class DayTiming(               // the hours of one working day while the schedule is edited and saved
    val start: LocalTime,
    val end: LocalTime,
    val breakDuration: Duration?,   // null = no break, stored as 0 minutes
)
// expectedDuration, (end - start) - break and never below zero, is a calc extension in core:domain.

data class WorkSchedule(
    val id: Long,
    val effectiveFrom: LocalDate,   // applies from this date until the next version
    val days: Map<DayOfWeek, WorkDay>,
)

data class DaySummary(
    val date: LocalDate,
    val entries: List<TimeEntry>,
    val worked: Duration,
    val expected: Duration,
) { val difference: Duration get() = worked - expected }   // positive = overtime

data class PeriodSummary(            // a week or a month
    val start: LocalDate,
    val endInclusive: LocalDate,
    val days: List<DaySummary>,
    val worked: Duration,
    val expected: Duration,
)

data class UserSettings(             // DataStore preferences
    val weekStart: DayOfWeek = DayOfWeek.MONDAY,
    val remindClockInAfterMinutes: Int? = null,   // null = off
    val remindClockOutAfterMinutes: Int? = null,
)
```

## Database (Room)

In the `core:database` module. Entities match the tables below; the exported schema is in `core/database/schemas/`.

Database name: `bareminimum.db`, version 1. All instants are stored as epoch milliseconds (`Long`).

Type converters: `DateTimeConverters` (in `converter/`) maps `kotlinx.datetime` local types to fixed-width ISO text: `LocalDate` as `yyyy-MM-dd`, `LocalTime` as `HH:mm:ss.SSSSSSSSS`, `LocalDateTime` as `yyyy-MM-ddTHH:mm:ss.SSSSSSSSS`. Fixed width keeps text order equal to time order, so SQL comparisons on these columns are correct. Instants have no converter; they are mapped to and from epoch milliseconds in `core:data` mappers.

### `time_entry`

| Column | Type | Notes |
|---|---|---|
| `id` | INTEGER PK autoincrement | |
| `start_epoch_ms` | INTEGER NOT NULL | Indexed |
| `end_epoch_ms` | INTEGER NULL | NULL while running |
| `zone_id` | TEXT NOT NULL | |
| `local_date` | TEXT NOT NULL | ISO date of `start` in `zone_id`. Indexed. Denormalised for fast day grouping and paging. |
| `note` | TEXT NOT NULL DEFAULT '' | Max 140 characters (enforced in validation) |
| `source` | TEXT NOT NULL | `PUNCH` or `MANUAL` |
| `edited_at_epoch_ms` | INTEGER NULL | |
| `deleted_at_epoch_ms` | INTEGER NULL | Soft delete for Undo. Purged on next launch. |

Constraint: at most one row with `end_epoch_ms IS NULL AND deleted_at_epoch_ms IS NULL`. Enforce it in the repository inside a transaction. Room's `@Index` cannot express a partial (`WHERE`) index, so a partial unique index would need a migration or `onCreate` callback with raw SQL; not added in version 1.

### `work_schedule`

| Column | Type | Notes |
|---|---|---|
| `id` | INTEGER PK autoincrement | |
| `effective_from` | TEXT NOT NULL UNIQUE | ISO date |

### `work_day`

| Column | Type | Notes |
|---|---|---|
| `schedule_id` | INTEGER NOT NULL | FK to `work_schedule.id`, cascade delete |
| `day_of_week` | INTEGER NOT NULL | 1 = Monday … 7 = Sunday (ISO) |
| `is_working` | INTEGER NOT NULL | 0 or 1 |
| `start_minute` | INTEGER NOT NULL | Minutes after midnight |
| `end_minute` | INTEGER NOT NULL | Minutes after midnight, greater than start |
| `break_minutes` | INTEGER NOT NULL | 0 or more |

Primary key: (`schedule_id`, `day_of_week`). Every schedule has exactly 7 rows.

On first launch, insert one schedule with `effective_from` = 2000-01-01 (`ScheduleDefaults.EffectiveFrom`) and the default days from the spec (`ScheduleDefaults.days()`). `initKoin()` runs `InitializeAppDataUseCase` in the background, which does this when the table is empty and then purges soft-deleted entries. Until it finishes, no version applies and expected time is zero.

**Editing the schedule:** the new version takes effect from the first day of the week containing today (`scheduleEditEffectiveFrom(today, weekStart)`). If a version with that `effective_from` exists, update it, otherwise insert one. Versions with a later `effective_from` (earlier saves this week) are deleted in the same transaction, since the new version replaces them. Versions from earlier weeks are never changed, so their expected hours stay correct. Days off are stored with their hours, so a day turned on later gets them back. A day off with no hours, or with hours that would fail on a working day, is stored as 09:00 to 17:00 with a 30 minute break.

### Preferences (DataStore)

| Key | Type | Default |
|---|---|---|
| `week_start` | Int (ISO day number, 1 = Monday) | Monday |
| `remind_clock_in_after_min` | Int? | null (off) |
| `remind_clock_out_after_min` | Int? | null (off) |

Read and written by `SettingsDataSource` in `core:datastore`. Missing or invalid values fall back to the defaults in `UserSettings`.

## DAOs

`TimeEntryDao` (reads skip soft-deleted rows):

- `observeRunning(): Flow<TimeEntryEntity?>`
- `observeBetween(fromDate, toDate): Flow<List<TimeEntryEntity>>` on `local_date`, both inclusive, ordered by start, then by `id`
- `observeById(id)`, `observeEarliestDate(): Flow<String?>` (history pages back by date range until this date)
- `updateRunningNote(note)`: sets the note of the running entry, if any
- Transactions that keep at most one running entry: `insertKeepingOneRunning`, `updateKeepingOneRunning`, `stopRunningIfValid(endEpochMs, note, isValid)` (ends the running entry only when `isValid` accepts it with the new end, in one transaction), `restoreKeepingOneRunning`
- `markDeleted(id, deletedAt)`, `purgeDeleted()`

`WorkScheduleDao`:

- `observeAll(): Flow<List<ScheduleWithDays>>` ordered by `effective_from` (few rows, load all and resolve in memory)
- `observeScheduleOnDate(date): Flow<ScheduleWithDays?>`: the version in force on that date
- `saveVersion(effectiveFrom, days)`: deletes versions effective after that date, then updates the version with that date or inserts one, in a transaction
- `insertIfEmpty(effectiveFrom, days)`: seeds the default schedule

## Repositories

Interfaces in `core:domain` (`repository` package), Room and DataStore implementations in `core:data`. Reads are `Flow`s of domain models, writes are `suspend`.

- `TimeEntryRepository`: `observeRunning`, `observeEntriesBetween(from, toInclusive)`, `observeEntry(id)`, `observeEarliestDate`, `clockIn(start, zone, note)`, `clockOut(end, note)`, `updateRunningNote(note)` (the Today note field; does not set `editedAt`), `startBreak(start)`, `endBreak(end)` (these five return `Result<_, TimeEntryError>`; the break writes fail with `Storage` until breaks have storage), `addManual(start, end, zone, note, now)`, `update(entry, now)` (sets `editedAt`), `delete(id, now)` (soft), `restore(id)` (Undo), `purgeDeleted()`. Writes run `validateEntry` and throw `InvalidEntryException` with the blocking problems; overlap warnings are for the editor to show. A clock in while an entry runs returns `TimeEntryError.AlreadyRunning`; the other writes still throw `EntryAlreadyRunningException`. `local_date` is derived from the start in the entry's zone on every write.
- `WorkScheduleRepository`: `getScheduleOnDate(date)` (the version in force, or null), `observeSchedules`, `saveSchedule(workingDays, timings, effectiveFrom)`, `ensureDefaultSchedule()`. Both writes return `Result<Unit, ScheduleError>` (DEV-86). `saveSchedule` returns `ScheduleError.InvalidSchedule(problems)` and stores nothing when a working day has no hours or fails `validateWorkDay`; a database failure is `ScheduleError.Storage`.
- `SettingsRepository`: `observeSettings`, `setWeekStart`, `setClockInReminder(minutes?)`, `setClockOutReminder(minutes?)`.
- `InitializeAppDataUseCase` (`usecase` package): seeds the default schedule and purges soft-deleted entries on launch.

## Calculations (`core:domain`, `calc` package)

All are pure functions with `now: Instant` passed in where it matters. Tests are in `core/domain/src/commonTest`.

- **Entry duration** (`TimeEntry.duration(now)`): `(end ?: now) - start`, never negative.
- **Day attribution** (`TimeEntry.attributedDate()`, `localDateOf(instant, zoneId)`): an entry belongs to the start date in its own zone, the same value stored in `local_date`. An entry crossing midnight is counted whole on its start day.
- **Worked per day** (`workedTime(entries, now)`): take each entry's span without its breaks, merge the intervals so overlapping time is counted once, then sum. A running entry counts up to `now`, and an open break lasts until `now`.
- **Expected per weekday** (`WorkDay.expected()`): `(end - start) - break` on a working day, zero on a day off, never negative.
- **Expected per date** (`scheduleOn(date, schedules)`, `expectedOn(date, schedules)`): the schedule version with the latest `effective_from` on or before the date, then that weekday's expected time. Zero when no version applies. `weeklyExpected(days)` sums a week of `WorkDay`s (the schedule editor's total and the Settings summary). `scheduleEditEffectiveFrom(today, weekStart)` is the date a schedule save takes effect: the start of the current week.
- **Week and month range** (`weekContaining(date, weekStart)`, `monthContaining(date)`): a `LocalDateRange`; the week starts on the most recent `week_start` day on or before the date and has 7 days. `daysOfWeekFrom(weekStart)` lists the seven weekdays starting with `weekStart` (the order of schedule rows).
- **Summaries** (`summarizeDay(date, entries, schedules, now)`, `summarizePeriod(range, entries, schedules, now)`): `DaySummary` per date, including days with no entries, and the period totals. **Difference** is `worked - expected`: positive is overtime, negative is time remaining.
- **Long-running entry** (`TimeEntry.isRunningTooLong(now)`): running for more than 16 hours. `TimeEntry.exceedsMaxDuration(now)` is true when the entry is longer than `EntryRules.MaxDuration` (24 hours), which blocks a clock out.
- **Breaks** (`TimeEntry.breakTime(now)`, `TimeEntry.workedDuration(now)`): the total of its breaks, and the entry's duration without them. An open break counts up to `now`.
- **Whole minutes** (`wholeMinuteDifference(worked, expected)`): `worked - expected` with the seconds left out of both, so equal in whole minutes is "Target met".
- **Banked and extra time** (`bankedTime(week, today)`, `extraTime(week, today)`): `bankedTime` is the worked minus expected time on the days of the week before today. `extraTime` is `bankedTime` plus today's time over its expected time.
- **Earlier clock-out** (`earlyClockOut(running, week, today, now)`): when the banked time lets the running entry end early, it returns `At(time, early)` for the time that meets today's expected time, `Now` when the banked time already covers the rest of today, and `null` when there is no banked time or the entry is not today's.
- **Validation** (`validateEntry(start, end, note, now, others, entryId)`) returns typed `EntryProblem`s: `EndBeforeStart`, `TooLong` (> 24 h, a running entry measured to now), `StartsInFuture` (running entries only), `NoteTooLong` (> 140 characters), and `Overlaps(entryId)` as a warning only (`blocksSave = false`, check with `canSave`). `validateWorkDay(day)` returns `WorkDayProblem`s: `EndNotAfterStart`, `NegativeBreak`, and `BreakTooLong` (a working day's break fills its whole span).
- Limits and defaults live in `EntryRules` and `ScheduleDefaults`.

## CSV export format (Milestone 2)

```
date,start,end,duration_hours,note,edited
2026-12-08,09:02,12:31,3.48,"Sprint planning",false
```

Times are local to the entry's zone. Duration has two decimals. Notes are quoted with `"` doubled.
