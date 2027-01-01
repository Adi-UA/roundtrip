---
name: commit-style
description: How to slice work and write commits in Roundtrip so git history reads like clean, human-sized PRs. Use before staging or committing any change.
---

# Commit Style

Write git history so a human can read it from top to bottom and understand how the mod was built.

## Commit size and order

- **Target 200–300 changed lines per commit** (up to ~1,000 lines only when tests or generated data genuinely require it).
- **Spec before code:** Commit the OpenSpec proposal/spec change first, then commit the code that implements it.
- **Skeleton before implementation:** When adding a new subsystem or multiple classes, put the interfaces, data shapes, and stub classes (throwing `UnsupportedOperationException("TODO: ...")`) in one small commit, then implement each behavior in focused follow-up commits.
- **One concern per commit:** Never mix formatting/renames, spec edits, asset imports, and logic changes in the same commit.

## Message format (Conventional Commits)

Use `<type>(<optional-scope>): <short imperative summary>` in 72 characters or less.

Common types: `feat`, `fix`, `docs`, `refactor`, `test`, `chore`, `assets`, `build`.

- **Keep descriptions short and human-readable.** A one-line subject is enough for obvious commits. If a body helps, write 1–3 short plain-English sentences — never a wall of text or essay.
- **AI attribution:** When an AI assistant helped write the commit, add a `Co-authored-by:` trailer (for example, `Co-authored-by: Antigravity <noreply@google.com>` or the active assistant's name).

### Good example

```text
feat(entity): add boomerang entity skeleton and flight state enum

Sets up the thrown boomerang entity class and outbound/returning state stubs
so physics and hit handling can land in separate follow-up commits.

Co-authored-by: Antigravity <noreply@google.com>
```
