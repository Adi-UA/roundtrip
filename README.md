# Roundtrip

<!-- Replace YOUR_GITHUB_USER and YOUR_MODRINTH_SLUG once published -->
[![CI](https://img.shields.io/github/actions/workflow/status/YOUR_GITHUB_USER/roundtrip/ci.yml?branch=main&label=CI)](https://github.com/YOUR_GITHUB_USER/roundtrip/actions)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Minecraft](https://img.shields.io/badge/Minecraft-26.3-brightgreen.svg)](https://www.minecraft.net/)
[![Loaders](https://img.shields.io/badge/Loaders-Fabric%20%7C%20NeoForge%20%7C%20Forge-orange.svg)](#architecture)
[![Modrinth Version](https://img.shields.io/modrinth/v/YOUR_MODRINTH_SLUG?label=Modrinth&color=00AF5C)](https://modrinth.com/mod/YOUR_MODRINTH_SLUG)
[![Modrinth Downloads](https://img.shields.io/modrinth/dt/YOUR_MODRINTH_SLUG?label=Downloads&color=00AF5C)](https://modrinth.com/mod/YOUR_MODRINTH_SLUG)

**Throwable boomerangs and spinning discs for Minecraft 26.3, inspired by Terraria.**

Throw a boomerang down a cave, knock back a creeper, and catch it right back in your original hotbar slot — or stack 3 **Tideglass Discs** or 5 glowing **Aether Discs** to juggle a steady barrage. Roundtrip ships for **Fabric**, **NeoForge**, and **Forge** on **Minecraft 26.3** from one shared `common/` codebase using a **zero-mixin** architecture, human-made CC0 art, and world gamerules for server/modpack tuning.

## Showcase (`v0.8` beta)

*All clips below are captured in real Minecraft 26.3 gameplay with **Sodium**, **Iris** (*Complementary Reimagined*), **3D Skin Layers**, **Not Enough Animations**, and **Hold My Items**.*

![Roundtrip Full Gameplay Trailer](media/gifs/roundtrip_trailer.gif)

| Solar Burst (*Aether Disc*) | Tidal Vortex (*Tideglass Disc*) |
|---|---|
| ![Aether Disc Solar Burst](media/gifs/solar_burst.gif) | ![Tideglass Disc Tidal Vortex](media/gifs/tidal_vortex.gif) |

| Ricochet Blink (*Jade Chakram*) | Clash of Rings (*Duel*) |
|---|---|
| ![Jade Chakram Ricochet Blink](media/gifs/ricochet_blink.gif) | ![Jade vs Aether Duel](media/gifs/clash_of_rings.gif) |

| Early-Game Boomerangs (*Wooden & Starbound*) | Fire & Ice (*Cinderwing & Glacier*) |
|---|---|
| ![Starter Cabin Boomerang Defense](media/gifs/bank_shot.gif) | ![Fire and Ice Bridge Ambush](media/gifs/fire_and_ice.gif) |

## Weapons & features (`v0.8` beta)

- **Durable boomerangs** (accept vanilla melee enchantments + **Windthrow** and **Ricochet**):
  - **Wooden Boomerang** — compact starter weapon crafted from planks and sticks.
  - **Starbound Boomerang** — upgraded with gold, lapis, and amethyst; glows in dark caves.
  - **Glacier Boomerang** — crafted with blue ice and iron; chills and slows targets.
  - **Cinderwing** — forged with blaze rods and magma cream; ignites foes and survives lava.
  - **Jade Chakram** — bounces off walls up to 4 times, poisons targets, and unlocks **Jade Blink**.
- **Resonant stackable discs** (unbreakable, unenchantable):
  - **Tideglass Disc** — stacks to 3, bounces off walls twice, and unlocks **Tidal Vortex**.
  - **Aether Disc** — stacks to 5, bounces off walls 4 times, glows brightly, and unlocks **Solar Burst**.
- **3 mid-flight special abilities** (press `R` while airborne, rebindable):
  - **Jade Blink** (*Jade Chakram*) — blink directly to the chakram's mid-flight position with a collision-safe arrival slash that poisons nearby foes.
  - **Tidal Vortex** (*Tideglass Disc*) — pull nearby foes inward into a swirling water vortex, slowing them and extinguishing fire.
  - **Solar Burst** (*Aether Disc*) — expand mid-air into a wide luminous shockwave that knocks back nearby foes before snapping home.
- **Lore-friendly Roundtrip Guide:** 6-page translatable in-game book explaining every tier, special abilities, why resonant discs never wear down, and server gamerules.
- **Server & modpack gamerules:**
  - `roundtrip:damage_multiplier_percent` (`10`–`500`, default `100`)
  - `roundtrip:range_multiplier_percent` (`25`–`300`, default `100`)
  - `roundtrip:max_bounce_cap` (`0`–`16`, default `8`)

## Architecture

Roundtrip targets **Minecraft 26.3** across **Fabric**, **NeoForge**, and **Forge** from a single shared `common/` module with **zero mixins**. Flight math, catch rules, impact logic, and active-ability cooldowns live in pure, unit-tested Java under `common/`, while each loader module contains only thin registration and platform glue.

## Live playtest & build commands

From the repository root (requires Java 21+ to launch Gradle; Gradle toolchain provisions Java 25 automatically):

```bash
# Quick playtest launcher (defaults to fabric; also accepts neoforge or forge)
./scripts/playtest.sh
./scripts/playtest.sh neoforge
./scripts/playtest.sh forge

# Inside a Superflat Creative world, build the instant demo range & stock your hotbar:
#   /function roundtrip:demo_arena

# Run formatting checks, unit tests, in-world Fabric GameTests, and build all 3 loader JARs
./gradlew spotlessCheck :common:test :fabric:runGameTest :fabric:build :neoforge:build :forge:build
```

Built JARs land in `fabric/build/libs/`, `neoforge/build/libs/`, and `forge/build/libs/`.

## Project docs

- [Overview & Design](docs/overview/design.md) — plain-English look at what the mod does, why it exists, and how it is organized.
- [Boomerangs & Flight Design](docs/boomerang/design.md) — throwing, wall ricochets, catching, stackable discs, and safety recovery.
- [Visuals & Audio Design](docs/visuals/design.md) — spinning 3D render, full-bright cave glow, and per-weapon particle trails.
- [Asset Credits](CREDITS.md) — every third-party CC0 texture and sound, with artist credit and source URL.
- [Contributing](CONTRIBUTING.md) — local setup, test commands, commit conventions, and art rules.
- [Security Policy](SECURITY.md) — vulnerability reporting and multiplayer server-safety guarantees.
- [TODO](TODO.md) — post-v1 roadmap items.

## Art policy (no AI art)

Roundtrip uses **no AI-generated art**. Every sprite and sound comes from human artists under verified **CC0** licenses on OpenGameArt, with unmodified originals in `art_source/` and full artist attribution in [CREDITS.md](CREDITS.md), enhanced in-game with Minecraft particles and full-bright glow.

## AI use & contributing

Code, specs, and docs in this repository are developed with AI coding assistants under human direction, design review, automated tests (JUnit + in-world GameTests), and live playtesting. Agent-agnostic rules and skills live in [AGENTS.md](AGENTS.md) and `.agents/skills/` so Claude Code, Gemini, and Codex contributors share the same high bar. See [CONTRIBUTING.md](CONTRIBUTING.md) for details.

## License

Code is MIT licensed; see [LICENSE](LICENSE). Third-party art and audio keep their CC0 licenses as listed in [CREDITS.md](CREDITS.md).
