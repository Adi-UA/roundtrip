# Visuals & Audio

Roundtrip uses human-made, open-licensed (CC0) sprites and sounds as its foundation, then brings them to life inside Minecraft with crisp spinning motion, emissive cave glow, weapon-specific particle trails, and tactile audio cues.

## What the player sees and hears

1. **Flat, high-speed spin.** Every thrown boomerang and disc spins horizontally along its flight path with a subtle tilt, making it easy to read in 3D space without blocking your view.
2. **Signature glow in dark caves.** Magical and elemental weapons (Enchanted Boomerang, Ice Boomerang, Flamarang, Prismarine Disc, and Light Disc) render at full brightness so they cut through dark tunnels and underwater ruins like Terraria's glowing projectiles.
3. **Distinct weapon trails.** Each tier leaves a light, readable trail that matches its theme without cluttering your screen:
   - **Wooden Boomerang:** subtle wind/cloud wisps.
   - **Enchanted Boomerang:** bright golden-cyan starlight sparkles.
   - **Ice Boomerang:** frosty snowflake and mist motes.
   - **Flamarang:** warm flame and ember sparks.
   - **Thorn Chakram:** verdant emerald spore glints.
   - **Prismarine Disc:** aqua bubble-pop and sea-lantern shimmer.
   - **Light Disc:** luminous cyan-white light ribbon (`ELECTRIC_SPARK` / `END_ROD` glow).
4. **Crisp feedback on hits and bounces.** Wall ricochets burst with metallic sparks and a pitched clang; mob hits flash impact particles; catching a weapon plays a soft chime/snap.

## The main parts

| Part | One job | Folder |
| :--- | :--- | :--- |
| Spinning 3D renderer | Draws the thrown weapon flat, spinning, and full-bright for luminous tiers | `common/src/client/.../client/` |
| Particle effects | Spawns weapon-themed flight trails, bounce sparks, and impact bursts | `common/src/client/.../client/` |
| CC0 textures & sounds | Human-made 16×16 sprites and CC0 audio credited in `CREDITS.md` | `common/src/main/resources/assets/roundtrip/` |

## Rules to know

- **Strictly client-only.** Rendering and particle classes live in the dedicated `common/src/client/` Gradle source set, so dedicated servers can never accidentally load client classes.
- **No AI art.** All textures and sound files come from verified CC0 packs kept unmodified in `art_source/` and credited in [CREDITS.md](../../CREDITS.md).

## Details for agents

- Active change: [openspec/changes/boomerang-client-vfx/proposal.md](../../openspec/changes/boomerang-client-vfx/proposal.md)
