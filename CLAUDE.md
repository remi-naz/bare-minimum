# BareMinimum

Personal work-hours tracker for Android and iOS, built with Compose Multiplatform. Users set expected hours per weekday, clock in and out with one tap, see worked vs expected time for today and the week, edit or add entries, and browse a day-by-day history. Local storage only, single user, no backend.

Read the docs before writing code:
- `docs/01-product-spec.md`: features, rules, edge cases, milestones
- `docs/02-architecture.md`: modules, layers, libraries, testing
- `docs/03-data-model.md`: models, Room tables, calculations
- `docs/04-screens.md`: screens, navigation, UI states
- `docs/design/README.md`: visual design (prototype in `docs/design/prototype/`, tokens, the Compose theme in `core/ui/theme`, open conflicts with the spec). The spec wins where they differ until a conflict is resolved.

Key rules:
- Confirmed stack: Kotlin Multiplatform libraries only; Room for local storage; Compose Multiplatform for UI; Koin for DI.
- Design system: Material 3 Expressive. The prototype is being revised in Claude Design to match the spec; the spec wins on behaviour.
- All feature code goes in `shared/src/commonMain/kotlin/dev/ridill/bareminimum/`, packaged by feature (`core/`, `feature/`, `domain/`, `data/`).
- Unidirectional data flow: stateless composables, one ViewModel per screen exposing `StateFlow<UiState>`, repositories exposing `Flow`.
- Store times as UTC instants plus zone id. Get "now" only from the injected `TimeProvider`.
- Business rules live in pure functions in `domain/calc` and are unit tested in `commonTest`.
- Versions only in `gradle/libs.versions.toml`.

Commands:
- Android build: `./gradlew :androidApp:assembleDebug`
- Tests: `./gradlew :shared:testAndroidHostTest` and `./gradlew :shared:iosSimulatorArm64Test`
