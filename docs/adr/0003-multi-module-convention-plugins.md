# 0003. Multi-module build with build-logic convention plugins

**Status:** Accepted
**Date:** 2026-12-09 (decided by the developer, replacing the spec's single shared module)

## Context

The first skeleton had everything in one `shared` module. The developer chose a multi-module layout so that layers and features have enforced boundaries.

## Decision

- Core modules under `core/` (`common`, `model`, `domain`, `data`, `database`, `datastore`, `designsystem`) and features as `feature/<name>/api` plus `feature/<name>/impl`.
- `shared` stays the umbrella module: it hosts `App()`, Koin start and the navigation shell, and builds the iOS `Shared` framework. Its name was kept so the Xcode build phase `:shared:embedAndSignAppleFrameworkForXcode` keeps working.
- Every module applies a convention plugin from the `build-logic` included build, so a module script is a few lines and target settings live in one place.
- Built in this order: convention plugins, core modules, Koin, the Navigation 3 shell, then the first feature.

## Consequences

- Features depend only on each other's api modules (route keys). The shell wires navigation between them.
- Only `core:data` and `shared` see Room and DataStore.
- Test fakes and small formatting helpers are copied per feature today, because features cannot share an impl module.

## Related rules

ARCH-03, ARCH-06, ARCH-10 to ARCH-17
