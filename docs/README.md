# BareMinimum documentation

BareMinimum is a personal work-hours tracker for Android and iOS, built with Compose Multiplatform. You set your expected work hours for each weekday, clock in and out with one tap, and see how the time you worked compares with your schedule. Entries can be corrected or added by hand, and every entry is kept in a day-by-day history.

The rules for changing code are at the repository root: [CLAUDE.md](../CLAUDE.md), [ARCHITECTURE.md](../ARCHITECTURE.md), [DEVELOPMENT_STANDARDS.md](../DEVELOPMENT_STANDARDS.md) and [UI_STANDARDS.md](../UI_STANDARDS.md). Everything to change later is in [BACKLOG.md](../BACKLOG.md).

| Document | What it covers |
|---|---|
| [01-product-spec.md](01-product-spec.md) | Goals, users, features, rules and edge cases, release scope |
| [02-architecture.md](02-architecture.md) | Modules, layers, libraries, state handling, testing |
| [03-data-model.md](03-data-model.md) | Domain models, database tables, calculations |
| [04-screens.md](04-screens.md) | Screens, navigation, states and user flows |
| [specs/](specs/) | One spec per screen or feature, the single source of truth for its behaviour: [week-schedule.md](specs/schedule/week-schedule.md) and [today.md](specs/timer/today.md) |
| [05-release.md](05-release.md) | Versioning, release tags, Android upload keystore and release signing, the public privacy policy page |
| [06-testing.md](06-testing.md) | Testing guide: where tests live, commands, and templates to copy |
| [adr/](adr/README.md) | Decision records: what was decided, when and why |
| [privacy/index.html](privacy/index.html) | The public privacy policy, published with GitHub Pages |
| [design/README.md](design/README.md) | Visual design reference: the prototype, design tokens, and where it differs from the spec |

Status: Milestone 1's screens are built: Today (Timer tab), Timesheet (history), the entry editor, and Settings with the schedule editor; see [04-screens.md](04-screens.md). The Calendar tab is still a placeholder. The project also has the Material 3 Expressive theme, the multi-module setup (`build-logic` convention plugins and the core modules), Koin, the Navigation 3 shell with four tabs, and the data foundation (domain rules in `core:domain` `calc`, Room DAOs, DataStore settings and repositories in `core:data`); see [02-architecture.md](02-architecture.md#modules) and [03-data-model.md](03-data-model.md).

## Decisions so far

Each decision below, with its reasons, has a record in [adr/](adr/README.md).

- Targets: Android and iOS, with all UI shared in Compose Multiplatform.
- Storage: on device only for v1. No account, backend or sync.
- One person per install. No teams, clients, projects or billing.
- Package root: `dev.ridill.bareminimum`.
- Confirmed stack (2026-12-08): Kotlin Multiplatform libraries only; Room for local storage; Compose Multiplatform for UI; Koin for DI.
- Multi-module with `build-logic` convention plugins, and Navigation 3 for navigation (2026-12-09).
- Four tabs from the design: Timer, Timesheet, Calendar, Settings (2026-12-10).
- Releases are tagged on `main` with a signed `v` tag such as `v1.0.0-alpha04` (2026-12-31); the first three tags, `1.0.0-alpha01` to `1.0.0-alpha03`, have no `v` and no signature. Release signing reads from `local.properties` or environment variables (2026-12-12).
- Design system: Material 3 Expressive. The prototype is being revised in Claude Design to match the spec; the spec wins on behaviour. A screen's own spec in [specs/](specs/) comes before the product spec.

## Open questions

These are tracked in [01-product-spec.md](01-product-spec.md#open-questions) and should be settled before or during Milestone 1.
