# 0005. Navigation 3 instead of Navigation Compose

**Status:** Accepted
**Date:** 2026-12-09 (chosen by the developer), shell built 2026-12-10

## Context

The spec first assumed Navigation Compose. The developer chose Navigation 3 together with the multi-module layout ([0003](0003-multi-module-convention-plugins.md)).

## Decision

- The back stack is plain app state: one `NavBackStack` per tab in `NavigationState`, changed only by `Navigator`.
- Routes are `@Serializable` `NavKey`s in each feature's api module. Each feature contributes its screens through `EntryProviderScope<NavKey>.xxxEntries()`.
- iOS has no reflection, so every key is registered in a polymorphic `SerializersModule` (`navSavedStateConfiguration`) through `xxxNavKeys()`.
- System back that must be intercepted uses `NavigationBackHandler` from `navigationevent-compose`, because Compose Multiplatform 1.13 no longer provides `BackHandler`.
- Dialog-style destinations on wide windows use `DialogSceneStrategy` metadata.

## Consequences

- Features never navigate themselves: they raise effects, and the shell calls `Navigator`.
- A route key's class name and fields are part of saved state, so renaming one can break restoring after process death.

## Related rules

ARCH_40 to ARCH_48, DEV_50
