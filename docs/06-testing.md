# Testing guide

How tests are written in BareMinimum, with templates to copy. The rules are DEV-61 to DEV-69 and DEV-81 in [DEVELOPMENT_STANDARDS.md](../DEVELOPMENT_STANDARDS.md); this guide shows how to follow them. Everything here describes the tests that exist on `main`.

## Libraries

| Library | Catalog alias | Added by |
|---|---|---|
| `kotlin-test` (`@Test`, `@BeforeTest`, `@AfterTest`, `assertEquals`, `assertFailsWith`) | `kotlin-test` | each module's `commonTest` |
| `kotlinx-coroutines-test` (`runTest`, `TestScope`, `UnconfinedTestDispatcher`, `advanceTimeBy`) | `kotlinx-coroutines-test` | each module's `commonTest` |
| `koin-test` (`verify`) | `koin-test` | the `bareminimum.koin` convention plugin |
| Konsist (reads the source of every module) | `konsist` | the `bareminimum.konsist` convention plugin, `:tools:konsist` only |

There is no mocking library, no Turbine, no Robolectric, no UI or screenshot test library and no `room-testing`. Do not add one without the developer's approval (AGENT-12, DEV-56, DEV-61).

## Where tests live

| What | Source set | Example |
|---|---|---|
| Pure rules in `core:domain` `calc` | `core/domain/src/commonTest` | `WorkedTimeTest`, `SchedulesTest`, helpers in `TestData.kt` |
| Flow helpers, `SystemTimeProvider` | `core/common/src/commonTest` | `FlowSharingTest` |
| `savedStateFlow` restore and save | `core/common/src/iosTest` | `SavedStateFlowRestoreTest` (`SavedStateFlowTest` in `commonTest` covers the cases that encode nothing) |
| Effect composables | `core/designsystem/src/iosTest` | `CollectFlowEffectTest`, run without a UI through `EffectComposition` (the Compose runtime does not run in Android host tests) |
| DataStore | `core/datastore/src/commonTest` | `SettingsDataSourceTest` (real DataStore on a temp file) |
| Repositories against Room | `core/data/src/iosTest` | `RoomRepositoriesTest` (in-memory database) |
| ViewModels | `feature/<name>/impl/src/commonTest`, in the same package as the ViewModel; tests that restore a `savedStateFlow` value go in `feature/<name>/impl/src/iosTest` | `ScheduleViewModelTestBase` and the `ScheduleViewModel…Test` classes (the reference, ARCH-103), `ScheduleViewModelRestoreTest` in `iosTest` |
| Fakes for a feature | `Fakes.kt` in that feature's `commonTest` | `feature/timer/impl/.../today/Fakes.kt` |
| Navigation | `shared/src/commonTest` | `NavigatorTest` |
| Koin graph | `shared/src/androidHostTest` | `KoinModulesVerifyTest` |
| Architecture rules | `tools/konsist/src/test` | `KoinRulesTest`, `DataLayerRulesTest`, `DomainRulesTest`, `ViewModelRulesTest` |

Test classes are named `<ClassUnderTest>Test`. Test functions are `camelCase` sentences that state the behaviour (DEV-20).

## Running tests

```bash
./gradlew verifyStandards                          # the standards checks below
./gradlew testAndroidHostTest                      # every module's commonTest and androidHostTest on the JVM
./gradlew :core:domain:testAndroidHostTest         # one module
./gradlew :core:domain:testAndroidHostTest --tests 'dev.ridill.bareminimum.core.domain.calc.WorkedTimeTest'
./gradlew iosSimulatorArm64Test                    # commonTest and iosTest on the iOS simulator (needs full Xcode)
./gradlew :core:data:iosSimulatorArm64Test         # Room repository tests only
```

`testAndroidHostTest` does not run `iosTest`, so the Room repository tests run only with `iosSimulatorArm64Test`. On a Mac without full Xcode it fails with `MissingXcodeException`; report that as "not run" (DEV-73). Reports are in `<module>/build/reports/tests/`.

## Pull request checks

GitHub Actions runs `.github/workflows/checks.yml` on every pull request, on every push to `main`, and by hand from the Actions tab. It has two jobs:

