# boomerang-world Specification

## Purpose

Defines the in-world Minecraft integration for Roundtrip: the seven v1 boomerangs and discs, lore guidebook, throwing and slot tracking, mob combat and elemental effects, block bounce collisions, slot-aware catching and safety recovery, and per-world gamerules.

## Requirements

### Requirement: V1 weapon roster and guidebook
Roundtrip provides seven throwable weapons with distinct stat cards plus a lore-friendly guidebook.

#### Scenario: Seven registered weapons
- **WHEN** the mod initializes on Fabric, NeoForge, or Forge
- **THEN** `wooden_boomerang`, `enchanted_boomerang`, `ice_boomerang`, `flamarang`, `thorn_chakram`, `prismarine_disc` (max stack 3, unbreakable), and `light_disc` (max stack 5, unbreakable) are registered along with the Roundtrip creative tab and lore guidebook

### Requirement: Throwing boomerangs and stackable discs
Right-clicking a boomerang launches a spinning `BoomerangEntity` carrying the thrown item and remembering its source inventory slot.

#### Scenario: Throwing a durable single boomerang
- **WHEN** a survival player right-clicks a durable single boomerang (stack size 1)
- **THEN** a `BoomerangEntity` spawns moving along the player's look direction, the held stack is moved into the entity, and the source hotbar or offhand slot is recorded for return

#### Scenario: Throwing in Creative mode
- **WHEN** a Creative-mode player right-clicks any boomerang or disc
- **THEN** the held item is not consumed and the launched `BoomerangEntity` is marked non-returning so catching it never duplicates items

#### Scenario: Throwing a stackable disc
- **WHEN** a survival player right-clicks a stack of 3 Prismarine Discs or 5 Light Discs
- **THEN** one disc is removed from the held stack and launched as a `BoomerangEntity`, leaving the remaining discs ready to throw immediately

### Requirement: In-world impact, knockback, and elemental effects
When a thrown boomerang intersects a living mob, it applies scaled damage, knockback, elemental effects, and a per-mob hit cooldown.

#### Scenario: Elemental status effects on hit
- **WHEN** an Ice Boomerang, Flamarang, or Thorn Chakram strikes a living mob
- **THEN** it applies brief frost/slowness, ignition, or poison respectively (plus Fire Aspect if enchanted), deals damage scaled by `roundtrip:damage_multiplier_percent`, and skips re-hitting the same mob until the per-mob hit cooldown expires

#### Scenario: Block collision and ricochet
- **WHEN** an outbound boomerang hits a solid block
- **THEN** standard boomerangs flip to returning, while bouncing discs/chakrams (or boomerangs with Ricochet) reflect off the hit face up to `min(effectiveMaxBounces, roundtrip:max_bounce_cap)`

### Requirement: Slot-aware catching and safety recovery
Returning boomerangs restore the thrown weapon safely so players never lose gear.

#### Scenario: Catching back into the original slot
- **WHEN** a returning boomerang reaches its thrower and the original hotbar or offhand slot is empty (or holds a compatible non-full disc stack)
- **THEN** the item returns to that exact slot (merging into the stack for discs) and the entity is removed

#### Scenario: Fallback when original slot is occupied or inventory is full
- **WHEN** the original slot is occupied by a different item
- **THEN** the returned item goes to any open inventory slot, or drops as an `ItemEntity` at the thrower's position if the inventory is full

#### Scenario: Thrower death, offline wait, or out-of-reach recovery
- **WHEN** the thrower dies while a boomerang is in flight
- **THEN** the boomerang drops as an `ItemEntity` at its position; if the thrower logs out while the chunk stays loaded, the entity pauses safely until reconnect; if the thrower changes dimension or moves beyond safety tether range, the item returns to their inventory safely

### Requirement: World gamerules for server and modpack tuning
Roundtrip exposes predictable tuning knobs as world gamerules.

#### Scenario: Scaling damage, range, and bounce cap
- **WHEN** a server admin sets `roundtrip:damage_multiplier_percent`, `roundtrip:range_multiplier_percent`, or `roundtrip:max_bounce_cap`
- **THEN** subsequent boomerang throws immediately use the updated multipliers and bounce cap without restarting the server
