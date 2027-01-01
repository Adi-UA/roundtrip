# Proposal: Boomerang Flight Core

## Why

Before wiring Minecraft entities, items, or rendering, Roundtrip needs a clean, rock-solid core for how boomerangs and spinning discs move through 3D space. Keeping the weapon stat card (`BoomerangStats`) and flight physics (`FlightRules`) in pure Java with zero Minecraft imports lets us verify every trajectory, bounce, and return curve with millisecond JUnit tests and keeps future Minecraft version ports painless.

Source: [openspec/plans/roundtrip-v1.md](../../plans/roundtrip-v1.md) (Decided: Target MC 26.3 multi-loader, Core flight feel, Code layout).

## What changes

- Define the `BoomerangStats` immutable stat record (speed, max range, damage, knockback, wall bounces, pierce count, stack size, durability, hit effect, and enchantability).
- Define the pure-Java `FlightRules` simulation covering:
  - Straight, zero-gravity outbound flight until max range.
  - Immediate turnaround on mob hit (or after exhausting `pierceCount`).
  - Block-hit turnaround for standard boomerangs, and reflection ricochet up to `maxBounces` for bouncing discs/chakrams.
  - Smooth homing return flight toward the moving thrower until within catch distance.
- Cover all flight states and edge cases with JUnit 6 unit tests.

## Out of scope

- Minecraft `BoomerangEntity`, `BoomerangItem`, and world collision queries (next change).
- Mob damage, status effects, and hotbar slot catch handling (`ImpactRules`, `CatchRules`).
- Client 3D rendering, emissive glow, particle trails, and sound effects.
- Crafting recipes, loot tables, and gamerule wiring.
