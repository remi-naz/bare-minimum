# BareMinimum

Personal work-hours tracker for Android and iOS, built with Compose Multiplatform. It answers one question quickly: "Have I worked the hours I'm supposed to today and this week?" Users set expected hours per weekday, clock in and out with one tap, see worked vs expected time for today and the week, edit or add entries, and browse a day-by-day history. Local storage only, single user, one device, no backend.

The docs are the source of truth. Read the relevant one before writing code, and update it in the same branch when the code changes what it says:
- `docs/01-product-spec.md`: features, rules, edge cases, milestones, open questions
- `docs/02-architecture.md`: modules, convention plugins, layers, libraries, testing
- `docs/03-data-model.md`: models, Room tables, calculations
- `docs/04-screens.md`: screens, navigation, UI states
- `docs/05-release.md`: versioning, tags, Android upload keystore and release signing, the privacy policy page
- `docs/privacy/index.html`: the public privacy policy, published to GitHub Pages by `.github/workflows/static.yml`. Update it when the app starts collecting, sending or asking for anything new.
- `docs/design/README.md`: visual design (prototype in `docs/design/prototype/`, tokens, the Compose theme in `core:designsystem`, open conflicts with the spec). The spec wins where they differ until a conflict is resolved.

## Scope

- Milestone 1 (core loop): F1 work schedule, F2 clock in/out, F3 today and week totals, F4 edit/add/delete entries, F5 day-grouped history.
- Milestone 2: F6 CSV export, F7 reminders, month summary, home screen widget (Android first), Settings screen.
- Not in v1: accounts, sync, multiple devices, projects, clients, tags, billing, teams, desktop or web. Do not add them, and do not block them in the architecture either.
- Navigation follows the design's 4 tabs (Timer, Timesheet, Calendar, Settings), decided 2026-12-10. The other design-only features (pause/resume breaks, typed days off, Excel export, flat targets) are open conflicts. Do not build them until the person decides; see "Gaps and conflicts" in `docs/design/README.md`.

## Stack

- Kotlin Multiplatform libraries only. Confirmed: Room (KMP, bundled SQLite, KSP) for storage, Compose Multiplatform for UI, Koin for DI.
- Also: `kotlin.time` (`Instant`, `Clock`) with `kotlinx-datetime`, `kotlinx-coroutines`, `androidx.lifecycle` ViewModel, Navigation 3 (`androidx.navigation3` runtime, JetBrains `navigation3-ui`, `lifecycle-viewmodel-navigation3`, `@Serializable` route keys, `navigationevent-compose` `NavigationBackHandler` for system back), Material 3 adaptive navigation suite, DataStore Preferences, `kotlin-test` and `kotlinx-coroutines-test`.
- No network stack unless a real need appears.
- Versions only in `gradle/libs.versions.toml`; pick the latest stable release compatible with the current Kotlin version.

## Architecture

- Multi-module. Every module applies a convention plugin from `build-logic` (`bareminimum.kmp.library`, `bareminimum.kmp.compose`, `bareminimum.room`, `bareminimum.koin`); do not copy target or Android settings into module scripts. New modules are added to `settings.gradle.kts` and depended on through `projects.*` accessors.
- Modules (code in `src/commonMain/kotlin/dev/ridill/bareminimum/<module path>/`):
  - `shared`: `App()`, iOS `MainViewController`, the iOS `Shared` framework, `initKoin()` with `sharedModule` and `platformModule`, and the Navigation 3 shell (`navigation/`: `TopLevelDestination`, `NavigationState`, `Navigator`, `navSavedStateConfiguration`; `ui/BareMinimumApp`).
  - `core:common` (dispatchers, `time/TimeProvider`, `flow/` sharing helpers), `core:model` (data classes), `core:domain` (`calc/` pure rules, `repository/` interfaces, `usecase/`), `core:data` (repository implementations and mappers), `core:database` (Room entities and DAOs), `core:datastore` (Preferences, `SettingsDataSource`), `core:designsystem` (theme and shared components).
  - `feature:<name>:api` and `feature:<name>:impl` for `timer` (the Today screen), `settings` (the Settings tab and the schedule editor), `entry` (the entry editor and its Undo snackbar), `timesheet` (the history screen) and `calendar` (a placeholder screen so far). The api module (`bareminimum.feature.api`) holds only `@Serializable` `NavKey` routes and an `xxxNavKeys()` serializer registration; the impl module (`bareminimum.feature.impl`) holds screens, ViewModels, its Koin module (`xxxModule` in `di`, included in `sharedModule`) and `EntryProviderScope<NavKey>.xxxEntries()`. Features never depend on each other's impl or on `core:database`/`core:datastore` directly.
  - Repository implementations (Room and DataStore backed, with mappers) live in `core:data` behind the `core:domain` interfaces. Only `core:data` and `shared` depend on `core:database` and `core:datastore`.
