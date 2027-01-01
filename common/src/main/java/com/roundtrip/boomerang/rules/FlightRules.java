package com.roundtrip.boomerang.rules;

import com.roundtrip.boomerang.BoomerangStats;
import java.util.Objects;

/**
 * Pure-Java flight simulation for thrown boomerangs and spinning discs. Has zero Minecraft imports
 * so every trajectory, wall ricochet, and return curve can be tested in milliseconds.
 */
public final class FlightRules {
  /** Distance (in blocks) at which a returning boomerang snaps back into the thrower's hand. */
  public static final double CATCH_RADIUS = 1.25;

  private static final double MIN_VECTOR_LENGTH = 1e-9;

  private FlightRules() {}

  /** Whether the boomerang is still flying away or homing back to its thrower. */
  public enum Phase {
    OUTBOUND,
    RETURNING
  }

  /** Simple immutable 3D vector used by pure flight calculations. */
  public record Vec3(double x, double y, double z) {
    public Vec3 add(final Vec3 other) {
      return new Vec3(x + other.x, y + other.y, z + other.z);
    }

    public Vec3 subtract(final Vec3 other) {
      return new Vec3(x - other.x, y - other.y, z - other.z);
    }

    public Vec3 scale(final double factor) {
      return new Vec3(x * factor, y * factor, z * factor);
    }

    public double dot(final Vec3 other) {
      return x * other.x + y * other.y + z * other.z;
    }

    public double length() {
      return Math.sqrt(dot(this));
    }

    public Vec3 normalized() {
      final double len = length();
      if (len < MIN_VECTOR_LENGTH) {
        throw new IllegalArgumentException("Cannot normalize a zero-length vector");
      }
      return scale(1.0 / len);
    }
  }

  /** Immutable snapshot of a thrown boomerang's flight state for one simulation tick. */
  public record State(
      Vec3 position,
      Vec3 velocity,
      Phase phase,
      double distanceTraveled,
      int bounceCount,
      int mobHitCount,
      boolean caught) {}

  /** Creates the initial outbound flight state from a launch origin and aim direction. */
  public static State launch(
      final Vec3 origin, final Vec3 aimDirection, final BoomerangStats stats) {
    Objects.requireNonNull(origin, "origin must not be null");
    Objects.requireNonNull(aimDirection, "aimDirection must not be null");
    Objects.requireNonNull(stats, "stats must not be null");

    final Vec3 velocity = aimDirection.normalized().scale(stats.launchSpeed());
    return new State(origin, velocity, Phase.OUTBOUND, 0.0, 0, 0, false);
  }

  /** Advances flight by one tick given the thrower's current position. */
  public static State step(
      final State current, final Vec3 throwerPosition, final BoomerangStats stats) {
    Objects.requireNonNull(current, "current must not be null");
    Objects.requireNonNull(throwerPosition, "throwerPosition must not be null");
    Objects.requireNonNull(stats, "stats must not be null");

    if (current.caught()) {
      return current;
    }
    if (current.phase() == Phase.OUTBOUND) {
      return stepOutbound(current, stats);
    }
    return stepReturning(current, throwerPosition, stats);
  }

  /** Updates flight state after striking a mob (turns around immediately or consumes pierce). */
  public static State onMobHit(final State current, final BoomerangStats stats) {
    Objects.requireNonNull(current, "current must not be null");
    Objects.requireNonNull(stats, "stats must not be null");

    if (current.caught()) {
      return current;
    }
    final int nextHits = current.mobHitCount() + 1;
    final Phase nextPhase =
        current.phase() == Phase.OUTBOUND && nextHits > stats.pierceCount()
            ? Phase.RETURNING
            : current.phase();

    return new State(
        current.position(),
        current.velocity(),
        nextPhase,
        current.distanceTraveled(),
        current.bounceCount(),
        nextHits,
        false);
  }

  /** Updates flight state after striking a solid block face with the given surface normal. */
  public static State onBlockHit(
      final State current, final Vec3 surfaceNormal, final BoomerangStats stats) {
    Objects.requireNonNull(current, "current must not be null");
    Objects.requireNonNull(surfaceNormal, "surfaceNormal must not be null");
    Objects.requireNonNull(stats, "stats must not be null");

    // Returning boomerangs noclip through solid blocks so they never get stuck behind terrain.
    if (current.caught() || current.phase() == Phase.RETURNING) {
      return current;
    }
    if (current.bounceCount() >= stats.maxBounces()) {
      return new State(
          current.position(),
          current.velocity(),
          Phase.RETURNING,
          current.distanceTraveled(),
          current.bounceCount(),
          current.mobHitCount(),
          false);
    }

    final Vec3 normal = surfaceNormal.normalized();
    final Vec3 velocity = current.velocity();
    final Vec3 reflected = velocity.subtract(normal.scale(2.0 * velocity.dot(normal)));
    return new State(
        current.position(),
        reflected,
        Phase.OUTBOUND,
        current.distanceTraveled(),
        current.bounceCount() + 1,
        current.mobHitCount(),
        false);
  }

  private static State stepOutbound(final State current, final BoomerangStats stats) {
    final Vec3 nextPosition = current.position().add(current.velocity());
    final double nextDistance = current.distanceTraveled() + current.velocity().length();
    final Phase nextPhase =
        nextDistance >= stats.maxRangeBlocks() ? Phase.RETURNING : Phase.OUTBOUND;

    return new State(
        nextPosition,
        current.velocity(),
        nextPhase,
        nextDistance,
        current.bounceCount(),
        current.mobHitCount(),
        false);
  }

  private static State stepReturning(
      final State current, final Vec3 throwerPosition, final BoomerangStats stats) {
    final Vec3 toThrower = throwerPosition.subtract(current.position());
    final double distance = toThrower.length();
    if (distance <= CATCH_RADIUS || distance <= stats.returnSpeed()) {
      return new State(
          throwerPosition,
          new Vec3(0.0, 0.0, 0.0),
          Phase.RETURNING,
          current.distanceTraveled() + distance,
          current.bounceCount(),
          current.mobHitCount(),
          true);
    }

    final Vec3 homingVelocity = toThrower.normalized().scale(stats.returnSpeed());
    final Vec3 nextPosition = current.position().add(homingVelocity);
    final boolean caught = throwerPosition.subtract(nextPosition).length() <= CATCH_RADIUS;

    return new State(
        caught ? throwerPosition : nextPosition,
        caught ? new Vec3(0.0, 0.0, 0.0) : homingVelocity,
        Phase.RETURNING,
        current.distanceTraveled() + homingVelocity.length(),
        current.bounceCount(),
        current.mobHitCount(),
        caught);
  }
}
