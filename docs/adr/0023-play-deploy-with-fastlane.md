# 0023. Google Play deploys with fastlane

**Status:** Accepted
**Date:** 2026-12-31

## Context

[0022](0022-version-bump-workflow.md) covered the first two steps of the release pipeline and left out the third, deploying to Google Play. The developer uploaded each bundle to Play Console by hand. Their other app, Oar, deploys with fastlane.

## Decision

This record adds to 0022, which still holds.

- A third workflow, Deploy to Google Play, uploads the bundle that Build release made. It never builds one itself.
- It uses fastlane, as Oar does. fastlane and Ruby run only in GitHub Actions and are not part of the app.
- The Version bump workflow asks for the track and writes it into the tag's message. The default uploads nothing, and so does a tag without a track.
- The deploy starts when the GitHub release is published. The release bot now creates that release, because GitHub starts no workflow for one made with the default token.
- A run by hand only validates, unless the developer clears that option.
- A prerelease version cannot go to the production track.
- The developer's apps share one Google Cloud project for deployments, with a separate service account and key for each app.
- The workflow sends only the bundle and the release notes. The store listing is edited in Play Console.

## Consequences

- One run of Version bump can take a version from `main` to testers without another step.
- A deploy releases to everyone on the track at once. There is no staged rollout.
- Anyone who holds the service account key can release the app. The key lives only in the GitHub Actions secrets and the developer's password manager.
- The project now has a Ruby `Gemfile` and lockfile to keep up to date.
- iOS is still released by hand.

## Related rules

DEV-11, DEV-12, DEV-55, DEV-56
