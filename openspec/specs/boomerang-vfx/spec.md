# boomerang-vfx Specification

## Purpose

Defines the client-only spinning 3D renderer, full-bright cave glow for luminous weapons, and weapon-themed flight trail particles.

## Requirements

### Requirement: Spinning 3D boomerang renderer
Every thrown boomerang or spinning disc renders flat and continuously spinning in flight using its synced item sprite.

#### Scenario: Luminous weapons render full-bright in darkness
- **WHEN** an Enchanted Boomerang, Ice Boomerang, Flamarang, Prismarine Disc, or Light Disc is rendered in a dark cave
- **THEN** the renderer reports full block light (`15`) so the weapon glows cleanly without dark shading

#### Scenario: Wooden Boomerang and Thorn Chakram use normal lighting
- **WHEN** a Wooden Boomerang or Thorn Chakram is rendered
- **THEN** it uses normal world lighting matching vanilla items

### Requirement: Weapon-themed particle trails
Thrown boomerangs emit light client-side trail particles tailored to their weapon tier while in flight.

#### Scenario: Client tick spawns trail particle
- **WHEN** a thrown boomerang ticks on the client
- **THEN** it spawns a subtle particle matching its weapon type without flooding the player's view
