package com.roundtrip.boomerang.rules;

import com.roundtrip.boomerang.BoomerangStats;

/**
 * Pure-Java flight simulation for thrown boomerangs and spinning discs. Has zero Minecraft imports
 * so every trajectory, wall ricochet, and return curve can be tested in milliseconds.
 */
public final class FlightRules {
  /** Distance (in blocks) at which a returning boomerang snaps back into the thrower's hand. */
  public static final double CATCH_RADIUS = 1.25;

  private FlightRules() {}

  /** Whether the boomerang is still flying away or homing back to its thrower. */
  public enum Phase {
    OUTBOUND,
    RETURNING
  }

  /** Simple immutable 3D vector used by pure flight calculations. */
  public record Vec3(double x, double y, double z) {
    public Vec3 add(final Vec3 other) {
      throw new UnsupportedOperationException("TODO: implement Vec3.add");
    }

    public Vec3 subtract(final Vec3 other) {
      throw new UnsupportedOperationException("TODO: implement Vec3.subtract");
    }

    public Vec3 scale(final double factor) {
      throw new UnsupportedOperationException("TODO: implement Vec3.scale");
    }

    public double dot(final Vec3 other) {
      throw new UnsupportedOperationException("TODO: implement Vec3.dot");
    }

    public double length() {
      throw new UnsupportedOperationException("TODO: implement Vec3.length");
    }

    public Vec3 normalized() {
      throw new UnsupportedOperationException("TODO: implement Vec3.normalized");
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
    throw new UnsupportedOperationException("TODO: implement FlightRules.launch");
  }

  /** Advances flight by one tick given the thrower's current position. */
  public static State step(
      final State current, final Vec3 throwerPosition, final BoomerangStats stats) {
    throw new UnsupportedOperationException("TODO: implement FlightRules.step");
  }

  /** Updates flight state after striking a mob (turns around immediately or consumes pierce). */
  public static State onMobHit(final State current, final BoomerangStats stats) {
    throw new UnsupportedOperationException("TODO: implement FlightRules.onMobHit");
  }

  /** Updates flight state after striking a solid block face with the given surface normal. */
  public static State onBlockHit(
      final State current, final Vec3 surfaceNormal, final BoomerangStats stats) {
    throw new UnsupportedOperationException("TODO: implement FlightRules.onBlockHit");
  }
}
