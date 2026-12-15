# 0014. Privacy policy on GitHub Pages, publishing only docs/privacy

**Status:** Accepted
**Date:** 2026-12-12

## Context

Google Play needs a public privacy policy URL. Serving Pages from the `/docs` folder of `main` would have published every internal doc, with `docs/README.md` as the home page.

## Decision

The policy is one self-contained page, `docs/privacy/index.html`, with no scripts, web fonts or third-party requests. `.github/workflows/static.yml` copies only `docs/privacy/` into a small site and deploys it with GitHub Actions on pushes to `main` that touch it. It is served at https://remi-naz.github.io/bare-minimum/privacy/.

## Consequences

- Internal docs stay unpublished; new agent and developer docs go at the repository root or outside `docs/privacy/`.
- The page must be kept true to the app and its "Last updated" date changed when the app starts storing, sending or asking for anything new.

## Related rules

DEV-51, DEV-53
