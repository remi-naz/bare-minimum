# 0007. Material 3 Expressive; the spec wins over the prototype

**Status:** Accepted
**Date:** 2026-12-09; shapes one step rounder on 2026-12-11

## Context

A clickable prototype was made in Claude Design and exported on 2026-12-08 (`docs/design/prototype/`). It differs from the spec in several places (listed in "Gaps and conflicts" in [docs/design/README.md](../design/README.md)), and is being revised to match the spec.

## Decision

- The design system is Material 3 Expressive: `BareMinimumTheme` wraps `MaterialExpressiveTheme` with colour roles mapped from the prototype, a derived dark scheme, the expressive motion scheme and the prototype's radii on the M3 shape scale.
- On 2026-12-11 every radius was raised by 2 dp so inputs and cards feel a little softer, and all shapes, including day bars and pills, come from `MaterialTheme.shapes`.
- Where the prototype and the spec disagree on behaviour, the spec wins until the developer resolves the conflict. Agents do not redesign.

## Consequences

- Feature code uses only theme roles; colours and shapes change only in `core:designsystem` `theme`.
- Design-only features (pause and resume, typed days off, Excel export, flat targets) are not built until decided.
- Typography (Geist, Geist Mono) is not wired in yet.

## Related rules

ARCH-18, ARCH-70 to ARCH-73
