# Roundtrip v1

Done means: A playable multi-loader Minecraft mod (Fabric, NeoForge, Forge) with a cohesive set of Terraria-inspired boomerangs and stackable spinning discs, crisp flight/return physics, open-licensed human art, and automated unit + GameTest coverage.

## Decided

- Mod name and ID: `Roundtrip` (`roundtrip`, kebab-case folder `roundtrip`) — short, memorable, covers both boomerangs and discs.
- Art policy: No AI art; only human-made CC0 / CC-BY assets with originals in `art_source/` and full attribution in `CREDITS.md`. In-game polish (particles, trails, emissive glow layers, impact sparks) is encouraged to make weapons feel great.
- Commit discipline: Conventional commits with short readable messages, 200–300 line human-sized PR commits, spec-first and skeleton-first staging.

- Target MC version and loaders: Start on **Minecraft 26.3** using a MultiLoader layout (`common/`, `fabric/`, `neoforge/`, `forge/`), keeping pure gameplay logic isolated from MC APIs so porting to 26.2, 26.1, or older versions later stays clean.
- Readability bar: Keep files cohesive and calm to scan — one clear job per class, no god-classes, and no superfluous micro-files that read better together.
- Core flight feel: Zero-gravity straight outbound flight; immediate return on mob hit (or after `pierceCount`), with return hits allowed on other mobs; standard boomerangs return on block hit while bouncing discs/chakrams ricochet up to `maxBounces`; return flight noclips through blocks and snaps back to the original slot; death drops the item while logout/teleport/dimension change returns it safely; no item pickup by default (save for a possible enchantment later).

## Open now

- [ ] V1 weapon roster & progression: which boomerangs and stackable discs ship in v1, and how players obtain them (crafting vs. loot vs. upgrades).
- [ ] Enchantment & combat integration: do boomerangs use vanilla enchantments (Sharpness, Fire Aspect, Loyalty/Pierce, Unbreaking) or custom enchantments, or both?
- [ ] Asset packs: select CC0 / CC-BY sprite and sound packs from itch.io / OpenGameArt for the v1 roster.

## Open later

- Mod compatibility (Jade tooltips, Better Combat, enchantments), waits for core weapon roster & entity design.
- Configuration surface (gamerules vs. config file + datapack tags), waits for flight feel and weapon stats.
- Publishing pipeline (Modrinth / CurseForge / GitHub Actions CI), waits for first playable multi-loader build.

## Not clear yet

- How Light Disc stacking interacts with Minecraft's durability and offhand/hotbar slots when multiple discs are in the air at once.

## Left out

- New world generation, ores, or biomes in v1 (keep vanilla-friendly).
- Backports to older Minecraft versions (1.20.1 / 1.21.x) until v1 is solid on the primary target version.
- Custom bosses or Terraria-style mana/accessories.
