This is a Kotlin Multiplatform project targeting Android, iOS.

* [/iosApp](./iosApp/iosApp) contains an iOS application. Even if you’re sharing your UI with Compose Multiplatform,
  you need this entry point for your iOS app. This is also where you should add SwiftUI code for your project.

* [/shared](./shared/src) hosts the shared `App()` composable and builds the iOS `Shared` framework.

* [/core](./core) holds the core modules (common, model, domain, database, datastore, designsystem).

* [/build-logic](./build-logic) holds the Gradle convention plugins every module applies.

See [docs/02-architecture.md](./docs/02-architecture.md#modules) for the module layout.

Before changing code, read [CLAUDE.md](./CLAUDE.md) (the entry point for AI agents and developers), [ARCHITECTURE.md](./ARCHITECTURE.md) (architecture rules), [DEVELOPMENT_STANDARDS.md](./DEVELOPMENT_STANDARDS.md) (rules for changing code, with recipes) and [UI_STANDARDS.md](./UI_STANDARDS.md) (Compose UI rules).

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and options:

- Android app: `./gradlew :androidApp:assembleDebug`
- iOS app: open the [/iosApp](./iosApp) directory in Xcode and run it from there.

### Release builds

See [docs/05-release.md](./docs/05-release.md) for versioning, tagging and setting up the Android upload keystore.

### Running tests

Use the run button in your IDE's editor gutter, or run tests using Gradle tasks:

- Android tests: `./gradlew testAndroidHostTest`
- iOS tests: `./gradlew iosSimulatorArm64Test`

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…
