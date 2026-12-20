# 0017. ViewModels keep their primitive inputs in SavedStateHandle

**Status:** Accepted; `getMutableStateFlow` is replaced by `getStateFlow` plus `savedStateHandle[key] = value`, and the helper for enums, dates and other `@Serializable` values is amended, by [0018](0018-saved-state-flow-helper.md)
**Date:** 2026-12-17

## Context

ARCH-66 said that navigation state survives process death through serializable route keys, while ViewModel state does not and is rebuilt from repositories. Repository data does come back, but everything the user was doing on a screen does not: a draft note, an edited start or end time, the selected week or day, an open dialog. When the system kills the app in the background and the user returns, those are lost. The developer decided this is not acceptable and asked for every ViewModel to handle process death with `SavedStateHandle`.

## Decision

- Every ViewModel takes a `SavedStateHandle` constructor parameter. Koin supplies it with `viewModelOf`.
- The primitive values a ViewModel builds its state from (selections, drafts and input text, dialog and mode flags, ids, enums, `kotlinx-datetime` values) are read from and written to that handle, not kept only in private fields or `MutableStateFlow`s. User input above all: every value the user typed or picked is written to the handle as it changes. `XxxUiState` and other composite classes are never put in the handle and never built or set by hand: `uiState` is derived by combining the handle's flows with repository flows, so restoring the saved primitives rebuilds it. `getMutableStateFlow(key, default)` is used for values that feed the state flow, and the `saved { }` delegate from `androidx.lifecycle.serialization` for enums, dates and other `@Serializable` values.
- Data that comes from repositories is not saved; it is reloaded.
- Feature impl modules get `androidx.lifecycle:lifecycle-viewmodel-savedstate` (same lifecycle version, multiplatform including iOS), `kotlinx-serialization-core` and the serialization plugin from the `bareminimum.feature.impl` convention plugin.
- This supersedes the "ViewModel state is rebuilt from repositories" part of ARCH-66, which is retired and replaced by ARCH-69.

## Consequences

- A user who returns after process death finds their drafts, selections and dialogs as they left them.
- Each ViewModel has a few `private const val` keys and its tests cover restoring from a pre-filled handle.
- `KoinModulesVerifyTest` lists `SavedStateHandle` as an extra type.
- The existing ViewModels (Today, Timesheet, Settings, Schedule, Entry editor, Entry undo) do not follow this yet; they are listed under "Known gaps" in ARCHITECTURE.md until the developer schedules the migration.

## Related rules

ARCH-64, ARCH-66 (retired), ARCH-69
