# Roundtrip Standing Rules

## What This Project Is

Roundtrip is a multi-loader Minecraft mod (Fabric, NeoForge, Forge) adding Terraria-inspired throwable boomerangs and spinning discs. We are in early planning and foundation setup, before the first playable build.

## Standing Rules

1. **Local-only posture:** This repo touches no production infrastructure or live data. Never push to remotes or publish packages without an explicit user instruction.
2. **Entry points:** Start from `README.md`, `docs/roadmap.md`, `docs/openspec/plans/roundtrip-v1.md`, `docs/overview/design.md`, and `docs/openspec/specs/`.
3. **Source-of-truth order:** When sources disagree, trust: running code and tests > `docs/openspec/specs/` > `docs/` > `docs/openspec/plans/`.
4. **Multi-loader boundary:** Put gameplay logic, data, and assets in `common/`. Keep `fabric/`, `neoforge/`, and `forge/` limited to thin loader registration and platform glue.
5. **Plain language everywhere:** Keep docs, comments, names, and commit messages simple and clear (ELI5-friendly). Avoid jargon when everyday words work.
6. **Human-sized commits:** Follow `.agents/skills/commit-style/SKILL.md` — conventional commits, short readable descriptions, ~200–300 line commits (up to ~1000 with tests), spec commits before code commits, and skeleton/stub commits before filling in implementations.
7. **Anti-slop code quality:** Follow `.agents/skills/code-quality/SKILL.md` — small single-job classes, pure testable physics/math, data-driven weapon stats over deep inheritance, minimal mixins, and real tests before calling anything done.
8. **No AI art (in-game VFX welcome):** Follow `.agents/skills/asset-sourcing/SKILL.md`. Only use human-made open-licensed assets (CC0, CC-BY, etc.) with originals in `art_source/` and full attribution in `CREDITS.md`. Enhance them in-game with particles, trails, and emissive glow layers.

## Repo Skills

Read the relevant skill in `.agents/skills/` before doing that kind of work (usable by Claude Code, Gemini, Codex, or any other agent):

- `.agents/skills/code-quality/SKILL.md` — module design, pure testable logic, and anti-slop guardrails.
- `.agents/skills/commit-style/SKILL.md` — commit sizing, skeleton-first staging, conventional commit format, and AI attribution.
- `.agents/skills/openspec-workflow/SKILL.md` — how `docs/` and `docs/openspec/` stay in sync.
- `.agents/skills/asset-sourcing/SKILL.md` — open-licensed art/audio sourcing, light edits, in-game VFX polish, and `CREDITS.md` rules.
