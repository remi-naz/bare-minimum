# 0020. UI state is flat and holds no logic

**Status:** Accepted
**Date:** 2026-12-25

## Context

ARCH-62 asked for derived values as `get()` properties on the state class, such as `canSave`. `ScheduleState` and `EntryEditorUiState` followed it, and some of those properties search or subtract lists. A composable that reads such a property runs the check in the UI. State classes also grouped fields in UI classes of our own, such as `RunningEntryUi`, so a screen's inputs were spread over several types.

The developer decided that a state class must not check its own properties, and that a list item must not hold its own selection. A state class must also avoid nested classes and our own class types, and use primitives where possible.

## Decision

- `XxxState` and its `XxxUi` models have no `get()` properties, functions or computed properties. The ViewModel works these values out and passes them as plain fields (ARCH-107).
- Composables do not combine, compare or search state fields either (ARCH-107).
- State is flat: no UI classes of our own that only group fields, such as a `DialogUi`. Types we don't own (primitives, `String`, enums, `List`, `Set`, `Map`, `Map.Entry`, `Pair`, `Triple`, and `kotlin.time` and `kotlinx-datetime` types) and domain models stay allowed. This is a "prefer" rule, because a list whose rows have several values still needs a row class (ARCH-108).
- State that changes for one item of a list, such as its selection or its problem, never lives inside the item. It lives beside the list, in a `Set` or `Map` keyed by the item's id (ARCH-109).
- The naming and file rules of ARCH-62 stay, now as ARCH-106. ARCH-62 is retired.

## Consequences

- State classes have more fields, and related fields share the start of their name.
- ViewModel tests can check every derived value through `state`.
- The existing state classes and composables that break the rules are listed under "Known gaps" in `ARCHITECTURE.md`. That includes `ScheduleState`, part of the reference in ARCH-103, for its `get()` properties (ARCH-107).

## Related rules

ARCH-50, ARCH-67, ARCH-103, ARCH-106, ARCH-107, ARCH-108, ARCH-109, UI-12, UI-16
