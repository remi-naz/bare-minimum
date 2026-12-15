# 0009. Versioned schedules; edits apply from the start of the current week

**Status:** Accepted
**Date:** versioning in the spec from 2026-12-09; week-start rule 2026-12-12

## Context

One goal is that history is never silently rewritten: changing the schedule must not change the expected hours of past weeks. The first version took a save effective from today, which left the earlier days of the current week on the old hours, so the week total on Today mixed old and new hours (fixed in commit `17f92f5`).

## Decision

- A schedule is stored as versions (`work_schedule` with a unique `effective_from`, 7 `work_day` rows each). Expected time for a date uses the version with the latest `effective_from` on or before it.
- A save takes effect from the first day of the current week (`scheduleEditEffectiveFrom(today, weekStart)`): it updates the version with that date or inserts one, and deletes versions starting after it, in one transaction. Versions from earlier weeks are never changed.
- First launch inserts the default schedule with `effective_from` 2000-01-01, early enough to cover any entry the user can add.

## Consequences

- The Today hint "Set your work hours" is shown while the only version is the 2000-01-01 default, so that date must never change.
- Changing the week start day shifts which day a later save applies from.

## Related rules

ARCH-24, ARCH-51, ARCH-57, DEV-46, DEV-47
