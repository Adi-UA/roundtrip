# Approach: Boomerang Flight Core

## Architecture

Everything in this change lives in `common/src/main/java/com/roundtrip/boomerang/` with **zero `net.minecraft.*` imports**:

- `BoomerangStats` — Java `record` holding all static weapon numbers and flags (plus validation so invalid negative ranges, speeds, or stack sizes fail fast).
- `rules/FlightRules` — Pure stateless step functions operating on a tiny immutable `Vec3` / `FlightSnapshot` value type so the Minecraft entity later just passes its position, velocity, and thrower position each tick.

## Key decisions

### Pure Java math vs. Minecraft `Vec3` inside `FlightRules`

| Option | Pros | Cons |
| :--- | :--- | :--- |
| Pure Java `Vec3` record inside `FlightRules` | Runs in plain JUnit without booting Minecraft; zero coupling to MC 26.3 APIs | One tiny 1-line conversion at the `BoomerangEntity` boundary |
| Use `net.minecraft.world.phys.Vec3` directly | No conversion in `BoomerangEntity` | Couples core physics to Minecraft classes and version updates |

**Decision:** Use a tiny pure-Java 3D vector value inside `FlightRules`. Converting three `double` values at the `BoomerangEntity` boundary is trivial, and keeping `FlightRules` 100% free of Minecraft imports guarantees instant unit tests and painless ports to MC 26.2, 26.1, or 1.21.x.

### Reflection math for wall ricochet

When a bouncing disc hits a block face with unit surface normal `n`, reflect velocity `v` via `v' = v - 2 * (v · n) * n` and increment `bounceCount`. Once `bounceCount` exceeds `maxBounces`, flip immediately to `RETURNING`. Standard boomerangs (`maxBounces == 0`) flip to `RETURNING` on the first block hit.

### Return homing curve

While `RETURNING`, steer velocity smoothly toward the thrower's current position at `returnSpeed`, accelerating up to a cap so a sprinting player cannot outrun their own boomerang. Mark `caught = true` once distance to the thrower is within `catchRadius`.
