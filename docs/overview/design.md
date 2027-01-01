# Roundtrip Overview

Roundtrip adds throwable boomerangs and spinning discs to Minecraft, inspired by Terraria's returning melee weapons. You throw them like a projectile, they hit mobs (or bounce off walls), and they fly right back into your hand.

## How it works

1. You craft or find a boomerang or spinning disc.
2. Right-click to throw it along your aim line.
3. The weapon spins forward until it hits its max range, strikes a mob, or bounces off a block.
4. It curves back toward you and returns to your inventory when it reaches you.
5. Stackable discs let you throw several in a row, up to the stack size you are holding.

## The main parts

| Part | Job | Folder |
| :--- | :--- | :--- |
| Mod registrations | All items, entities, and enchantment tags in one place | `common/.../registry/` *(planned)* |
| Boomerang core & rules | Stat cards, held items, thrown entity, plus Flight, Impact, and Catch rules | `common/.../boomerang/` *(planned)* |
| Guidebook | Lore-friendly in-game Roundtrip Guide | `common/.../guide/` *(planned)* |
| Client visuals | Spinning render, emissive glow layers, particle trails, and bounce sparks | `common/.../client/` *(planned)* |
| Loader glue | Thin Fabric, NeoForge, and Forge startup and registration hooks | `fabric/`, `neoforge/`, `forge/` *(planned)* |
| Specs and plans | Exact behavior promises and active feature proposals | `openspec/` |
| Human docs | Plain-English design guides and key decision records | `docs/` |

## Rules to know

- **Vanilla-first feel.** Weapons should fit alongside bows, tridents, and swords without adding new ores or world generation unless a later tier truly earns it.
- **No AI art.** Every sprite and sound uses a human-made open-licensed asset credited in `CREDITS.md`.
- **Multi-loader from day one.** Gameplay logic lives once in `common/` so Fabric, NeoForge, and Forge behave the same way.

## When things go wrong

- If you move far away or die while a boomerang is in flight, it should never vanish silently — exact recovery rules (drop as item vs. teleport back) will be settled in the v1 flight spec.

## Details for agents

- Active v1 planning: [openspec/plans/roundtrip-v1.md](../../openspec/plans/roundtrip-v1.md)
- Specs will live under `openspec/specs/` once the first feature is specified.
