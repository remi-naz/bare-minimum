# BareMinimum

Personal work-hours tracker for Android and iOS, built with Compose Multiplatform. It answers one question quickly: "Have I worked the hours I'm supposed to today and this week?" Users set expected hours per weekday, clock in and out with one tap, see worked vs expected time for today and the week, edit or add entries, and browse a day-by-day history. Local storage only, single user, one device, no backend.

The docs are the source of truth. Read the relevant one before writing code, and update it in the same branch when the code changes what it says:
- `docs/01-product-spec.md`: features, rules, edge cases, milestones, open questions
- `docs/02-architecture.md`: modules, layers, libraries, testing
- `docs/03-data-model.md`: models, Room tables, calculations
- `docs/04-screens.md`: screens, navigation, UI states
- `docs/design/README.md`: visual design (prototype in `docs/design/prototype/`, tokens, the Compose theme in `core/ui/theme`, open conflicts with the spec). The spec wins where they differ until a conflict is resolved.

## Scope

- Milestone 1 (core loop): F1 work schedule, F2 clock in/out, F3 today and week totals, F4 edit/add/delete entries, F5 day-grouped history.
- Milestone 2: F6 CSV export, F7 reminders, month summary, home screen widget (Android first), Settings screen.
- Not in v1: accounts, sync, multiple devices, projects, clients, tags, billing, teams, desktop or web. Do not add them, and do not block them in the architecture either.
- Design-only features (pause/resume breaks, typed days off, Excel export, 4 tabs, flat targets) are open conflicts. Do not build them until the person decides; see "Gaps and conflicts" in `docs/design/README.md`.

## Stack

- Kotlin Multiplatform libraries only. Confirmed: Room (KMP, bundled SQLite, KSP) for storage, Compose Multiplatform for UI, Koin for DI.
- Also: `kotlin.time` (`Instant`, `Clock`) with `kotlinx-datetime`, `kotlinx-coroutines`, `androidx.lifecycle` ViewModel, JetBrains Navigation Compose (type-safe `@Serializable` routes), DataStore Preferences, `kotlin-test` and `kotlinx-coroutines-test`.
- No network stack, separate domain module or design-system module unless a real need appears.
- Versions only in `gradle/libs.versions.toml`; pick the latest stable release compatible with the current Kotlin version.

## Architecture

- All feature code goes in `shared/src/commonMain/kotlin/dev/ridill/bareminimum/`, packaged by feature:
  - `core/`: `database/`, `time/` (TimeProvider, formatters), `di/`, `ui/` (`theme/` plus shared components), `navigation/`
  - `feature/`: `tracker/` (Today), `history/`, `entry/` (editor), `schedule/`, `settings/`
  - `domain/`: `model/`, `calc/` (pure rules), `repository/` (interfaces)
  - `data/`: `repository/` (Room-backed implementations and mappers)
- Platform code (`androidMain`, `iosMain`) only for the database builder, notifications and the share sheet.
- Unidirectional data flow:
  - Stateless screen composables take `UiState` and `onEvent: (Event) -> Unit`. A thin `XxxRoute` gets the ViewModel and collects with `collectAsStateWithLifecycle()`.
  - One ViewModel per screen, exposing one immutable `StateFlow<UiState>` built with `stateIn(viewModelScope, WhileSubscribed(5_000), initial)`. One-off effects (snackbar with Undo, navigate back) go through a `Channel` exposed as a `Flow`.
  - Repositories expose reads as `Flow` and writes as `suspend` functions. They map entities to domain models and reject invalid writes.
  - Use cases only where logic spans several repositories (for example `ClockInUseCase`).
- No business logic in composables. Immutable data classes for state, `sealed interface` for events and effects.
- Strings go in `composeResources/values/strings.xml`, never hard-coded.

## Time and domain rules

- Get "now" only from the injected `TimeProvider`. No `Clock.System` outside `core/time`.
- Store instants as UTC epoch milliseconds plus the IANA zone id where the entry started. Convert to local dates only for display and day grouping.
- An entry belongs to the local date it started on, in its own zone (`local_date`). An entry crossing midnight counts whole on its start day and shows "+1 day" on its end.
- Entry duration is `(end ?: now) - start`, never negative. Worked per day merges overlapping intervals so overlap counts once.
- Expected per day comes from the schedule version with the latest `effective_from` on or before that date: `(end - start) - break` on a working day, 0 on a day off.
- Schedules are versioned: editing updates today's version if one exists, otherwise inserts a new version effective today. Past versions are never changed.
- Default schedule on first launch: Monday to Friday, 09:00 to 17:00, 30 min break; weekend off; week starts Monday.
- Only one running entry at a time. Enforce it in the repository inside a transaction (plus a partial unique index if supported).
- Live timers come from a ticker flow that recomputes from stored instants. Nothing counts in memory.
- Validation lives in `domain/calc` (`validateEntry`), returning typed problems: `EndBeforeStart`, `TooLong` (over 24 h), `StartsInFuture`, `NoteTooLong` (over 140 characters), and `Overlaps(entryId)` as a warning that still allows saving.
- Deletes are soft (`deleted_at_epoch_ms`) with an Undo snackbar, then purged on next launch. Entries added or changed by hand are marked (`source = MANUAL` or `edited_at`).
- An entry running longer than 16 hours triggers a prompt to fix or keep it. Clock out always needs a tap.
- All business rules are pure functions in `domain/calc`, taking `now: Instant` as a parameter, and are unit tested in `commonTest`.

## UI

- Material 3 Expressive, light and dark themes following the system setting. Wrap screens in `BareMinimumTheme`.
- Use theme roles (`MaterialTheme.colorScheme`, `MaterialTheme.shapes`, `MaterialTheme.extendedColors`), never raw colours or radii in feature code. Do not redesign the visual design; the prototype is being revised in Claude Design.
- Spec navigation: bottom bar with Today (start), History, Schedule; the entry editor opens on top; Settings sits behind a gear (Milestone 2).
- Layouts adapt to phone and tablet widths with window size classes. The entry editor is full screen on phones and a dialog on wide screens.
- Accessibility: touch targets at least 48 dp, durations have spoken descriptions ("5 hours 48 minutes"), the live timer announces only on clock in and out, and colour is never the only signal.
- Every screen has Compose previews for its states, including loading and empty states.

## Testing

- `commonTest`: all of `domain/calc` (day attribution, overlaps, schedule versions, time zone cases), and ViewModels with fake repositories and a fake `TimeProvider`.
- Repository tests against an in-memory Room database on Android host and iOS simulator tests.

## Workflow

- Work on a feature branch, not on `main`.
- Update the docs listed above in the same branch as the code they describe.
- Commit messages are plain: no `Co-Authored-By`, `Claude-Session` or other attribution lines.

## Commands

- Android build: `./gradlew :androidApp:assembleDebug`
- iOS shared compile: `./gradlew :shared:compileKotlinIosSimulatorArm64`
- Tests: `./gradlew :shared:testAndroidHostTest` and `./gradlew :shared:iosSimulatorArm64Test`
