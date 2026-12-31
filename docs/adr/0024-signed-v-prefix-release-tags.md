# 0024. Signed release tags with a `v` prefix

**Status:** Accepted
**Date:** 2026-12-31

## Context

[0013](0013-release-signing-and-tags.md) named a release tag exactly like the `versionName`, and [0022](0022-version-bump-workflow.md) had a workflow make it. The developer's other app, Oar, uses `v` tags, which also give the workflows a clear filter. GitHub showed the first three tags as unverified: they were made by hand with `git tag -a`, and `commit.gpgsign` does not sign tags. A workflow tag made as in 0022 would have been unsigned as well.

## Decision

This record replaces the tag name in 0013 and the unsigned tag in 0022. The rest of both still holds.

- A release tag is `v` plus the `versionName`, such as `v1.0.0-alpha04`. `versionName` has no `v`.
- A release tag is annotated and signed, and GitHub must show it as verified (DEV-96).
- The Version bump workflow signs the tag with an SSH key that only signs tags, shared by all the developer's projects, kept in the `TAG_SIGNING_KEY` secret and added to the developer's GitHub account as a signing key. The tagger is the developer, because GitHub checks the signature against the account of the tagger's email, and a GitHub App cannot hold a signing key.
- Build release starts on `v` tags and stops unless GitHub shows the tag as verified.
- The tags `1.0.0-alpha01` to `1.0.0-alpha03` and the alpha03 GitHub release are left as they are. Their numbers still count when the next prerelease is numbered, and Build release can still build them again by hand.

## Consequences

- Anyone who holds the signing key can sign as the developer, but only for tags. The developer can revoke the key on its own, and must then replace the secret in every repository that uses it.
- The tag history shows the developer as tagger, not the bot. The Actions run shows who started the release.
- The first three tags stay unverified.

## Related rules

DEV-11, DEV-96
