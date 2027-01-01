# TODO

## Post-v1 / Next steps

- [ ] Live playtest in Minecraft 26.3 (`./gradlew :fabric:runClient`, `:neoforge:runClient`, `:forge:runClient`) and tune feel/particles/sounds by eye.
- [ ] Add NeoForge and Forge GameTest runners mirroring `RoundtripFabricGameTests`.
- [ ] Set up GitHub remote, CI workflow (build + test + GameTest), and Modrinth / CurseForge publishing.
- [ ] Route `ImpactRules` through full `EnchantmentHelper` hooks (Smite, Bane of Arthropods, modded enchantments) and add multi-part boss (`EnderDragonPart`) hit support.
- [ ] Explore a v1.1 `Chain` enchantment (bouncing between nearby mobs in a crowd) and dungeon/ocean-ruin loot table injections.
- [ ] Optional compatibility polish (Jade tooltips, advancements tab, LambDynamicLights integration).

## Completed (v1)

- [x] MultiLoader MC 26.3 scaffold (`common/`, `fabric/`, `neoforge/`, `forge/`) + Spotless + agent-agnostic skills.
- [x] Pure-Java flight core (`BoomerangStats`, `FlightRules`) + JUnit tests + dual reviewer approval + archived spec.
- [x] World integration (7 weapons, lore guidebook, `BoomerangItem`, `BoomerangEntity`, `ImpactRules`, `CatchRules`, gamerules, 3 loaders) + dual reviewer approval + archived spec.
- [x] Client renderer (`BoomerangRenderer` with full-bright cave glow) & per-weapon `BoomerangEffects` particle trails + archived spec.
- [x] Verified CC0 OpenGameArt 16×16 textures & OGG sounds + `art_source/` originals + `CREDITS.md` + recipes, models, enchantments, tags, lang.
- [x] `AssetConsistencyTest` + in-world Fabric GameTests (all 6 passing) + full Fabric/NeoForge/Forge JAR builds.
