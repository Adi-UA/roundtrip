# Roundtrip Testing Range — run with `/function roundtrip:demo_arena` in any creative/cheats world.
# Builds a clean bounce corridor, dark glow tunnel, target pen, enchanting station, and stocks your hotbar.

# 1. Clear space and lay a crisp 25x18 stone-brick testing floor ahead of the player (+Z)
fill ~-12 ~-1 ~-2 ~12 ~8 ~22 air
fill ~-12 ~-1 ~-2 ~12 ~-1 ~22 stone_bricks

# 2. Ricochet bounce corridor on the right (+X) for Thorn Chakram, Prismarine Disc & Light Disc
fill ~4 ~0 ~4 ~11 ~3 ~4 polished_andesite
fill ~11 ~0 ~4 ~11 ~3 ~18 polished_andesite
fill ~4 ~0 ~18 ~11 ~3 ~18 polished_andesite
setblock ~11 ~2 ~11 sea_lantern

# 3. Dark cave tunnel on the left (-X) to test full-bright glow & particle trails
fill ~-11 ~0 ~4 ~-5 ~4 ~18 deepslate_bricks outline
fill ~-10 ~0 ~4 ~-6 ~3 ~4 air
fill ~-10 ~0 ~5 ~-6 ~3 ~17 air

# 4. Target pen straight ahead (+Z) with 3 stationary mobs to test damage, knockback & elemental effects
fill ~-3 ~0 ~12 ~3 ~0 ~16 oak_fence outline
fill ~-2 ~0 ~13 ~2 ~0 ~15 air
summon minecraft:zombie ~-2 ~0 ~14 {NoAI:1b,PersistenceRequired:1b}
summon minecraft:zombie ~0 ~0 ~14 {NoAI:1b,PersistenceRequired:1b}
summon minecraft:zombie ~2 ~0 ~14 {NoAI:1b,PersistenceRequired:1b}

# 5. Enchanting & anvil station right beside the player
setblock ~-2 ~0 ~0 enchanting_table
setblock ~2 ~0 ~0 anvil

# 6. Stock the player's hotbar with all 7 Roundtrip weapons (full stacks for discs!)
item replace entity @s hotbar.0 with roundtrip:wooden_boomerang 1
item replace entity @s hotbar.1 with roundtrip:enchanted_boomerang 1
item replace entity @s hotbar.2 with roundtrip:ice_boomerang 1
item replace entity @s hotbar.3 with roundtrip:flamarang 1
item replace entity @s hotbar.4 with roundtrip:thorn_chakram 1
item replace entity @s hotbar.5 with roundtrip:prismarine_disc 3
item replace entity @s hotbar.6 with roundtrip:light_disc 5
give @s minecraft:enchanted_book[minecraft:stored_enchantments={"roundtrip:windthrow":3}] 1
give @s minecraft:enchanted_book[minecraft:stored_enchantments={"roundtrip:ricochet":2}] 1

tellraw @s {"text":"[Roundtrip] Demo arena ready! Left: dark glow tunnel | Center: target pen | Right: ricochet walls.","color":"aqua"}
