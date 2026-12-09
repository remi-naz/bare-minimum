# Architecture

## Platform and build

- Kotlin Multiplatform with Compose Multiplatform UI, targeting Android (`androidApp`) and iOS (`iosApp`).
- All features live in the `shared` module. The platform apps only host the shared `App()` composable (`MainActivity` on Android, `MainViewController` on iOS).
- Current toolchain from `gradle/libs.versions.toml`: Kotlin 2.5.0, Compose Multiplatform 1.13.0, AGP 9.3.1, Android min SDK 24, target/compile SDK 37, JVM 11.
- Dependency versions are kept in `gradle/libs.versions.toml` only. Pick the latest stable release compatible with the Kotlin version above when adding a library.

## Libraries

Confirmed stack (2026-12-08): Kotlin Multiplatform libraries only; Room for local storage; Compose Multiplatform for UI; Koin for DI.

Keep the list short. Each one earns its place:

| Need | Library | Why |
|---|---|---|
| Local database | Room (KMP) with the bundled SQLite driver, via KSP | Official multiplatform support, typed DAOs, `Flow` queries, migrations. |
| Dates and times | `kotlin.time` (`Instant`, `Clock`) and `kotlinx-datetime` (`LocalDate`, `LocalTime`, `TimeZone`) | Multiplatform, zone-aware day boundaries. |
| Design system | Compose Material 3 (Material 3 Expressive components and theming) | The chosen design system; see `docs/design/README.md`. |
| Async | `kotlinx-coroutines` | `Flow` and `StateFlow` throughout. |
| State holders | `androidx.lifecycle` ViewModel (already in the template) | Multiplatform ViewModel with `viewModelScope`. |
| Navigation | JetBrains Navigation Compose (multiplatform) | Type-safe routes shared across both platforms. |
| Dependency injection | Koin | No code generation, works in common code. |
| Settings | DataStore Preferences (KMP) | Week start day, reminder options. |
| Tests | `kotlin-test`, `kotlinx-coroutines-test` | Already set up in `commonTest`. |

Not used on purpose: a network stack, a separate domain module, a design-system module. Add them only when a real need appears.

## Package layout

Package by feature inside `shared/src/commonMain/kotlin/dev/ridill/bareminimum/`:

```
core/
  database/      Room database, DAOs, entities, migrations, type converters
  time/          TimeProvider (wraps Clock + TimeZone), date helpers, formatters
  di/            Koin modules
  ui/
    theme/       BareMinimumTheme: colours, extended colours, shapes, motion (see docs/design/README.md)
                 Shared components (DurationText, ProgressMeter, EmptyState) sit beside it in ui/
  navigation/    Routes and NavHost
feature/
  tracker/       Today screen: clock in/out, today and week totals
  history/       Day-grouped history, week and month summaries
  entry/         Add / edit entry editor
  schedule/      Weekday work-hours settings
  settings/      Week start, reminders, export (Milestone 2)
domain/
  model/         TimeEntry, WorkSchedule, DaySummary, PeriodSummary
  calc/          Pure functions: durations, day attribution, overlap merge, expected hours
  repository/    Repository interfaces
data/
  repository/    Room-backed repository implementations, entity <-> model mappers
```

Platform code (`androidMain`, `iosMain`) is limited to: database builder (file path), notifications (Milestone 2), share sheet for CSV export.

## Layers and data flow

Unidirectional data flow:

```
Composable screen  --events-->  ViewModel  --calls-->  Repository  -->  Room DAO
       ^                            |                       |
       '----- StateFlow<UiState> ---'<------ Flow<Model> ---'
```

- **UI**: stateless composables take a `UiState` and an `onEvent: (Event) -> Unit`. A thin `XxxRoute` composable gets the ViewModel and collects state with `collectAsStateWithLifecycle()`.
- **ViewModel**: one per screen. Combines repository flows into a single immutable `UiState` with `stateIn(viewModelScope, WhileSubscribed(5_000), initial)`. One-off effects (snackbar with Undo, navigate back) go through a `Channel` exposed as a `Flow`.
- **Domain**: plain Kotlin models and pure calculation functions in `domain/calc`. No framework imports. This is where the rules from the spec live (midnight crossing, overlap merge, schedule versions), so they can be unit tested directly.
- **Data**: repositories map Room entities to domain models. Writes are `suspend` functions. Reads are `Flow`s so every screen updates when data changes.

Use cases are not a separate layer by default. Add one only where logic spans several repositories, for example `ClockInUseCase` (checks no entry is running, then inserts).

## Time handling

- Every "now" comes from an injected `TimeProvider` (`Clock` + current `TimeZone`). No direct `Clock.System` calls outside `core/time`. Tests use a fake.
- Store instants (epoch milliseconds, UTC) plus the IANA zone id where the entry was recorded. Convert to local dates only for display and day grouping.
- Live timers: the Today ViewModel runs a ticker flow (every second while an entry is running, otherwise none) and recomputes totals from stored instants. Nothing counts in memory, so process death changes nothing.

## Errors and validation

- Validation lives in `domain/calc` (`validateEntry(...)` returns a list of typed problems). The editor shows them inline. Repositories reject invalid writes too.
- Database errors surface as a snackbar. No crash on a failed write.

## Testing

- `commonTest`: all of `domain/calc` (day attribution, overlaps, schedule versions, time zone cases), ViewModels with a fake repository and fake `TimeProvider`.
- Repository tests against an in-memory Room database on Android host tests (`./gradlew :shared:testAndroidHostTest`) and iOS simulator tests (`./gradlew :shared:iosSimulatorArm64Test`).
- UI: Compose previews for each screen state; screenshot or UI tests only for the Today screen in Milestone 1.

## Conventions

- Kotlin official code style. Immutable data classes for state. `sealed interface` for events and effects.
- Strings in Compose resources (`composeResources/values/strings.xml`), not hard-coded, so localisation is possible later.
- No business logic in composables.
