# Roundtrip

**Throwable boomerangs and spinning discs for Minecraft 26.3, inspired by Terraria.**

Throw a boomerang down a cave, knock back a creeper, and catch it right back in your original hotbar slot — or stack 3 Prismarine Discs or 5 glowing Light Discs to juggle a steady barrage. Roundtrip ships for **Fabric**, **NeoForge**, and **Forge** from one shared `common/` codebase, with zero AI art and world gamerules for server/modpack tuning.

## Weapons & features (v1)

- **Durable boomerangs** (accept vanilla melee enchantments + **Windthrow** and **Ricochet**): **Wooden Boomerang**, **Enchanted Boomerang**, **Ice Boomerang**, **Flamarang**, and **Thorn Chakram** (4 wall bounces + poison).
- **Resonant stackable discs** (unbreakable, unenchantable): **Prismarine Disc** (stacks to 3, 2 wall bounces) and **Light Disc** (stacks to 5, 3 wall bounces, luminous glow & light ribbon).
- **Lore-friendly Roundtrip Guide:** 6-page translatable in-game book explaining every tier, why resonant discs never wear down, and server gamerules.
- **Server & modpack gamerules:** `roundtrip:damage_multiplier_percent`, `roundtrip:range_multiplier_percent`, and `roundtrip:max_bounce_cap`.

## Live playtest & build commands

From the repository root (requires Java 21+ to launch Gradle; Gradle toolchain provisions Java 25 automatically):

```bash
# Quick playtest launcher (defaults to fabric; also accepts neoforge or forge)
./scripts/playtest.sh
./scripts/playtest.sh neoforge
./scripts/playtest.sh forge

# Inside a Superflat Creative world, build the instant demo range & stock your hotbar:
#   /function roundtrip:demo_arena

# Run unit tests, in-world Fabric GameTests, formatting checks, and build all 3 loader JARs
./gradlew :common:test :fabric:runGameTest :fabric:build :neoforge:build :forge:build spotlessCheck
```

Built JARs land in `fabric/build/libs/`, `neoforge/build/libs/`, and `forge/build/libs/`.

## Project docs

- [Overview & Design](docs/overview/design.md) — plain-English look at what the mod does, why it exists, and how it is organized.
- [Boomerangs & Flight Design](docs/boomerang/design.md) — throwing, wall ricochets, catching, stackable discs, and safety recovery.
- [Visuals & Audio Design](docs/visuals/design.md) — spinning 3D render, full-bright cave glow, and per-weapon particle trails.
- [Asset Credits](CREDITS.md) — every third-party CC0 texture and sound, with artist credit and source URL.
- [TODO](TODO.md) — post-v1 roadmap items.

## Art policy (no AI art)

Roundtrip uses **no AI-generated art**. Every sprite and sound comes from human artists under verified **CC0** licenses on OpenGameArt, with unmodified originals in `art_source/` and full artist attribution in [CREDITS.md](CREDITS.md), enhanced in-game with Minecraft particles and full-bright glow.

## AI use & contributing

Code, specs, and docs in this repository are developed with AI coding assistants under human direction, design review, automated tests (JUnit + in-world GameTests), and live playtesting. Agent-agnostic rules and skills live in [AGENTS.md](AGENTS.md) and `.agents/skills/` so Claude Code, Gemini, and Codex contributors share the same high bar.

## License

Code is MIT licensed; see [LICENSE](LICENSE). Third-party art and audio keep their CC0 licenses as listed in [CREDITS.md](CREDITS.md).
