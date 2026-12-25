# 0019. Text fields use a TextFieldState owned by the ViewModel

**Status:** Accepted
**Date:** 2026-12-25

## Context

Every text field passed its text up as a `String` with an `OnXxxChange(text)` intent, and got it back through `state`. The Today spec showed the problem: the note is saved 500 ms after typing stops, with spaces trimmed. When the field shows the saved text again, a space typed before a pause is lost. Rebuilding the text from `state` can also move the cursor.

Compose now has `TextFieldState`, which holds the text, cursor and selection, and text fields take it directly. It is mutable, so it cannot live in an immutable `XxxState`. ARCH-64 kept every Compose type out of ViewModels, and ARCH-102 made every input an intent.

## Decision

- A ViewModel and its screen are both the presentation layer, so a ViewModel may hold Compose state holders. Compose UI types (modifiers, colours, painters, composable lambdas) stay out (ARCH-64).
- Every text field's text is a `TextFieldState` owned by the ViewModel and exposed next to `state` (ARCH-105). There is no intent for text changes.
- It survives process death through `SavedStateHandle.saveable` from `lifecycle-viewmodel-compose`, with `TextFieldState.Saver`. That API is in common code, so it works on Android and iOS, and the library is already a dependency of every feature impl module.
- The ViewModel reads the text with `snapshotFlow` and changes it with `edit { }` or `setTextAndPlaceCursorAtEnd`.

## Consequences

- The field keeps exactly what was typed, and the ViewModel can still empty or replace it.
- `saveable` needs an opt-in to `SavedStateHandleSaveableApi`.
- ViewModel tests call `Snapshot.sendApplyNotifications()` after typing, because no composition does it for them.
- The Today note, the entry editor note and Schedule's break field must move to this pattern; they are listed under "Known gaps" in `ARCHITECTURE.md`.

## Related rules

ARCH-62, ARCH-64, ARCH-69, ARCH-102, ARCH-105, UI-11, UI-12, DEV-14
