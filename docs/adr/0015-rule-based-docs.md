# 0015. Rule-based agent and developer docs with stable IDs

**Status:** Accepted
**Date:** 2026-12-15

## Context

AI agents do most of the implementation work. The rules lived in one long CLAUDE.md and across `docs/`, without a way to cite a single rule or record an approved exception.

## Decision

- `CLAUDE.md` is the short entry point (`AGENT_` rules), `ARCHITECTURE.md` holds architecture rules (`ARCH_`, in blocks by section) and `DEVELOPMENT_STANDARDS.md` the rules for changing code (`DEV_`, numbered in order), all at the repository root because `docs/` is partly published. `AGENTS.md` points other agent tools to `CLAUDE.md`.
- Each rule has a stable bold ID; IDs are never renumbered or reused, and retired rules are kept and marked.
- Doc changes need the developer's approval and go in their own `docs:` commit. Agents never open pull requests.
- The descriptive docs in `docs/` stay the source for features, screens and the data model; decision records live in `docs/adr/` and the testing guide in [docs/06-testing.md](../06-testing.md).

## Consequences

- Handovers and exceptions cite rule IDs.
- A change that makes a rule wrong must update the rule in the same branch, with approval.

## Related rules

AGENT_16 to AGENT_19, DEV_74 to DEV_80
