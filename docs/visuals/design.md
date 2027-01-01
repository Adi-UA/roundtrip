# Visuals & Audio

Roundtrip uses human-made, open-licensed (CC0) sprites and sounds as its foundation, then brings them to life inside Minecraft with distinct per-tier silhouettes, emissive cave glow, camera-safe particle trails, Light Disc afterimages, and musical volley audio cues.

## What the player sees and hears

1. **Tier-specific spin and scale.** Every thrown boomerang and disc spins horizontally along its flight path with a subtle tilt, scaling from a compact, grounded Wooden Boomerang (`1.2×`, slower spin) up to a larger, blistering Light Disc (`1.45×`, `72°/tick` spin).
2. **Signature glow in dark caves.** Magical and elemental weapons (Enchanted Boomerang, Ice Boomerang, Flamarang, Prismarine Disc, and Light Disc) render at full brightness so they cut through dark tunnels and underwater ruins.
3. **Distinct, camera-safe weapon trails.** Flight-trail particles are suppressed within `2.6` blocks of the player's camera so neither rapid throws nor return catch-glides ever block your sightline:
   - **Wooden Boomerang:** light wind wisps.
   - **Enchanted Boomerang:** starry glow ribbon and drifting enchantment runes.
   - **Ice Boomerang:** hanging frost curtain of downward-drifting snowflakes and icy mist.
   - **Flamarang:** molten flame helix with gravity-falling lava embers.
   - **Thorn Chakram:** snappy emerald helix with verdant bounce sparks.
   - **Prismarine Disc:** aqua shimmer wake with drifting nautilus runes.
   - **Light Disc:** tapered trailing afterimages behind the spinning blade, a gold-white ribbon, orbiting light motes (both in flight and subtly around waist height when held), and an 8-ray starburst at the turnaround apex.
4. **Volley chords and crisp impact audio.** Wall ricochets burst with sparks and a metallic clang; mob hits flash impact particles; throwing and catching stackable discs steps upward in pitch like a crystalline chord.

## The main parts

| Part | One job | Folder |
| :--- | :--- | :--- |
| Visual profile & trail style | Top-level data defining each weapon's scale, spin speed, glow, afterimage, and trail pattern | `common/src/client/.../client/` |
| Render state & 3D renderer | Extracts motion direction and draws the spinning blade plus Light Disc afterimages | `common/src/client/.../client/` |
| Particle effects | Spawns camera-safe, weapon-specific flight trails on the client | `common/src/client/.../client/` |
| CC0 textures & sounds | Human-made 32×32 pixel-art sprites and CC0 audio credited in `CREDITS.md` | `common/src/main/resources/assets/roundtrip/` |

## Rules to know

- **Strictly client-only.** Rendering and particle classes live in the dedicated `common/src/client/` Gradle source set, so dedicated servers can never accidentally load client classes.
- **No AI art.** All textures and sound files come from verified CC0 packs kept unmodified in `art_source/` and credited in [CREDITS.md](../../CREDITS.md).

## Details for agents

- Spec: [docs/openspec/specs/boomerang-vfx/spec.md](../openspec/specs/boomerang-vfx/spec.md)
