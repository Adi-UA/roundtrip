# Roundtrip Overview

Minecraft has two great ways to fight: swords up close, and bows or crossbows from far away. Between those two sits a gap. Tridents try to fill it, but Loyalty tridents arrive late, eat enchantment slots, and feel heavy. Terraria solved that middle range years ago with boomerangs and spinning light discs — snappy, reusable throwing weapons that reward timing, positioning, and corridor bounces.

**Roundtrip** brings that middle-range combat loop to Minecraft in a way that feels native to vanilla: no new ores, no world-generation clutter, human-made open-licensed art paired with crisp in-game particle and glow effects, and full multi-loader support across Fabric, NeoForge, and Forge.

## The player experience, from first throw to late game

1. **Early game — a reliable backup weapon.** On your first night, you craft a **Wooden Boomerang** from planks and sticks. You throw it down a dark tunnel, knock back a creeper before it hisses, and catch it right back in the same hotbar slot.
2. **Mid game — elemental tools and corridor tricks.** As you explore caves, snowy biomes, jungles, and the Nether, you upgrade into specialized boomerangs: **Enchanted Boomerang** (faster, glowing starlight trail), **Ice Boomerang** (brief frost and slowness), **Flamarang** (sets targets alight and survives lava), and **Thorn Chakram** (ricochets off cave walls and applies short poison).
3. **Mid-to-late game — juggling multiple discs.** Mid-game introduces your first **3-stack spinning disc**, letting you keep three discs in the air at once. Late-game culminates in the **Light Disc**, which stacks to **5**, glows brightly in dark caves, bounces off walls, and lets you maintain a rhythmic barrage.
4. **Learning in-world.** An in-game **Roundtrip Guide** explains each tier, why durable boomerangs accept enchantments while resonant stackable discs stay unbreakable and unenchantable, and how to land trick wall bounces.

## How the mod is organized

Roundtrip is split into a handful of clear areas so any player or contributor can find where a rule lives in seconds:

| Area | What it owns | Human doc |
| :--- | :--- | :--- |
| **Overview** | Why Roundtrip exists, progression arc, and modpack posture | `docs/overview/design.md` |
| **Boomerangs & Flight** | Throwing, zero-gravity flight, wall ricochets, mob hits, catching, and stackable discs | [docs/boomerang/design.md](../boomerang/design.md) |
| **Guidebook** *(planned)* | In-world lore guide and progression hints | `docs/guide/design.md` |
| **Visuals & Audio** *(planned)* | Spinning 3D render, emissive glow layers, particle trails, and CC0 sound cues | `docs/visuals/design.md` |

In code, 95% of the mod lives once in `common/` (organized into `registry/`, `boomerang/`, `boomerang/rules/`, `guide/`, and `client/`), while `fabric/`, `neoforge/`, and `forge/` each stay thin loader bridges.

## Rules to know

- **Vanilla-first and modpack-ready.** No new ores, biomes, or world-gen changes. Damage sources, recipes, loot, and enchantments use standard Minecraft tags and data files.
- **Server-admin friendly.** Predictable balance knobs (damage multiplier, range multiplier, bounce cap) live as world **gamerules** so server owners and modpack makers can tune Roundtrip without editing code.
- **Near-zero mixin footprint.** Use vanilla APIs and loader hooks first so Roundtrip sits quietly beside big combat, optimization, and shader mods.
- **No AI art.** Every sprite and sound comes from a verified human-made open-licensed pack (CC0 / CC-BY), credited in [CREDITS.md](../../CREDITS.md), and elevated in-game with particles and emissive glow.

## When things go wrong

- **Never lose your weapon.** Whether a boomerang flies behind a wall, you teleport across the map, you log out mid-throw, or you die in combat, Roundtrip guarantees the weapon either returns safely to your inventory or drops cleanly with your gear. Exact recovery rules live in [docs/boomerang/design.md](../boomerang/design.md).

## Details for agents

- Main v1 plan: [docs/openspec/plans/roundtrip-v1.md](../openspec/plans/roundtrip-v1.md)
- Specs: [boomerang-flight](../openspec/specs/boomerang-flight/spec.md) · [boomerang-world](../openspec/specs/boomerang-world/spec.md) · [boomerang-vfx](../openspec/specs/boomerang-vfx/spec.md)
