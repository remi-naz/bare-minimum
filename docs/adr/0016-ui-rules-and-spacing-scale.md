# 0016. UI rules in their own document, a spacing scale in the theme

**Status:** Accepted
**Date:** 2026-12-17

## Context

The UI rules were spread over [ARCHITECTURE.md](../../ARCHITECTURE.md) ("UI foundation", ARCH-70 to ARCH-74) and [DEVELOPMENT_STANDARDS.md](../../DEVELOPMENT_STANDARDS.md) (section 6, DEV-23 to DEV-31). Nothing covered the shape of a composable's API, how a long screen is split up or top app bar scrolling. Spacing had no token: screens wrote `dp` literals, mostly 4, 8, 12, 16 and 20.

## Decision

- Compose UI rules live in [UI_STANDARDS.md](../../UI_STANDARDS.md) at the repository root with the `UI-` prefix, next to the other rule documents (0015). The moved rules keep their old IDs as *(moved)* pointers.
- `core:designsystem` has a spacing scale on a 4 dp grid, `Spacing`, provided by `BareMinimumTheme` through `LocalSpacing` and read as `MaterialTheme.spacing`: `extraSmall` 4, `small` 8, `smallIncreased` 12, `medium` 16, `mediumIncreased` 20, `large` 24, `extraLarge` 32, `extraExtraLarge` 48, plus `screenPadding` (20) and `sectionGap` (16). The steps cover the values the screens already use; 20 and 12 are kept because the design's screen padding is 20 and 12 is common between cards. The names follow the M3 Expressive shape scale (`largeIncreased`), which the theme already uses.
- Screens use the scale for spacing and named properties for any other size (UI-06, UI-07).
- Private sections of a screen take only the values and lambdas they use, never the whole `UiState` and `onEvent` (UI-16).
- Top app bars use `pinnedScrollBehavior()` by default (UI-17): the screens with a top app bar (Schedule, entry editor) have short content and actions in the bar, so the bar should stay in reach and only show that content scrolled under it.

## Consequences

- The existing screens do not follow UI-06, UI-07, UI-08, UI-16 and UI-17 yet; they are listed in "Known gaps" in [UI_STANDARDS.md](../../UI_STANDARDS.md) and will be brought in line in later changes.
- `MaterialTheme.spacing` stays `internal` until the first feature uses it (DEV-16).

## Related rules

UI-01 to UI-24, DEV-16, DEV-78
