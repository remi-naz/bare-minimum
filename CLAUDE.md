# BareMinimum

Personal work-hours tracker for Android and iOS. It answers one question quickly: "Have I worked the hours I'm supposed to today and this week?" Users set expected hours per weekday, clock in and out with one tap, see worked vs expected time for today and the week, edit or add entries, and browse a day-by-day history. Local storage only, single user, one device, no backend.

Stack: Kotlin Multiplatform (Kotlin 2.5.0) with Compose Multiplatform 1.13 and Material 3 Expressive, Navigation 3, Koin, Room KMP with bundled SQLite, DataStore Preferences, `kotlin.time` and `kotlinx-datetime`, coroutines. Multi-module with `build-logic` convention plugins. Package root `dev.ridill.bareminimum`. Milestone 1 (schedule, clock in/out, totals, edit entries, history) is built; the Calendar tab is a placeholder. Milestone 2 (CSV export, reminders, month summary, widget) is not started.

## How to read the rules

Each rule starts on its own line with a bold ID, for example **AGENT_3**. "Must" and "never" are hard rules. "Prefer" means follow it unless there is a clear reason, and state the reason. IDs are never renumbered or reused; a rule that no longer applies is marked *(retired)* and kept. A new rule takes the next free ID. Rules cite each other by ID.

## Documents

| Document | What it covers | Rule prefix |
|---|---|---|
| [CLAUDE.md](CLAUDE.md) | Entry point for agents: commands, the most broken rules, how agents work here | `AGENT_` |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Stack, modules, layers, DI, navigation, UI foundation, database, platform code, shared helpers | `ARCH_` |
| [DEVELOPMENT_STANDARDS.md](DEVELOPMENT_STANDARDS.md) | Attribution, git, style, naming, UI, strings, stored data, privacy, dependencies, errors, tests, verification, recipes | `DEV_` |
| [AGENTS.md](AGENTS.md) | Pointer to this file for other agent tools | none |
| [docs/01-product-spec.md](docs/01-product-spec.md) | Features F1 to F7, rules and edge cases, milestones, open questions. Source of truth for behaviour | none |
| [docs/02-architecture.md](docs/02-architecture.md) | Detailed description of modules, convention plugins, each built feature, data flow, testing | none |
| [docs/03-data-model.md](docs/03-data-model.md) | Models, Room tables and columns, preferences keys, DAOs, repositories, calculations | none |
| [docs/04-screens.md](docs/04-screens.md) | Screens, navigation, UI states, accessibility | none |
| [docs/05-release.md](docs/05-release.md) | Versioning, tags, Android upload keystore and signing, R8, the privacy policy page | none |
| [docs/06-testing.md](docs/06-testing.md) | Testing guide: libraries, where tests live, commands, copyable templates for rules, ViewModels, fakes, Room, DataStore and migrations | none |
| [docs/adr/](docs/adr/README.md) | Decision records: what was decided, when and why (stack, modules, Koin, Navigation 3, tabs, time model, schedules, deletes, flows, release, privacy page) | none |
| [docs/design/README.md](docs/design/README.md) | Visual design: prototype in `docs/design/prototype/`, tokens, the Compose theme, open conflicts with the spec | none |
| [docs/privacy/index.html](docs/privacy/index.html) | The public privacy policy, published to GitHub Pages by `.github/workflows/static.yml` (only `docs/privacy/` is published) | none |

## Order of authority

1. The developer's direct instruction for the current task.
2. This file.
3. [ARCHITECTURE.md](ARCHITECTURE.md) and [DEVELOPMENT_STANDARDS.md](DEVELOPMENT_STANDARDS.md), then the docs in `docs/`. For behaviour, the product spec wins over the design prototype until a conflict is resolved.

A one-off instruction applies to that task only; it does not change a rule. If two documents disagree, stop and ask which is right, then fix the wrong one (AGENT_16).

## Commands

```bash
./gradlew :androidApp:assembleDebug          # Android debug build
./gradlew :androidApp:installDebug           # install on a connected device or emulator
./gradlew testAndroidHostTest                # all common and Android host tests
./gradlew compileKotlinIosSimulatorArm64     # iOS compile for every module
./gradlew iosSimulatorArm64Test              # iOS simulator tests, including Room repository tests (needs full Xcode)
./gradlew :androidApp:bundleRelease          # release bundle, signed when the release.* values exist
```

The iOS app is built and run from `iosApp/` in Xcode, which calls `./gradlew :shared:embedAndSignAppleFrameworkForXcode`. Without a full Xcode install, iOS linking and simulator tests fail with `MissingXcodeException`; compiling still works.

Not in the repository (never commit them, DEV_12, DEV_55):

- `local.properties`: `sdk.dir`, and the release signing values `release.storeFile`, `release.storePassword`, `release.keyAlias`, `release.keyPassword` (or the `BAREMINIMUM_*` environment variables). Without them the release build is unsigned.
- The Android upload keystore (`*.jks`), kept outside the repository or in the gitignored `keystore/`.
- The Apple team id: `TEAM_ID` in `iosApp/Configuration/Config.xcconfig` is empty in the repository.

## The rules most often broken

