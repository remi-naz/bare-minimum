# BareMinimum development standards

The rules for changing code in BareMinimum: attribution, git, style, naming, resources, stored data, privacy, dependencies, errors, tests and verification, then step-by-step recipes for common changes. Read [CLAUDE.md](CLAUDE.md) first; the architecture rules are in [ARCHITECTURE.md](ARCHITECTURE.md) and the Compose UI rules in [UI_STANDARDS.md](UI_STANDARDS.md).

## How to read the rules

- Each rule starts on its own line with a bold ID, for example **DEV-12**. `DEV-` IDs are numbered in order through the document. An ID is the document's prefix, a hyphen and a number padded to at least two digits (`AGENT-03`, `ARCH-05`, `DEV-12`, `ARCH-100`).
- "Must" and "never" are hard rules. "Prefer" means follow it unless there is a clear reason, and state the reason in the change. A rule written as a plain instruction or fact ("Branch names are ...") is a hard rule too.
- IDs are never renumbered or reused. A new rule takes the next free number (the highest `DEV-` ID plus one), even if it sits in an earlier section. A rule that no longer applies is marked *(retired)* and kept, with one line saying when and what replaced it; its old wording is in git history.
- Rules cite each other by ID where they overlap. `AGENT-` IDs are in [CLAUDE.md](CLAUDE.md), `ARCH-` IDs in [ARCHITECTURE.md](ARCHITECTURE.md) and `UI-` IDs in [UI_STANDARDS.md](UI_STANDARDS.md).

## 1. Attribution

**DEV-01** Never add attribution for AI agents or tools anywhere: no `Co-Authored-By` trailers, `Claude-Session` lines, "Generated with" lines or similar in commit messages, pull request text, docs, code comments, code or resources.

**DEV-02** Commits are made as the developer's own git identity. This repository sets its own `user.name`, `user.email` and SSH signing key in `.git/config` (shared by every worktree); never change git config, global or local, and never bypass commit signing.

**DEV-84** Agents run every git command that commits, fetches or pushes through the developer's own git, in their checkout or a worktree of it, so the developer's credentials, identity and signing key are used. Never commit or push from another machine, container or account, with another token, or with `-c` overrides of identity or signing. Every commit must be signed: `git cat-file -p <commit>` shows a `gpgsig` header for each commit on the branch before it is pushed. The repository's `.git/config` sets `commit.gpgsign=true`, `gpg.format=ssh` and the signing key (DEV-02).

## 2. Branches, commits and pull requests

History so far: one branch per piece of work, merged into `main` through a GitHub pull request with a merge commit ("Merge pull request #17 from remi-naz/refactor/viewmodel-plain-flows"). Branch prefixes used: `feature/`, `fix/`, `refactor/`, `docs/`, `release/`. Commit titles are short imperative sentences, usually with an area prefix ("Schedule: apply edits from the start of the current week", "Timer: Today screen with ViewModel, Koin module, navigation entry and tests"), and a plain body when the change needs explaining.

**DEV-03** The developer owns all branches and decides what is merged. Work happens on a branch created from the latest `main`, never on `main` itself.

**DEV-04** Branch names are `<type>/<short-kebab-description>`, with type one of `feature`, `fix`, `refactor`, `docs`, `release`, `chore`. Example: `fix/clock-out-crash`.

**DEV-05** *(retired 2026-12-25)* Replaced by DEV-89.

**DEV-89** Never push to `main`, and never rewrite history that has reached `main`, unless the developer asks for it. An agent may rewrite and force-push a work branch that has not reached `main`, such as after a rebase (DEV-82) or after folding a change into a commit (DEV-88). It always uses `git push --force-with-lease`, never plain `--force`.

**DEV-90** Clean up a branch as soon as its pull request is merged into `main`, without being asked. Remove its worktree (`git worktree remove`), then its local branch (`git branch -D`, because a squash merge leaves the branch looking unmerged). First check that every commit's content is in `main`. Never remove a branch or worktree that holds uncommitted changes or work that is not in `main`. Never touch the branch checked out in the main folder, or a remote branch, unless the developer asks for it. Report what was removed, with the branch tips, so the developer can recover them.

**DEV-06** Only the developer opens, merges, closes or comments on pull requests. Agents never do (AGENT-25): that would need a `gh` login on the developer's machine. The Version bump workflow opens and merges its own pull request, when the developer runs it.

**DEV-82** After committing, the agent always pushes the work branch and gives the developer the GitHub link to create the pull request, so the code can be found on GitHub. It does not ask in chat or wait for a reply before pushing: the tool's permission prompt is the developer's approval. Before giving the link to create the pull request, it runs `git fetch origin` and rebases the branch onto the target branch (`main` unless the developer named another): `git rebase origin/<target>`. It resolves conflicts only when the right result is clear, then builds and runs the tests again; otherwise it runs `git rebase --abort` and tells the developer which files conflict. It pushes with `git push -u origin <branch>` the first time; if the branch was already pushed and the rebase rewrote it, it uses `git push --force-with-lease`. The developer raises the pull request (DEV-06). Once it is merged, DEV-90 applies. Never push `main` unless the developer asks for it (DEV-89), and never use plain `--force`.

**DEV-07** *(retired 2026-12-25)* Replaced by DEV-88.

**DEV-88** Keep a branch's commits few: aim for one commit per pull request. One code commit plus one `docs:` commit (DEV-77) is also fine. Every commit builds, passes the tests and holds no unrelated changes. Fold a follow-up change into the commit it belongs to while the branch has not reached `main`, including a change the developer asks for after the commit. Use `git commit --amend` for the last commit, or `git commit --fixup <commit>` and `git rebase --autosquash` for an earlier one, then push with `git push --force-with-lease` (DEV-89). Make a separate commit only for a change that may need reverting on its own, such as a risky or uncertain step, and say why in its body.

