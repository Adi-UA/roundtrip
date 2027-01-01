# Contributing to Roundtrip

Thank you for your interest in contributing to Roundtrip!

## Prerequisites

- **Java 21+** on your `PATH` to launch Gradle (Gradle automatically provisions **Java 25** via toolchains for Minecraft 26.3).
- Git.

## Architecture at a Glance

- Keep shared gameplay logic, data, and assets in `common/`.
- Keep `fabric/`, `neoforge/`, and `forge/` limited to thin loader registration and platform glue.
- Roundtrip maintains a **zero-mixin** architecture — prefer official Minecraft and loader APIs.

## Running Checks Locally

Before opening a pull request, run formatting checks, unit tests, and in-world Fabric GameTests:

```bash
./gradlew spotlessCheck :common:test :fabric:runGameTest
```

To auto-format Java files with Spotless:

```bash
./gradlew spotlessApply
```

To verify all three loader builds:

```bash
./gradlew :fabric:build :neoforge:build :forge:build
```

## Commit Style

Use [Conventional Commits](https://www.conventionalcommits.org/) with short, clear descriptions (e.g., `feat:`, `fix:`, `docs:`, `test:`, `refactor:`, `chore:`). Keep pull requests focused and easy to review.

## Art & Audio Policy (CC0 Only, No AI Art)

Roundtrip accepts **no AI-generated art or audio**. Every texture, sprite, and sound effect must be created by a human artist under a verified **CC0 (Public Domain)** license:

1. Place the unmodified original download in `art_source/`.
2. Add full attribution (asset path, original work, artist, license, source URL, and local edits) to [CREDITS.md](CREDITS.md).

## AI-Assisted Contributions

Contributors using AI coding assistants (Claude Code, Gemini, Codex, etc.) must read and follow [AGENTS.md](AGENTS.md) and the repo skills in `.agents/skills/` (`code-quality`, `commit-style`, `openspec-workflow`, `asset-sourcing`). All contributions must pass automated tests and human review.
