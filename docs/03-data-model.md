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
)

enum class EntrySource { PUNCH, MANUAL }

data class WorkDay(
    val dayOfWeek: DayOfWeek,
    val isWorking: Boolean,
    val start: LocalTime,
    val end: LocalTime,
    val breakMinutes: Int,
)
// Expected time per day, (end - start) - break if working, else ZERO, is a calc function in core:domain.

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
```

## Database (Room)

In the `core:database` module. Entities match the tables below; the exported schema is in `core/database/schemas/`.

Database name: `bareminimum.db`, version 1. All instants are stored as epoch milliseconds (`Long`).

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

On first launch, insert one schedule with `effective_from` = a fixed early date (for example 2000-01-01) and the default days from the spec.

**Editing the schedule:** if a version with `effective_from` = today exists, update it. Otherwise insert a new version effective from today. Past versions are never changed, so past expected hours stay correct.

### Preferences (DataStore)

| Key | Type | Default |
|---|---|---|
| `week_start` | DayOfWeek | Monday |
| `remind_clock_in_after_min` | Int? | null (off) |
| `remind_clock_out_after_min` | Int? | null (off) |

## Key DAO queries

- `observeRunning(): Flow<TimeEntryEntity?>`
- `observeEntriesBetween(fromDate, toDate): Flow<List<TimeEntryEntity>>` using `local_date`
- `pagedDays(beforeDate, limit)` for history paging
- `observeSchedules(): Flow<List<ScheduleWithDays>>` (few rows, load all and resolve in memory)

## Calculations (`core:domain`, `calc` package)

All are pure functions with `now: Instant` passed in.

- **Entry duration**: `(end ?: now) - start`, never negative.
- **Day attribution**: an entry belongs to `local_date` (start date in its own zone). An entry crossing midnight is counted whole on its start day.
- **Worked per day**: merge the day's entry intervals so overlapping time is counted once, then sum.
- **Expected per day**: find the schedule version with the latest `effective_from` that is on or before the date, then take that weekday's `expected`.
- **Week range**: from the most recent `week_start` day on or before the date, 7 days.
- **Difference**: `worked - expected`. Positive is overtime, negative is time remaining.
- **Validation** returns typed problems: `EndBeforeStart`, `TooLong` (> 24 h), `StartsInFuture` (for running entries), `NoteTooLong`, and `Overlaps(entryId)` as a warning only.

## CSV export format (Milestone 2)

```
date,start,end,duration_hours,note,edited
2026-12-08,09:02,12:31,3.48,"Sprint planning",false
```

Times are local to the entry's zone. Duration has two decimals. Notes are quoted with `"` doubled.