1. No AI attribution anywhere: no `Co-Authored-By`, "Generated with" or similar in commits, PRs, docs or code (DEV_1).
2. Agents never open, merge, close or comment on pull requests (AGENT_25), and push the work branch only after asking (AGENT_29).
3. Doc changes need the developer's approval and go in a separate `docs:` commit (AGENT_17, DEV_77).
4. "Now" comes only from the injected `TimeProvider`; no `Clock.System` outside `core:common` (ARCH_53).
5. Koin uses `singleOf` / `factoryOf` / `viewModelOf` with constructor references, never `single { }` (ARCH_30).
6. A ViewModel exposes one `StateFlow` from `toStateFlow`; intermediate flows stay plain and use `mapLatest`; no direct `stateIn` / `shareIn` (ARCH_60, ARCH_61).
7. Any schema change raises the Room version with a migration, a committed schema JSON and a migration test; never a destructive fallback (ARCH_82, DEV_41).
8. All user-visible text comes from `composeResources` strings (DEV_32).
9. Feature code uses theme roles only, never raw colours or radii (ARCH_71).
10. Features never depend on each other's impl, or on `core:database` / `core:datastore` (ARCH_11, ARCH_12).

## Agent rules

### Before you change anything

**AGENT_1** Read this file, then the sections of [ARCHITECTURE.md](ARCHITECTURE.md), [DEVELOPMENT_STANDARDS.md](DEVELOPMENT_STANDARDS.md) and `docs/` that cover the code you will touch.

**AGENT_2** Read the existing code around the change and follow its patterns and names (DEV_19). The closest existing feature is the template: `feature/timer` for a tab screen, `feature/entry` for a pushed screen with arguments, `feature/settings` for a settings row.

**AGENT_3** If a request can be read more than one way, pick the most likely reading, say which one you chose, and go on. Ask only when the readings lead to different stored data, user-visible behaviour or scope.

**AGENT_4** Check the branch before editing: never work on `main` (DEV_3). If another session may be working in the checkout, work in a separate `git worktree` outside the main folder, based on the branch you were given, and never switch its branch, stash or touch its working tree.

**AGENT_5** Check the request against the scope: v1 non-goals and the open design conflicts are not built without the developer's decision (ARCH_18).

### While you work

**AGENT_6** Every code change must follow every rule in these documents.

**AGENT_7** If a rule cannot be followed, stop and ask the developer before writing the code. An approved exception is recorded with the rule ID (DEV_76).

**AGENT_8** Do only what was asked. If you notice other problems, list them as follow-ups in the handover instead of fixing them.

**AGENT_9** No drive-by refactors, renames, reformatting, dependency bumps or file moves outside the task.

**AGENT_10** Never change git config, commit signing, global settings or files outside the repository you were given.

**AGENT_11** A one-off instruction from the developer applies to that task only. It does not change a rule unless the developer asks for the rule to be changed (AGENT_17).

**AGENT_12** Ask the developer before: adding, removing or upgrading a library or tool (DEV_56); changing stored data, the schema, preferences keys or file names (DEV_38 to DEV_50); anything touching security, signing, permissions, backup or privacy (DEV_51 to DEV_55); adding network calls (ARCH_04); adding background work or notifications (ARCH_91); and changing user-visible behaviour beyond the request (new tabs, flows, defaults, texts that change meaning).

**AGENT_13** Make staged commits, each one logical step that builds and passes the tests (DEV_7), with messages in the format of DEV_8.

**AGENT_14** Never push to `main`, force-push, or rewrite pushed history (DEV_5).

**AGENT_15** Never change version numbers or create tags (DEV_11).

### Keeping the docs right

**AGENT_16** If a change makes any doc wrong or incomplete, the docs must be updated too, in the same branch (DEV_75).

**AGENT_17** Doc changes need the developer's explicit approval before they are committed, and go in a separate commit with a `docs:` title (DEV_77).

**AGENT_18** Never edit a rule to fit your own change. Propose the rule change to the developer instead.

**AGENT_19** New rules take the next free ID of their document (or `ARCH_` block) and follow the rule format; old IDs are never reused (DEV_78).

### Before handing over

**AGENT_20** Run the tests and builds in DEV_70 (and DEV_71 or DEV_72 when they apply) from the worktree or checkout you changed.

**AGENT_21** Review your own diff against this checklist and fix what fails: attribution (DEV_1); module boundaries (ARCH_10 to ARCH_13); repository shape and validation (ARCH_20 to ARCH_25); Koin DSL and registration (ARCH_30 to ARCH_35); routes and navigation (ARCH_40 to ARCH_45); time and domain rules (ARCH_50 to ARCH_59); ViewModel and state shape (ARCH_60 to ARCH_68); theme and design (ARCH_70 to ARCH_73); stored data (DEV_38 to DEV_50); privacy (DEV_51 to DEV_55); strings (DEV_32 to DEV_35); previews and accessibility (DEV_24 to DEV_30); tests (DEV_62 to DEV_69); docs (DEV_75, DEV_77).

**AGENT_22** Never delete, skip or weaken tests to make them pass (DEV_67).

**AGENT_23** Report results honestly: what passed, what failed with the error, what was not run and why (DEV_73).

### Handing over

**AGENT_24** When done, tell the developer the branch is ready, with: the branch name and its commits, and whether it is pushed (AGENT_29); what changed; behaviour changes; stored-data risks; tests added or updated; test and build results; device checks; the rule IDs used; approved exceptions; doc changes; a suggested PR title (DEV_9) and description (DEV_10); and follow-ups noticed but not done.

**AGENT_25** Never open, merge, close or comment on pull requests. The developer raises and merges them, so agents never need a `gh` login.

**AGENT_29** When the work is ready, ask the developer before pushing. After a yes, push the work branch (`git push -u origin <branch>`) and give the link to create the pull request (DEV_82).

**AGENT_26** Never add attribution for AI agents or tools anywhere (DEV_1).

### Communication

**AGENT_27** Write in plain English. Lead with the result, then what it depends on.

**AGENT_28** When there is a choice, give one recommendation with the reason, not a list of options.
