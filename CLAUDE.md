# BareMinimum

Personal work-hours tracker for Android and iOS. It answers one question quickly: "Have I worked the hours I'm supposed to today and this week?" Users set expected hours per weekday, clock in and out with one tap, see worked vs expected time for today and the week, edit or add entries, and browse a day-by-day history. Local storage only, single user, one device, no backend.

Stack: Kotlin Multiplatform (Kotlin 2.5.0) with Compose Multiplatform 1.13 and Material 3 Expressive, Navigation 3, Koin, Room KMP with bundled SQLite, DataStore Preferences, `kotlin.time` and `kotlinx-datetime`, coroutines. Multi-module with `build-logic` convention plugins. Package root `dev.ridill.bareminimum`. Milestone 1 (schedule, clock in/out, totals, edit entries, history) is built; the Calendar tab is a placeholder. Milestone 2 (CSV export, reminders, month summary, widget) is not started.

## How to read the rules

Each rule starts on its own line with a bold ID, for example **AGENT-03**. An ID is the document's prefix, a hyphen and a number padded to at least two digits (`AGENT-03`, `ARCH-05`, `DEV-12`, `UI-06`, `ARCH-100`). "Must" and "never" are hard rules. "Prefer" means follow it unless there is a clear reason, and state the reason. A rule written as a plain instruction or fact ("Branch names are ...") is a hard rule too. IDs are never renumbered or reused. A rule that no longer applies is marked *(retired)* and kept, with one line saying when and what replaced it; its old wording is in git history. A new rule takes the next free ID. Rules cite each other by ID.

## Documents

| Document | What it covers | Rule prefix |
|---|---|---|
| [CLAUDE.md](CLAUDE.md) | Entry point for agents: commands, the most broken rules, how agents work here | `AGENT-` |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Stack, modules, layers, DI, navigation, UI foundation, database, platform code, shared helpers | `ARCH-` |
| [DEVELOPMENT_STANDARDS.md](DEVELOPMENT_STANDARDS.md) | Attribution, git, style, naming, strings, stored data, privacy, dependencies, errors, tests, verification, recipes | `DEV-` |
| [UI_STANDARDS.md](UI_STANDARDS.md) | Compose UI: theme, spacing and sizes, composable API, screen structure, top app bars, previews, messages, accessibility | `UI-` |
| [BACKLOG.md](BACKLOG.md) | Everything to change later: code that breaks a rule or its spec, missing tooling (DEV-91) | item IDs `BACK-` |
| [AGENTS.md](AGENTS.md) | Pointer to this file for other agent tools | none |
| [docs/01-product-spec.md](docs/01-product-spec.md) | Features F1 to F7, rules and edge cases, milestones, open questions. Holds the rules only for features that have no spec in `docs/specs/` yet | none |
| [docs/specs/](docs/specs/) | One spec per screen or feature: [week-schedule.md](docs/specs/schedule/week-schedule.md), [today.md](docs/specs/timer/today.md). Single source of truth for the behaviour it covers | spec IDs such as `REQ-TODAY-` |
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
3. [ARCHITECTURE.md](ARCHITECTURE.md), [DEVELOPMENT_STANDARDS.md](DEVELOPMENT_STANDARDS.md) and [UI_STANDARDS.md](UI_STANDARDS.md), then the docs in `docs/`. For behaviour, a spec in `docs/specs/` that is not a draft wins, then the product spec, then the design prototype.

A one-off instruction applies to that task only; it does not change a rule. If two documents disagree, stop and ask which is right, then fix the wrong one (AGENT-16).

## Commands

```bash
./gradlew :androidApp:assembleDebug          # Android debug build
./gradlew :androidApp:installDebug           # install on a connected device or emulator
./gradlew verifyStandards                    # the rules a tool can check; part of check (docs/06-testing.md)
./gradlew testAndroidHostTest                # all common and Android host tests
./gradlew compileKotlinIosSimulatorArm64     # iOS compile for every module
./gradlew iosSimulatorArm64Test              # iOS simulator tests, including Room repository tests (needs full Xcode)
./gradlew :androidApp:bundleRelease          # release bundle, signed when the release.* values exist
```

The iOS app is built and run from `iosApp/` in Xcode, which calls `./gradlew :shared:embedAndSignAppleFrameworkForXcode`. Without a full Xcode install, iOS linking and simulator tests fail with `MissingXcodeException`; compiling still works.