**DEV-08** Commit message format: a title of at most 72 characters, imperative, starting with the area (`Timer:`, `Timesheet:`, `Entry:`, `Settings:`, `Schedule:`, `Calendar:`, `Domain:`, `Data:`, `Database:`, `Design system:`, `Shell:`, `Build:`, `Release:`), or `docs:` for a commit that changes only documentation (DEV-77). Then a blank line and a plain-English body that says what changed and why, when that is not obvious. No attribution (DEV-01), no ticket noise, no emoji.

**DEV-09** Pull request titles use the same type as the branch: `feat: ...`, `fix: ...`, `refactor: ...`, `docs: ...`, `release: ...`, `chore: ...`, followed by a short summary in sentence case.

**DEV-10** A pull request description lists: what changed and why; behaviour changes the user will notice; stored-data changes and their migration (DEV-38 to DEV-50); tests added or updated; the commands run and their results; device checks done; the rule IDs it relies on and any approved exceptions (DEV-76); doc changes.

**DEV-11** Never change version numbers (`versionCode`, `versionName` in `androidApp/build.gradle.kts`; `MARKETING_VERSION`, `CURRENT_PROJECT_VERSION` in `iosApp/Configuration/Config.xcconfig`) or create tags by hand. The Version bump workflow does both, and only the developer runs it. An agent changes them only when the developer asks for it. Releases follow [docs/05-release.md](docs/05-release.md): a tag on a commit on `main`, named `v` plus the `versionName`, such as `v1.0.0-alpha04`. `versionName` itself has no `v`. The tags `1.0.0-alpha01` to `1.0.0-alpha03` came before this and stay as they are.

**DEV-96** Every release tag must be an annotated tag with a signature that GitHub shows as "Verified". The Version bump workflow signs the tags it makes. A tag made by hand uses `git tag -s`, never `git tag -a`, because signing commits does not sign tags. Never build or release from a `v` tag that is not verified; Build release stops on one.

**DEV-12** Never commit secrets or machine files: `local.properties`, `*.jks`, `*.keystore`, `keystore/`, `keystore.properties`, `google-services.json`, `fastlane/play-service-account.json`, build outputs, `.idea/`, `.DS_Store`. They are in `.gitignore`; keep it that way.

## 3. Language and code style

**DEV-13** Kotlin only in shared code, following the official Kotlin code style (`kotlin.code.style=official`): 4-space indents, trailing commas in multi-line parameter and argument lists, named arguments where a call has several values of the same type.

**DEV-14** Prefer immutable data: `val`, `data class` with `copy`, read-only `List`/`Map`/`Set`. Mutable state lives only in ViewModels: in their `SavedStateHandle`, as a flow from `getStateFlow` (written with `savedStateHandle[key] = value`) or `savedStateFlow` (ARCH-69), or in a private `MutableStateFlow` for in-flight flags such as a busy flag (ARCH-64). A text field's text is a `TextFieldState` in the ViewModel (ARCH-105).

**DEV-85** Update a `MutableStateFlow` only with `update { }`, as in `flow.update { it.copy(weekStart = day) }` or `isBusy.update { false }`; never assign `flow.value = ...`. This covers ViewModels, the `MutableStateFlow` from `savedStateFlow` (ARCH-69) and test fakes (DEV-61). A guarded write with `compareAndSet`, as in the ARCH-65 busy flag, is also allowed. Reading `.value` is fine. Why: `update` applies the change atomically, so concurrent writers cannot overwrite each other's changes.

**DEV-97** A ViewModel value of a primitive type or any other type `SavedStateHandle` stores natively (`String`, `Boolean`, `Int`, `Long`, `Float`, `Double`, and their nullable forms such as `Long?` or `String?`) is read with `savedStateHandle.getStateFlow(KEY, initial)` and written with `savedStateHandle[KEY] = newValue`. The `savedStateFlow` helper is only for classes the handle cannot store, such as our own `@Serializable` types, enums and `kotlinx-datetime` values (ARCH-69). Never use `savedStateFlow` for a value the handle stores natively, and never use both for one key. A write through the handle is not a `MutableStateFlow` write, so DEV-85 does not apply to it. Why: the handle encodes its own types on every platform, so a helper adds encoding code and a second source of truth for no gain.

**DEV-15** Use `sealed interface` for intents, events and problem types, and `data object` for members without fields. Use exhaustive `when` without an `else` branch on sealed types and enums, so a new member is a compile error.

**DEV-93** A `when` that does something must wrap every branch body in braces, even a single call: `is TodayIntent.OnClockOutClick -> { clockOut() }`, never `is TodayIntent.OnClockOutClick -> clockOut()`. This covers every `when` whose result is not used: handling intents and events, updating state, drawing, and showing composables. A `when` that gives a value back may leave the braces out: one that is assigned, returned, passed as an argument, or the last expression of a lambda whose result is used. For example, `DayField.Start -> timing.start` is fine inside `val time = when (field) { ... }`.

**DEV-94** Destructuring by position must use square brackets, never parentheses: `val [hours, minutes] = duration.hoursAndMinutes()`, not `val (hours, minutes) = ...`. This also covers lambda parameters (`.filter { [start, end] -> end > start }`, `mapValues { [_, stack] -> ... }`) and `for` loops (`for ([start, end] in intervals)`). Skip a value you don't need with `_` inside the brackets. Why: since Kotlin 2.5 the brackets are the positional syntax, and Kotlin plans to make the parenthesized form match by property name, which would silently change what `val (a, b)` reads. BACK-35 lists the code that still uses parentheses.