| Job | Runs on | Command |
|---|---|---|
| Standards, unit tests and Android build | Linux | `./gradlew verifyStandards testAndroidHostTest :androidApp:assembleDebug --continue` |
| iOS simulator tests | macOS with Xcode | `./gradlew iosSimulatorArm64Test --continue` |

- The jobs build only debug code, so they need no signing values or other secrets.
- A new push to a pull request cancels its older run.
- When a job fails, its test reports are attached to the run for 7 days as `android-reports` or `ios-reports`.
- The JDK in the workflow matches `gradle/gradle-daemon-jvm.properties`. Change both together.
- The checks do not replace running the commands in DEV-70 before handing over.

## Standards checks

`./gradlew verifyStandards` fails when the code breaks a rule in this table, and names the rule and the files. The root `check` task depends on it, so `./gradlew check` fails too. Only shipped code is checked, not tests.

| Task | What fails | Rule |
|---|---|---|
| `:tools:konsist:test` | A Koin definition with a lambda (`single { }`, `factory { }`, `viewModel { }`, `scoped { }`) | ARCH-30 |
| | `Flow.map` in `core:data` or `core:datastore` with no comment on the line above | ARCH-29 |
| | A Compose, AndroidX or Android import in `core:domain`; Koin, `TimeProvider` or the device clock in `calc` | ARCH-50, ARCH-53 |
| | A top-level function in `core:domain` outside `calc` | ARCH-50 |
| | A type named `XxxRules` or `XxxProblem`, or a function named `validateXxx`, outside `calc` | ARCH-17, ARCH-59 |
| | A screen's ViewModel without exactly one `StateFlow` of its state, or with another exposed hot flow | ARCH-60, ARCH-61 |
| | Two ViewModels in one screen package | ARCH-60 |
| `checkDependencyVersions` | A dependency or plugin version in a build script or in `build-logic` | ARCH-02 |
| `checkFeatureDependencies` (each feature module) | A feature module that depends on another feature's impl module | ARCH-12 |
| `checkCalcTests` | A file `Xxx.kt` in `calc` with no `XxxTest.kt` in `commonTest` | DEV-63 |

Explicit API mode is separate: the compiler reports a public declaration that does not say `public` (DEV-16).

Know the limits before you trust a green result:

- A business rule outside `calc` is found only by its name, so one called something else, as `checkBreak` was before it moved into `calc`, is not found.
- `checkCalcTests` looks at file names, not at which functions are tested.
- In a file that uses `Flow.map`, one explained `map` is enough. Konsist has no types, so it cannot tell a second `Flow.map` from a `List.map`.
- Nothing finds a public declaration that is used only inside its module.

To add a rule, add a test to the matching class in `tools/konsist` and cite the rule ID in its message. Break the rule on purpose once to see the test fail.

## Templates

### A pure rule in `core:domain` `calc`

Use the helpers in `TestData.kt`: `at(date, time, zoneId)`, `entry(...)`, `workDay(...)`, `schedule(...)` and the zone constants `BERLIN` and `KOLKATA`. Pass `now` as a fixed instant (ARCH-50).

```kotlin
package dev.ridill.bareminimum.core.domain.calc

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours

class MyRuleTest {

    private val now = at("2026-12-08", "20:00")

    @Test
    fun entryCrossingMidnightCountsOnItsStartDay() {
        val entries = listOf(entry(1, at("2026-12-08", "22:00"), at("2026-12-09", "02:00")))

        assertEquals(4.hours, myRule(entries, now))
    }

    @Test
    fun sameRuleHoldsInAnotherZone() {
        val entries = listOf(entry(1, at("2026-12-08", "22:00", KOLKATA), at("2026-12-09", "02:00", KOLKATA), KOLKATA))

        assertEquals(4.hours, myRule(entries, now))
    }
}
```

Every new rule covers at least: the normal case, an empty input, an entry crossing midnight, a running entry (`end = null`), and two named time zones (DEV-63, DEV-68).

### A ViewModel

The reference is the `ScheduleViewModel` tests (ARCH-103): the shared set-up is in `ScheduleViewModelTestBase`, with one test class per topic (load, save, back, totals). The ticker test below is taken from `TodayViewModelTimeTest`. The ViewModel's `state` uses `WhileSubscribed`, so the test collects it in `backgroundScope` for the whole test; otherwise the state never leaves its initial value.

