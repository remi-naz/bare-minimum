# 0008. Store UTC instants with the entry's zone; a day is the start date in that zone

**Status:** Accepted
**Date:** 2026-12-09 (spec), built 2026-12-10

## Context

Entries can cross midnight, and the user can travel or change the device zone. The prototype stored seconds since midnight per date, which cannot represent either case; the spec's instant-plus-zone model was kept.

## Decision

- Store start and end as UTC epoch milliseconds plus the IANA zone id where the entry started.
- An entry belongs to the local date it started on, in its own zone. That date is stored denormalised as `local_date` (ISO text) for fast day grouping and paging, and recomputed from the start on every write.
- An entry crossing midnight counts whole on its start day and shows "+1 day".
- "Now" and the device zone come only from the injected `TimeProvider`; live values are recomputed from stored instants on each tick, so nothing counts in memory and process death changes nothing.

## Consequences

- Display and grouping convert in the entry's own zone, not the device zone.
- Tests use fixed instants and at least two named zones.
- The storage formats are fixed for existing installs.

## Related rules

ARCH-53 to ARCH-56, ARCH-68, ARCH-81, DEV-43, DEV-44, DEV-68
