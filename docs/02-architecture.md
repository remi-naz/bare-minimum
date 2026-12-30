# Architecture

## Platform and build

- Kotlin Multiplatform with Compose Multiplatform UI, targeting Android (`androidApp`) and iOS (`iosApp`).
- Multi-module (decided 2026-12-09): core modules under `core/`, one module per feature under `feature/` (later), and `shared` as the umbrella module that hosts `App()` and builds the iOS `Shared` framework. The platform apps only host `App()` (`MainActivity` on Android, `MainViewController` on iOS).
- Module build scripts use convention plugins from the `build-logic` included build, so a new module is a few lines. See [Modules](#modules).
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
| State holders | `androidx.lifecycle` ViewModel (already in the template) and `lifecycle-viewmodel-savedstate` (`SavedStateHandle`, with the `savedStateFlow` helper from `core:common` for enums, dates and other `@Serializable` values) | Multiplatform ViewModel with `viewModelScope`; its inputs survive process death in a `SavedStateHandle` (ARCH-69). |
| Navigation | Navigation 3: `androidx.navigation3:navigation3-runtime`, JetBrains `navigation3-ui` (`NavDisplay`), `androidx.lifecycle:lifecycle-viewmodel-navigation3`, `kotlinx-serialization-core`, JetBrains `navigationevent-compose` (`NavigationBackHandler`) | Back stack owned by the app as plain state; `@Serializable` route keys; each feature contributes its own entries. Chosen 2026-12-09 in place of Navigation Compose. Screens that intercept system back (the schedule editor's unsaved-changes prompt) use `NavigationBackHandler`; Compose Multiplatform 1.13 no longer provides `androidx.compose.ui.backhandler.BackHandler`. |
| Adaptive navigation | Compose Material 3 adaptive navigation suite | `NavigationSuiteScaffold` picks a short bottom bar or a wide rail from the window size class. |
| Dependency injection | Koin | No code generation, works in common code. |
| Settings | DataStore Preferences (KMP) | Week start day, reminder options. |
| Tests | `kotlin-test`, `kotlinx-coroutines-test` | Already set up in `commonTest`. |

Not used on purpose: a network stack. Add one only when a real need appears.

## Modules

```
build-logic/convention   Convention plugins (Gradle included build) and the tasks behind verifyStandards
tools/konsist            Konsist tests of the architecture rules, JVM only, not part of the app
shared                   App(), MainViewController, iOS "Shared" framework, Navigation 3 shell; depends on every core and feature module
core/
  common                 DispatcherProvider; time/TimeProvider (the only place that reads Clock.System)
  model                  Plain data classes: TimeEntry, WorkDay, DayTiming, WorkSchedule, DaySummary, PeriodSummary, UserSettings
  domain                 Pure business rules in calc/ (tested in commonTest), repository interfaces and their errors, use cases
  data                   Repository implementations over Room and DataStore, with entity mappers
  database               Room database, entities, DAOs, platform databaseBuilder()
  datastore              Preferences DataStore, SettingsDataSource, platform createPreferencesDataStore()
  designsystem           BareMinimumTheme (colours, shapes, spacing), shared components and preview helpers (see docs/design/README.md)
feature/
  timer/api, timer/impl            Timer tab (spec: Today)
  timesheet/api, timesheet/impl    Timesheet tab (spec: History)
  calendar/api, calendar/impl      Calendar tab (days off; scope still open)
  settings/api, settings/impl      Settings tab (work schedule, week start, later reminders and export)
  entry/api, entry/impl            Entry editor (add, edit, delete) opened on top of any tab, and its Undo snackbar
```

Dependencies point one way: `shared` → `feature:*` → `core:domain` → `core:model`, `core:common`. `core:data` implements the `core:domain` repository interfaces on top of `core:database` and `core:datastore`; only `core:data` and `shared` (for Koin) depend on those two, never feature UI. Feature impl modules never depend on each other; a feature that needs to open another depends only on that feature's api module (its route keys). The app shell connects them through navigation.

Every module's code lives in `src/commonMain/kotlin/dev/ridill/bareminimum/<path>/`, where `<path>` is the module path, for example `core/database`. Platform code (`androidMain`, `iosMain`) is limited to: database builder (file path), DataStore file path, notifications (Milestone 2), share sheet for CSV export.

### Convention plugins

| Plugin id | Applies | Adds |
|---|---|---|
| `bareminimum.kmp.library` | Kotlin Multiplatform, Android KMP library | Android, `iosArm64`, `iosSimulatorArm64`; namespace from the module path; compile/min SDK from the catalog; JVM 11; explicit API mode; Android host tests; coroutines; `kotlin-test` and `kotlinx-coroutines-test` in `commonTest` |
| `bareminimum.kmp.compose` | `bareminimum.kmp.library`, Compose Multiplatform, Compose compiler | Compose runtime, foundation, Material 3, UI, resources, previews; Android resources on |
| `bareminimum.room` | `bareminimum.kmp.library`, KSP, Room | Room runtime (`api`), bundled SQLite driver, Room compiler for every target, schemas exported to `schemas/` |
| `bareminimum.koin` | `bareminimum.kmp.library` | Koin core through the BOM, `koin-test` in `commonTest` |
| `bareminimum.feature.api` | `bareminimum.kmp.library`, Kotlin serialization | `navigation3-runtime` and `kotlinx-serialization-core` as `api` |
| `bareminimum.feature.impl` | `bareminimum.kmp.compose`, `bareminimum.koin`, `org.jetbrains.kotlin.plugin.serialization` | The sibling `:api` module (`api`), `core:designsystem`, `core:domain`, `navigation3-runtime`, lifecycle ViewModel and runtime Compose, `lifecycle-viewmodel-savedstate`, `kotlinx-serialization-core`, `koin-compose-viewmodel` (`koinViewModel()`); Compose resources in `<namespace>.generated.resources` (every impl module is named `impl`) |
| `bareminimum.konsist` | Kotlin JVM | Konsist and `kotlin-test` for `:tools:konsist`, with every module's Kotlin files as inputs of its `test` task |
| `bareminimum.standards` | `base`, on the root project only | `verifyStandards` and its checks; see [06-testing.md](06-testing.md#standards-checks) |

The two feature plugins also add `checkFeatureDependencies` to their module.

A new module needs a `build.gradle.kts` with one plugin alias (`alias(libs.plugins.bareminimum.kmp.library)`) and an `include(":core:xyz")` line in `settings.gradle.kts`. Module dependencies use type-safe accessors (`projects.core.model`).

### Dependency injection (Koin)

- Each module that provides something has a Koin module in its `di` package: `commonModule` (`DispatcherProvider`, `TimeProvider`), `databaseModule` (the one `BareMinimumDatabase` and its DAOs), `dataStoreModule` (`SettingsDataSource`), `dataModule` (repositories bound to their `core:domain` interfaces), `domainModule` (use cases) and one module per feature impl with its ViewModels (`timerModule`: `viewModelOf(::TodayViewModel)`; `entryModule` also has the `EntryDeletions` single). Platform parts are `expect`/`actual` modules named `xxxPlatformModule`: `databasePlatformModule` (database builder) and `dataStorePlatformModule` (the one preferences `DataStore`).
- `shared` (`dev.ridill.bareminimum.di`) includes the common ones in `sharedModule` and the platform ones in `platformModule` (`expect`/`actual`). `initKoin()` starts Koin once with `modules(sharedModule, platformModule)`, then runs `InitializeAppDataUseCase` in the background (default schedule, purge of soft-deleted entries). It is called from `BareMinimumApplication` on Android (with `androidContext` and `androidLogger`), and on iOS from the `configure` block of `ComposeUIViewController` in `MainViewController`.
- A new core or feature module applies `bareminimum.koin`, declares its Koin module and is included in `sharedModule` (or its platform part in `platformModule`).
- Use the `xOf` DSL wherever possible (`singleOf(::Impl) bind Interface::class`, `factoryOf`, `viewModelOf(::XxxViewModel)`), not `single { }` lambdas. When a definition needs a call with arguments, reference a small provider function, as `databaseModule` does with `singleOf(::provideDatabase)`. The `KoinModulesVerifyTest` host test checks constructor parameters, but cannot see `get()` calls inside a lambda.

### Navigation (Navigation 3)

Built 2026-12-10. Code in `shared` (`dev.ridill.bareminimum.navigation` and `.ui`):

- `TopLevelDestination`: the four tabs in order (route, label, icon). `Timer` is the start tab.
- `NavigationState` (from `rememberNavigationState()`): one `NavBackStack` per tab plus the selected tab, saved across configuration changes and process death. The visible entries are the start tab's stack, then the selected tab's stack ("exit through home"). Each stack has its own saveable-state and ViewModel-store decorators, so a hidden tab keeps its state and a ViewModel is scoped to its entry.
- `Navigator`: `navigate(route)` selects a tab, or pushes onto the selected tab's stack; `goBack()` pops the selected stack, then returns to the start tab. At the root of the start tab the system handles back (the app closes on Android).
- `navSavedStateConfiguration`: a `SerializersModule` with every `NavKey`. iOS has no reflection, so each feature api module exposes `PolymorphicModuleBuilder<NavKey>.xxxNavKeys()` and the shell calls it.
- `BareMinimumApp`: `NavigationSuiteScaffold` (M3 Expressive `NavigationSuiteItem`s) around a `NavDisplay` built from each feature's `xxxEntries()`. The bar or rail shows only on the four tab roots: `NavigationState.showsNavigation(isDialog)` is true when the last entry of the selected tab's stack that is not shown as a dialog is the tab's root, and the shell animates the bar with `NavigationSuiteScaffoldState.show()` / `hide()`. A pushed screen (schedule editor, entry editor on phones) is therefore full screen; the entry editor as a dialog on wide windows keeps the rail under it.

Adding a feature: create `feature/<name>/api` and `feature/<name>/impl` with the two convention plugins, include both in `settings.gradle.kts`, add the dependencies to `shared`, call `<name>NavKeys()` in `navSavedStateConfiguration` and `<name>Entries()` in `BareMinimumApp`. `NavigatorTest` covers tab switching, back and when the bar shows.

### Data layer

Built 2026-12-10. Interfaces in `core:domain` (`repository`), implementations in `core:data` (`OfflineTimeEntryRepository`, `OfflineWorkScheduleRepository`, `OfflineSettingsRepository`). See [03-data-model.md](03-data-model.md#repositories). The one-running-entry rule is enforced in DAO transactions. Repository tests run against an in-memory Room database in `core:data` `iosTest`.

### Inside a feature

```
feature/timer/           Clock in/out, today and week totals (spec "Today")
feature/timesheet/       Day-grouped history, week and month summaries (spec "History")
feature/calendar/        Month view (scope open, see docs/design/README.md)
feature/settings/        Settings tab and work schedule editor (spec "Schedule"), week start; reminders and export (Milestone 2)
feature/entry/           Add / edit / delete entry editor
```

The api module holds only route keys. The impl module holds its screen composables, `XxxRoute`, ViewModel, state, intents and events, its Koin module (`di/`) and its navigation entries.

Timer, in `feature/timer/impl/.../today/`: `TodayState` (with `TodayIntent`, `TodayEvent` and the enums), `TodayViewModel` (ticker, note field and saved values as the tech spec [today.kmp.tech.md](specs/timer/today.kmp.tech.md) describes), `TodayScreen` and `TodayRoute`. `timerEntries(onOpenEntry, onAddEntry)` takes the callbacks that open the entry editor; the shell pushes `EntryEditorRoute(entryId)` or `EntryEditorRoute()`. Shared pieces live in `core:designsystem` `component/`: `DurationText` (plus `formatDuration` and `speakDuration`), `ProgressMeter` and `EntryRow`; the design system's strings are in its own `Res` (`dev.ridill.bareminimum.core.designsystem.generated.resources`).

Settings (built 2026-12-10), in `feature/settings/impl/`: `home/` (`SettingsUiState`, `SettingsViewModel`, `SettingsScreen` with `SettingsHomeRoute`) for the tab's start screen, and `schedule/` (`ScheduleState`, `ScheduleViewModel`, `ScheduleEditorRoute` with `ScheduleScreenContent` in `ScheduleScreen.kt`, and the break dialog's rules in `BreakRules.kt`) for the schedule editor, which is the reference for new ViewModels and screens (ARCH-103); `ui/DayNames.kt` has weekday names (full, three-letter and two-letter), month names and the `09:00` time format. The api module has `SettingsRoute` and `ScheduleRoute`. `settingsEntries(onOpenSchedule, onBack)` takes the navigation callbacks; the shell passes `navigator.navigate(ScheduleRoute)` and `navigator::goBack`. `settingsModule` declares both ViewModels with `viewModelOf`. The ViewModel tests use fakes in the module's `commonTest` (a copy of the Timer tests' fakes; a shared test module can replace them later).

Entry editor (built 2026-12-10), in `feature/entry/`. The api module has `EntryEditorRoute(entryId: Long? = null, date: String? = null)` (edit an entry, or add one on an ISO date, today when null) and `entryNavKeys()`. The impl module has:
- `editor/`: `EntryEditorUiState` (with `EntryEditorEvent`, `EntryEditorEffect`), `EntryEditorViewModel`, `EntryEditorScreen` (stateless, with previews for loading, add, edit, dark, running, problems, not found and discard) and `EntryEditorDestination` (the thin route composable; the name avoids a clash with the route key). The ViewModel gets its route through Koin's `parametersOf` (`koinViewModel { parametersOf(route) }`), so `viewModelOf(::EntryEditorViewModel)` still works; `KoinModulesVerifyTest` lists `EntryEditorRoute` as an extra type.
- `undo/`: `EntryDeletions` (a Koin single the editor reports deleted ids to), `EntryUndoViewModel` (restores on Undo) and the public `DeletedEntryUndo(snackbarController)` composable. The editor closes right after deleting, so the shell shows the Undo snackbar on whatever screen is underneath: `BareMinimumApp` has an app-wide `AppSnackbarHost` at the bottom of the content and calls `DeletedEntryUndo` once.
- `ui/DateFormats.kt`: `09:00` times and "Wed, Dec 9, 2026" dates from string resources.
- `navigation/EntryEditorEntry.kt`: `entryEditorEntries(showAsDialog, onClose)`. On wide windows (`WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND` and up, read in the shell with `currentWindowAdaptiveInfo()`) the entry carries `DialogSceneStrategy.dialog(...)` metadata and the shell's `NavDisplay` takes `sceneStrategies = listOf(DialogSceneStrategy(), SinglePaneSceneStrategy())`, so the editor floats over the tab it opened from. A tap outside the dialog does not close it, so unsaved edits are only dropped through Cancel or back.
- The impl module adds `navigation3-ui` (for `DialogSceneStrategy`) and `navigationevent-compose` (system back asks to discard) to the convention plugin's dependencies.

## Layers and data flow

Unidirectional data flow:

```
Composable screen  --intents-> ViewModel  --calls-->  Repository  -->  Room DAO
       ^                            |                       |
       '----- StateFlow<XxxState> --'<------ Flow<Model> ---'
```

- **UI**: three levels (UI-27). The navigation entry gets the ViewModel with `koinViewModel()` and passes it to the `XxxRoute` composable. `XxxRoute` collects `state` with `collectAsStateWithLifecycle()`, handles events and passes navigation up through callbacks. It calls the private `XxxScreenContent` directly, which takes `state: XxxState` and `onIntent: (XxxIntent) -> Unit` (ARCH-102, ARCH-106, UI-26). The content holds `AppScaffold`, and the route creates the screen's `SnackbarController` (UI-26, UI-29). Today follows this fully; the Schedule screen follows it except that it still uses `Scaffold` ([BACK-30](../BACKLOG.md#back-30)). The other screens still have a stateless `XxxScreen` in between ([BACK-20](../BACKLOG.md#back-20)), and still use `XxxUiState`, `uiState` and `onEvent` until the rename ([BACK-10](../BACKLOG.md#back-10), [BACK-16](../BACKLOG.md#back-16)).
- **ViewModel**: one per screen. Combines repository flows into a single immutable `XxxState`, exposed as `state`, with `toStateFlow(viewModelScope, initial)` (`core:common` `flow/FlowSharing.kt`, which defaults to `WhileSubscribed(5_000)`). Intermediate flows inside a ViewModel stay plain cold `Flow`s, transformed with `mapLatest` rather than `map` (except event streams such as the Undo messages, where a slow collector must not drop values). Only a flow that several others read and that must not run twice, such as the running entry and the clock ticker in Today and Timesheet (Today's ticker stops the moment its last collector leaves: `WhileSubscribed(stopTimeoutMillis = 0, replayExpirationMillis = 0)`, an approved ARCH-61 exception), is shared with `toSharedFlow(viewModelScope)` (`shareIn` with replay 1, same default). To combine more than five flows, `combineTuple` (`core:common` `flow/CombineTuple.kt`) returns a typed `Tuple6` to `Tuple8`, so no `Array<*>` reaches the caller. ViewModels expose no `SharedFlow`s and never call `stateIn` or `shareIn` with `SharingStarted` directly. One-off events (snackbar with Undo, navigate back) go through a `Channel` exposed as a `Flow` (ARCH-104); every ViewModel except Schedule's and Today's still calls them effects ([BACK-11](../BACKLOG.md#back-11)). Every ViewModel takes a `SavedStateHandle` and reads and writes the primitive values its state is built from (selections, drafts, dialog flags, ids), user input above all, in it, so they survive process death; complex state is built from those primitives; repository data is reloaded, not saved (ARCH-69). The ViewModel also works out every derived value, such as whether Save is enabled; `XxxState` only carries the results, in flat fields (ARCH-107, ARCH-108). Some ViewModels, state classes and composables do not follow this yet ([BACK-02](../BACKLOG.md#back-02), [BACK-13](../BACKLOG.md#back-13) to [BACK-15](../BACKLOG.md#back-15)).
- **Domain**: plain Kotlin models (`core:model`) and pure calculation functions in `core:domain` (`calc` package). No framework imports. This is where the rules from the spec live (midnight crossing, overlap merge, schedule versions), so they can be unit tested directly.
- **Data**: repositories map Room entities to domain models. Writes are `suspend` functions. Reads are `Flow`s, transformed with `mapLatest` (ARCH-29), so every screen updates when data changes. Implementations are `internal` to `core:data` and bound to their interfaces in `dataModule`.

Use cases are not a separate layer by default. Add one only where logic spans several repositories, for example `ClockInUseCase` (checks no entry is running, then inserts).

## Time handling

- Every "now" comes from an injected `TimeProvider` (`Clock` + current `TimeZone`, in `core:common`). No direct `Clock.System` calls outside `core:common`. Tests use a fake.
- Store instants (epoch milliseconds, UTC) plus the IANA zone id where the entry was recorded. Convert to local dates only for display and day grouping.
- Live timers: `TimeProvider.ticker(period)` (`core:common`) emits "now" at once and then on each whole period of the clock. The Today ViewModel ticks every second while an entry is running and every minute otherwise (so the day and week roll over at midnight), and recomputes totals from stored instants on each tick. Nothing counts in memory, so process death changes nothing.

## Errors and validation

- Validation lives in `core:domain` (`calc` package) (`validateEntry(...)` returns a list of typed problems). The editor shows them inline. Repositories reject invalid writes too.
- Database errors surface as a snackbar. No crash on a failed write.

## Testing

Templates and commands are in [06-testing.md](06-testing.md).

- `commonTest` in each module: all of `core:domain` calc (day attribution, overlaps, schedule versions, time zone cases); ViewModels in their feature module with a fake repository and fake `TimeProvider`.
- Repository tests against an in-memory Room database in iOS simulator tests (`core/data/src/iosTest`). Android host tests would need Robolectric for a `Context`, so they are not set up.
- `core:datastore` tests `SettingsDataSource` against a temporary preferences file in `commonTest`.
- All Android host tests: `./gradlew testAndroidHostTest`. All iOS simulator tests: `./gradlew iosSimulatorArm64Test` (needs Xcode installed; compiling for iOS does not).
- UI: Compose previews for each screen state; screenshot or UI tests only for the Today screen in Milestone 1.

## Conventions

- Kotlin official code style. Immutable data classes for state. `sealed interface` for intents and events.
- Strings in Compose resources (`composeResources/values/strings.xml`), not hard-coded, so localisation is possible later.
- No business logic in composables.