```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class MyViewModelTest {

    private val zone = TimeZone.of("Europe/Berlin")
    private val time = FakeTimeProvider(at("2026-12-09", "14:00"), zone) // Wednesday
    private val entries = FakeTimeEntryRepository()
    private val settings = FakeSettingsRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun at(date: String, time: String): Instant =
        LocalDateTime(LocalDate.parse(date), LocalTime.parse(time)).toInstant(zone)

    /** A ViewModel whose state is collected for the rest of the test. */
    private fun TestScope.viewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ): MyViewModel {
        val viewModel = MyViewModel(savedStateHandle, entries, settings, time)
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun showsTheRunningEntry() = runTest {
        entries.add(start = at("2026-12-09", "09:00"), end = null, zone = zone)

        val state = viewModel().state.value

        assertTrue(state.isRunning)
    }

    @Test
    fun tickerAdvancesTheLiveTotal() = runTest {
        entries.add(start = at("2026-12-09", "13:00"), end = null, zone = zone)
        val viewModel = viewModel()

        time.current = at("2026-12-09", "14:00:05")
        advanceTimeBy(1.seconds)
        runCurrent()

        assertEquals(1.hours + 5.seconds, viewModel.state.value.worked)
    }
}
```

Rules this shows:

- Time moves only by setting `FakeTimeProvider.current`; the ticker is advanced with `advanceTimeBy` on the test scheduler (DEV-68).
- Every ViewModel takes a `SavedStateHandle` (ARCH-69). Build it with `SavedStateHandle()` by default, and test restoring after process death by passing a pre-filled handle, for example `SavedStateHandle(mapOf("NOTE" to "Draft"))` with the ViewModel's key (keys are named as ARCH-69 says), then checking that the state shows the saved value. For a value stored with `savedStateFlow` (not one the handle stores natively, which is pre-filled as it is), pre-fill the handle with the encoded value, for example `SavedStateHandle(mapOf("PERIOD_TYPE" to encodeToSavedState(PeriodType.MONTH)))`, because a plain `"MONTH"` does not decode. Put those tests in the feature's `iosTest`, not `commonTest`: on Android the saved state is a `Bundle`, which `testAndroidHostTest` only has as a stub, so `encodeToSavedState` and `decodeFromSavedState` throw "not mocked" there. They run with `iosSimulatorArm64Test`. A ViewModel test that only starts from the initial value and never saves stays in `commonTest`. Writing through a first ViewModel and building a second on the same handle restores nothing, since the value reaches the handle only when it saves its state.
- A text field's `TextFieldState` (ARCH-105) is typed into with `viewModel.noteState.setTextAndPlaceCursorAtEnd("Draft")`. Outside a composition nothing tells `snapshotFlow` about the change, so call `Snapshot.sendApplyNotifications()` and then `runCurrent()` before asserting. Test restoring it after process death in `iosTest`, like any saved value. `TodayViewModelRestoreTest` does this: it pre-fills the handle with `saveable(key = "NOTE_STATE", saver = TextFieldState.Saver)` and checks `noteState.text`.
- Events (snackbar, navigate back; ARCH-104) are read by collecting `viewModel.events` in `backgroundScope` into a list. `collectEvents` in `ScheduleViewModelTestBase` shows how.
- Test a failed write by making the fake fail, then checking that the state keeps the input and the error is reported. Copy `tSched034AStorageErrorKeepsTheDraftReportsItAndSaveCanBeTriedAgain` in `ScheduleViewModelSaveTest`, where the fake returns `nextSaveError`. For a repository that still throws, the entry feature's `FakeTimeEntryRepository` has a `failWrites` flag.

### A fake repository

Fakes implement the real interface from `core:domain` and keep their data in a `MutableStateFlow`, so every `observe` flow updates when a test or the ViewModel writes (DEV-61). Copy the closest existing `Fakes.kt` into the feature's `commonTest`; features cannot share test code today ([BACK-07](../BACKLOG.md#back-07)).

```kotlin
internal class FakeSettingsRepository : SettingsRepository {
    val settings = MutableStateFlow(UserSettings())

    override fun observeSettings(): Flow<UserSettings> = settings

    override suspend fun setWeekStart(day: DayOfWeek) = settings.update { it.copy(weekStart = day) }
    // ...every other method updates `settings` the same way
}
```

