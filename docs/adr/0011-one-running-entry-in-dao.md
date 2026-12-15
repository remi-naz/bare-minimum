# 0011. One running entry, enforced in DAO transactions

**Status:** Accepted
**Date:** 2026-12-10

## Context

Only one entry may run at a time. A partial unique index (`WHERE end_epoch_ms IS NULL AND deleted_at_epoch_ms IS NULL`) would enforce it in SQLite, but Room's `@Index` cannot express a `WHERE` clause; it would need raw SQL in a migration or an `onCreate` callback, so it was not added in database version 1.

## Decision

Every write that can create or revive a running entry goes through a DAO `@Transaction` that checks first: `insertKeepingOneRunning`, `updateKeepingOneRunning`, `stopRunning`, `restoreKeepingOneRunning`. A conflict surfaces as `EntryAlreadyRunningException`.

## Consequences

- A new write path that skips these methods can create a second running entry; nothing in the database stops it.
- Adding the partial index later is a schema change with a migration.

## Related rules

ARCH-24, ARCH-25, ARCH-82
