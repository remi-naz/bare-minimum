# Architecture decision records

Each file records one decision: what was decided, when, why, and what it means for the code. The rules that follow from a decision live in [ARCHITECTURE.md](../../ARCHITECTURE.md) and [DEVELOPMENT_STANDARDS.md](../../DEVELOPMENT_STANDARDS.md); a record explains the reason behind them, so a later change can weigh what it would undo.

## Format

- One file per decision, named `NNNN-short-title.md`, numbered in order. Numbers are never reused.
- Sections: **Status** (Accepted, Superseded by NNNN, or Retired), **Date**, **Context**, **Decision**, **Consequences**, **Related rules**.
- Records are not rewritten when a decision changes. Write a new record that supersedes the old one, and change only the old one's status line (DEV-80).
- Reasons are the ones recorded at the time (docs, commit messages). Where none was written down, the record says so rather than guessing.

## Records

| # | Decision | Date | Status |
|---|---|---|---|
| [0001](0001-kotlin-multiplatform-stack.md) | Kotlin Multiplatform with Compose Multiplatform, Room and Koin | 2026-12-08 | Accepted |
| [0002](0002-local-only-no-network.md) | Local storage only, no backend or network | 2026-12-08 | Accepted |
| [0003](0003-multi-module-convention-plugins.md) | Multi-module build with `build-logic` convention plugins | 2026-12-09 | Accepted |
| [0004](0004-koin-constructor-dsl.md) | Koin with the constructor DSL, started once by `initKoin` | 2026-12-09 | Accepted |
| [0005](0005-navigation-3.md) | Navigation 3 instead of Navigation Compose | 2026-12-09 | Accepted |
| [0006](0006-four-tabs.md) | Four tabs from the design, one back stack each | 2026-12-10 | Accepted |
| [0007](0007-material-3-expressive.md) | Material 3 Expressive; the spec wins over the prototype | 2026-12-09 | Accepted |
| [0008](0008-instants-with-zone.md) | Store UTC instants with the entry's zone; a day is the start date in that zone | 2026-12-09 | Accepted |
| [0009](0009-versioned-schedules.md) | Versioned schedules; edits apply from the start of the current week | 2026-12-12 | Accepted |
| [0010](0010-soft-delete-undo.md) | Soft delete with Undo, purged at the next launch | 2026-12-10 | Accepted |
| [0011](0011-one-running-entry-in-dao.md) | One running entry, enforced in DAO transactions | 2026-12-10 | Accepted |
| [0012](0012-viewmodel-flow-sharing.md) | ViewModel flows: one `StateFlow`, plain intermediate flows, share only the ticker | 2026-12-14 | Accepted |
| [0013](0013-release-signing-and-tags.md) | Release tags on `main`, signing from local properties, R8 on | 2026-12-12 | Accepted |
| [0014](0014-privacy-page-on-pages.md) | Privacy policy on GitHub Pages, publishing only `docs/privacy` | 2026-12-12 | Accepted |
| [0015](0015-rule-based-docs.md) | Rule-based agent and developer docs with stable IDs | 2026-12-15 | Accepted |
| [0016](0016-ui-rules-and-spacing-scale.md) | UI rules in `UI_STANDARDS.md`; a 4 dp spacing scale in the theme; pinned top app bars | 2026-12-17 | Accepted |
| [0017](0017-viewmodel-saved-state.md) | ViewModels keep their primitive inputs in `SavedStateHandle` to survive process death | 2026-12-17 | Accepted |
| [0018](0018-saved-state-flow-helper.md) | Enums, dates and other `@Serializable` ViewModel inputs use a `savedStateFlow` helper, not `saved { }` | 2026-12-20 | Accepted |
| [0019](0019-text-field-state-in-viewmodel.md) | Text fields use a `TextFieldState` owned by the ViewModel, saved with `saveable` | 2026-12-25 | Accepted |
| [0020](0020-flat-state-without-logic.md) | UI state is flat and holds no logic; the ViewModel works out every derived value | 2026-12-25 | Accepted |
| [0021](0021-standards-checks-in-gradle.md) | Development rules checked by Gradle with Konsist, small tasks and explicit API mode | 2026-12-30 | Accepted |
| [0022](0022-version-bump-workflow.md) | Versions raised and tagged by a GitHub Actions workflow with a release bot | 2026-12-31 | Accepted |
| [0023](0023-play-deploy-with-fastlane.md) | Google Play deploys by a GitHub Actions workflow with fastlane | 2026-12-31 | Accepted |
| [0024](0024-signed-v-prefix-release-tags.md) | Release tags are signed, verified and named with a `v` prefix | 2026-12-31 | Accepted |
