# Proposal: Boomerang World Integration

## Why

With `BoomerangStats` and pure-Java `FlightRules` verified and archived, Roundtrip needs the Minecraft world layer so players can actually hold, throw, hit mobs, bounce off cave walls, catch weapons back in their original hotbar slot, and tune balance with server gamerules across Fabric, NeoForge, and Forge.

Source: [docs/boomerang/design.md](../../docs/boomerang/design.md), [openspec/plans/roundtrip-v1.md](../../plans/roundtrip-v1.md).

## What changes

- Register all 7 v1 weapons (Wooden Boomerang, Enchanted Boomerang, Ice Boomerang, Flamarang, Thorn Chakram, Prismarine Disc [3-stack], Light Disc [5-stack]) and the lore-friendly Roundtrip Guide.
- Register the thrown `BoomerangEntity`, sound events, creative tab, item/enchantment tags, and world gamerules (`damage_multiplier_percent`, `range_multiplier_percent`, `max_bounce_cap`).
- Implement `BoomerangItem`, `BoomerangEntity`, `ImpactRules` (damage, knockback, frost/fire/poison, per-mob hit cooldown), and `CatchRules` (original-slot return, stack merge, death/teleport/logout safety).
- Wire thin registration hooks in `fabric/`, `neoforge/`, and `forge/`.

## Out of scope

- Client 3D spinning renderer, emissive glow pass, and particle trails (Milestone 3).
- CC0 pixel-art textures, sound OGG files, crafting recipes, and custom enchantment JSONs (Milestone 4).
- Multi-loader GameTest suite (Milestone 5).
