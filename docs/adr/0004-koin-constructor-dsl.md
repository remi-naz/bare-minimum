# 0004. Koin with the constructor DSL, started once by initKoin

**Status:** Accepted
**Date:** 2026-12-09, Koin start on iOS moved on 2026-12-10

## Context

Koin can be configured with lambdas (`single { Impl(get()) }`) or with constructor references (`singleOf(::Impl)`). The developer asked for the constructor-reference form everywhere and for one start function with the shape `initKoin(sharedModule, platformModule)`.

## Decision

- Every definition uses `singleOf`, `factoryOf` or `viewModelOf` with a constructor reference, and `bind` for interfaces. A definition that needs a call with arguments references a provider function (`singleOf(::provideDatabase)`).
- Each module declares its Koin module in a `di` package; platform parts are `expect`/`actual` modules named `xxxPlatformModule`.
- `initKoin()` in `shared` (`InitKoin.kt`) starts Koin once with `modules(sharedModule, platformModule)`. Android calls it from `BareMinimumApplication`; iOS from the `configure` block of `MainViewController`. The Swift-side start was dropped on 2026-12-10 so Koin starts only once.

## Consequences

- `KoinModulesVerifyTest` can check every constructor parameter, which it cannot do for `get()` inside lambdas.
- A ViewModel with a navigation argument takes the route through `parametersOf`, and the route type is listed in the verify test's `extraTypes`.

## Related rules

ARCH_30 to ARCH_35, DEV_21, DEV_22