- Platform code (`androidMain`, `iosMain`) only for the database builder, the DataStore path, notifications and the share sheet.
- Koin: each module declares its Koin module in a `di` package. Common definitions are included in `sharedModule`, platform ones (`expect`/`actual`, named `xxxPlatformModule`) in `platformModule`, both in `shared` (`dev.ridill.bareminimum.di`). `initKoin()` starts Koin once with `modules(sharedModule, platformModule)` (Android `BareMinimumApplication`, iOS the `configure` block of `MainViewController`). Always use the `xOf` DSL (`singleOf(::Impl) bind Interface::class`, `factoryOf`, `viewModelOf`), not `single { }` lambdas; when a definition needs a call with arguments, reference a small provider function (`singleOf(::provideDatabase)`). `KoinModulesVerifyTest` checks constructor parameters (not provider functions).
- Unidirectional data flow:
  - Stateless screen composables take `UiState` and `onEvent: (Event) -> Unit`. A thin `XxxRoute` gets the ViewModel and collects with `collectAsStateWithLifecycle()`.
  - One ViewModel per screen, exposing one immutable `StateFlow<UiState>` built with `toStateFlow(viewModelScope, initial)` from `core:common` (`flow/FlowSharing.kt`, default `WhileSubscribed(5_000)`). Intermediate flows stay plain `Flow`s (mapped with `mapLatest`); only one that several others read and that must not run twice, like the clock ticker, is shared with `toSharedFlow(viewModelScope)`. No direct `stateIn`/`shareIn` with `SharingStarted` in ViewModels. One-off effects (snackbar with Undo, navigate back) go through a `Channel` exposed as a `Flow`.
  - Repositories expose reads as `Flow` and writes as `suspend` functions. They map entities to domain models and reject invalid writes.
  - Use cases only where logic spans several repositories (for example `ClockInUseCase`).
- No business logic in composables. Immutable data classes for state, `sealed interface` for events and effects.
- Strings go in `composeResources/values/strings.xml`, never hard-coded.

## Time and domain rules

- Get "now" only from the injected `TimeProvider`. No `Clock.System` outside `core:common`.
- Store instants as UTC epoch milliseconds plus the IANA zone id where the entry started. Convert to local dates only for display and day grouping.
- An entry belongs to the local date it started on, in its own zone (`local_date`). An entry crossing midnight counts whole on its start day and shows "+1 day" on its end.
- Entry duration is `(end ?: now) - start`, never negative. Worked per day merges overlapping intervals so overlap counts once.
- Expected per day comes from the schedule version with the latest `effective_from` on or before that date: `(end - start) - break` on a working day, 0 on a day off.
- Schedules are versioned: a save takes effect from the first day of the current week (`scheduleEditEffectiveFrom(today, weekStart)`). It updates the version with that date if one exists, otherwise inserts one, and deletes versions that start after it. Versions from earlier weeks are never changed.
- Default schedule on first launch: Monday to Friday, 09:00 to 17:00, 30 min break; weekend off; week starts Monday.
- Only one running entry at a time. Enforce it in the repository inside a transaction (plus a partial unique index if supported).
- Live timers come from `TimeProvider.ticker(period)` and recompute from stored instants. Nothing counts in memory.
- Validation lives in `core:domain` `calc` (`validateEntry`), returning typed problems: `EndBeforeStart`, `TooLong` (over 24 h), `StartsInFuture`, `NoteTooLong` (over 140 characters), and `Overlaps(entryId)` as a warning that still allows saving.
- Deletes are soft (`deleted_at_epoch_ms`) with an Undo snackbar, then purged on next launch. Entries added or changed by hand are marked (`source = MANUAL` or `edited_at`).
- An entry running longer than 16 hours triggers a prompt to fix or keep it. Clock out always needs a tap.
- All business rules are pure functions in `core:domain` `calc`, taking `now: Instant` as a parameter, and are unit tested in `commonTest`.

## UI

- Material 3 Expressive, light and dark themes following the system setting. Wrap screens in `BareMinimumTheme`.
- Use theme roles (`MaterialTheme.colorScheme`, `MaterialTheme.shapes`, `MaterialTheme.extendedColors`), never raw colours or radii in feature code. Do not redesign the visual design; the prototype is being revised in Claude Design.
- Navigation: 4 tabs, Timer (start), Timesheet, Calendar, Settings, each with its own back stack; back leaves a tab's stack, then returns to Timer, then exits. `NavigationSuiteScaffold` shows a short bottom bar on phones and a rail on wide windows. The entry editor (`EntryEditorRoute`) is pushed on top of the selected tab's stack. A new route is a `NavKey` in the feature's api module, registered in its `xxxNavKeys()`.
- Layouts adapt to phone and tablet widths with window size classes. The entry editor is full screen on phones and a dialog on wide screens (`DialogSceneStrategy` metadata, from the medium width class up).
- Accessibility: touch targets at least 48 dp, durations have spoken descriptions ("5 hours 48 minutes"), the live timer announces only on clock in and out, and colour is never the only signal.
- Every screen has Compose previews for its states, including loading and empty states.

## Testing

- `commonTest`: all of `core:domain` calc (day attribution, overlaps, schedule versions, time zone cases), and ViewModels with fake repositories and a fake `TimeProvider`.
- Repository tests against an in-memory Room database in iOS simulator tests (`core/data/src/iosTest`).

## Workflow

- Work on a feature branch, not on `main`.
- Update the docs listed above in the same branch as the code they describe.
- Releases are tagged on `main` with the bare version name (`1.0.0-alpha01`); never commit keystores or signing passwords. See `docs/05-release.md`.
- Commit messages are plain: no `Co-Authored-By`, `Claude-Session` or other attribution lines.

## Commands

- Android build: `./gradlew :androidApp:assembleDebug`
- Android release bundle (signed when the `release.*` values are in `local.properties`): `./gradlew :androidApp:bundleRelease`
- iOS shared compile: `./gradlew :shared:compileKotlinIosSimulatorArm64`
- iOS compile for every module: `./gradlew compileKotlinIosSimulatorArm64`
- Tests, all modules: `./gradlew testAndroidHostTest` and `./gradlew iosSimulatorArm64Test` (iOS linking and simulator tests need Xcode)
