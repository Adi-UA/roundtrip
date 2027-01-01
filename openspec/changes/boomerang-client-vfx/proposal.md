# Proposal: Boomerang Client Renderer & VFX

## Why

A throwing weapon mod lives or dies by how crisp and satisfying it feels in motion. This change adds the client-only 3D horizontal spinning renderer (with full-bright emissive glow for magical/elemental tiers) and signature per-weapon particle trails, bounce sparks, and impact bursts across Fabric, NeoForge, and Forge.

Source: [docs/visuals/design.md](../../docs/visuals/design.md).

## What changes

- Add `BoomerangRenderer` in `common/src/client/java/com/roundtrip/client/` rendering the synced item stack horizontally with smooth continuous spin and full block-light (`15`) for luminous weapons.
- Add `BoomerangEffects` in `common/src/client/java/com/roundtrip/client/` spawning light, weapon-themed flight trail particles.
- Wire renderer registration in `RoundtripFabricClient`, `RoundtripNeoForgeClient`, and `RoundtripForgeClient`.

## Out of scope

- Custom shaders or dynamic lighting mod dependencies (vanilla full-bright light level `15` works everywhere including Sodium/Iris).
- Importing the CC0 PNG textures and OGG sound files (Milestone 4).
