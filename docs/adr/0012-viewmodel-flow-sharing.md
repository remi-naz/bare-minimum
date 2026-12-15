# 0012. ViewModel flows: one StateFlow, plain intermediate flows, share only the ticker

**Status:** Accepted
**Date:** 2026-12-14 (after three iterations: PR #16 and PR #17)

## Context

ViewModels called `stateIn` and `shareIn` directly with their own `SharingStarted` values. PR #16 added helpers in `core:common` (`toStateFlow`, and `shareLatest` for intermediate flows). The next commit dropped `shareLatest` and made all intermediate flows plain again. The final commit brought sharing back only where it is needed: the running entry and the clock ticker in Today and Timesheet, which several flows read and which must not run twice.

## Decision

- A ViewModel exposes one `StateFlow<UiState>` built with `toStateFlow(viewModelScope, initial)`, which defaults to `WhileSubscribed(5_000)` so a configuration change does not restart the upstream.
- Intermediate flows stay plain cold `Flow`s transformed with `mapLatest`, except event streams where a slow collector must not drop values (the Undo messages use `map`).
- Only a flow read by several others that must not run twice is shared, with `toSharedFlow(viewModelScope)` (`shareIn` with replay 1).
- No direct `stateIn` / `shareIn` with `SharingStarted` in ViewModels. One-off effects go through a `Channel` exposed as a `Flow`.

## Consequences

- Sharing policy lives in one file (`core/common/.../flow/FlowSharing.kt`) with tests.
- New ViewModels copy the shape of `TodayViewModel` or `EntryEditorViewModel`.

## Related rules

ARCH-60 to ARCH-63, ARCH-68
