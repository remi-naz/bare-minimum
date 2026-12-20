# Release and signing

How to version, sign, tag and build a release of BareMinimum.

## Versioning

- Version names follow semantic versioning with pre-release suffixes: `1.0.0-alpha01`, `1.0.0-alpha02`, `1.0.0-beta01`, `1.0.0`.
- Android: `versionName` and `versionCode` in `androidApp/build.gradle.kts`. Bump `versionCode` by 1 for every build uploaded to Google Play.
- iOS: `MARKETING_VERSION` (numbers only, for example `1.0.0`, since the App Store rejects suffixes) and `CURRENT_PROJECT_VERSION` (the build number) in `iosApp/Configuration/Config.xcconfig`.
- Every release is a git tag named exactly like the Android `versionName`, without a `v` prefix, on a commit on `main`.

| Tag | Android versionName / versionCode | iOS version / build |
|---|---|---|
| 1.0.0-alpha01 | 1.0.0-alpha01 / 1 | 1.0.0 / 1 |

## Shrinking

The Android release build runs R8 (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`). The libraries we use (Room, Koin, kotlinx-serialization, Compose) ship their own keep rules, so `androidApp/proguard-rules.pro` holds only one `-dontwarn` rule, for `java.time.zone.ZoneRulesProvider`, which kotlinx-datetime refers to and Android does not ship. If a release build crashes where debug does not, add a keep rule there and decode stack traces with `androidApp/build/outputs/mapping/release/mapping.txt` (Play Console takes this file with each upload). Smoke test every release build on a device: clock in and out, all four tabs, the schedule editor, the entry editor, and a rotation.

## Android upload keystore (one time)

Google Play App Signing holds the real app signing key. We sign uploads with an upload key that we keep ourselves.

1. Create the keystore outside the repository (or in `keystore/`, which is gitignored), and choose your own passwords when prompted:

   ```bash
   keytool -genkeypair -v -keystore ~/keystores/bareminimum-upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
   ```

2. Back up the `.jks` file and both passwords in a password manager. If the upload key is lost, it can be reset through Play Console support, but not recovered.

3. Add the signing values to `local.properties` in the project root (gitignored, never committed):

   ```properties
   release.storeFile=/Users/<you>/keystores/bareminimum-upload.jks
   release.storePassword=...
   release.keyAlias=upload
   release.keyPassword=...
   ```

   `release.storeFile` can be absolute or relative to the project root.

4. For CI, set the same values as environment variables instead: `BAREMINIMUM_STORE_FILE`, `BAREMINIMUM_STORE_PASSWORD`, `BAREMINIMUM_KEY_ALIAS`, `BAREMINIMUM_KEY_PASSWORD`. Values in `local.properties` win over environment variables.

If any of the four values is missing, the release build type has no signing config and Gradle produces an unsigned artifact. Debug builds are not affected.

Never commit: `*.jks`, `*.keystore`, `keystore/`, `keystore.properties`, `local.properties` (all in `.gitignore`).

## Cutting a release

1. On a branch, bump the versions above and add a row to the table. Merge it into `main`.
2. Tag the merge commit on `main` and push the tag:

   ```bash
   git checkout main && git pull
   git tag -a 1.0.0-alpha02 -m "1.0.0-alpha02"
   git push origin 1.0.0-alpha02
   ```

3. Build the signed Android App Bundle (for Play) or APK (for sideloading):

   ```bash
   ./gradlew :androidApp:bundleRelease
   ./gradlew :androidApp:assembleRelease
   ```

   Output: `androidApp/build/outputs/bundle/release/androidApp-release.aab` and `androidApp/build/outputs/apk/release/androidApp-release.apk`.

4. Check the APK signature if needed:

   ```bash
   $ANDROID_HOME/build-tools/<version>/apksigner verify --print-certs androidApp/build/outputs/apk/release/androidApp-release.apk
   ```

5. Optionally create a GitHub release from the tag and attach the APK (`gh release create 1.0.0-alpha02 --prerelease <apk>`).

iOS builds are archived in Xcode (Product > Archive) from `iosApp/`; signing uses the team set in `TEAM_ID` in `Config.xcconfig`.

## Privacy policy page

Google Play needs a public privacy policy URL. The policy lives in `docs/privacy/index.html` (a single self-contained page with no scripts, web fonts or other third-party requests) and is published with GitHub Pages at:

https://remi-naz.github.io/bare-minimum/privacy/

- Only `docs/privacy/` is published. The workflow `.github/workflows/static.yml` copies it into a small site and deploys that, so the internal docs in the rest of `docs/` do not become a website. (Serving Pages from the `/docs` folder of `main` would publish all of them, with `docs/README.md` as the home page.)
- One-time setup: in the repository's **Settings > Pages**, set **Source** to **GitHub Actions**. The workflow runs on every push to `main` that touches `docs/privacy/`, or by hand from the Actions tab (**Deploy static content to Pages > Run workflow**).
- Keep the policy true to the app. Update the page and its "Last updated" date when the app starts storing, sending or asking for anything new, for example notification permission for the Milestone 2 reminders, CSV export through the share sheet, or any network access.
- Paste the URL into Play Console under **Policy and programs > App content > Privacy policy**, and into the store listing. App Store Connect asks for the same URL.
