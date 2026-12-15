# 0013. Release tags on main, signing from local properties, R8 on

**Status:** Accepted
**Date:** 2026-12-12 (first tag `1.0.0-alpha01`)

## Context

The app needed a first release for Google Play, with the upload key kept out of the repository.

## Decision

- Version names follow semantic versioning with pre-release suffixes. Each release is an annotated tag named exactly like the Android `versionName`, without a `v`, on a commit on `main`. iOS uses numbers only for `MARKETING_VERSION`.
- Release signing reads `release.*` from `local.properties`, falling back to `BAREMINIMUM_*` environment variables; without them the release build is unsigned. Keystores are gitignored.
- The Android release build runs R8 and resource shrinking; the libraries ship their own keep rules, so `proguard-rules.pro` is empty.

## Consequences

- Only the developer changes versions or creates tags.
- Every release build is smoke tested on a device, since R8 can break reflective code that debug builds hide.

## Related rules

DEV_11, DEV_12, DEV_55, DEV_71, DEV_72
