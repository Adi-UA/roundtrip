<p align="center">
  <img src="common/src/main/resources/assets/roundtrip/textures/item/light_disc.png" width="84" alt="Roundtrip Aether Disc">
</p>

# Roundtrip

[![CI](https://img.shields.io/github/actions/workflow/status/Adi-UA/roundtrip/ci.yml?branch=main&label=CI)](https://github.com/Adi-UA/roundtrip/actions)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1%20%E2%80%93%2026.3-brightgreen.svg)](#downloads--releases)
[![Modrinth](https://img.shields.io/modrinth/dt/roundtrip?logo=modrinth&label=Modrinth&color=00AF5C)](https://modrinth.com/mod/roundtrip)
[![CurseForge](https://img.shields.io/curseforge/dt/1928406?logo=curseforge&label=CurseForge&color=F16436)](https://www.curseforge.com/minecraft/mc-mods/roundtrip)

**Throwable boomerangs and spinning discs for Minecraft 1.20.1 – 26.3, inspired by Terraria and Necesse.**

I'm primarily building Roundtrip for our private server, so it's tuned around how we like to play — that said, feedback, bug reports, and feature requests are always welcome! Throw a boomerang down a cave and catch it right back in your original hotbar slot, bounce a chakram around a corner, or juggle a stack of glowing discs through a crowd.

<p align="center">
  <img src="media/gifs/roundtrip_trailer.gif" width="100%" alt="Roundtrip gameplay trailer">
</p>

## The arsenal

<table align="center">
  <tr>
    <td align="center"><img src="common/src/main/resources/assets/roundtrip/textures/item/wooden_boomerang.png" width="64" alt="Wooden Boomerang"><br><b>Wooden Boomerang</b><br>compact starter</td>
    <td align="center"><img src="common/src/main/resources/assets/roundtrip/textures/item/enchanted_boomerang.png" width="64" alt="Starbound Boomerang"><br><b>Starbound Boomerang</b><br>glows in dark caves</td>
    <td align="center"><img src="common/src/main/resources/assets/roundtrip/textures/item/ice_boomerang.png" width="64" alt="Glacier Boomerang"><br><b>Glacier Boomerang</b><br>chills & slows foes</td>
    <td align="center"><img src="common/src/main/resources/assets/roundtrip/textures/item/flamarang.png" width="64" alt="Cinderwing"><br><b>Cinderwing</b><br>ignites & lava-safe</td>
  </tr>
  <tr>
    <td align="center"><img src="common/src/main/resources/assets/roundtrip/textures/item/thorn_chakram.png" width="64" alt="Jade Chakram"><br><b>Jade Chakram</b><br>4 bounces · Jade Blink</td>
    <td align="center"><img src="common/src/main/resources/assets/roundtrip/textures/item/prismarine_disc.png" width="64" alt="Tideglass Disc"><br><b>Tideglass Disc</b><br>stacks to 3 · Tidal Vortex</td>
    <td align="center"><img src="common/src/main/resources/assets/roundtrip/textures/item/light_disc.png" width="64" alt="Aether Disc"><br><b>Aether Disc</b><br>stacks to 5 · Solar Burst</td>
    <td align="center"><b>Press <code>R</code> mid-flight</b><br>to trigger your active<br>special ability<br><i>(rebindable)</i></td>
  </tr>
</table>

- **Jade Blink** (*Jade Chakram*) — blink to the chakram's mid-flight spot with a safe arrival slash that poisons nearby mobs.
- **Tidal Vortex** (*Tideglass Disc*) — pull nearby mobs inward into a swirling vortex, slowing them and putting out fire.
- **Solar Burst** (*Aether Disc*) — expand mid-air into a wide luminous shockwave before snapping straight back to your hand.

## In action (`v0.8`)

*All clips are staged scenes recorded inside Minecraft 26.3 with the real mod. They use **Sodium**, **Iris** (*Complementary Reimagined*), **3D Skin Layers**, and [**Custom Player Animations**](https://modrinth.com/mod/cpa) by RazorPlay01 for the fighter movement. Roundtrip does not include these mods.*

| Solar Burst (*Aether Disc*) | Tidal Vortex (*Tideglass Disc*) |
|---|---|
| ![Aether Disc Solar Burst](media/gifs/solar_burst.gif) | ![Tideglass Disc Tidal Vortex](media/gifs/tidal_vortex.gif) |

| Ricochet Blink (*Jade Chakram*) | Supports Server PvP (*Jade vs. Aether*) |
|---|---|
| ![Jade Chakram Ricochet Blink](media/gifs/ricochet_blink.gif) | ![Jade vs Aether Duel](media/gifs/clash_of_rings.gif) |

| Starter Boomerangs (*Wooden & Starbound*) | Fire & Ice (*Cinderwing & Glacier*) |
|---|---|
| ![Starter Cabin Boomerang Defense](media/gifs/bank_shot.gif) | ![Fire and Ice Bridge Ambush](media/gifs/fire_and_ice.gif) |

## Enchantments & in-game guide

Durable boomerangs (Wooden through Jade Chakram) accept vanilla melee and durability enchantments (**Sharpness**, **Smite**, **Bane of Arthropods**, **Knockback**, **Fire Aspect**, **Unbreaking**, **Mending**) plus two custom enchantments; stackable discs (Tideglass & Aether) are unbreakable and unenchantable for game balance reasons.

- **Windthrow (I–III)** — adds `+20%` range and `+12%` flight speed per level (enchanting table, librarian trades, loot chests).
- **Ricochet (I–II)** — adds `+1` wall bounce per level (capped by the world gamerule; enchanting table, trades, loot).
- **Roundtrip Guide** — a 6-page in-game book (craftable with a Book, Planks, and a Stick) covering every tier, mid-flight ability, and server gamerule.

## Built for modpacks

Feel free to drop Roundtrip into your server or modpack. Here is how it stays out of the way:

- **Zero mixins.** Uses only vanilla and loader public APIs across Fabric, NeoForge, and Forge, keeping mod conflicts to a minimum.
- **Works with visual & QoL mods.** Tested alongside Sodium, Iris shaders, 3D Skin Layers, Not Enough Animations, and Hold My Items.
- **Per-world gamerules.** Tune balance live on any server without client config mismatches:
  - `roundtrip:damage_multiplier_percent` (`10`–`500`, default `100`)
  - `roundtrip:range_multiplier_percent` (`25`–`300`, default `100`)
  - `roundtrip:max_bounce_cap` (`0`–`16`, default `8`)
- **Data-driven & tested.** Recipes, item tags, and enchantments can be overridden with datapacks. Every build runs JUnit tests, in-world Fabric GameTests, and a clean client-startup log check.

## Downloads & releases

`v0.8.0` JARs for **Fabric** (requires [Fabric API](https://modrinth.com/mod/fabric-api)), **NeoForge**, and **Forge**:

| Where | Status |
|---|---|
| [GitHub Releases](https://github.com/Adi-UA/roundtrip/releases) | Available now |
| [Modrinth](https://modrinth.com/mod/roundtrip) | Under review, available soon |
| [CurseForge](https://www.curseforge.com/minecraft/mc-mods/roundtrip) | Under review, available soon |

In the meantime, you can also [build from source](#playtest--build-locally). `main` targets 26.3, and each older version has its own branch, such as `port/1.21.4`.

Supported versions (`v0.8.0`): **26.3**, **26.2**, **26.1**, **1.21.4**, and **1.21.1** (Fabric, NeoForge, Forge), plus **1.20.1** (Fabric, Forge). Older ports keep full gameplay parity within each version's vanilla APIs (handheld disc glow requires MC 1.21.2+, and on 1.20.1 Fabric custom enchantments appear in villager trades and loot chests rather than the enchanting table).

## Playtest & build locally

Requires Java 21+ to launch Gradle (the toolchain provisions Java 25 automatically):

```bash
./scripts/playtest.sh            # launch Fabric client (or pass neoforge / forge)
# Inside a Superflat Creative world, build the demo arena & stock your hotbar:
#   /function roundtrip:demo_arena

./gradlew spotlessCheck :common:test :fabric:runGameTest :fabric:build :neoforge:build :forge:build
```

More docs: [Overview & Design](docs/overview/design.md) · [Boomerangs & Flight](docs/boomerang/design.md) · [Visuals & Audio](docs/visuals/design.md) · [Credits](CREDITS.md) · [Contributing](CONTRIBUTING.md) · [Security](SECURITY.md) · [Features Being Explored](docs/roadmap.md).

## AI use & art credits

Code, tests, and docs in Roundtrip are built with AI coding assistants (Claude Code and Gemini) under human direction, design review, automated tests, and live playtesting. Contributor guides live in [AGENTS.md](AGENTS.md) and [CONTRIBUTING.md](CONTRIBUTING.md) if you'd like to jump in.

No art is generated from scratch by AI. All base sprites and sounds come from human creators under **CC0** licenses on OpenGameArt — sprites by **[Idylwild](https://opengameart.org/content/idylwilds-aerial-arsenal)**, sounds by **[artisticdude](https://opengameart.org/content/swishes-sound-pack)** and **[bart](https://opengameart.org/content/metal-clang-sounds)** — with AI-assisted palette recoloring scripts used to tint each weapon tier. Unmodified originals stay in `art_source/` and every edit is listed in [CREDITS.md](CREDITS.md).

## Feedback & license

Spotted a bug or have an idea? Open an issue or pull request anytime. Code is Apache-2.0 licensed ([LICENSE](LICENSE), [NOTICE](NOTICE)); third-party art and audio keep their CC0 licenses ([CREDITS.md](CREDITS.md)).
