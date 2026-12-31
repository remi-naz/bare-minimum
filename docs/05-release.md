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
| 1.0.0-alpha02 | 1.0.0-alpha02 / 2 | 1.0.0 / 2 |
| 1.0.0-alpha03 | 1.0.0-alpha03 / 3 | 1.0.0 / 3 |

The table covers the releases made by hand. For later ones, see the tags and the GitHub releases.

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

4. For GitHub Actions, add the four repository secrets in [Signing secrets for GitHub Actions](#signing-secrets-for-github-actions).

The build also reads these environment variables, which the release workflow sets: `BAREMINIMUM_STORE_FILE`, `BAREMINIMUM_STORE_PASSWORD`, `BAREMINIMUM_KEY_ALIAS`, `BAREMINIMUM_KEY_PASSWORD`. Values in `local.properties` win over them.

If any of the four values is missing, the release build type has no signing config and Gradle produces an unsigned artifact. Debug builds are not affected.

Never commit: `*.jks`, `*.keystore`, `keystore/`, `keystore.properties`, `local.properties` (all in `.gitignore`).

## Signing secrets for GitHub Actions

The workflow `.github/workflows/build-release.yml` signs the bundle with four repository secrets. Add them once, and again if the upload key changes.

| Secret | Value |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | The keystore file as base64 text |
| `SIGNING_STORE_PASSWORD` | Same as `release.storePassword` |
| `SIGNING_KEY_ALIAS` | Same as `release.keyAlias` |
| `SIGNING_KEY_ALIAS_PASSWORD` | Same as `release.keyPassword`, the password of the key that `release.keyAlias` names |

1. Copy the keystore as base64 text to the clipboard:

   ```bash
   base64 -i ~/keystores/bareminimum-upload.jks | pbcopy
   ```

2. In the repository, open **Settings > Secrets and variables > Actions** and choose **New repository secret**. Paste the text as `SIGNING_KEYSTORE_BASE64`.
3. Add the other three secrets the same way.

The workflow tests these values before it builds. If one is wrong, the run stops within seconds and the error names the secret to fix.

## Release bot

The workflow `.github/workflows/version-bump.yml` acts as a GitHub App, the release bot. GitHub starts no workflow for a tag pushed with the default token, so the release build would not run. Set the bot up once:

1. Install the app on this repository. It needs read and write access to **Contents** and **Pull requests**.
2. Add two repository secrets, in the same place as the signing secrets:

   | Secret | Value |
   |---|---|
   | `PR_COMBI_BOT_CLIENT_ID` | The app's client ID |
   | `PR_COMBI_BOT_PRIVATE_KEY` | The whole private key file (`.pem`) of the app |

3. In **Settings > Rules > Rulesets**, open the ruleset for `main` and add the app to the **Bypass list**. Without this the workflow cannot merge the version bump.

The bypass lets the bot merge without approvals or finished checks, so keep its private key only in the secrets.

## Cutting a release

1. Check that the latest **Checks** run on `main` passed.
2. Open **Actions > Version bump > Run workflow**, keep the branch on `main`, and fill in the two inputs:

   | From | bump-type | prerelease | Result |
   |---|---|---|---|
   | 1.0.0-alpha03 | build | alpha | 1.0.0-alpha04 |
   | 1.0.0-alpha04 | build | beta | 1.0.0-beta01 |
   | 1.0.0-beta01 | build | *(empty)* | 1.0.0 |
   | 1.0.0 | patch | *(empty)* | 1.0.1 |
   | 1.0.1 | minor | alpha | 1.1.0-alpha01 |

   The workflow raises `versionCode` and the iOS build number by one, merges the change into `main` and pushes the tag. The tag starts **Build release**.

3. Wait for **Build release** in the Actions tab. It builds and signs the Android App Bundle, then creates the GitHub release with generated notes. A tag with a hyphen, such as `1.0.0-alpha02`, becomes a prerelease.
4. Open the finished run and download the artifact named after the tag. GitHub keeps it for 30 days. It holds:
   - `androidApp-release.aab`: the signed bundle to upload to Play Console.
   - `mapping.txt`: the R8 mapping, to decode stack traces.
   - `native-libs.zip`: the native libraries, to decode native crashes.
5. Smoke test the release build on a device, as described in [Shrinking](#shrinking).

To build an existing tag again, choose **Build release > Run workflow** and enter the tag. A GitHub release that already exists is left as it is.

### If the version bump fails

- **Before the merge:** delete the branch `chore/bump-<version>` and its pull request if they exist, then run the workflow again.
- **After the merge, with no tag:** do not run it again, because that would raise the version twice. Push the tag by hand, as below.

### Tagging by hand

Use this only when the workflow cannot run. Change the versions listed under [Versioning](#versioning) on a branch and merge it into `main`. Then tag the merge commit:

```bash
git checkout main && git pull
git tag -a 1.0.0-alpha04 -m "1.0.0-alpha04"
git push origin 1.0.0-alpha04
```

The tag must equal `versionName` in `androidApp/build.gradle.kts`, or **Build release** stops before it builds.

### Building on your own machine

With the signing values in `local.properties`, build the bundle (for Play) or the APK (for sideloading):

```bash
./gradlew :androidApp:bundleRelease
./gradlew :androidApp:assembleRelease
```

Output: `androidApp/build/outputs/bundle/release/androidApp-release.aab` and `androidApp/build/outputs/apk/release/androidApp-release.apk`.

Check the APK signature if needed:

```bash
$ANDROID_HOME/build-tools/<version>/apksigner verify --print-certs androidApp/build/outputs/apk/release/androidApp-release.apk
```

### iOS

iOS builds are archived in Xcode (Product > Archive) from `iosApp/`; signing uses the team set in `TEAM_ID` in `Config.xcconfig`.

## Privacy policy page

Google Play needs a public privacy policy URL. The policy lives in `docs/privacy/index.html` (a single self-contained page with no scripts, web fonts or other third-party requests) and is published with GitHub Pages at:

https://remi-naz.github.io/bare-minimum/privacy/

- Only `docs/privacy/` is published. The workflow `.github/workflows/static.yml` copies it into a small site and deploys that, so the internal docs in the rest of `docs/` do not become a website. (Serving Pages from the `/docs` folder of `main` would publish all of them, with `docs/README.md` as the home page.)
- One-time setup: in the repository's **Settings > Pages**, set **Source** to **GitHub Actions**. The workflow runs on every push to `main` that touches `docs/privacy/`, or by hand from the Actions tab (**Deploy static content to Pages > Run workflow**).
- Keep the policy true to the app. Update the page and its "Last updated" date when the app starts storing, sending or asking for anything new, for example notification permission for the Milestone 2 reminders, CSV export through the share sheet, or any network access.
- Paste the URL into Play Console under **Policy and programs > App content > Privacy policy**, and into the store listing. App Store Connect asks for the same URL.
