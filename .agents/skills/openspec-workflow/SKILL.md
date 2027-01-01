---
name: openspec-workflow
description: How docs/ (for people) and docs/openspec/ (for agents) work together in Roundtrip. Use when planning features, writing specs, or updating documentation.
---

# OpenSpec Workflow

Keep one source of truth for each kind of writing:

| Location | Audience | Purpose | Line cap |
| :--- | :--- | :--- | :--- |
| `README.md` | Everyone | What Roundtrip is, how to build/run it, links | 150 |
| `docs/<area>/design.md` | People | Plain-English guide to how an area works | 300 |
| `docs/decisions/NNNN-<name>.md` | Both | Surprising, costly architectural choices | 100 |
| `docs/openspec/plans/<goal>.md` | Both | Open decisions before building a large goal | 150 |
| `docs/openspec/specs/<capability>/spec.md` | Agents | Present-tense behavior promises (`WHEN`/`THEN`) | 150 |
| `docs/openspec/changes/<name>/` | Agents | Active change: `proposal.md`, `approach.md`, `tasks.md`, delta specs | 150 each |

## Rules

- **Say what, not how, in specs.** Specs describe observable behavior in present tense (`WHEN` / `THEN`). Class names, algorithms, and implementation steps go in `approach.md`.
- **Keep `docs/` plain and simple.** Write so a player or new contributor can follow on the first read.
- **One change at a time.** Propose a change under `docs/openspec/changes/<name>/`, commit the spec/plan, implement it in small commits, then archive it into `docs/openspec/specs/` and update `docs/` if player-visible behavior changed.
- **Validate when available.** If the `openspec` CLI is installed, run `(cd docs && openspec validate --specs)` after spec edits.
