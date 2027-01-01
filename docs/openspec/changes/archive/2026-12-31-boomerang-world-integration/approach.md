# Approach: Boomerang World Integration

## Architecture

Follows the agreed domain-first layout in `common/src/main/java/com/roundtrip/`:

- `registry/` — `ModItems`, `ModEntities`, `ModSounds`, `ModGameRules`, `ModTags`, `ModCreativeTab` (all registered via `Roundtrip.REGISTRATIONS` in vanilla order so Fabric, NeoForge, and Forge share one source of truth).
- `boomerang/` — `BoomerangItem` (right-click throw, durability vs. stackable disc handling, enchantment gating) and `BoomerangEntity` (thin `Entity` delegating physics to `FlightRules`, combat to `ImpactRules`, and inventory return to `CatchRules`).
- `boomerang/rules/` — `ImpactRules` (damage scaling with gamerule & enchantments, knockback, elemental effects, per-mob hit cooldown) and `CatchRules` (slot-aware return, stack merge, death/logout/teleport safety).
- `guide/` — `GuideBook` building a vanilla `WrittenBookContent` item with translatable lore pages (zero custom GUI screens, native Minecraft book UI across all loaders).

## Key decisions

### Vanilla `WrittenBookContent` vs. custom guidebook GUI

| Option | Pros | Cons |
| :--- | :--- | :--- |
| Vanilla `WrittenBookContent` with translatable keys | Works identically on Fabric, NeoForge, and Forge with zero client screen code; localized automatically | Plain book styling only |
| Custom `Screen` class | Custom graphics/tabs | Extra client boilerplate and version-fragile GUI rendering |

**Decision:** Use vanilla `WrittenBookContent` (the same proven pattern as Fertile Grounds) so the lore guidebook is rock-solid across loaders and future MC versions.

### Entity serialization & client sync

`BoomerangEntity` syncs only the held `ItemStack` (via `EntityDataAccessor<ItemStack>`) so the client renderer knows which boomerang sprite and glow/particles to draw, while keeping flight state, source slot, and owner UUID on the server and persisted via `addAdditionalSaveData` / `readAdditionalSaveData`.
