# 0022. Versions raised and tagged by a workflow

**Status:** Accepted
**Date:** 2026-12-31

## Context

[0013](0013-release-signing-and-tags.md) set the version names and tags, and the developer changed both by hand. The developer asked for the same release pipeline as their other app, Oar. There, one workflow raises the version and tags it, a second builds the release, and a third deploys it.

## Decision

This record adds to 0013, which still holds.

- The Version bump workflow raises the Android and iOS versions together, merges the change into `main`, and pushes the tag. The tag starts the Build release workflow.
- It runs only from `main`, and only the developer starts it.
- It acts as a release bot, a GitHub App. GitHub starts no workflow for a tag pushed with the default token.
- The bot is on the bypass list of the ruleset for `main`. It merges a version bump without approvals or finished checks.
- The change still goes through a pull request. GitHub signs the squash commit, so the bot needs no signing key.
- Deploying to Google Play is not part of this decision.

## Consequences

- Anyone who holds the bot's private key can change `main` without review. The key lives only in the GitHub Actions secrets.
- The checks run on `main` after the bump is merged, not before.
- Versions and tags can still be changed by hand if the workflow fails.

## Related rules

DEV-06, DEV-11, DEV-89