Not in the repository (never commit them, DEV-12, DEV-55):

- `local.properties`: `sdk.dir`, and the release signing values `release.storeFile`, `release.storePassword`, `release.keyAlias`, `release.keyPassword` (or the `BAREMINIMUM_*` environment variables). Without them the release build is unsigned.
- The Android upload keystore (`*.jks`), kept outside the repository or in the gitignored `keystore/`.
- The Apple team id: `TEAM_ID` in `iosApp/Configuration/Config.xcconfig` is empty in the repository.

## The rules most often broken

1. No AI attribution anywhere: no `Co-Authored-By`, "Generated with" or similar in commits, PRs, docs or code (DEV-01).
2. Agents never open, merge, close or comment on pull requests (AGENT-25), and always push the work branch after committing, rebased onto the target branch, without asking in chat (AGENT-29).
3. Doc changes need the developer's approval and go in a separate `docs:` commit (AGENT-17, DEV-77).
4. "Now" comes only from the injected `TimeProvider`; no `Clock.System` outside `core:common` (ARCH-53).
5. Koin uses `singleOf` / `factoryOf` / `viewModelOf` with constructor references, never `single { }` (ARCH-30).
6. A ViewModel exposes one `StateFlow` from `toStateFlow`; intermediate flows stay plain and use `mapLatest`; no direct `stateIn` / `shareIn` (ARCH-60, ARCH-61). Repository implementations also use `mapLatest` (ARCH-29).
7. Any schema change raises the Room version with a migration, a committed schema JSON and a migration test; never a destructive fallback (ARCH-82, DEV-41).
8. All user-visible text comes from `composeResources` strings (DEV-32).
9. Feature code uses theme roles only, never raw colours, radii or spacing `dp` values (UI-02, UI-06).
10. Features never depend on each other's impl, or on `core:database` / `core:datastore` (ARCH-11, ARCH-12).
11. Every declaration, including top-level functions, composables and properties, starts out `internal`; it is public only when used outside its module, and then says `public` (DEV-16).
12. Every ViewModel survives process death: the primitive values its state is built from are read from and written to its `SavedStateHandle`, user input above all; `XxxState` is never saved but derived by combining the handle's flows with repository flows (ARCH-69).
13. Comments explain why, never what: write self-documenting code, and comment every edge case or quirk the code has to handle (DEV-83).

## Agent rules

### Before you change anything

**AGENT-01** Read this file, then the sections of [ARCHITECTURE.md](ARCHITECTURE.md), [DEVELOPMENT_STANDARDS.md](DEVELOPMENT_STANDARDS.md), [UI_STANDARDS.md](UI_STANDARDS.md) and `docs/` that cover the code you will touch.

**AGENT-02** Read the existing code around the change and follow its patterns and names (DEV-19). For a ViewModel, its state, screen and tests, the reference is `ScheduleViewModel` and the files beside it (ARCH-103). For modules and navigation, the closest existing feature is the template: `feature/timer` for a tab screen, `feature/entry` for a pushed screen with arguments, `feature/settings` for a settings row.

**AGENT-03** If a request can be read more than one way, pick the most likely reading, say which one you chose, and go on. Ask only when the readings lead to different stored data, user-visible behaviour or scope.

**AGENT-04** Check the branch before editing: never work on `main` (DEV-03). If another session may be working in the checkout, work in a separate `git worktree` outside the main folder, based on the branch you were given, and never switch its branch, stash or touch its working tree.

**AGENT-05** Check the request against the scope: v1 non-goals and the open design conflicts are not built without the developer's decision (ARCH-18).

### While you work

**AGENT-06** Every code change must follow every rule in these documents.

**AGENT-07** If a rule cannot be followed, stop and ask the developer before writing the code. An approved exception is recorded with the rule ID (DEV-76).

**AGENT-08** Do only what was asked. If you notice other problems, list them as follow-ups in the handover instead of fixing them.

**AGENT-09** No drive-by refactors, renames, reformatting, dependency bumps or file moves outside the task.

**AGENT-10** Never change git config, commit signing, global settings or files outside the repository you were given.

**AGENT-11** A one-off instruction from the developer applies to that task only. It does not change a rule unless the developer asks for the rule to be changed (AGENT-17).

