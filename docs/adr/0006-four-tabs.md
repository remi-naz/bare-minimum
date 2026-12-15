# 0006. Four tabs from the design, one back stack each

**Status:** Accepted
**Date:** 2026-12-10 (decided by the developer; resolves design conflict 5)

## Context

The spec had three tabs with Settings behind a gear. The design prototype has four tabs: Timer, Timesheet, Calendar, Settings.

## Decision

Use the design's four tabs. Timer is the start tab. Each tab keeps its own back stack; back pops the selected tab, then returns to Timer, then exits the app ("exit through home"). The schedule editor is pushed on the Settings tab. The entry editor is pushed on whichever tab opened it. `NavigationSuiteScaffold` shows a bottom bar on phones and a rail on wide windows.

## Consequences

- The Calendar tab exists but shows a placeholder: what it shows depends on the open "days off" design conflict.
- `NavigatorTest` pins the back behaviour.

## Related rules

ARCH-43, ARCH-44, ARCH-47, ARCH-48, ARCH-74
