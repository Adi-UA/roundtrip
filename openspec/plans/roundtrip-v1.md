# Roundtrip v1

Done means: A playable multi-loader Minecraft mod (Fabric, NeoForge, Forge) with a cohesive set of Terraria-inspired boomerangs and stackable spinning discs, crisp flight/return physics, open-licensed human art, and automated unit + GameTest coverage.

## Decided

- Mod name and ID: `Roundtrip` (`roundtrip`, kebab-case folder `roundtrip`) — short, memorable, covers both boomerangs and discs.
- Art policy: No AI art; only human-made CC0 / CC-BY assets with originals in `art_source/` and full attribution in `CREDITS.md`. In-game polish (particles, trails, emissive glow layers, impact sparks) is encouraged to make weapons feel great.
- Commit discipline: Conventional commits with short readable messages, 200–300 line human-sized PR commits, spec-first and skeleton-first staging.

- Target MC version and loaders: Start on **Minecraft 26.3** using a MultiLoader layout (`common/`, `fabric/`, `neoforge/`, `forge/`), keeping pure gameplay logic isolated from MC APIs so porting to 26.2, 26.1, or older versions later stays clean.
- Readability bar: Keep every Java file small and approachable (target <= 150–200 lines, one clear job per file) so opening any file never feels overwhelming.

## Open now

- [ ] Core flight feel: how boomerangs behave on mob hit, block bounce, max range, and player movement/death/chunk unload.
- [ ] V1 weapon roster & progression: which boomerangs and stackable discs ship in v1, and how players obtain them (crafting vs. loot vs. upgrades).
- [ ] Enchantment & combat integration: do boomerangs use vanilla enchantments (Sharpness, Fire Aspect, Loyalty/Pierce, Unbreaking) or custom enchantments, or both?
- [ ] Asset packs: select CC0 / CC-BY sprite and sound packs from itch.io / OpenGameArt for the v1 roster.

## Open later

- Mod compatibility (Jade tooltips, Better Combat, enchantments), waits for core weapon roster & entity design.
- Configuration surface (gamerules vs. config file + datapack tags), waits for flight feel and weapon stats.
- Publishing pipeline (Modrinth / CurseForge / GitHub Actions CI), waits for first playable multi-loader build.

## Not clear yet

- Whether thrown boomerangs should pick up dropped items on the way back (like some Minecraft boomerang mods) or stay purely combat-focused like Terraria.
- How Light Disc stacking interacts with Minecraft's durability and offhand/hotbar slots when multiple discs are in the air at once.

## Left out

- New world generation, ores, or biomes in v1 (keep vanilla-friendly).
- Backports to older Minecraft versions (1.20.1 / 1.21.x) until v1 is solid on the primary target version.
- Custom bosses or Terraria-style mana/accessories.
