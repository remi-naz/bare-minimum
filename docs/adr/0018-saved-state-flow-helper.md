# 0018. Enums, dates and other serializable inputs use a savedStateFlow helper

**Status:** Accepted
**Date:** 2026-12-20

## Context

ADR 0017 (ARCH-69) says a ViewModel's `uiState` is derived by combining the `SavedStateHandle`'s flows with repository flows, and named the `saved { }` delegate for enums, dates and other `@Serializable` values. Checking `lifecycle-viewmodel-savedstate` 2.11.1 showed the two cannot be combined:

- `saved { }` caches the value in a field and encodes it only when state is saved. It exposes no flow, so nothing can observe it.
- `getStateFlow` and `set` take any value. On Android a raw enum happens to work, because a Bundle accepts `java.io.Serializable`. On iOS the handle's accepted types leave enums out, so it works only by accident there. Neither is a supported way to store an enum.
- 2.12.0-rc01 adds no flow-returning serialization API.

## Decision

- Add `SavedStateHandle.savedStateFlow(key) { initial }` to `core:common` (`savedstate/SavedStateFlow.kt`). It restores the value with `decodeFromSavedState`, holds it in a `MutableStateFlow`, and registers a `SavedStateProvider` that encodes the flow's value with `encodeToSavedState` when the handle saves its state. It works for any `@Serializable` type on Android and iOS.
- A `savedStateFlow` value is written with `flow.update { }`, never `flow.value =` (DEV-85), so concurrent writes cannot overwrite each other.
- Values the handle stores natively keep using `getStateFlow(key, default)`, written with `savedStateHandle[key] = value`.
- A key is used with `savedStateFlow` once, and never also with `getStateFlow` or `set`.
- The `saved { }` delegate is not used for values that feed `uiState`.
- `core:common` gets `lifecycle-viewmodel-savedstate`, `kotlinx-serialization-core` and the serialization plugin.

## Consequences

- Enums, `LocalDate`s and other serializable values are observable flows that survive process death, and `uiState` can be derived from them as ARCH-69 requires.
- Tests pre-fill the handle with `encodeToSavedState(value)` to test restoring.
- The helper is `internal` to `core:common` until a ViewModel in another module first calls it (DEV-16). That change makes it public and turns the `lifecycle-viewmodel-savedstate` dependency of `core:common` into `api`.
- Tests that encode or decode a value live in `iosTest`: on Android the saved state is a `Bundle`, which the JVM host tests only have as a stub that throws "not mocked".

## Related rules

ARCH-60, ARCH-64, ARCH-69, DEV-14, DEV-85
