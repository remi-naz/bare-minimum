# BareMinimum architecture standard

This document describes how BareMinimum is built today and sets the rules that every change must follow. Read [CLAUDE.md](CLAUDE.md) first. Rules for the act of changing code (branches, commits, naming, tests, verification) are in [DEVELOPMENT_STANDARDS.md](DEVELOPMENT_STANDARDS.md), and the rules for Compose UI in [UI_STANDARDS.md](UI_STANDARDS.md). The detailed descriptions of each feature and screen are in [docs/](docs/README.md); this document holds the rules.

## How to read the rules

- Each rule starts on its own line with a bold ID, for example **ARCH-21**. An ID is the document's prefix, a hyphen and a number padded to at least two digits (`AGENT-03`, `ARCH-05`, `DEV-12`, `ARCH-100`).
- "Must" and "never" are hard rules. "Prefer" means follow it unless there is a clear reason, and state the reason in the change. A rule written as a plain instruction or fact ("Branch names are ...") is a hard rule too.
- IDs are grouped in blocks by section (`ARCH-0x` stack and build, `ARCH-1x` modules, and so on), so a new rule goes in its section with the next free number of that block.
- IDs are never renumbered or reused. A rule that no longer applies is marked *(retired)* and kept, with one line saying when and what replaced it; its old wording is in git history.
- Rules cite each other by ID where they overlap. `AGENT-` IDs are in [CLAUDE.md](CLAUDE.md), `DEV-` IDs in [DEVELOPMENT_STANDARDS.md](DEVELOPMENT_STANDARDS.md) and `UI-` IDs in [UI_STANDARDS.md](UI_STANDARDS.md).

| Block | Section |
|---|---|
| `ARCH-0x` | Stack and build |
| `ARCH-1x` | Modules and package layout |
| `ARCH-2x` | Data layer |
| `ARCH-3x` | Dependency injection |
| `ARCH-4x` | Navigation |
| `ARCH-5x` | Domain layer and time |
| `ARCH-6x` | Presentation layer |
| `ARCH-7x` | UI foundation (moved to [UI_STANDARDS.md](UI_STANDARDS.md)) |
| `ARCH-8x` | Database and settings storage |
| `ARCH-9x` | Platform code, background work, notifications, backup and security |
| `ARCH-10x` | Shared services and helpers (except ARCH-102 to ARCH-109, presentation layer rules that sit under "Presentation layer" because the `ARCH-6x` block was full) |

## Stack and build

BareMinimum is a personal work-hours tracker for Android and iOS. All UI and logic are shared Kotlin Multiplatform code with Compose Multiplatform UI. It is local only: one user, one device, no backend.

| Concern | Library or tool | Version (from `gradle/libs.versions.toml`) |
|---|---|---|
| Language | Kotlin Multiplatform | Kotlin 2.5.0 |
| UI | Compose Multiplatform, Material 3 Expressive (`MaterialExpressiveTheme`) | CMP 1.13.0, Material 3 1.13.0 |
| Adaptive navigation | `material3-adaptive-navigation-suite` (`NavigationSuiteScaffold`) | 1.13.0 |
| Navigation | Navigation 3: `androidx.navigation3:navigation3-runtime`, JetBrains `navigation3-ui`, `lifecycle-viewmodel-navigation3`, JetBrains `navigationevent-compose` | 1.2.2, 1.2.0, lifecycle 2.11.1, 1.1.0 |
| Route keys | `kotlinx-serialization-core` | 1.13.0 |
| State holders | `androidx.lifecycle` ViewModel, `lifecycle-runtime-compose` | 2.11.1 |
| Dependency injection | Koin (BOM): `koin-core`, `koin-compose-viewmodel`, `koin-android`, `koin-test` | BOM 4.2.2 |
| Database | Room KMP with the bundled SQLite driver (`sqlite-bundled`), Room compiler through KSP | Room 2.8.5, SQLite 2.7.1, KSP 2.3.15 |
| Settings | DataStore Preferences (`datastore-preferences-core`) | 1.3.0 |
| Dates and times | `kotlin.time` (`Instant`, `Clock`, `Duration`), `kotlinx-datetime` | 0.9.0 |
| Async | `kotlinx-coroutines` | 1.11.0 |
| Tests | `kotlin-test`, `kotlinx-coroutines-test`, `koin-test` (`verify`) | as above |
| Build | Gradle wrapper, Android Gradle Plugin, `build-logic` convention plugins | Gradle 9.9.3, AGP 9.5.3 |
| Android SDK | compile SDK 37 (minor 1), target SDK 37, min SDK 24 | |
| JVM | Gradle daemon toolchain Azul JDK 21; `build-logic` compiles for JVM 17; app and modules for JVM 11 | |
| iOS | targets `iosArm64` and `iosSimulatorArm64`; Xcode project in `iosApp/`, deployment target 18.2; static framework `Shared` | |

Not used on purpose: networking, background work, analytics, crash reporting, logging libraries, image loading, auth. The app requests no Android permissions (the manifest has none, not even `INTERNET`).

Build variants: Android has only the default `debug` and `release` build types, no product flavors. Both use the application id `dev.ridill.bareminimum`. `release` runs R8 (`isMinifyEnabled = true`) and resource shrinking, and is signed only when the four `release.*` values are present (see [docs/05-release.md](docs/05-release.md)). iOS has one Xcode target whose version lives in `iosApp/Configuration/Config.xcconfig`.

