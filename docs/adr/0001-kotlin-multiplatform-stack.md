# 0001. Kotlin Multiplatform with Compose Multiplatform, Room and Koin

**Status:** Accepted
**Date:** 2026-12-08 (stack confirmed by the developer)

## Context

BareMinimum targets Android and iOS from one codebase. The developer wanted the whole stack to be Kotlin Multiplatform libraries so that UI, logic and storage are shared.

## Decision

- Kotlin Multiplatform with all UI in Compose Multiplatform, hosted by `MainActivity` on Android and `MainViewController` on iOS.
- Room KMP with the bundled SQLite driver for storage, so both platforms run the same SQLite version.
- Koin for dependency injection: no code generation, works in common code.
- DataStore Preferences for settings, `kotlin.time` and `kotlinx-datetime` for time, `kotlinx-coroutines` for async, `androidx.lifecycle` ViewModel for state holders.
- Only Kotlin Multiplatform libraries. Versions only in `gradle/libs.versions.toml`.

## Consequences

- Platform code is limited to file paths, platform Koin modules and, later, notifications and the share sheet.
- Every new library must support Android, `iosArm64` and `iosSimulatorArm64`.
- iOS framework linking and simulator tests need a full Xcode install.

## Related rules

ARCH-01, ARCH-02, ARCH-05, ARCH-90, DEV-56
