# 0021. Development rules checked by Gradle

**Status:** Accepted
**Date:** 2026-12-30

## Context

The rules in these documents were checked only by reading the code. The developer asked for Gradle to enforce them, so that `./gradlew check` fails when one is broken.

## Decision

- A `verifyStandards` task runs every check, and the root `check` depends on it.
- Rules about the source code are Konsist tests in `:tools:konsist`. The module is JVM only and never part of the app, so the app still has two platforms (ARCH-05).
- Rules about the build are small Gradle tasks in `build-logic`: dependency versions, feature dependencies, and tests for `calc` files.
- Explicit API mode is on in every KMP module, so a public declaration is always a choice.
- Detekt is not used. The style rules left to check are DEV-93 and DEV-94. Detekt's rule for braces in `when` does not tell a `when` that acts from one that returns a value, which is what DEV-93 depends on.
- Nothing checks that a public declaration is used outside its module. The developer chose to leave that rule to review.

## Consequences

- Public declarations carry the `public` keyword and a declared type.
- Konsist reads source without types, so some rules are checked by names and imports. [06-testing.md](../06-testing.md#standards-checks) lists the limits.
- There is no CI yet (BACK-08), so the checks run only when someone runs them.

## Related rules

ARCH-02, ARCH-12, ARCH-17, ARCH-29, ARCH-30, ARCH-50, ARCH-53, ARCH-59, ARCH-60, ARCH-61, DEV-16, DEV-63
