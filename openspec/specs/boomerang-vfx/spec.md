# boomerang-vfx Specification

## Purpose

Defines the client-only spinning 3D renderer, per-weapon visual silhouettes (scale, spin speed, full-bright glow, and Aether Disc afterimages), handheld emissive disc models, orbiting arm light rings, camera-safe weapon-themed flight trails, Solar Burst visual expansion with golden sky veil, and stackable volley audio chords.

## Requirements

### Requirement: Spinning 3D boomerang renderer
Every thrown boomerang or spinning disc renders flat and continuously spinning in flight using its synced item sprite and tier-specific visual profile (`BoomerangVisualProfile`).

#### Scenario: Luminous weapons render full-bright in darkness
- **WHEN** a Starbound Boomerang, Glacier Boomerang, Cinderwing, Tideglass Disc, or Aether Disc is rendered in a dark cave
- **THEN** the renderer reports full block light (`15`) so the weapon glows cleanly without dark shading

#### Scenario: Aether Disc trails crisp spinning afterimages
- **WHEN** an Aether Disc has been in flight for at least 2 ticks with non-zero motion
- **THEN** the renderer draws tapered, phase-lagged afterimage blades trailing behind its flight direction

#### Scenario: Handheld Tideglass Disc and Aether Disc glow in hand
- **WHEN** a player holds a Tideglass Disc or Aether Disc in first- or third-person view
- **THEN** its item model emits full light (`light_emission: 15`) without requiring custom shaders or mixins

### Requirement: Orbiting light rings around each arm
Players holding high-tier weapons display luminous concentric bands orbiting both arms in third-person and multiplayer views without obstructing first-person sightlines.

#### Scenario: Ring count scales with weapon tier
- **WHEN** a visible player holds a Jade Chakram, Tideglass Disc, or Aether Disc
- **THEN** `ArmRingsLayer` renders 1 jade ring, 2 sea-glass aqua rings, or 3 starlight-gold rings orbiting each arm

#### Scenario: Ring bands widen with weapon tier
- **WHEN** a visible player holds a Jade Chakram, Tideglass Disc, or Aether Disc
- **THEN** every band is `0.084` blocks wide for the 1-ring set, `0.102` for the 2-ring set, or `0.120` for the 3-ring set

### Requirement: Aether Disc Solar Burst expansion and golden sky veil
Pressing the Solar Burst keybind (`R` by default) while an Aether Disc is airborne expands it for an AoE burst, flashes a brief golden upper-sky veil, and snaps it into returning flight.

#### Scenario: Solar Burst triggers once per throw
- **WHEN** the player triggers Solar Burst with an un-expanded airborne Aether Disc
- **THEN** the server enforces the per-player cooldown, marks the disc expanded, deals AoE damage via `hurtServer`, flips the disc to `RETURNING`, and the client renders the disc at expanded scale with a ~0.7s ease-out golden sky veil

### Requirement: Camera-safe, weapon-themed particle trails
Thrown boomerangs emit distinct, low-noise trail patterns tailored to their weapon tier while suppressing particles within `2.6` blocks of the local camera.

### Requirement: Stackable disc volley chord
Throwing and catching consecutive discs from a stackable disc volley steps upward in sound pitch cleanly in both Survival and Creative modes.