When a repository interface gains a method, update every fake that implements it: search for `: <Interface>` in all `commonTest` folders.

A fake must keep the rules the real repository enforces when a ViewModel relies on them. For example `FakeTimeEntryRepository.clockIn` returns `TimeEntryError.AlreadyRunning` when an entry is running, like the real one.

### A repository against Room (iOS simulator)

Shape taken from `RoomRepositoriesTest`. Use a fixed zone and build instants from local dates and times.

```kotlin
class MyRepositoryTest {

    private val zone = TimeZone.of("Europe/Berlin")
    private val database = Room.inMemoryDatabaseBuilder<BareMinimumDatabase>().build(Dispatchers.IO)
    private val entries = OfflineTimeEntryRepository(database.timeEntryDao())

    @AfterTest
    fun closeDatabase() = database.close()

    private fun at(date: String, hour: Int, minute: Int = 0): Instant =
        LocalDateTime(LocalDate.parse(date), LocalTime(hour, minute)).toInstant(zone)

    @Test
    fun onlyOneEntryRuns() = runTest {
        entries.clockIn(at("2026-12-08", 9), zone)

        assertIs<Result.Error<*, TimeEntryError>>(entries.clockIn(at("2026-12-08", 10), zone))
    }
}
```

`build(Dispatchers.IO)` is the shared builder extension from `core:database`, the same one the app uses, so tests run with the bundled SQLite driver.

Cover for each repository method: the happy path, each typed rejection (`InvalidEntryException`, `EntryAlreadyRunningException`, `Result.Error` with each `ScheduleError`), and that flows emit the change.

To test a storage error, wrap the real DAO in one whose write throws `SQLiteException`, as `OfflineWorkScheduleRepositoryTest` does. Closing the database does not work there: Room then cancels the call, and that repository rethrows a cancellation instead of returning an error (DEV-86, DEV-87). `OfflineTimeEntryRepository` is the exception (TECH-TODAY-016): its `storing` turns that cancellation into `Error(Storage)`, so T-TODAY-089 in `RoomRepositoriesTest` closes the database to test the `Storage` error.

### DataStore settings

Shape taken from `SettingsDataSourceTest`: a real DataStore on a unique file in the temp directory, scoped to `backgroundScope`.

```kotlin
private fun TestScope.dataSource(): SettingsDataSource {
    val file = FileSystem.SYSTEM_TEMPORARY_DIRECTORY /
        "settings-test-${Random.nextLong().toULong()}.preferences_pb"
    val dataStore = PreferenceDataStoreFactory.createWithPath(scope = backgroundScope, produceFile = { file })
    return SettingsDataSource(dataStore)
}
```

A new setting adds a case for its default and for a stored value. Never change an existing key name (DEV-49).

### A database migration

There is no migration yet: the database is at version 1. The first schema change needs a migration test that creates the database at the old version from the exported schema, runs the migration and checks the data (DEV-41). Room's `MigrationTestHelper` from `androidx.room:room-testing` does this on both Android and native targets, but that library is not in the catalog yet. Ask the developer before adding it (AGENT-12), then add a test that:

1. Creates the database at version N with data in every table.
2. Runs the migration to N+1 with `runMigrationsAndValidate`.
3. Asserts every existing row survived with the right values, including running entries, soft-deleted entries and every schedule version.

### Navigation and Koin

- Back stack behaviour is tested in `NavigatorTest` against a plain `NavigationState`, without Compose. A change to tabs, back handling, pushing the editor or when the bar shows adds or updates a case there (DEV-69).
- `KoinModulesVerifyTest` runs `verify()` on `sharedModule` and `platformModule`. A ViewModel that takes a route through `parametersOf` adds the route class to `extraTypes`, and `SavedStateHandle` (ARCH-69) is listed there too; a new platform type, like `Context`, too (ARCH-35).

## Checklist for a change

- New or changed logic has tests in the same branch, written first for a bug fix (DEV-62, DEV-66).
- No test was deleted, skipped or loosened (DEV-67).
- No `Clock.System`, device zone, real delay or random data affects an assertion (DEV-68).
- Fakes updated for every interface change.
- `./gradlew testAndroidHostTest` passes; `./gradlew iosSimulatorArm64Test` passes or is reported as not run with the reason (DEV-70, DEV-73).