**AGENT-12** Ask the developer before: adding, removing or upgrading a library or tool (DEV-56); changing stored data, the schema, preferences keys or file names (DEV-38 to DEV-50); anything touching security, signing, permissions, backup or privacy (DEV-51 to DEV-55); adding network calls (ARCH-04); adding background work or notifications (ARCH-91); and changing user-visible behaviour beyond the request (new tabs, flows, defaults, texts that change meaning).

**AGENT-13** Keep commits few: aim for one per pull request, or one for code and one for docs, and fold follow-up changes into the commit they belong to (DEV-88). Messages follow DEV-08.

**AGENT-14** *(retired 2026-12-25)* Replaced by AGENT-30.

**AGENT-30** Never push to `main` or rewrite history that has reached it, unless the developer asks for it (DEV-89). You may rewrite and force-push a work branch that has not reached `main`, such as after a rebase (AGENT-29) or a fold (DEV-88). Always use `git push --force-with-lease`, never plain `--force`.

**AGENT-31** When the developer says a pull request is merged, or `main` shows it, clean up that work's branch and worktree as DEV-90 says, before starting anything else. Report what you removed.

**AGENT-15** Never change version numbers or create tags (DEV-11).

### Keeping the docs right

**AGENT-16** If a change makes any doc wrong or incomplete, the docs must be updated too, in the same branch (DEV-75).

**AGENT-17** Doc changes need the developer's explicit approval before they are committed, and go in a separate commit with a `docs:` title (DEV-77).

**AGENT-18** Never edit a rule to fit your own change. Propose the rule change to the developer instead.

**AGENT-32** When you notice something that breaks a rule or a spec and the task does not cover it, do not fix it (AGENT-08). Propose a backlog item for it in the handover instead. With the developer's OK it goes in the branch's `docs:` commit (DEV-77, DEV-91).

**AGENT-19** New rules take the next free ID of their document (or `ARCH-` block) and follow the rule format; old IDs are never reused (DEV-78).

### Before handing over

**AGENT-20** Run the tests and builds in DEV-70 (and DEV-71 or DEV-72 when they apply) from the worktree or checkout you changed.

**AGENT-21** Review your own diff against this checklist and fix what fails: attribution (DEV-01); module boundaries (ARCH-10 to ARCH-13); repository shape and validation (ARCH-20 to ARCH-29); visibility (DEV-16); comments (DEV-17, DEV-83); Koin DSL, registration and abstractions (ARCH-30 to ARCH-36); routes and navigation (ARCH-40 to ARCH-45); time and domain rules (ARCH-50 to ARCH-59); ViewModel and state shape (ARCH-60 to ARCH-69, ARCH-102 to ARCH-109); theme, design, spacing and sizes (UI-01 to UI-07); composable API and screen structure (UI-08 to UI-14, UI-16, UI-17, UI-26, UI-27); stored data (DEV-38 to DEV-50); privacy (DEV-51 to DEV-55); strings (DEV-32 to DEV-35); previews and accessibility (UI-18 to UI-24); tests (DEV-62 to DEV-69); docs (DEV-75, DEV-77); backlog (DEV-91, DEV-92).

**AGENT-22** Never delete, skip or weaken tests to make them pass (DEV-67).

**AGENT-23** Report results honestly: what passed, what failed with the error, what was not run and why (DEV-73).

### Handing over

**AGENT-24** When done, tell the developer the branch is ready, with: the branch name and its commits, and confirmation that it is pushed (AGENT-29); what changed; behaviour changes; stored-data risks; tests added or updated; test and build results; device checks; the rule IDs used; approved exceptions; doc changes; a suggested PR title (DEV-09) and description (DEV-10); and follow-ups noticed but not done, as proposed backlog items (AGENT-32).

**AGENT-25** Never open, merge, close or comment on pull requests. The developer raises and merges them, so agents never need a `gh` login.

**AGENT-29** After committing, always push the work branch without asking in chat, rebased onto its target branch, exactly as DEV-82 says (the tool's permission prompt is the developer's approval). Then give the link to create the pull request; the developer raises it (AGENT-25).

**AGENT-26** Never add attribution for AI agents or tools anywhere (DEV-01).

### Communication

**AGENT-27** Write in plain English: sentences of at most 30 words, and an abbreviation other than a common code term (`UI`, `ID`, `API`) spelled out the first time. Lead with the result, then what it depends on.

**AGENT-28** When there is a choice, give one recommendation with the reason, not a list of options.
