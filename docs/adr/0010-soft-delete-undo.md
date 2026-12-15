# 0010. Soft delete with Undo, purged at the next launch

**Status:** Accepted
**Date:** 2026-12-10

## Context

The spec asks for Undo after deleting an entry (the prototype deletes at once). The entry editor closes right after a delete, so the Undo has to appear on the screen underneath.

## Decision

- Deleting sets `deleted_at_epoch_ms`; reads skip such rows. Undo clears it, unless that would leave two running entries.
- `InitializeAppDataUseCase` purges soft-deleted rows at the next launch.
- The editor reports the deleted id to the `EntryDeletions` Koin single; the shell's `DeletedEntryUndo` shows the snackbar in the app-wide `SnackbarHost`. Timesheet's swipe to delete shows its own Undo through its effects.

## Consequences

- A deleted entry can be restored until the app restarts.
- There are two Undo paths today (editor and Timesheet).

## Related rules

ARCH_26, ARCH_45, ARCH_58, DEV_48
