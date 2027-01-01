# Roundtrip

**Throwable boomerangs and spinning discs for Minecraft, inspired by Terraria.**

Throw a boomerang across a cave, knock back a creeper, and catch it right back in your hand — or stack a handful of spinning light discs to keep up a steady barrage. Roundtrip is built to feel at home next to vanilla weapons and work across Fabric, NeoForge, and Forge.

> **Status:** Early design and planning. No playable build yet.

## Project docs

- [Overview & Design](docs/overview/design.md) — plain-English look at what the mod does, why it exists, and how it is organized.
- [Boomerangs & Flight Design](docs/boomerang/design.md) — how throwing, wall bounces, catching, and stackable discs work from first throw to edge cases.
- [OpenSpec Plan](openspec/plans/roundtrip-v1.md) — settled v1 design decisions and roadmap.
- [Asset Credits](CREDITS.md) — every third-party texture and sound, with artist credit and license.
- [TODO](TODO.md) — current open items and blockers.

## Art policy (no AI art)

Roundtrip does **not** use AI-generated art. Every sprite and sound comes from human artists under open licenses (such as CC0 or CC-BY) on platforms like itch.io and OpenGameArt, with only light resizing or palette tweaks so they fit Minecraft cleanly. Originals live in `art_source/` and every artist is credited in [CREDITS.md](CREDITS.md).

## AI use

Code, specs, and docs in this repository are developed with AI coding assistants (such as Claude Code, Gemini, and Codex) under human direction, review, and testing. Features are planned with [OpenSpec](https://github.com/Fission-AI/OpenSpec), built in small, reviewable commits, and verified with automated tests and in-game playtesting.

## Contributing

Contributor instructions and agent-agnostic skills live in [AGENTS.md](AGENTS.md) and `.agents/skills/` so anyone — with or without an AI assistant — can follow the same design, spec, and commit standards.

## License

Code is MIT licensed; see [LICENSE](LICENSE). Third-party art and audio keep their own open licenses as listed in [CREDITS.md](CREDITS.md).
