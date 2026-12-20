# Agents

All instructions for AI agents working on BareMinimum are in [CLAUDE.md](CLAUDE.md). Read it first, then [ARCHITECTURE.md](ARCHITECTURE.md), [DEVELOPMENT_STANDARDS.md](DEVELOPMENT_STANDARDS.md) and [UI_STANDARDS.md](UI_STANDARDS.md). The rules there apply to every agent and tool, whatever it is called.

These rules are not negotiable:

- Never add attribution for AI agents or tools anywhere: no `Co-Authored-By` trailers, "Generated with" lines or similar in commits, pull requests, docs, comments or code (DEV-01, AGENT-26).
- Agents never open, merge, close or comment on pull requests. When the work is done, tell the developer the branch is ready; the developer raises the pull request (AGENT-25, DEV-06).
- After committing, push the work branch without asking in chat, rebased onto its target branch, and give the link to create the pull request (AGENT-29, DEV-82).
- Doc changes need the developer's explicit approval before they are committed, in a separate commit with a `docs:` title (AGENT-17, DEV-77).
