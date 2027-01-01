# Roundtrip v1

Done means: A playable multi-loader Minecraft mod (Fabric, NeoForge, Forge) with a cohesive set of Terraria-inspired boomerangs and stackable spinning discs, crisp flight/return physics, open-licensed human art, and automated unit + GameTest coverage.

## Decided

- Mod name and ID: `Roundtrip` (`roundtrip`, kebab-case folder `roundtrip`) — short, memorable, covers both boomerangs and discs.
- Art policy: No AI art; only human-made CC0 / CC-BY assets with originals in `art_source/` and full attribution in `CREDITS.md`. In-game polish (particles, trails, emissive glow layers, impact sparks) is encouraged to make weapons feel great.
- Commit discipline: Conventional commits with short readable messages, 200–300 line human-sized PR commits, spec-first and skeleton-first staging.

- Target MC version and loaders: Start on **Minecraft 26.3** using a MultiLoader layout (`common/`, `fabric/`, `neoforge/`, `forge/`), keeping pure gameplay logic isolated from MC APIs so porting to 26.2, 26.1, or older versions later stays clean.
- Readability bar: Keep files cohesive and calm to scan — one clear job per class, no god-classes, and no superfluous micro-files that read better together.
- Core flight feel: Zero-gravity straight outbound flight; immediate return on mob hit (or after `pierceCount`), with return hits allowed on other mobs; standard boomerangs return on block hit while bouncing discs/chakrams ricochet up to `maxBounces`; return flight noclips through blocks and snaps back to the original slot; death drops the item while logout/teleport/dimension change returns it safely; no item pickup by default (save for a possible enchantment later).
- V1 weapon roster & progression (7 weapons + lore guidebook): Wooden Boomerang, Enchanted Boomerang, Ice Boomerang, Flamarang, Thorn Chakram (single, bouncing + poison), a mid-game stackable disc (stack of 3, e.g., Prismarine/Amethyst Disc), and Light Disc (late-game, stack of 5). Single boomerangs have normal vanilla durability; stackable discs have no durability so they stack cleanly. Includes an in-game guidebook explaining this in a lore-friendly way.
- Enchantments & combat: Single boomerangs support vanilla melee enchantments (Sharpness, Smite, Bane of Arthropods, Knockback, Fire Aspect, Looting, Unbreaking, Mending) plus two data-driven custom enchantments: **Windthrow** (range & speed) and **Ricochet** (extra wall bounces). Stackable discs are unenchantable so stacks never break.
- Code layout (`common/src/main/java/com/roundtrip/`): Domain-first layout with consistent naming — `platform/` (`PlatformHelper`), `registry/` (`ModItems`, `ModEntities`, `ModTags`), `boomerang/` (`BoomerangStats`, `BoomerangItem`, `BoomerangEntity`) + `boomerang/rules/` (`FlightRules`, `ImpactRules`, `CatchRules`), `guide/` (`GuideBookItem`), and `client/` (`BoomerangRenderer`, `BoomerangEffects`). Pure logic (`BoomerangStats`, `FlightRules`) has zero Minecraft imports.
- Modpack & server-admin friendliness: Expose predictable tuning knobs as world **gamerules** (e.g. damage multiplier, range multiplier, max bounce cap) plus **datapack tags** for recipes/loot/enchantments. Keep mixin footprint near-zero and test compatibility so Roundtrip drops cleanly into modpacks.
- Asset packs (all verified CC0): **CC0 Ranged Icons** (`Fleurman` / `AntumDeluge`, boomerangs), **Idylwild's Aerial Arsenal** (`Idylwild`, chakram + shurikens), **Angel Weapons - Set** (`Cethiel`, celestial chakram for Light Disc), and **Ninja Adventure** (`pixel-boy`, native 16×16 items/guidebook/SFX), plus CC0 sounds from **Swishes Sound Pack** (`artisticdude`), **Metal clang sounds** (`bart`), and **Bell dings/chimes** (`PWL`). Originals go in `art_source/` with full credit in `CREDITS.md`; swappable anytime.

## Open now

- *(All v1 planning decisions settled — ready to scaffold Gradle and propose the first OpenSpec change.)*

## Open later

- Mod compatibility (Jade tooltips, Better Combat, enchantments), waits for core weapon roster & entity design.
- Publishing pipeline (Modrinth / CurseForge / GitHub Actions CI), waits for first playable multi-loader build.

## Not clear yet

- Exact crafting/loot recipes and name for the mid-game 3-stack disc (can pair cleanly with the chosen CC0/CC-BY sprite pack).

## Left out

- New world generation, ores, or biomes in v1 (keep vanilla-friendly).
- Backports to older Minecraft versions (1.20.1 / 1.21.x) until v1 is solid on the primary target version.
- Custom bosses or Terraria-style mana/accessories.