**DEV-95** Keep private functions and extension functions to a minimum with "1-2-refactor". Write logic inline the first and second time it appears. When a third place needs it, move it into one shared function and use that in all three. Only places in production code count, not tests or previews. A helper with one or two call sites must be inlined, including a ViewModel function that handles a single intent. To make a long block readable, use named values, not a new function.

Put the shared function in the narrowest place all its callers can reach:

- One file: `private` in that file.
- Several files of a module: `internal`, in a file named after its topic.
- Several modules: public (DEV-16) in `core:designsystem` for UI, otherwise `core:common`. Check ARCH-100 first.

These are allowed from the first use:

- Business rules in `core:domain` `calc` (ARCH-50).
- Functions another rule asks for, such as mappers (DEV-19), screen sections (UI-16) and previews (UI-18).
- Functions with their own unit tests, such as `breakWheelValues`.

BACK-36 lists the code that does not follow this yet.

**DEV-16** Every declaration starts out `internal` (or `private`): classes, objects, interfaces, top-level and extension functions, composables, properties, constants, typealiases, Koin module `val`s, `expect`/`actual` pairs and test classes. Make a declaration public only when something outside its module uses it: another Gradle module (domain interfaces, models and exceptions, rules in `core.domain.calc` that features call, route keys and `xxxNavKeys()`, `xxxEntries(...)`, Koin modules other modules include, DAOs, entities and the database used by `core:data`, theme and shared components used by features, `App()` used by `androidApp`); Swift through the exported framework (`MainViewController`); the Android manifest or platform reflection (`BareMinimumApplication`, `MainActivity`); or Gradle (convention plugin classes registered in `build-logic`'s `gradlePlugin { }`). A shared building block that a `core` module creates for other modules to use (such as `Result` and `RootError` in `core:common`) may be public from the start, before anything outside the module uses it. When a declaration becomes used outside its module, make it public in the same change; when its last outside use goes, make it `internal` again. A public declaration may stay public when its signature exposes it to another module (an entity in the type of a public DAO method or relation, a model returned by a public function). Test source sets of the same module can see `internal` declarations, so tests are no reason to make anything public. An `expect` and its `actual`s have the same visibility. A public declaration must say `public` and declare its type: explicit API mode is on in every KMP module, so leaving out both `public` and `internal` is a compile error. Whether something outside the module uses it is still checked by hand. A public function or property must not expose an `internal` type; make it `internal` too.

**DEV-17** Every public declaration, and every declaration that has a "why" comment under DEV-83, has a short KDoc that says what it is and any rule it enforces, in the style of the existing code ("`(end ?: now) - start`, never negative."). Every other comment follows DEV-83. No commented-out code and no `TODO` without the developer's agreement.

**DEV-83** Comments must explain why, never what. Never write a comment that restates what the code does (`// save the entry`, `// loop over the days`, `// return the result`), and never write a KDoc that only repeats the declaration's name. Make the code say what it does instead: clear names, named values and types. If a block seems to need a "what" comment, rename things or use named values until it does not. Extract a function only as DEV-95 allows. Write a comment when the reason is not visible in the code: an edge case the code has to handle (an entry crossing midnight, a daylight saving gap, a schedule version starting on the same day), a platform or library quirk and what it works around, or a choice that looks wrong but is deliberate. Every such weird case that the code ends up handling must have its "why" comment, so nobody "fixes" it later. KDoc under DEV-17 states a declaration's contract (what it is, its rules, units and edge cases), not how its body works.

**DEV-18** Use the time types from the stack: `kotlin.time.Instant`, `Duration`, `kotlinx.datetime.LocalDate`, `LocalTime`, `LocalDateTime`, `TimeZone`, `DayOfWeek`. Never `Long` milliseconds or strings outside entities, route keys and mappers.

## 4. Naming

**DEV-19** Name classes, files and packages by their role as in this table. Files are named after their main declaration.

| Role | Name | Package or place |
|---|---|---|
| Domain model | `TimeEntry`, `WorkSchedule` (no suffix) | `core.model` |
| Pure rule | top-level function or extension (`workedTime`, `TimeEntry.duration`) in a topic file (`WorkedTime.kt`) | `core.domain.calc` |
| Limits and defaults | `object EntryRules`, `object ScheduleDefaults` | `core.domain.calc` |
| Validation problem | `sealed interface XxxProblem` | `core.domain.calc` |
| Repository interface | `XxxRepository` | `core.domain.repository` |
| Repository exception | `XxxException` in the interface's file | `core.domain.repository` |
| Use case | `XxxUseCase` with `operator fun invoke` | `core.domain.usecase` |
| Repository implementation | `OfflineXxxRepository` | `core.data.repository` |
| Mapper | internal `toModel()` / `toEntity()` in `XxxMapper.kt` | `core.data.mapper` |
| Room entity | `XxxEntity`; relation `XxxWithYyy` (`ScheduleWithDays`) | `core.database.entity` |
| DAO | `interface XxxDao` (ARCH-87) | `core.database.dao` |
| DataStore access | `XxxDataSource` | `core.datastore` |
| Koin module | `val xxxModule`; platform `val xxxPlatformModule` | `<module>.di`, file `XxxModule.kt` |
| Route key | `XxxRoute` (`@Serializable`, `NavKey`) | `feature.<name>.api` |
| Route registration | `fun PolymorphicModuleBuilder<NavKey>.xxxNavKeys()` | `feature.<name>.api` |
| Entry provider | `fun EntryProviderScope<NavKey>.xxxEntries(...)` in `XxxEntry.kt` | `feature.<name>.impl.navigation` |
| ViewModel | `internal class XxxViewModel` | `feature.<name>.impl.<screen>` |
| UI state, intents, events | `XxxState`, `XxxIntent`, `XxxEvent` in `XxxState.kt`; the state property and parameter are named `state` (ARCH-60); intent members per ARCH-102; `eventChannel` and `events` per ARCH-104 | `feature.<name>.impl.<screen>` |
| UI model | `XxxUi` (`TodayEntryUi`, `OverlapUi`, `DayBarUi`) | `feature.<name>.impl.<screen>` |
| Screen content | `private fun XxxScreenContent(state, onIntent, ..., modifier)` (UI-26) | same file as the route composable |
| Route composable | `internal fun XxxRoute(viewModel, ..., modifier)` in `XxxScreen.kt` (UI-27) (`TodayRoute`, `SettingsHomeRoute`, `ScheduleEditorRoute`, `TimesheetHistoryRoute`); `XxxDestination` when `XxxRoute` would clash with a route key (`EntryEditorDestination`) | `feature.<name>.impl.<screen>` |
| Preview | `private fun XxxScreenContentPreview()` by default (UI-18); `private fun XxxScreen<State>Preview()` for each other state (`TodayScreenLoadingPreview`) | same file as the route composable |
| Shared composable | `PascalCase` noun (`DurationText`, `ProgressMeter`) | `core.designsystem.component` |
| Theme | `BareMinimumTheme`, `XxxColors`, `BareMinimumShapes` | `core.designsystem.theme` |
| Test class | `XxxTest` for the class or file it tests | same package, test source set |
| Test fake | `FakeXxx` in `Fakes.kt` | test source set of the module that uses it |

**DEV-20** Test functions are `camelCase` sentences that state the behaviour (`entryCrossingMidnightCountsWholeOnItsStartDay`, `failedSaveKeepsTheEditsAndReportsIt`), not `test1` or `testSave`.

## 5. Dependency injection

**DEV-21** Follow ARCH-30 to ARCH-35: `singleOf`/`factoryOf`/`viewModelOf` with constructor references, one `xxxModule` per module in `di`, included in `sharedModule` or `platformModule`, and a passing `KoinModulesVerifyTest`.

**DEV-22** Classes receive their dependencies through the constructor. Never call `KoinPlatform.getKoin()`, `get()` or `inject()` from a class; ViewModels come only from `koinViewModel()` in the navigation entry, which passes them to the route composable (UI-27).

## 6. UI conventions, previews, messages and accessibility

These rules moved to [UI_STANDARDS.md](UI_STANDARDS.md) on 2026-12-17; their IDs are kept as pointers.

**DEV-23** *(moved)* Now UI-27 in [UI_STANDARDS.md](UI_STANDARDS.md). It moved to UI-15 first, which UI-27 replaced on 2026-12-23.

**DEV-24** *(moved)* Now UI-18 in [UI_STANDARDS.md](UI_STANDARDS.md).

**DEV-25** *(moved)* Now UI-19 in [UI_STANDARDS.md](UI_STANDARDS.md).

**DEV-26** *(moved)* Now UI-20 in [UI_STANDARDS.md](UI_STANDARDS.md).

**DEV-27** *(moved)* Now UI-21 in [UI_STANDARDS.md](UI_STANDARDS.md).

**DEV-28** *(moved)* Now UI-22 in [UI_STANDARDS.md](UI_STANDARDS.md).

**DEV-29** *(moved)* Now UI-23 in [UI_STANDARDS.md](UI_STANDARDS.md).

**DEV-30** *(moved)* Now UI-24 in [UI_STANDARDS.md](UI_STANDARDS.md).

**DEV-31** *(moved)* Now UI-02 (colour and shape), UI-06 and UI-07 (spacing and sizes) in [UI_STANDARDS.md](UI_STANDARDS.md).

## 7. Strings, resources, icons and formatting

**DEV-32** All user-visible text must come from Compose resources in the module's `src/commonMain/composeResources/values/strings.xml`, read with `stringResource(Res.string.xxx)` in composables. Snackbars take the `Res.string.xxx` itself (UI-28). Never hard-code user-visible text in Kotlin.

**DEV-33** String keys are `snake_case` and start with the screen or feature prefix: `today_`, `timesheet_`, `entry_`, `settings_`, `schedule_`, `calendar_`, `tab_` (shell), and shared formatting keys `day_short_*`, `month_short_*`, `duration_*`. Use `%1$s` / `%1$d` positional arguments and `<plurals>` for counts. Use typographic apostrophes and dashes as the existing strings do (`Couldn’t`, `–`).

**DEV-34** Each module has its own `Res` class: feature impl modules in `dev.ridill.bareminimum.feature.<name>.impl.generated.resources` (set by `bareminimum.feature.impl`), the design system in `dev.ridill.bareminimum.core.designsystem.generated.resources`, the shell in `bareminimum.shared.generated.resources`. Strings belong to the module that shows them; text inside a shared component belongs to `core:designsystem`.

**DEV-35** English is the only language; there are no `values-*` folders. Keep every string in resources so translations can be added later, and never build sentences by concatenating strings in code.

**DEV-36** Icons are vector drawables named `ic_<name>.xml` in the module's `composeResources/drawable/`, loaded with `painterResource(Res.drawable.ic_xxx)`. App launcher icons live in `androidApp/src/main/res/mipmap-*` and `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset`; change them only when asked.

**DEV-37** Time of day shows as 24-hour `HH:mm` (`LocalTime.Format { hour(); char(':'); minute() }`), dates as "Wed, Dec 9, 2026" built from string resources, durations as `5h 48m` through `formatDuration`, with `TabularFigures` for numbers that tick.

## 8. Stored data that must never break existing installs

Users have real data on their devices from release `1.0.0-alpha01` on. Everything below is read back by installed apps. If any of it changes without a migration, existing users lose data or the app crashes on launch. If a Room `version` is raised without a migration, Room throws when the database opens and the app crashes at every launch until a fixed build ships (nothing is deleted, because there is no destructive fallback, ARCH-82).

**DEV-38** The Android application id `dev.ridill.bareminimum` and the iOS bundle id `dev.ridill.bareminimum.BareMinimum$(TEAM_ID)` must never change: a new id is a new app and users lose their data.

**DEV-39** The Android component class names `dev.ridill.bareminimum.BareMinimumApplication` and `dev.ridill.bareminimum.MainActivity` must not change or move: the manifest, launcher and pinned shortcuts refer to them.

**DEV-40** The database file name `bareminimum.db` (`BareMinimumDatabase.NAME`) and its location (Android `getDatabasePath`, iOS Documents directory) must never change.

**DEV-41** Any change to an entity, table, column, index or foreign key is a schema change and must follow ARCH-82 (raise the version, add a migration, commit the new schema JSON, add a migration test under DEV-64, never a destructive fallback). Existing schema JSON files in `core/database/schemas/` must never be edited or deleted.

**DEV-42** Table and column names (`time_entry`, `work_schedule`, `work_day` and every column in [docs/03-data-model.md](docs/03-data-model.md)) must not be renamed without a migration that copies the data.

**DEV-43** Instant columns keep the format in ARCH-81, and `zone_id` stays an IANA zone id string.

**DEV-44** `local_date` and `effective_from` keep the date format in ARCH-81. `local_date` must always be derived from the start instant in the entry's own zone (`localDateOf(start, zoneId)` in `TimeEntry.toEntity()`), on every write.

**DEV-45** `source` stores the `EntrySource` enum `name` and is read back with `EntrySource.valueOf`. Never rename or remove `PUNCH` or `MANUAL`: an unknown name throws while reading and breaks every screen that loads entries. Add new values only with a plan for older stored rows.

**DEV-46** `work_day` keeps the day, time and boolean formats in ARCH-81, and exactly 7 rows per schedule version.

**DEV-47** `ScheduleDefaults.EffectiveFrom` (2000-01-01) is stored as the first schedule version on every install, and `TodayViewModel` compares against it to decide whether to show the "Set your work hours" hint. Never change it.

**DEV-48** Soft delete stays `deleted_at_epoch_ms` set on the row and purged at the next launch. Names that the operating system stores for future background work, notification channels, intent actions, deep links or shortcuts must also never change once shipped; there are none yet (ARCH-91).

**DEV-49** The DataStore file `bareminimum.preferences_pb`, its location (Android `filesDir`, iOS Documents directory) and its keys and types (`week_start` Int ISO day number, `remind_clock_in_after_min` Int, `remind_clock_out_after_min` Int) must never change. A new setting is a new key; a changed meaning is a new key plus code that reads the old one.

**DEV-50** Route keys are saved in the navigation saved state by their serial name (the class's fully qualified name) and fields. Do not rename, move or change the fields of a route key without checking that restoring after process death still works; prefer adding a new optional field with a default.

## 9. Privacy and security

**DEV-51** The privacy policy (`docs/privacy/index.html`, published to GitHub Pages by `.github/workflows/static.yml` at https://remi-naz.github.io/bare-minimum/privacy/) promises that the app collects and sends nothing, has no servers, requests no internet access and no device permissions. Any change that stores, sends or asks for something new (a permission, notifications, export, network access, backup rules) must update that page and its "Last updated" date in the same branch, with the developer's approval.

**DEV-52** Never add Android permissions or iOS usage descriptions (`Info.plist`) without the developer's approval and DEV-51.

**DEV-53** Only `docs/privacy/` is published. Never move other docs into a published folder, change the Pages workflow to publish more, or put internal notes in `docs/privacy/`.

**DEV-54** User data stays on the device. Never send entries, notes or settings anywhere, and never add analytics, crash reporting or remote config without approval (ARCH-04).

**DEV-55** Signing values live only in `local.properties` (`release.storeFile`, `release.storePassword`, `release.keyAlias`, `release.keyPassword`) or the `BAREMINIMUM_STORE_FILE`, `BAREMINIMUM_STORE_PASSWORD`, `BAREMINIMUM_KEY_ALIAS`, `BAREMINIMUM_KEY_PASSWORD` environment variables. The release workflow reads them from the repository's GitHub Actions secrets ([docs/05-release.md](docs/05-release.md)). Never print, copy, commit or move them, and never touch the upload keystore.

## 10. Dependencies and build

**DEV-56** Ask the developer before adding, removing or upgrading any library, plugin or Gradle, AGP, Kotlin or SDK version (AGENT-12). A Ruby tool such as fastlane goes in the `Gemfile`; anything else that is approved goes in `gradle/libs.versions.toml` only (ARCH-02). Pick its version as ARCH-02 says, check it supports Android and both iOS targets, and say in the handover why it was needed.

**DEV-57** Build logic changes go in `build-logic/convention` (ARCH-03). Keep the configuration cache working: no `project` access at execution time and no reading files outside providers in build scripts.

## 11. Errors and logging

**DEV-58** There is no logging or crash reporting. Do not add `println`, platform logging or a logging library to shipped code; ask first if diagnostics are needed (ARCH-94). Never log entry times, notes or settings.

**DEV-59** Errors flow as typed exceptions from repositories (ARCH-23) and are caught in ViewModels (ARCH-65): rethrow `CancellationException`, map the failure to an event (ARCH-104), show a snackbar. Never swallow an exception silently except where the code says why (the launch housekeeping in `initKoin`).

**DEV-86** Every repository method that can fail must return `Result<D, E>` from `core:common` (`result/Result.kt`) and never throw to report that failure. Failures include a rejected write, a conflict such as an entry already running, and a storage error. It returns `Result.Success(data)`, or `Result.Error(error, message)` with `message` a plain `String`, where `error` is a `RootError` type. A feature can define its own errors, such as `sealed interface TimeEntryError : RootError`. They are declared in `core:domain`, in the same file as the repository interface that returns them. The ViewModel can then read `error` and react to each case, with an exhaustive `when` (DEV-15). A method with nothing to return uses `Result<Unit, E>`. `CancellationException` is always rethrown, never turned into a `Result.Error`. Where ARCH-23, ARCH-25 or DEV-59 says a repository throws a typed exception, this rule wins. Two repositories do not follow it yet ([BACK-04](BACKLOG.md#back-04)).

**DEV-87** Every `try`/`catch` inside a `suspend fun` or a coroutine block (`launch`, `async`, `flow { }`) that catches `Exception` or `Throwable` must rethrow `CancellationException` first: `catch (e: CancellationException) { throw e }`, placed before the broader catch. The same goes for `runCatching` in a coroutine, which catches cancellation too; use `try`/`catch` there instead. Why: cancellation is thrown as an exception, so swallowing it leaves a cancelled coroutine running, and a screen that is closed keeps working. This applies to DEV-59, ARCH-65 and DEV-86. There is no shared helper, because each catch site handles failures its own way.

**DEV-60** Use `require` / `requireNotNull` for programming errors and invalid arguments, never for conditions the user can cause; those get a typed problem or exception.

## 12. Tests

Tests live next to the code they cover: `src/commonTest/kotlin/<same package>/` for common code (runs as Android host tests and iOS simulator tests), `core/data/src/iosTest` for repository tests on an in-memory Room database, `shared/src/androidHostTest` for `KoinModulesVerifyTest`. Frameworks: `kotlin.test` (`@Test`, `assertEquals`, `assertFailsWith`), `kotlinx-coroutines-test` (`runTest`, `runCurrent`, `UnconfinedTestDispatcher`, `Dispatchers.setMain`), `koin-test` (`verify`). There is no mocking library; tests use hand-written fakes (`FakeTimeProvider`, `FakeTimeEntryRepository`, `FakeWorkScheduleRepository`, `FakeSettingsRepository`) in each feature module's `commonTest`, and domain tests build data with helpers in `core/domain/src/commonTest/.../calc/TestData.kt` (`at(date, time, zoneId)`, `entry(...)`, `workDay(...)`).

**DEV-61** Prefer fakes that implement the real interface over mocks. Do not add a mocking library. A fake keeps state in a `MutableStateFlow` so flows update like the real repository, and can be told to fail (`failWrites`).

**DEV-62** New logic must come with tests in the same branch. Every behaviour change must add or update the tests that cover it.

**DEV-63** Every function in `core:domain` `calc` must have `commonTest` coverage, including day attribution, midnight crossing, overlaps, schedule versions and time zone cases (use at least two zones, as the tests do with `Europe/Berlin` and `Asia/Kolkata`).

**DEV-64** Every repository behaviour must be tested against an in-memory Room database in `core/data/src/iosTest` (`Room.inMemoryDatabaseBuilder<BareMinimumDatabase>().build(Dispatchers.IO)`). Every database migration must have a test that opens the old schema with data and checks the data after migrating. `SettingsDataSource` is tested against a temporary file in `core/datastore` `commonTest`.

**DEV-65** Every ViewModel must be tested in its feature's `commonTest` with fakes and a `FakeTimeProvider`: set `Dispatchers.setMain(UnconfinedTestDispatcher())` in `@BeforeTest` and `resetMain()` in `@AfterTest`, collect `state` and `events` in `backgroundScope`, and assert on state and the list of events.

**DEV-66** Every bug fix must start with a test that fails without the fix, committed with the fix.

**DEV-67** Never delete, skip (`@Ignore`), weaken (looser assertions, removed cases) or rewrite a test to make it pass. If a test is wrong, say why and get the developer's approval before changing it.

**DEV-68** Tests must be deterministic: no `Clock.System`, real time zones from the device, real delays or random data that affects assertions. Use `FakeTimeProvider` with fixed instants and named zones, `runTest` virtual time, and unique temporary files.

**DEV-69** Navigation behaviour changes update `NavigatorTest`; Koin changes must keep `KoinModulesVerifyTest` passing (ARCH-35).

## 13. Verification before handing over

**DEV-70** Before handing over, run and report the result of each command from the worktree or checkout you changed:

```bash
./gradlew verifyStandards
./gradlew testAndroidHostTest
./gradlew :androidApp:assembleDebug
./gradlew compileKotlinIosSimulatorArm64
./gradlew iosSimulatorArm64Test
```

`iosSimulatorArm64Test` and linking the iOS framework need a full Xcode install; with only the Command Line Tools they fail with `MissingXcodeException`. If that happens, say the iOS tests were not run and why (the repository tests in `core/data/src/iosTest` run only there).

**DEV-71** When a change touches the release build (dependencies, R8, resources, signing, anything reflective such as serialization or Room), also run `./gradlew :androidApp:bundleRelease` (or `assembleRelease`) and report whether it was signed.

**DEV-72** When a change is visible on screen, install it (`./gradlew :androidApp:installDebug`) and check it on an Android device or emulator in light and dark theme, phone and wide width where layout differs, and say what was checked. For a release build, smoke test as in [docs/05-release.md](docs/05-release.md): clock in and out, all four tabs, the schedule editor, the entry editor and a rotation. If a device check was not possible, say so.

**DEV-73** Report results honestly: say which commands passed, which failed with the error, and which were not run and why. Never claim a check that was not done.

## 14. These documents

**DEV-74** Every code change must follow every rule in [CLAUDE.md](CLAUDE.md), [ARCHITECTURE.md](ARCHITECTURE.md), this document, [UI_STANDARDS.md](UI_STANDARDS.md) and the product docs in [docs/](docs/README.md). For behaviour, the source of truth is the spec in `docs/specs/` that covers it, unless it is still a draft. Otherwise it is the product spec ([docs/01-product-spec.md](docs/01-product-spec.md)), which wins over the design prototype until a conflict is resolved. A rule is written in one place only: when a spec is approved, remove the rules it covers from the product spec and [docs/04-screens.md](docs/04-screens.md), and link to the spec instead.

**DEV-75** If a change makes any doc wrong or incomplete (including `docs/01` to `docs/05`, `docs/design/README.md`, `docs/privacy/index.html` and `README.md`), update the doc in the same branch.

**DEV-76** An exception to a rule needs the developer's approval before the code is written. Record it in the commit body and the handover with the rule ID and the reason ("Exception to ARCH-61, approved by the developer: ...").

**DEV-77** Doc changes need the developer's explicit approval before they are committed, and go in their own commit with a `docs:` title, separate from code commits. Never edit a rule to make your own change fit it.

**DEV-78** Write the docs in plain, simple English: every new or changed sentence has at most 30 words, and an abbreviation other than a common code term (`UI`, `ID`, `API`, `SDK`, `SQL`, `JSON`) is spelled out the first time a document uses it. Describe what is true in the code, not plans; mark planned work as such ("Milestone 2"). New rules take the next free ID of their document (or of their `ARCH-` block) and follow the format at the top of each document.

**DEV-79** Keep [CLAUDE.md](CLAUDE.md) short: it is the entry point and points to the other documents. Detailed rules belong in [ARCHITECTURE.md](ARCHITECTURE.md), this document and [UI_STANDARDS.md](UI_STANDARDS.md); feature descriptions in [docs/](docs/README.md).

**DEV-91** Anything to change later must be recorded only in [BACKLOG.md](BACKLOG.md), as an item with a `BACK-` ID. That covers code that breaks a rule, code that does not match its spec yet, and missing tooling. Other docs never list such gaps; they cite the item's ID. Approved exceptions (DEV-76) are not backlog items.

**DEV-92** A change that fixes a backlog item removes its row and its details in the same branch, and the commit body names the IDs it closes. A change that fixes part of an item updates its text. A change that makes an item wrong updates or removes it (DEV-75). Backlog IDs are never reused: a new item takes the backlog's "Next free ID".

**DEV-80** A decision that changes the stack, the module layout, stored data, navigation, or a rule's reason gets a decision record in [docs/adr/](docs/adr/README.md), numbered in order, written with the developer's approval like any doc change (DEV-77). Never rewrite an accepted record: write a new one that supersedes it and change only the old one's status line.

**DEV-81** Follow the templates in [docs/06-testing.md](docs/06-testing.md) for new tests, and update the guide when a test helper, fake pattern or test command changes.

## Recipes

### Add a screen to an existing feature

1. Read the feature's section in [docs/04-screens.md](docs/04-screens.md) and its spec (DEV-74).
2. Add the route key `XxxRoute` to the feature's api module and register it in `xxxNavKeys()` (ARCH-40, ARCH-41, DEV-50).
3. In the impl module, create `<screen>/XxxState.kt` (state, intents, events), `XxxViewModel.kt` and `XxxScreen.kt` with the route composable and the private `XxxScreenContent` it calls directly, copying the shape of `ScheduleViewModel` and its files (ARCH-60 to ARCH-69, ARCH-102 to ARCH-109, DEV-19, UI-26, UI-27); split long screens into private sections that take only what they use (UI-16), and give a top app bar a scroll behaviour (UI-17).
4. Add `viewModelOf(::XxxViewModel)` to the feature's Koin module (ARCH-30, DEV-21).
5. Add `entry<XxxRoute> { ... }` to the feature's `xxxEntries(...)`. In it, call the route composable with `koinViewModel()` and the callbacks for any navigation (UI-27). Pass the callbacks from `BareMinimumApp` (ARCH-42, ARCH-43).
6. Put all text in the module's `strings.xml` with the feature prefix (DEV-32, DEV-33); use theme roles, `MaterialTheme.spacing` and shared components (UI-02, UI-04, UI-06, UI-07), and follow the composable API rules (UI-08 to UI-14).
7. Add `XxxScreenContentPreview` and previews for every other state (UI-18) and check accessibility (UI-20 to UI-24).
8. Test the ViewModel with fakes (DEV-65), run DEV-70, update [docs/04-screens.md](docs/04-screens.md) and [docs/02-architecture.md](docs/02-architecture.md) (DEV-75, DEV-77).

### Add a feature module (new tab or new pushed screen area)

1. Get the developer's approval (a new tab changes navigation; ARCH-43, AGENT-12).
2. Create `feature/<name>/api/build.gradle.kts` with `alias(libs.plugins.bareminimum.feature.api)` and `feature/<name>/impl/build.gradle.kts` with `alias(libs.plugins.bareminimum.feature.impl)` (ARCH-03).
3. `include(":feature:<name>:api")` and `include(":feature:<name>:impl")` in `settings.gradle.kts`; add both as `projects.feature.<name>.api/impl` dependencies in `shared/build.gradle.kts` (ARCH-16).
4. Add the route keys and `<name>NavKeys()` (ARCH-13, ARCH-40), call it in `navSavedStateConfiguration`.
5. Build the screens with the recipe above; add `<name>Module` to `sharedModule` (ARCH-32) and `<name>Entries(...)` to `BareMinimumApp` (ARCH-43). For a tab, add a `TopLevelDestination` with a `tab_<name>` string and an `ic_<name>.xml` icon in `shared`.
6. Run DEV-70; update `NavigatorTest` if tab behaviour changed (DEV-69); update the docs (DEV-75).

### Add a business rule

1. Write it as a pure function in the right file of `core:domain` `calc`, taking `now` and zones as parameters (ARCH-50, ARCH-53). Put limits in `EntryRules` or `ScheduleDefaults` (ARCH-51).
2. Write `commonTest` cases first, including midnight and two time zones (DEV-63, DEV-66 for fixes).
3. Use it from repositories (to reject invalid writes, ARCH-23) or ViewModels; never from composables (ARCH-67).
4. Update "Calculations" in [docs/03-data-model.md](docs/03-data-model.md) and the spec if the rule is user-visible (DEV-75).

### Add a database column or table

1. Ask the developer first; this touches stored data (AGENT-12).
2. Change the entity with `snake_case` `@ColumnInfo` names and the storage formats in ARCH-80, ARCH-81. For a new table, add the entity to `@Database(entities = ...)` and a DAO with `@Query` methods (ARCH-83).
3. Raise `version` in `BareMinimumDatabase` and write a `Migration(from, to)` (or `@AutoMigration` when Room can derive it); register it on the builder in `provideDatabase` (ARCH-82, DEV-41). Give a new `NOT NULL` column a `defaultValue` so existing rows migrate.
4. Build once so Room writes the new schema JSON to `core/database/schemas/`, and commit it. Never edit the old JSON files (DEV-41).
5. Update the mappers in `core:data` `mapper`, the model in `core:model` and the repository (ARCH-22).
6. Add a migration test and repository tests in `core/data/src/iosTest` (DEV-64), run DEV-70 and DEV-71.
7. Update the tables in [docs/03-data-model.md](docs/03-data-model.md) and the privacy policy if the data is new in kind (DEV-51).

### Add a setting

1. Add a key to `SettingsDataSource.Keys` with a new `snake_case` name (DEV-49), a field with a default in `UserSettings`, the read in `toUserSettings()` with a fallback for invalid values, and a setter.
2. Add the setter to `SettingsRepository` and `OfflineSettingsRepository`, rejecting invalid values (ARCH-23, ARCH-85, ARCH-86).
3. Add a case to `SettingsDataSourceTest` (DEV-64) and update the fakes in each feature's `commonTest` that implement `SettingsRepository`.
4. Show it on the Settings screen through `SettingsViewModel` and `SettingsIntent` (ARCH-102), with strings prefixed `settings_` (DEV-33), catching write failures (ARCH-65).
5. Update the preferences table in [docs/03-data-model.md](docs/03-data-model.md) and the Settings section of [docs/04-screens.md](docs/04-screens.md).

### Add a string

1. Add it to the `strings.xml` of the module that shows it, with the screen prefix and positional arguments (DEV-32, DEV-33, DEV-34). Use `<plurals>` for counts.
2. Read it with `stringResource(Res.string.xxx)` (or `pluralStringResource`); a snackbar takes the `Res.string.xxx` itself (UI-28). Import `Res` from that module's generated package.
3. Never concatenate translated pieces in code (DEV-35).

### Add a background job, reminder or notification (Milestone 2)

1. Ask the developer first: there is no background work today, and this adds permissions, a platform dependency and privacy changes (ARCH-91, DEV-52, AGENT-12).
2. Write the design into [docs/01-product-spec.md](docs/01-product-spec.md) (F7) and [docs/02-architecture.md](docs/02-architecture.md) first: which platform API, which schedule, which channel, how it reads the schedule and `UserSettings` reminder delays.
3. Keep the rule of when to remind as a pure function in `core:domain` `calc` with tests (ARCH-50, DEV-63). Put the platform scheduling behind an interface with `expect`/`actual` Koin modules named `xxxPlatformModule` (ARCH-31, ARCH-90).
4. Choose permanent names for job names, channel ids and receiver classes, and record them in [docs/03-data-model.md](docs/03-data-model.md); they must never change after release (DEV-48).
5. Add the permission or usage description only after approval, and update the privacy policy page and date (DEV-51, DEV-52).
6. Test on a real device or emulator for both platforms where possible and report it (DEV-72, DEV-73).

### Add a shared component

1. Check the design reference ([docs/design/README.md](docs/design/README.md)); do not redesign (UI-03).
2. Add it to `core:designsystem` `component` with theme roles and spacing only (UI-02, UI-06), a `modifier` as its first optional parameter (UI-08), its strings in the design system's `strings.xml`, a KDoc, previews (UI-18) and accessibility (UI-20 to UI-24).
3. List it under "Shared components" in [docs/04-screens.md](docs/04-screens.md).
