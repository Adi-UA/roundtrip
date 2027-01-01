# Boomerangs & Flight

Throwing a weapon in Minecraft only feels good if it is predictable, snappy, and impossible to lose. This area defines how every boomerang and spinning disc leaves your hand, flies through 3D space, hits mobs, bounces off walls, and returns safely to your hotbar.

## The problem we are solving

Most 3D boomerang mods stumble on the same four frustrations:
1. **Droopy arcs** that feel like throwing a snowball instead of a crisp weapon.
2. **Stuck boomerangs** that snag on a fence or cave pillar on the way back and leave you unarmed.
3. **Hotbar scramble** where a returning weapon lands in a random inventory slot and breaks your muscle memory.
4. **Lost gear** when a player dies, logs out, or crosses a chunk boundary while a weapon is mid-air.

Roundtrip works backwards from those four pain points, layering mechanics from the simplest throw up to late-game multi-disc juggling.

## How it works (built up layer by layer)

### 1. The basic throw
Right-click with a boomerang and it launches straight along your aim line with **no gravity drop**, spinning flat in the air with a subtle trail. Once it travels its maximum range, it slows smoothly and reverses toward you.

### 2. Hitting a mob
When an outbound boomerang strikes a mob, it deals melee-style damage, knocks the mob back, triggers any weapon effect (frost, fire, or poison), and **immediately flips into its return flight**.
- Piercing weapons stay outbound until they reach their pierce limit, then return.
- A returning boomerang can still clip *other* mobs on the way back, with a brief per-mob cooldown so it never shreds the same target multiple times in one pass.

### 3. Hitting a wall
- **Standard boomerangs** (Wooden, Enchanted, Ice, Flamarang) spark with a crisp clink and turn back right away.
- **Bouncing discs and chakrams** (Thorn Chakram, mid-game 3-stack disc, Light Disc) **ricochet cleanly off the block face** with sparks and a metallic clang, up to their bounce limit, before turning back. The **Ricochet** enchantment lets any durable boomerang gain extra wall bounces too.

### 4. Coming home (and never getting stuck)
Once a boomerang switches to returning, it homes smoothly toward your moving hand and **passes through solid blocks** (noclip on return). It accelerates enough that a sprinting player cannot outrun their own weapon. When it reaches you, it snaps back into the **exact hotbar or offhand slot** you threw it from — or the next free slot if that slot was filled — and drops at your feet only if your inventory is completely full.

### 5. Stackable discs vs. durable boomerangs
Minecraft cannot stack items that have individual durability bars or different enchantments. Instead of fighting Minecraft's inventory rules, Roundtrip turns that constraint into a clear progression split:
- **Single boomerangs** wear down like vanilla tools and accept vanilla melee enchantments (Sharpness, Smite, Bane of Arthropods, Knockback, Fire Aspect, Looting, Unbreaking, Mending) plus **Windthrow** (range and speed) and **Ricochet** (wall bounces).
- **Stackable discs** (the mid-game 3-stack disc and the late-game 5-stack Light Disc) have **no durability and cannot be enchanted**. Each throw launches one disc from the stack, so you can keep 3 or 5 discs flying at once, and each returning disc merges seamlessly back into the stack. The in-game guidebook explains this in-lore as self-mending resonant crystal and light.

## The main parts

| Part | One job | Folder |
| :--- | :--- | :--- |
| Weapon stat cards | Pure data describing each weapon's speed, range, damage, bounces, stack size, and effect | `common/.../boomerang/` |
| Held item | Handles right-click throws, remembers the source slot, and enforces stack/enchantment rules | `common/.../boomerang/` |
| Thrown entity | Thin Minecraft entity ticking in the world and delegating decisions to the rules below | `common/.../boomerang/` |
| Flight rules | Pure Java math (zero Minecraft imports) for straight flight, wall reflection, and homing return | `common/.../boomerang/rules/` |
| Impact rules | Applies damage, knockback, elemental effects, and per-mob hit cooldowns | `common/.../boomerang/rules/` |
| Catch rules | Restores the item to the original slot, merges disc stacks, and handles safety recovery | `common/.../boomerang/rules/` |

## Rules to know

- **No item vacuuming by default.** Boomerangs focus purely on combat so they never clutter your inventory with random cave drops mid-fight.
- **Tunable by world gamerules.** Server admins and modpack makers can scale global boomerang damage, max range, and bounce caps through world gamerules.
- **Version-portable core.** Flight math and stat cards contain zero Minecraft imports, so future ports to Minecraft 26.2, 26.1, or 1.21.x only touch the thin world glue.

## When things go wrong

| Situation | What happens |
| :--- | :--- |
| **Thrower dies mid-flight** | The boomerang drops as a normal item at the thrower's death spot alongside their other gear. |
| **Thrower logs out, teleports far away, or changes dimension** | The boomerang safely returns to the thrower's inventory (or drops cleanly if full) instead of vanishing on chunk unload. |
| **Returning boomerang hits a wall or pillar** | It glides straight through blocks on the return leg, so it never wedges behind terrain. |
| **Player fills their original hotbar slot before catching** | The boomerang lands in the next open inventory slot, or drops gently at the player's feet if the inventory is full. |

## Details for agents

- Active change & pure-flight spec: [openspec/changes/boomerang-flight-core/specs/boomerang-flight/spec.md](../../openspec/changes/boomerang-flight-core/specs/boomerang-flight/spec.md)
- Architecture & tradeoffs: [openspec/changes/boomerang-flight-core/approach.md](../../openspec/changes/boomerang-flight-core/approach.md)
