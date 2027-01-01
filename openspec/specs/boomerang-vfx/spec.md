# boomerang-vfx Specification

## Purpose

Defines the client-only spinning 3D renderer, per-weapon visual silhouettes (scale, spin speed, full-bright glow, and Light Disc afterimages), camera-safe weapon-themed flight trails, orbiting Light Disc motes, and stackable volley audio chords.

## Requirements

### Requirement: Spinning 3D boomerang renderer
Every thrown boomerang or spinning disc renders flat and continuously spinning in flight using its synced item sprite and tier-specific visual profile (`BoomerangVisualProfile`).

#### Scenario: Luminous weapons render full-bright in darkness
- **WHEN** an Enchanted Boomerang, Ice Boomerang, Flamarang, Prismarine Disc, or Light Disc is rendered in a dark cave
- **THEN** the renderer reports full block light (`15`) so the weapon glows cleanly without dark shading

#### Scenario: Wooden Boomerang and Thorn Chakram use normal lighting
- **WHEN** a Wooden Boomerang or Thorn Chakram is rendered
- **THEN** it uses normal world lighting matching vanilla items

#### Scenario: Light Disc trails crisp spinning afterimages
- **WHEN** a Light Disc has been in flight for at least 2 ticks with non-zero motion
- **THEN** the renderer draws tapered, phase-lagged afterimage blades trailing behind its flight direction

### Requirement: Camera-safe, weapon-themed particle trails
Thrown boomerangs emit distinct, low-noise trail patterns tailored to their weapon tier while suppressing particles near the local player's camera.

#### Scenario: Trail particles never obstruct the player's eyes
- **WHEN** a thrown boomerang is within `2.6` blocks of the local camera (on launch or during return catch-glide) or has `tickCount < 2`
- **THEN** no flight-trail particles are spawned

#### Scenario: Distinct flight silhouettes per weapon tier
- **WHEN** a thrown boomerang ticks on the client beyond the camera safety distance
- **THEN** it spawns its weapon-specific trail pattern (wind wisps, arcane runes, downward frost curtain, molten helix + lava embers, emerald thorn helix, prismarine aqua wake, or Light Disc gold-white ribbon with orbiting motes)

### Requirement: Stackable disc volley chord and held Light Disc motes
Stackable discs step up in audio pitch across a multi-disc volley on throw and catch, and a held Light Disc emits subtle waist-height orbiting light motes outside first-person sightlines.

#### Scenario: Volley throw and catch step upward in pitch
- **WHEN** a player throws or catches consecutive discs from a stackable disc volley
- **THEN** the throw and catch sound pitch ascends cleanly with each disc in the volley
