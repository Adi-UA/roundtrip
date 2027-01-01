# boomerang-flight Specification

## Purpose

Defines the pure-Java stat cards and 3D flight simulation (outbound flight, mob impact turnaround and piercing, wall ricochet, and return homing) shared by every boomerang and spinning disc in Roundtrip.

## Requirements

### Requirement: Weapon stat card validation
Every boomerang or spinning disc is defined by an immutable stat card (`BoomerangStats`) that rejects invalid configurations on creation.

#### Scenario: Valid single boomerang stats
- **WHEN** a stat card is created with positive speed, positive max range, positive damage, stack size 1, and positive durability
- **THEN** the stat card is created successfully and reports itself as durable and enchantable

#### Scenario: Valid stackable disc stats
- **WHEN** a stat card is created with stack size greater than 1 (such as 3 or 5) and durability 0
- **THEN** the stat card is created successfully and reports itself as unbreakable and unenchantable

#### Scenario: Invalid negative, zero, or non-finite flight stats
- **WHEN** a stat card is created with non-positive or non-finite speed/range/damage, negative knockback/bounces/pierce/durability, stack size less than 1, or a stackable disc with positive durability
- **THEN** creation fails with an `IllegalArgumentException`

### Requirement: Straight zero-gravity outbound flight
A thrown boomerang travels in a straight line along its launch velocity with no gravity drop until it reaches its maximum range.

#### Scenario: Outbound step before max range
- **WHEN** an outbound boomerang advances one tick and total distance traveled is below `maxRange`
- **THEN** its position moves forward by its velocity, its velocity does not drop downward from gravity, and its state remains `OUTBOUND`

#### Scenario: Reaches max range
- **WHEN** an outbound boomerang's distance traveled reaches or exceeds `maxRange`
- **THEN** its state transitions to `RETURNING`

### Requirement: Mob impact turnaround and piercing
Hitting a mob causes standard boomerangs to turn around immediately, while piercing weapons continue until their pierce limit is reached.

#### Scenario: Standard boomerang hits a mob
- **WHEN** an outbound boomerang with `pierceCount` 0 hits a mob
- **THEN** its state transitions immediately to `RETURNING`

#### Scenario: Piercing boomerang hits a mob below its limit
- **WHEN** an outbound boomerang with `pierceCount` 2 hits its first mob
- **THEN** its hit count increments and its state remains `OUTBOUND` until it exceeds `pierceCount`

### Requirement: Block impact return and wall ricochet
Hitting a solid block causes standard boomerangs to return immediately, while bouncing weapons ricochet off the block face up to their bounce limit.

#### Scenario: Standard boomerang hits a block
- **WHEN** an outbound boomerang with `maxBounces` 0 hits a block face
- **THEN** its state transitions immediately to `RETURNING`

#### Scenario: Bouncing disc hits a block below its bounce limit
- **WHEN** an outbound disc with `maxBounces` 3 hits a block face with a surface normal and has bounced fewer than 3 times
- **THEN** its velocity reflects across the surface normal, its bounce count increments by 1, and its state remains `OUTBOUND`

#### Scenario: Bouncing disc hits a block after exhausting bounces
- **WHEN** an outbound disc has already reached `maxBounces` and hits another block face
- **THEN** its state transitions to `RETURNING`

### Requirement: Return homing and catch threshold
A returning boomerang steers smoothly toward the thrower's current position and marks itself caught when close enough.

#### Scenario: Returning boomerang tracks a moving thrower
- **WHEN** a returning boomerang steps one tick while the thrower is farther than `returnSpeed + catchRadius` away
- **THEN** its velocity points toward the thrower's current position at `returnSpeed` and it moves closer without being caught yet

#### Scenario: Returning boomerang reaches the thrower
- **WHEN** a returning boomerang is within `returnSpeed + catchRadius` of the thrower's position
- **THEN** the step reports that the boomerang is caught, snaps to the thrower's position, and zeroes velocity