Compiler flags: every KMP module gets `-Xexpect-actual-classes` (Room's generated database constructor is an `expect object`). Gradle runs with the configuration cache and build cache on (`gradle.properties`).

**ARCH-01** Libraries must be Kotlin Multiplatform libraries that work in `commonMain`. Never add an Android-only or iOS-only library to shared code. Adding any library needs the developer's approval first (AGENT-12).

**ARCH-02** Versions must live only in `gradle/libs.versions.toml`, referenced through the `libs` catalog (`libs.library("...")` inside `build-logic`). Never write a version in a build script. When adding or updating a library, pick the latest stable release compatible with the current Kotlin version.

**ARCH-03** Every module must apply a convention plugin from `build-logic` (`bareminimum.kmp.library`, `bareminimum.kmp.compose`, `bareminimum.room`, `bareminimum.koin`, `bareminimum.feature.api`, `bareminimum.feature.impl`). Never copy targets, SDK levels, JVM targets, namespaces or test dependencies into a module script; change the convention plugin instead.

**ARCH-04** There is no network stack. Never add one (HTTP client, `INTERNET` permission, analytics, remote config) unless the developer asks for it; it also changes the privacy policy (DEV-51).

**ARCH-05** The project stays on two platforms, Android and iOS. Never add desktop, web or other targets unless asked.

**ARCH-06** The `shared` module's name and its `Shared` framework base name must not change: the Xcode build phase runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode` and Swift imports `Shared` (`MainViewControllerKt.MainViewController()` in `iosApp/iosApp/ContentView.swift`).

**ARCH-07** Do not add product flavors, build types or a second application id without the developer's approval; signing and release steps in [docs/05-release.md](docs/05-release.md) assume the current two build types.

## Modules and package layout

```
BareMinimum/
├── androidApp/                Android app: BareMinimumApplication (starts Koin), MainActivity (hosts App()), launcher icons, manifest
├── iosApp/                    Xcode project: iOSApp.swift, ContentView.swift (hosts MainViewController), Config.xcconfig, app icon
├── build-logic/convention/    Gradle convention plugins (included build)
├── shared/                    App(), MainViewController (iOS), "Shared" framework, Koin start, Navigation 3 shell
├── core/
│   ├── common/                DispatcherProvider, time/ (TimeProvider, ticker), flow/ (toStateFlow, toSharedFlow, combineTuple), savedstate/ (savedStateFlow), result/ (Result, RootError), di/
│   ├── model/                 Plain domain data classes: TimeEntry, EntrySource, WorkDay, DayTiming, WorkSchedule, DaySummary, PeriodSummary, UserSettings
│   ├── domain/                calc/ (pure rules), repository/ (interfaces and their errors), usecase/, di/
│   ├── data/                  repository/ (Offline* implementations), mapper/ (entity <-> model), di/
│   ├── database/              Room: BareMinimumDatabase, entity/, dao/, platform databaseBuilder(), di/, schemas/ (exported JSON)
│   ├── datastore/             PreferencesDataStore (file name, factory), SettingsDataSource, platform createPreferencesDataStore(), di/
│   └── designsystem/          theme/ (BareMinimumTheme, colours, shapes, extended colours, spacing), component/ (DurationText, ProgressMeter, EntryRow, DayBar, SnackbarController, AppSnackbarHost, AppTimePicker, CollectFlowEffect, animation/ with AnimatedClockDuration, AnimatedCounter and VerticalNumberSpinnerContent), preview/ (LoremIpsum, BooleanPreviewParameterProvider)
├── feature/
│   ├── timer/{api,impl}       Timer tab: the Today screen (clock in/out, today and week totals)
│   ├── timesheet/{api,impl}   Timesheet tab: week or month summary with day bars, day-grouped history, swipe to delete
│   ├── calendar/{api,impl}    Calendar tab: placeholder screen only
│   ├── settings/{api,impl}    Settings tab (home) and the work schedule editor
│   └── entry/{api,impl}       Entry editor (add, edit, delete) pushed on any tab, and the app-wide Undo snackbar
├── docs/                      Product spec, one spec per screen (`specs/`), architecture notes, data model, screens, release, design reference, privacy policy page
└── .github/workflows/         static.yml: deploys docs/privacy to GitHub Pages
```

Inside a feature impl module (`feature/<name>/impl/src/commonMain/kotlin/dev/ridill/bareminimum/feature/<name>/impl/`):

```
di/XxxModule.kt                 val xxxModule = module { viewModelOf(::XxxViewModel) }
navigation/XxxEntry.kt          fun EntryProviderScope<NavKey>.xxxEntries(callbacks...)
<screen>/XxxState.kt            XxxState, XxxIntent, XxxEvent, list row models (XxxUi)
<screen>/XxxViewModel.kt        internal class XxxViewModel
<screen>/XxxScreen.kt           XxxRoute (takes the ViewModel), XxxScreenContent (private: Scaffold, top app bar, dialogs, body), previews
ui/                             feature-local formatting helpers (DateFormats.kt, DayNames.kt)
composeResources/values/strings.xml, composeResources/drawable/ic_*.xml
```

Screen folders today: `timer/impl/today`, `timesheet/impl/history`, `settings/impl/home`, `settings/impl/schedule`, `entry/impl/editor`, `entry/impl/undo`.

**ARCH-10** Dependencies must point one way: `androidApp` → `shared` → `feature:*:impl` → `feature:*:api`, `core:designsystem`, `core:domain` → `core:model`, `core:common`. `core:data` implements `core:domain` on top of `core:database` and `core:datastore`.

**ARCH-11** Only `core:data` and `shared` may depend on `core:database` and `core:datastore`. Feature modules must never depend on them, and never see a Room entity, DAO or DataStore type.

**ARCH-12** Feature impl modules must never depend on each other. A feature that opens another depends only on that feature's api module, and the app shell (`BareMinimumApp`) wires the navigation callbacks.

**ARCH-13** A feature api module (`bareminimum.feature.api`) must hold only `@Serializable` `NavKey` route keys and one `PolymorphicModuleBuilder<NavKey>.xxxNavKeys()` registration function. No screens, models or logic.

**ARCH-14** A feature impl module (`bareminimum.feature.impl`) holds its screens, ViewModels, UI state, Koin module (`di/`) and `EntryProviderScope<NavKey>.xxxEntries()` (`navigation/`), laid out as shown above.

**ARCH-15** Code must live in `src/<sourceSet>/kotlin/dev/ridill/bareminimum/<module path>/`, and the package must match the module path (`:core:database` → `dev.ridill.bareminimum.core.database`, `:feature:entry:impl` → `dev.ridill.bareminimum.feature.entry.impl`). The namespace is derived from the path by `defaultNamespace` in `build-logic`.

**ARCH-16** A new module must be added to `settings.gradle.kts` with `include(...)`, and other modules depend on it through type-safe accessors (`projects.core.model`). A new feature is also added to `shared/build.gradle.kts` (api and impl), to `navSavedStateConfiguration` and to `BareMinimumApp` (ARCH-43).

**ARCH-17** Where new code goes: a business rule → `core:domain` `calc`; a model → `core:model`; a repository → interface in `core:domain` `repository`, implementation in `core:data` `repository`; a table or query → `core:database`; a setting → `core:datastore` `SettingsDataSource`; a reusable composable → `core:designsystem` `component`; a screen → its feature impl module; app-wide wiring → `shared`. Prefer extending an existing module over creating a new one.

**ARCH-18** Do not build the open design conflicts listed in "Gaps and conflicts" of [docs/design/README.md](docs/design/README.md) (typed days off, Excel export, flat daily or weekly targets, monthly target) until the developer decides them. Breaks are decided, but do not build them until `docs/specs/timer/breaks.md` is written and approved. Do not add v1 non-goals (accounts, sync, multiple devices, projects, clients, tags, billing, teams, desktop or web), and do not make choices that would block them later.

## Data layer

```
Composable screen  --Intent--> ViewModel  --suspend call-->  Repository (core:domain interface)
       ^                           |                                 |  core:data Offline* implementation
       |                           |                                 v
       '---- StateFlow<XxxState> --'<----------- Flow<Model> ---- Room DAO / SettingsDataSource
```

Repository interfaces are in `core:domain` `repository`: `TimeEntryRepository`, `WorkScheduleRepository`, `SettingsRepository`. Implementations are in `core:data` `repository`: `OfflineTimeEntryRepository`, `OfflineWorkScheduleRepository`, `OfflineSettingsRepository`. Mappers are internal extension functions in `core:data` `mapper` (`TimeEntryEntity.toModel()`, `TimeEntry.toEntity()`, `ScheduleWithDays.toModel()`, `WorkDay.toEntity()`). Errors are typed exceptions declared next to the interface that throws them: `EntryAlreadyRunningException`, `InvalidEntryException(problems)`. The `Result` type in `core:common` replaces them (DEV-86). So far only `WorkScheduleRepository` returns it, with `ScheduleError` (`InvalidSchedule(problems)`, `Storage`).

**ARCH-20** A repository must be an interface named `XxxRepository` in `core:domain` `repository`, with one implementation named `OfflineXxxRepository` in `core:data` `repository`, bound in `dataModule` (ARCH-31).

**ARCH-21** Repository reads must return `Flow` of domain models (`observeXxx`); writes must be `suspend` functions. Never expose `StateFlow`, `LiveData`, callbacks or blocking calls from a repository.

**ARCH-22** Repositories must map entities to `core:model` types with the internal `toModel()` / `toEntity()` functions in `core:data` `mapper`. Entities and DataStore `Preferences` never leave `core:data` (ARCH-11).

**ARCH-23** Repositories must reject invalid writes even though the UI validates first: entries run `validateEntry` and throw `InvalidEntryException` with the blocking problems; schedules run `validateWorkDay` for every working day and return `Result.Error` with `ScheduleError.InvalidSchedule`, and a day off whose hours would fail on a working day is stored with the default hours instead; settings reject negative reminder delays with `require`. New failure cases get a `RootError` type next to the repository interface (DEV-86), never a bare `Exception`.

**ARCH-24** A write that must check and change data together must be one `@Transaction suspend fun` on the DAO (`insertKeepingOneRunning`, `updateKeepingOneRunning`, `stopRunning`, `restoreKeepingOneRunning`, `saveVersion`, `insertIfEmpty`), written with a body in the DAO interface (ARCH-87). Never split such a check across repository calls.

**ARCH-25** At most one entry may be running (`end_epoch_ms IS NULL AND deleted_at_epoch_ms IS NULL`). There is no database index enforcing it (Room's `@Index` cannot express a partial `WHERE` index; adding one with raw SQL is a schema change under ARCH-82), only the DAO transactions in ARCH-24, so every write path that can create or revive a running entry must go through a `...KeepingOneRunning` method and signal a conflict with `EntryAlreadyRunningException`.

**ARCH-26** DAO read queries must skip soft-deleted rows (`deleted_at_epoch_ms IS NULL`) unless the method says otherwise in its KDoc (only `getById`). Deletes from the UI are soft (`markDeleted`) and are purged by `purgeDeleted()` at the next launch (ARCH-58).

**ARCH-27** Repositories and DAOs never catch exceptions to hide them. ViewModels catch at the call site (ARCH-65).

**ARCH-28** Room queries run on `DispatcherProvider.io` through `setQueryCoroutineContext` in `provideDatabase`; repositories and ViewModels must not wrap Room calls in `withContext`.

**ARCH-29** Repository implementations in `core:data`, and the data sources they read (`SettingsDataSource`), must transform `Flow`s with `mapLatest`, not `map`, so a new value from Room or DataStore cancels mapping a stale one. Use plain `map` only where every value must be delivered in order even when a newer one arrives (an event stream), and say why in a comment. `mapLatest` needs `@OptIn(ExperimentalCoroutinesApi::class)` on the class.

## Dependency injection

Koin is started once per process by `initKoin(config)` in `shared` (`dev.ridill.bareminimum.di`, `InitKoin.kt`) with `modules(sharedModule, platformModule)`. Android calls it from `BareMinimumApplication.onCreate` with `androidLogger()` and `androidContext(...)`; iOS calls it in the `configure` block of `ComposeUIViewController` in `MainViewController`. After starting Koin it runs `InitializeAppDataUseCase` in the background.

| Koin module | Where | Provides |
|---|---|---|
| `commonModule` | `core:common` `di` | `DispatcherProvider` (`DefaultDispatcherProvider`), `TimeProvider` (`SystemTimeProvider`) |
| `databaseModule` | `core:database` `di` | `BareMinimumDatabase` (`provideDatabase`), `TimeEntryDao`, `WorkScheduleDao` |
| `databasePlatformModule` (`expect`/`actual`) | `core:database` `di` | `RoomDatabase.Builder<BareMinimumDatabase>` from `databaseBuilder` |
| `dataStoreModule` | `core:datastore` `di` | `SettingsDataSource` |
| `dataStorePlatformModule` (`expect`/`actual`) | `core:datastore` `di` | the one `DataStore<Preferences>` from `createPreferencesDataStore` |
| `dataModule` | `core:data` `di` | the three `Offline*Repository` bound to their interfaces |
| `domainModule` | `core:domain` `di` | `InitializeAppDataUseCase` (`factoryOf`) |
| `timerModule`, `timesheetModule`, `settingsModule`, `entryModule` | feature impl `di` | ViewModels (`viewModelOf`); `entryModule` also has the `EntryDeletions` single |
| `sharedModule` | `shared` `di/SharedModule.kt` | includes all common modules above |
| `platformModule` (`expect`/`actual`) | `shared` `di` | includes `databasePlatformModule` and `dataStorePlatformModule` |

**ARCH-30** Every definition must use the constructor-reference DSL: `singleOf(::Impl) bind Interface::class`, `factoryOf(::X)`, `viewModelOf(::XxxViewModel)`. Never use lambda forms (`single { }`, `factory { }`, `viewModel { }`) or `get()` inside a lambda. When a definition needs a call with arguments, write a small provider function and reference it (`singleOf(::provideDatabase)`).

**ARCH-31** Each module that provides something declares one Koin module named `xxxModule` in its `di` package. A platform part is an `expect val xxxPlatformModule: Module` with `actual` definitions in `androidMain` and `iosMain`.

**ARCH-32** A new common Koin module must be added to `includes(...)` in `sharedModule`; a new platform module to `platformModule` in both `PlatformModule.android.kt` and `PlatformModule.ios.kt`. Never call `startKoin` anywhere but `initKoin`.

**ARCH-33** Scopes: repositories, DAOs, the database, the DataStore, data sources and app-wide services are `singleOf`; use cases are `factoryOf`; ViewModels are `viewModelOf`. There are no qualifiers or custom scopes; ask before adding one.

**ARCH-34** A ViewModel that needs a navigation argument takes the route key as a constructor parameter and gets it through `koinViewModel { parametersOf(route) }` (as `EntryEditorViewModel` does), called in the navigation entry (UI-27). Add the route type to `extraTypes` in `KoinModulesVerifyTest`.

**ARCH-35** `KoinModulesVerifyTest` (`shared/src/androidHostTest`) must keep passing; it verifies constructor parameters of everything in `sharedModule` and `platformModule`, but cannot see inside provider functions or lambdas, which is one more reason for ARCH-30.

**ARCH-36** No abstraction for its own sake. Create an `interface` or `abstract class` only when at least one of these is true: (1) it has at least two implementations, or there is a concrete reason a second one will come (a fake for tests counts, DEV-61); (2) it inverts a dependency to make an architectural boundary clear and enforced (a repository interface in `core:domain` with its implementation in `core:data`, ARCH-20). Otherwise write a plain class and inject it through its constructor (`singleOf(::Xxx)` or `factoryOf(::Xxx)`, ARCH-30), with no interface and no `bind`. Say which condition applies when you add an abstraction. Room's own types (DAOs under ARCH-87, `BareMinimumDatabase`) are required by the library and fall outside this rule. Every abstraction in the code today meets it: `TimeProvider` and `DispatcherProvider` have fakes, and the repository interfaces have fakes and mark the `core:domain` boundary.

## Navigation

Navigation 3, built in `shared` (`dev.ridill.bareminimum.navigation` and `dev.ridill.bareminimum.ui`):

- `TopLevelDestination`: the four tabs in display order, Timer (start), Timesheet, Calendar, Settings, each with a route, label and icon.
- `NavigationState` from `rememberNavigationState()`: one `NavBackStack` per tab plus the selected tab, saved with `rememberSerializable` / `rememberNavBackStack` across configuration changes and process death. Visible entries are the start tab's stack, then the selected tab's stack ("exit through home"). Each stack gets `rememberSaveableStateHolderNavEntryDecorator()` and `rememberViewModelStoreNavEntryDecorator()`, so a ViewModel is scoped to its entry and a hidden tab keeps its state.
- `Navigator`: `navigate(route)` selects a tab, or pushes onto the selected tab's stack; `goBack()` pops the selected tab, then returns to Timer; at Timer's root the system handles back.
- `navSavedStateConfiguration` (`NavKeySerialization.kt`): a polymorphic `SerializersModule` that calls every feature's `xxxNavKeys()`. iOS has no reflection, so every key must be registered.
- `BareMinimumApp`: `NavigationSuiteScaffold` (bottom bar on phones, rail on wide windows; shown only on the four tab roots, hidden on pushed screens through `NavigationState.showsNavigation`) around a `NavDisplay` built from each feature's `xxxEntries()`, with `sceneStrategies = listOf(DialogSceneStrategy(), SinglePaneSceneStrategy())`, plus the app-wide `AppSnackbarHost` with its `SnackbarController`, and `DeletedEntryUndo`.

Routes today: `TimerRoute`, `TimesheetRoute`, `CalendarRoute`, `SettingsRoute`, `ScheduleRoute` (data objects) and `EntryEditorRoute(entryId: Long? = null, date: String? = null)`.

**ARCH-40** A route must be a `@Serializable` `NavKey` (a `data object`, or a `data class` of primitive or `String` fields) in its feature's api module, named `XxxRoute`, and must be registered in that module's `xxxNavKeys()` with `subclass(XxxRoute::class, XxxRoute.serializer())`.

**ARCH-41** Route arguments must be small values (ids, ISO date strings), never objects or lists. A screen loads its data by id from a repository.

**ARCH-42** Only the app shell navigates. Screens and ViewModels never hold the `Navigator` or a back stack: a ViewModel sends an event (`TodayEvent.OpenEntry`, ARCH-104), the `XxxRoute` composable calls a callback (`onOpenEntry`), and `BareMinimumApp` passes `navigator.navigate(...)` or `navigator::goBack` into `xxxEntries(...)`.

**ARCH-43** A new feature's destinations are registered by calling its `xxxEntries(...)` inside the `entryProvider { }` in `BareMinimumApp`, and its `xxxNavKeys()` inside `navSavedStateConfiguration`. A new tab is a new `TopLevelDestination` entry (needs the developer's approval, AGENT-12).

**ARCH-44** Screens on top of a tab (like the entry editor) are pushed with `navigator.navigate(route)` onto the selected tab's stack. A screen that is a dialog on wide windows sets `DialogSceneStrategy.dialog(DialogProperties(dismissOnClickOutside = false))` metadata only when the window is at least `WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND` wide, read once in the shell with `currentWindowAdaptiveInfo()`.

**ARCH-45** Results are not passed back through navigation. A screen writes through a repository and closes; the screen underneath updates from its repository `Flow`. App-wide follow-ups (the Undo snackbar after the editor deletes) go through a shared Koin single (`EntryDeletions`) observed by a shell-level composable (`DeletedEntryUndo`).

**ARCH-46** System back that must be intercepted (unsaved changes) uses `NavigationBackHandler` from `navigationevent-compose` with `isBackEnabled` tied to UI state, as the entry and schedule editors do. `androidx.compose.ui.backhandler.BackHandler` is not available in Compose Multiplatform 1.13.

**ARCH-47** `NavigatorTest` (`shared/src/commonTest`) covers tab switching and back; change it with any change to `Navigator` or `NavigationState` behaviour.

**ARCH-48** Navigation behaviour must stay as decided on 2026-12-10: four tabs (Timer, Timesheet, Calendar, Settings), each with its own back stack; back pops the selected tab's stack, then returns to Timer, then exits the app. Changing it needs the developer's approval.

## Domain layer and time

`core:domain` holds pure functions in `calc/` (`TimeEntries.kt`, `WorkedTime.kt`, `Schedules.kt`, `Summaries.kt`, `Periods.kt`, `Validation.kt`, `EntryRules.kt`, `ScheduleDefaults.kt`), repository interfaces and one use case, `InitializeAppDataUseCase`. Models live in `core:model`.

**ARCH-50** Every business rule must be a pure function in `core:domain` `calc`, taking `now: Instant` (and zones or dates) as parameters, with no framework, Room, Compose or Koin imports, and covered by `commonTest` (DEV-63).

**ARCH-51** Limits and defaults must come from `EntryRules` (`MaxDuration` 24 h, `LongRunningThreshold` 16 h, `MAX_NOTE_LENGTH` 140) and `ScheduleDefaults` (Monday to Friday 09:00 to 17:00, 30 minute break, weekend off, `EffectiveFrom` 2000-01-01); the week starts on Monday by default (`UserSettings.weekStart`). Never repeat these numbers elsewhere.

**ARCH-52** Use cases only where logic spans several repositories. A use case is a class `XxxUseCase` in `core:domain` `usecase` with `suspend operator fun invoke()`, provided with `factoryOf` in `domainModule`. Single-repository logic stays in the ViewModel or the repository.

**ARCH-53** "Now" and the device zone must come only from the injected `TimeProvider` (`now()`, `timeZone()`). Never call `Clock.System` or `TimeZone.currentSystemDefault()` outside `core:common` (`SystemTimeProvider`).

**ARCH-54** Instants are stored as UTC epoch milliseconds plus the IANA zone id where the entry started. Convert to local dates and times only for display and day grouping, in the entry's own zone (`TimeZone.of(entry.zoneId)`).

**ARCH-55** An entry belongs to the local date it started on, in its own zone (`attributedDate()`, stored as `local_date`). An entry crossing midnight counts whole on its start day and shows "+1 day" on its end.

**ARCH-56** Entry duration is `(end ?: now) - start`, never negative (`duration`, `effectiveEnd`). Worked time per day merges overlapping intervals so overlap counts once (`workedTime`).

**ARCH-57** Expected time per day comes from the schedule version with the latest `effective_from` on or before that date (`scheduleOn`, `expectedOn`): `(end - start) - break` on a working day, zero on a day off. A schedule save takes effect from the first day of the current week (`scheduleEditEffectiveFrom(today, weekStart)`): it updates the version with that date or inserts one, and deletes versions that start after it. Versions from earlier weeks are never changed.

**ARCH-58** Launch housekeeping runs once in `initKoin` through `InitializeAppDataUseCase`: insert the default schedule when there is none, then purge soft-deleted entries. It runs in the background and a failure is ignored so the next launch retries. Until it finishes, expected time is zero.

**ARCH-59** Validation returns typed problems, never strings: `validateEntry` → `EntryProblem` (`EndBeforeStart`, `TooLong`, `StartsInFuture`, `NoteTooLong`, and `Overlaps(entryId)` as a warning with `blocksSave = false`, checked with `canSave`); `validateWorkDay` → `WorkDayProblem` (`EndNotAfterStart`, `NegativeBreak`, `BreakTooLong`). Entries added by hand are `source = MANUAL`; punched entries changed by hand get `editedAt`. A running entry over 16 hours prompts the user to fix or keep it; clock out always needs a tap.

## Presentation layer

Every screen has:

- A navigation entry, `entry<XxxRoute> { ... }`, that gets the ViewModel with `koinViewModel()` and passes it to the route composable with the navigation callbacks (UI-27).
- An `internal` `XxxRoute` composable that takes the ViewModel as a required parameter, collects `state` with `collectAsStateWithLifecycle()` and handles events in a `LaunchedEffect(viewModel)`.
- A `private` `XxxScreenContent(state, onIntent, ..., modifier)` that the route composable calls directly, with the `Scaffold`, top app bar, dialogs and body, and its `XxxScreenContentPreview` (UI-26, UI-18).
- One `internal class XxxViewModel : ViewModel()`.

```kotlin
val state: StateFlow<TodayState> = combine(now, running, schedules, week, local, ::buildState)
    .toStateFlow(viewModelScope, TodayState())

private val eventChannel = Channel<TodayEvent>()
val events = eventChannel.receiveAsFlow()

fun onIntent(intent: TodayIntent) {
    when (intent) {
        is TodayIntent.OnClockOutClick -> { clockOut() }
        ...
    }
}
```

**ARCH-60** One ViewModel per screen, exposing exactly one immutable `val state: StateFlow<XxxState>` built with `toStateFlow(viewModelScope, initial)` from `core:common` (`flow/FlowSharing.kt`, default `WhileSubscribed(5_000)`), one `fun onIntent(intent: XxxIntent)` (ARCH-102), and, when needed, `val events`, a `Flow<XxxEvent>` (ARCH-104). The property is named `state`, never `uiState`, here and wherever the state is passed on.

**ARCH-61** Intermediate flows inside a ViewModel stay plain cold `Flow`s, transformed with `mapLatest` (not `map`), except event streams where a slow collector must not drop values (the Undo messages in `EntryUndoViewModel` use `map`). Only a flow that several others read and that must not run twice (the running entry and the clock ticker in `TodayViewModel` and `TimesheetViewModel`) is shared with `toSharedFlow(viewModelScope)`. Never call `stateIn` or `shareIn` with `SharingStarted` directly in a ViewModel, and never expose a `SharedFlow` or `MutableStateFlow`.

**ARCH-62** *(retired 2026-12-25)* Replaced by ARCH-106, ARCH-107 and ARCH-108.

**ARCH-63** *(retired 2026-12-25)* Replaced by ARCH-104.

**ARCH-64** ViewModels must not hold Compose UI types (modifiers, colours, shapes, painters, composable lambdas), `Context`, platform objects, `Navigator`, string resources, formatted text or anything from another screen. They hold domain models, repository interfaces, `TimeProvider` and a `SavedStateHandle` that holds their local state (drafts, selections, dialog flags), read and written as ARCH-69 says, and a `TextFieldState` for each text field (ARCH-105); only in-flight flags such as a busy flag stay in a private `MutableStateFlow`. Formatting to text happens in composables from string resources. A ViewModel and its screen are both the presentation layer, so a ViewModel may hold a Compose state holder; the one used today is `TextFieldState` for text input (ARCH-105).

**ARCH-65** Writes run in `viewModelScope.launch` with a busy flag guarded by `compareAndSet(expect = false, update = true)`, and must catch failures: rethrow `CancellationException`, catch the typed domain exception or `Exception`, and send an event such as `SaveFailed` (ARCH-104) so the UI shows a snackbar. A failed write must never crash the app. (`TodayViewModel.clockOut`, its note autosave and `SettingsViewModel`'s week start write do not catch yet; see the known gaps below.)

**ARCH-66** *(retired 2026-12-17)* Replaced by ARCH-69.

**ARCH-67** No business logic in composables. A composable may only lay out state, format it for display and forward intents (ARCH-102). Checks on state belong in the ViewModel too (ARCH-107).

**ARCH-68** Live values (running timers, the date rolling over at midnight) must come from `TimeProvider.ticker(period)` and be recomputed from stored instants on each tick (Today and Timesheet tick every second while an entry runs and every minute otherwise). Nothing counts in memory.

**ARCH-69** Every ViewModel must survive process death through `SavedStateHandle`. It takes a `SavedStateHandle` constructor parameter (Koin supplies it with `viewModelOf`, so `KoinModulesVerifyTest` lists `SavedStateHandle` as an extra type), and every primitive value it builds its state from (selections, drafts and input text, dialog and mode flags, ids, enums, `kotlinx-datetime` values) is read from and written to that handle, never kept only in a private `MutableStateFlow` or field. User input above all: every value the user typed or picked (text, dates and times, toggles, selections) is written to the handle as it changes. `XxxState` and other composite classes (UI models, derived values) are never put in the handle and never built or set by hand: `state` is always derived by combining the handle's flows with repository flows (ARCH-60), so restoring the saved primitives rebuilds it. A value the handle stores natively (`String`, `Boolean`, `Int`, `Long`, `Float`, `Double`) is read with `savedStateHandle.getStateFlow(key, default)` and written with `savedStateHandle[key] = value`, never with `getMutableStateFlow`. Enums, `kotlinx-datetime` values, nullable values and every other `@Serializable` type use `savedStateHandle.savedStateFlow(key) { initial }` from `core:common` (`savedstate/`), which returns a `MutableStateFlow` that is encoded with kotlinx.serialization whenever the handle saves its state. Write that flow only with `flow.update { }`, never `flow.value =` (DEV-85). Call it once per key, and never use the same key with `getStateFlow` or `set`. Never put an enum or any other non-native type in `getStateFlow` or `set` directly, and never use the `saved { }` delegate for a value that feeds `state`: it has no flow to combine. Why: `saved { }` only caches the value in a field, and a raw enum is accepted by the Android Bundle but not by the iOS handle. Keys are top-level `private const val`s at the bottom of the ViewModel's own file, after the class, named in SCREAMING_SNAKE_CASE, e.g. `private const val WORKDAYS_SELECTION = "WORKDAYS_SELECTION"`. Prefer a value equal to the name; use a different string only when it describes the value better. Data that comes from repositories is not saved; it is reloaded. Transient UI-only state (which picker is open) may still live in the screen with `remember`, and a draft never lives in both `rememberSaveable` and the ViewModel. ViewModel tests build the ViewModel with `SavedStateHandle()` and cover restoring from a pre-filled handle.

**ARCH-102** Input from the UI to a ViewModel is an intent. Each ViewModel takes it through one `fun onIntent(intent: XxxIntent)`, where `XxxIntent` is a `sealed interface` in `XxxState.kt` (ARCH-106). Intent members are named after the user interaction the UI saw, never after what the ViewModel will do with it: `On` + subject + a present-tense interaction, as in UI-10 (`OnSaveClick`, `OnBreakToggle`, `OnStartTimeChange(value)`, `OnDiscardConfirm`, `OnNoteChange(text)`), not `SaveSchedule`, `UpdateStartTime` or `ClockIn`. The UI only reports what happened; the ViewModel decides what it means, so the same tap can do different things depending on state without the UI knowing. An intent carries only what the UI has at that moment (the new text, the tapped day). In `onIntent`, every branch of `when (intent)` wraps its body in braces, even a single call: `is TodayIntent.OnClockOutClick -> { clockOut() }`, never `is TodayIntent.OnClockOutClick -> clockOut()`. Input is never called an event: `XxxEvent` names only one-off output from the ViewModel to the UI (ARCH-104). Text typed into a text field is the one input that is not an intent: it reaches the ViewModel through the field's `TextFieldState` (ARCH-105).

**ARCH-103** `ScheduleViewModel` in `feature/settings/impl` (`schedule/`) is the reference ViewModel. A new or migrated ViewModel must copy its shape, and its screen the shape of the files beside it. The older ViewModels do not follow the current rules yet (see "Known gaps"), so never copy their shape.

| For | Copy from |
|---|---|
| Saved inputs, derived flows and one `state` built with `combineTuple` (ARCH-60, ARCH-61, ARCH-69) | `ScheduleViewModel.kt` |
| Setting a draft once from stored data, without overwriting restored edits | `initState()` in `ScheduleViewModel.kt` |
| A guarded save that reports its result as an event (ARCH-65, ARCH-104) | `onSaveClick()` in `ScheduleViewModel.kt` |
| State, intents and events (ARCH-102, ARCH-104, ARCH-106) | `ScheduleState.kt` |
| Route composable, content and previews (UI-18, UI-26, UI-27) | `ScheduleScreen.kt` |
| Tests | `ScheduleViewModelTestBase` and the `ScheduleViewModel…Test` classes; `ScheduleViewModelRestoreTest` in `iosTest` for process death |

Schedule's break field still takes its text through an intent; take text input from ARCH-105 instead. `ScheduleState` still has `get()` properties; shape a new state class by ARCH-107 instead. Two things Schedule does not need are copied from elsewhere, for that part only: the clock ticker from `TodayViewModel` (ARCH-68), and a navigation argument from `EntryEditorViewModel` (ARCH-34).

**ARCH-104** One-off output from a ViewModel to its screen (navigate, close, show a snackbar) is an event, a `sealed interface XxxEvent` (ARCH-106). The ViewModel must send events through a private `eventChannel` and expose them as `events`, with no capacity argument on the channel:

```kotlin
private val eventChannel = Channel<ScheduleEvent>()
val events = eventChannel.receiveAsFlow()
```

Send only with `eventChannel.send(...)` inside `viewModelScope.launch`, never with `trySend`. The channel has no buffer: `send` waits until the screen takes the event, while `trySend` drops it when the screen is not collecting. Never model events as state flags that the UI resets.

**ARCH-105** Every text field's text is a `TextFieldState` owned by the ViewModel, exposed as its own `val xxxState: TextFieldState` next to `state` (`noteState`). It is never part of `XxxState`, and the text is never a `String` in state with an `OnXxxChange(text)` intent. The screen passes it to the text field's `state` parameter. It survives process death through the `saveable` delegate from `lifecycle-viewmodel-compose` with `TextFieldState.Saver`, under a key that follows ARCH-69:

```kotlin
@OptIn(SavedStateHandleSaveableApi::class)
val noteState: TextFieldState by savedStateHandle.saveable(
    key = NOTE_STATE,
    saver = TextFieldState.Saver,
) { TextFieldState() }
```

The ViewModel reads the text with `snapshotFlow { noteState.text.toString() }`, a plain flow that may feed `state` (ARCH-61), and changes it only with `noteState.edit { }` or `noteState.setTextAndPlaceCursorAtEnd(text)`. Limits on what can be typed (length, allowed characters) go in the field's `inputTransformation`, which the ViewModel exposes beside the state when it depends on a rule (`EntryRules.MAX_NOTE_LENGTH`). Why: the field keeps exactly what was typed, with its cursor and selection. A rebuilt `state` can then never move the cursor or undo a keystroke, and the ViewModel can still empty or replace the text. `TextFieldState` is mutable, so it does not fit an immutable `XxxState` (ARCH-106); `saved { }` and `savedStateFlow` cannot save it, which is why `saveable` is used here only.

**ARCH-106** UI state must be an immutable `data class XxxState` with defaults that describe the loading state (`isLoading = true`). The class is never named `XxxUiState`. Intents and events are `sealed interface XxxIntent` / `XxxEvent` with `data object` and `data class` members. All of them live in `XxxState.kt`, together with the UI models of list rows (`XxxUi`, ARCH-108). Feature UI types are `internal`.

**ARCH-107** UI state holds values, never logic. `XxxState` and its `XxxUi` models must not have `get()` properties, functions or properties computed in the class body, above all none that search, filter, sort or count a list. The ViewModel works out every such value in its flows, with a pure function from `core:domain` `calc` when it is a business rule (ARCH-50). It passes the result as a plain constructor field:

```kotlin
// Never: the state checks its own fields
data class ScheduleState(
    val isLoading: Boolean = true,
    val dayProblems: Map<DayOfWeek, WorkDayProblem> = emptyMap(),
) {
    val canSave: Boolean get() = !isLoading && dayProblems.isEmpty()
}

// Instead: the ViewModel works it out and the state only carries it
data class ScheduleState(
    val isLoading: Boolean = true,
    val canSave: Boolean = false,
)
```

A composable must not make these checks either. It never combines or compares fields of `state` (`state.hasChanges && state.canSave`), and never searches, filters, counts or checks a list from it (`state.entries.isEmpty()`). It may branch on one field (`if (state.isLoading)`, a `when` on an enum, a `null` check) and loop over a list to show its rows. A value that only the composable holds with `remember` (ARCH-69) is not covered. Why: a `get()` property runs in the UI each time a composable reads it. In the ViewModel, it runs only when its inputs change, and a ViewModel test can check it.

**ARCH-108** Prefer a flat `XxxState`: no UI class of our own made only to group some of its fields, such as a `DialogUi` with a dialog's values or a `RunningEntryUi`, and no class nested inside `XxxState`. Put those values in `XxxState` as separate fields, with a shared name start when they belong together: a dialog is `isDiscardDialogVisible` plus the values it shows. Types we don't own are fine as fields: primitives, `String`, enums, `List`, `Set`, `Map`, `Map.Entry`, `Pair`, `Triple`, and `kotlin.time` and `kotlinx-datetime` types. So are domain models from `core:model` and `core:domain`, such as `DayTiming` and `WorkDayProblem`. A list whose rows have several values may use a row class, an immutable `XxxUi` data class at the top level of `XxxState.kt` that is flat in the same way. A small class that keeps related values and the maths on them together can also be worth it, such as `TimelineRange` in `ScheduleState`. Whether a class is worth it is the developer's call: an agent asks before adding such a class to a state, or before keeping one it would otherwise flatten, and states the approved reason in a comment above the class. Why: each field shows what the screen depends on, and sections can take only the values they use (UI-16).

**ARCH-109** State that changes for one item of a list (selected, checked, expanded, or a problem with it) never lives inside the item or its `XxxUi` row class. Keep it beside the list in `XxxState`, keyed by the item's own id, such as a `DayOfWeek`, a `LocalDate` or an entry id. Use a `Set` of the keys that have it (`workingDaySelection: Set<DayOfWeek>`), a `Map` from key to value (`dayProblems: Map<DayOfWeek, WorkDayProblem>`), or one nullable key for a single selection (`selectedDate: LocalDate?`). The ViewModel changes it by adding or removing a key, never by finding the item, copying it with the new value and putting it back. Why: updates stay small in the ViewModel and in the UI, and the list only changes when its data does.

## UI foundation

The theme (`BareMinimumTheme`, colours, shapes, `MaterialTheme.extendedColors`, the spacing scale `MaterialTheme.spacing`) and the rules for writing Compose UI are in [UI_STANDARDS.md](UI_STANDARDS.md). The rules that were here moved there on 2026-12-17; their IDs are kept as pointers.

**ARCH-70** *(moved)* Now UI-01 in [UI_STANDARDS.md](UI_STANDARDS.md).

**ARCH-71** *(moved)* Now UI-02 in [UI_STANDARDS.md](UI_STANDARDS.md).

**ARCH-72** *(moved)* Now UI-03 in [UI_STANDARDS.md](UI_STANDARDS.md).

**ARCH-73** *(moved)* Now UI-04 in [UI_STANDARDS.md](UI_STANDARDS.md).

**ARCH-74** *(moved)* Now UI-05 in [UI_STANDARDS.md](UI_STANDARDS.md).

## Database and settings storage

Room database `BareMinimumDatabase` in `core:database`, file name `bareminimum.db` (`BareMinimumDatabase.NAME`), **version 1**, `exportSchema = true`, schema JSON in `core/database/schemas/dev.ridill.bareminimum.core.database.BareMinimumDatabase/1.json` (written by the Room Gradle plugin, `schemaDirectory("$projectDir/schemas")`). Built with `BundledSQLiteDriver` on both platforms. There are no migrations and no destructive fallback: if the version is raised without a migration, Room throws when the database opens and the app crashes on launch, so nothing is deleted silently, but the app is unusable until a migration ships.

Tables (see [docs/03-data-model.md](docs/03-data-model.md) for every column):

| Table | Entity | Key columns |
|---|---|---|
| `time_entry` | `TimeEntryEntity` | `id`, `start_epoch_ms`, `end_epoch_ms`, `zone_id`, `local_date`, `note`, `source`, `edited_at_epoch_ms`, `deleted_at_epoch_ms`; indices on `start_epoch_ms` and `local_date` |
| `work_schedule` | `WorkScheduleEntity` | `id`, `effective_from` (unique) |
| `work_day` | `WorkDayEntity` | (`schedule_id`, `day_of_week`) primary key, `is_working`, `start_minute`, `end_minute`, `break_minutes`; foreign key to `work_schedule` with cascade delete |

Settings: one Preferences DataStore file `bareminimum.preferences_pb` (`PREFERENCES_FILE_NAME`), read and written only by `SettingsDataSource`, keys `week_start` (Int, ISO day 1..7), `remind_clock_in_after_min` (Int?), `remind_clock_out_after_min` (Int?). On Android both files live in the app's private storage (`getDatabasePath`, `filesDir`); on iOS in the app's Documents directory.

**ARCH-80** Table and column names are `snake_case`; tables are singular (`time_entry`). Entity classes are `XxxEntity` with Kotlin `camelCase` fields and an explicit `@ColumnInfo(name = ...)` on every column.

**ARCH-81** Storage formats must stay as they are: instants as `INTEGER` epoch milliseconds in columns ending `_epoch_ms`; dates as ISO `yyyy-MM-dd` `TEXT` (`local_date`, `effective_from`), which keeps `BETWEEN` and `ORDER BY` correct; times of day as minutes after midnight (`start_minute`); weekdays as ISO day numbers 1 (Monday) to 7 (Sunday); booleans as `INTEGER` 0/1; enums as their `name` string (`source` = `PUNCH` or `MANUAL`, read with `EntrySource.valueOf`). There is no money in the app. See DEV-38 to DEV-50 for what may never change.

**ARCH-82** Any schema change must raise `version` in `@Database`, ship a Room `Migration` (or `@AutoMigration`) registered in `provideDatabase` / the builder, commit the new schema JSON from `core/database/schemas/`, and add a migration test (DEV-64). Never use `fallbackToDestructiveMigration` or anything else that deletes user data.

**ARCH-83** Queries must be `@Query` methods with bound `:parameters`. Never build SQL from strings or use `RawQuery` with user input.

**ARCH-84** Reads load what a screen shows: history pages back by date range (`observeBetween` on `local_date`, 28 days at a time in `TimesheetViewModel`, stopping at `observeEarliestDate`). There is no Paging library and no full-text search; ask before adding either.

**ARCH-85** Settings must be read and written only through `SettingsDataSource` (via `SettingsRepository`). Never create a second `DataStore` for the same file; there must be exactly one per file for the whole app. Missing or invalid stored values fall back to the defaults in `UserSettings`.

**ARCH-86** A new setting is a new key in `SettingsDataSource.Keys` with a `snake_case` name, a field with a default in `UserSettings`, a setter on `SettingsRepository`, and a row in the preferences table of [docs/03-data-model.md](docs/03-data-model.md).

**ARCH-87** A Room DAO must be an `interface XxxDao` annotated `@Dao`, never an `abstract class`. A transaction (ARCH-24) is a `@Transaction suspend fun` with a body in the interface that calls the DAO's own `@Query` / `@Insert` methods. Why: a DAO holds no state, so it needs nothing an abstract class gives; an interface is simpler to fake or wrap in tests; and it is the form the Room KMP documentation uses, which supports `@Transaction` functions with a body in an interface. The existing abstract-class DAOs are listed under "Known gaps"; convert them only when the developer schedules it.

## Platform code, background work, notifications, backup and security

**ARCH-90** Platform code (`androidMain`, `iosMain`) is allowed only for: the Room database builder (file path), the DataStore file path, the platform Koin modules, the system's 12/24-hour setting, notifications (Milestone 2) and the share sheet (Milestone 2 CSV export). `MainActivity`, `BareMinimumApplication` and `MainViewController` only host `App()` and start Koin.

**ARCH-91** There is no background work today: no WorkManager, alarms, services, receivers, push, widgets, deep links or shortcuts. The manifest has only `BareMinimumApplication` and the launcher `MainActivity`. Adding any of these (for example F7 reminders or the home screen widget) needs the developer's approval first (AGENT-12), a design in the docs, and a privacy policy update (DEV-51). Once shipped, their class names, job names, channel ids and actions become stored names (DEV-48).

**ARCH-92** Backup: `android:allowBackup="true"` with no backup rules, so Android Auto Backup includes `bareminimum.db` and `bareminimum.preferences_pb`; on iOS both files are in Documents and go into device backups. The privacy policy says so. Never add backup exclusions, cloud backup or an export format without approval.

**ARCH-93** There is no authentication, encryption or secret in the app. Never add API keys, tokens or credentials to the code or resources. Signing secrets live only in `local.properties` or `BAREMINIMUM_*` environment variables (DEV-55).

**ARCH-94** The app must not log user data. There is no logging library; Koin's `androidLogger()` is the only logger. Ask before adding logging or crash reporting (DEV-58).

## Shared services and helpers

Reuse these; never write a second version:

| Need | Use | Where |
|---|---|---|
| Current time and zone | `TimeProvider` (`now()`, `timeZone()`) | `core:common` `time/TimeProvider.kt` |
| A clock tick aligned to whole periods | `TimeProvider.ticker(period)` | `core:common` `time/Ticker.kt` |
| An enum, date or other `@Serializable` ViewModel input that survives process death | `SavedStateHandle.savedStateFlow(key) { initial }` | `core:common` `savedstate/SavedStateFlow.kt` |
| Dispatchers | `DispatcherProvider` (`main`, `io`, `default`) | `core:common` `DispatcherProvider.kt` |
| ViewModel `state` | `Flow.toStateFlow(scope, initial)` | `core:common` `flow/FlowSharing.kt` |
| A shared intermediate flow | `Flow.toSharedFlow(scope)` | `core:common` `flow/FlowSharing.kt` |
| Combining 2 to 9 flows with a typed result | `combineTuple(...)` returning `Pair`, `Triple` or `Tuple4` to `Tuple9` (`combine` is typed up to 5 flows, but its transform is a lambda) | `core:common` `flow/CombineTuple.kt` |
| The outcome of a repository method that can fail | `Result.Success`, `Result.Error`, with a `RootError` type (DEV-86) | `core:common` `result/Result.kt` |
| Entry length, day of an entry, long-running check | `duration`, `effectiveEnd`, `attributedDate`, `localDateOf`, `isRunningTooLong` | `core:domain` `calc/TimeEntries.kt` |
| Worked time with overlap merged | `workedTime` | `calc/WorkedTime.kt` |
| Expected time and schedule versions | `expected`, `expectedDuration`, `scheduleOn`, `expectedOn`, `scheduleEditEffectiveFrom`, `weeklyExpected` | `calc/Schedules.kt` |
| Day and period totals | `summarizeDay`, `summarizePeriod` | `calc/Summaries.kt` |
| Week, month and weekday order | `weekContaining`, `monthContaining`, `daysOfWeekFrom` | `calc/Periods.kt` |
| Validation | `validateEntry`, `canSave`, `validateWorkDay` | `calc/Validation.kt` |
| Duration text and its spoken form | `DurationText`, `formatDuration`, `speakDuration`, `TabularFigures` | `core:designsystem` `component/DurationText.kt` |
| Worked vs expected bar, day bar, entry row | `ProgressMeter`, `DayBar`, `EntryRow` | `core:designsystem` `component/` |
| Time picker dialog with a clock and a typing mode, on the system's 12- or 24-hour clock unless the caller sets one | `AppTimePicker` | `core:designsystem` `component/AppTimePicker.kt` |
| Placeholder text and Boolean variants in previews | `LoremIpsum.words(count)` (five words by default), `BooleanPreviewParameterProvider` | `core:designsystem` `preview/PreviewHelpers.kt` |
| A number that spins to its new value, a count with each digit spinning, or a ticking clock with each digit spinning | `VerticalNumberSpinnerContent`, `AnimatedCounter`, `AnimatedClockDuration` | `core:designsystem` `component/animation/` |
| Collecting a flow of one-off events while the screen is started | `CollectFlowEffect` | `core:designsystem` `component/CollectFlowEffect.kt` |
| A ViewModel scoped to a component, not the screen | `KeyedViewModelStoreProvider` | `core:designsystem` `component/KeyedViewModelStoreProvider.kt` |
| Undo after the editor deletes | `EntryDeletions` + `DeletedEntryUndo` | `feature:entry:impl` `undo/` |

**ARCH-100** Use the helpers in the table above instead of writing new ones. If one does not fit, extend it in place (with tests) rather than adding a near copy.

**ARCH-101** Feature-local formatting helpers (time format `HH:mm`, short day and month names from string resources) live in the feature's `ui/` package. They are duplicated today in `entry`, `settings` and `timesheet`; prefer moving one to `core:designsystem` when a fourth feature needs it, and ask first.

## Known gaps

These are true on `main` today and are called out so nobody builds on them by accident. Fixing them is follow-up work for the developer to schedule.

- `TodayViewModel.clockOut()`, its delayed note save, and `SettingsViewModel`'s `SetWeekStart` write do not catch exceptions. A storage failure there crashes the app, against ARCH-65 and "Errors and validation" in [docs/02-architecture.md](docs/02-architecture.md).
- Existing ViewModels except Schedule (Today, Timesheet, Settings, Entry editor, Entry undo) do not take a `SavedStateHandle` yet and lose drafts and selections on process death, against ARCH-69.
- These files assign `MutableStateFlow.value` directly instead of using `update { }`, against DEV-85: `TodayViewModel`, `EntryEditorViewModel`, and the tests `FlowSharingTest`, `EntryEditorViewModelTest` and `SettingsViewModelTest`.
- The methods of `TimeEntryRepository` and `SettingsRepository` still throw or let storage errors through instead of returning `Result`, against DEV-86.
- The one-running-entry rule has no database constraint (ARCH-25).
- `initKoin` ignores launch housekeeping failures with `runCatching` and records nothing (ARCH-58, ARCH-94).
- Test fakes are copied into each feature's `commonTest` (ARCH-101 has the same pattern for formatters).
- There is no CI for builds or tests; the only workflow deploys the privacy page.
- `TimeEntryDao` and `WorkScheduleDao` in `core:database` are `abstract class`es with `@Transaction open suspend fun` transactions, against ARCH-87. Converting them changes no schema or stored data.
- Every ViewModel, screen, preview and test except Schedule's still uses `onEvent` and `XxxEvent`, with members named after the action (`ClockIn`, `SetStart`, `Save`) instead of the interaction. Renaming them to `onIntent` / `XxxIntent` with interaction names is pending (ARCH-102). [docs/02-architecture.md](docs/02-architecture.md) and [docs/04-screens.md](docs/04-screens.md) describe the code as it is until then.
- Every ViewModel except Schedule's still names its one-off output `XxxEffect`, `effectChannel` and `effects`, against ARCH-104. The channels use `Channel.BUFFERED`, and some sends use `trySend`. In those screens `XxxEvent` is still the name of the input, so rename a screen's input to `XxxIntent` before its `XxxEffect` becomes `XxxEvent`. The two documents above name the current code until then.
- These text fields still take their text as a `String` in state, changed through an intent or `onEvent`, against ARCH-105: the Today note, the entry editor note and Schedule's break field. None of them survives process death through `TextFieldState.Saver` yet.
- These state classes still hold logic, against ARCH-107: `ScheduleState` (`workingDayCount`, `canSave`, `copyTargetDays`, `isCopyAllowed`), its `TimelineRange` (`hours`, `labels`, `fractionOf`) and `EntryEditorUiState` (`showEndsNextDay`, `canSave`). `TodayUiState`, `TimesheetUiState` and `SettingsUiState` hold none.
- `TodayUiState` still has a field of a UI class of our own outside a list of rows, against ARCH-108: `running`, a `RunningEntryUi` that holds a `SinceDay`. In `TimesheetUiState`, each `HistoryDayUi` row holds its own list of `HistoryEntryUi`.
- Every screen except the Calendar placeholder still checks or combines state in composables, against ARCH-107. Examples: `state.hasChanges && state.canSave` (Schedule), `Difference` (Today and Timesheet), `endError` (entry editor), `days.isEmpty()` (Timesheet) and `workingDays.size` (Settings).
- Every state class except `ScheduleState` is still named `XxxUiState`, in `XxxUiState.kt`, and every other ViewModel, screen, preview and test still uses `uiState`. Renaming them to `XxxState`, `XxxState.kt` and `state` is pending (ARCH-60, ARCH-106). The same two documents keep the old class names until then.
