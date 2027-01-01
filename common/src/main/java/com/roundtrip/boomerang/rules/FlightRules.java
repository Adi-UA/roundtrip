package com.roundtrip.boomerang.rules;

import com.roundtrip.boomerang.BoomerangStats;
import java.util.Objects;

/**
 * Pure-Java flight simulation for thrown boomerangs and spinning discs. Keeps zero Minecraft
 * imports so trajectories, wall ricochets, and return homing stay version-portable and fast to
 * test.
 */
public final class FlightRules {
  public static final double CATCH_RADIUS_BLOCKS = 1.25;

  /** Blend factor per tick when curving velocity smoothly toward the thrower on return. */
  private static final double RETURN_STEER_FACTOR = 0.45;

  private static final double MIN_VECTOR_LENGTH = 1e-9;

  private FlightRules() {}

  public enum Phase {
    OUTBOUND,
    RETURNING
  }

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

    /** Returns a unit vector in the same direction, or throws if zero-length or non-finite. */
    public Vec3 normalized() {
      final double len = length();
      if (!Double.isFinite(len) || len < MIN_VECTOR_LENGTH) {
        throw new IllegalArgumentException(
            "Cannot normalize a zero-length or non-finite vector: " + this);
      }
      return scale(1.0 / len);
    }
  }

  public record State(
      Vec3 position,
      Vec3 velocity,
      Phase phase,
      double distanceTraveled,
      int bounceCount,
      int mobHitCount,
      boolean caught) {
    public State {
      Objects.requireNonNull(position, "position must not be null");
      Objects.requireNonNull(velocity, "velocity must not be null");
      Objects.requireNonNull(phase, "phase must not be null");
    }
  }

  /**
   * Launches an outbound boomerang along {@code aimDirection}. Throws {@link
   * IllegalArgumentException} if {@code aimDirection} is zero-length or non-finite.
   */
  public static State launch(
      final Vec3 origin, final Vec3 aimDirection, final BoomerangStats stats) {
    Objects.requireNonNull(origin, "origin must not be null");
    Objects.requireNonNull(aimDirection, "aimDirection must not be null");
    Objects.requireNonNull(stats, "stats must not be null");

    final Vec3 velocity = aimDirection.normalized().scale(stats.launchSpeed());
    return new State(origin, velocity, Phase.OUTBOUND, 0.0, 0, 0, false);
  }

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

  /**
   * Reflects an outbound boomerang off {@code surfaceNormal} up to {@code maxBounces}, then flips
   * to returning. Returning boomerangs pass through blocks unchanged. Throws {@link
   * IllegalArgumentException} if {@code surfaceNormal} is zero-length or non-finite when bouncing.
   */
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
    if (distance <= stats.returnSpeed() + CATCH_RADIUS_BLOCKS) {
      return new State(
          throwerPosition,
          new Vec3(0.0, 0.0, 0.0),
          Phase.RETURNING,
          current.distanceTraveled() + distance,
          current.bounceCount(),
          current.mobHitCount(),
          true);
    }

    // Smoothly steer current velocity toward the thrower so turnarounds & post-bounce returns arc
    // cleanly.
    final Vec3 desiredVelocity = toThrower.normalized().scale(stats.returnSpeed());
    final Vec3 blended =
        current
            .velocity()
            .add(desiredVelocity.subtract(current.velocity()).scale(RETURN_STEER_FACTOR));
    final Vec3 homingVelocity =
        blended.length() < MIN_VECTOR_LENGTH
            ? desiredVelocity
            : blended.normalized().scale(Math.min(stats.returnSpeed(), blended.length()));
    final Vec3 nextPosition = current.position().add(homingVelocity);
    return new State(
        nextPosition,
        homingVelocity,
        Phase.RETURNING,
        current.distanceTraveled() + homingVelocity.length(),
        current.bounceCount(),
        current.mobHitCount(),
        false);
  }
}
