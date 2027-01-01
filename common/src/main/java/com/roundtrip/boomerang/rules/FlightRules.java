package com.roundtrip.boomerang.rules;

import com.roundtrip.boomerang.BoomerangStats;
import java.util.Objects;

/**
 * Pure-Java flight simulation for thrown boomerangs and spinning discs. Uses Terraria-inspired
 * outbound apex ease-out, decomposed radial/tangential return steering with clamped pursuit lead,
 * and swept segment catch detection. Keeps zero Minecraft imports for instant tests and easy ports.
 */
public final class FlightRules {
  public static final double CATCH_RADIUS_BLOCKS = 0.65;

  private static final double OUTBOUND_DECEL_START = 0.65;
  private static final double OUTBOUND_MIN_SPEED_FACTOR = 0.25;
  private static final double BOUNCE_RANGE_COST_FRACTION = 0.30;
  private static final double TERMINAL_WALL_RESTITUTION = 0.55;
  private static final double RETURN_RADIAL_ACCEL_FACTOR = 0.28;
  private static final double MAX_PURSUIT_LEAD_TICKS = 4.0;
  private static final double PURSUIT_LEAD_SCALE = 0.4;
  private static final double LATERAL_RETENTION_CLOSE = 0.20;
  private static final double LATERAL_RETENTION_FAR = 0.65;
  private static final double CLOSE_LOCK_START_BLOCKS = 2.0;
  private static final double CLOSE_LOCK_SPAN_BLOCKS = 6.0;
  private static final double MIN_VECTOR_LENGTH = 1e-9;

  private FlightRules() {}

  public enum Phase {
    OUTBOUND,
    RETURNING
  }

  public record Vec3(double x, double y, double z) {
    public static final Vec3 ZERO = new Vec3(0.0, 0.0, 0.0);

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
    return step(current, throwerPosition, Vec3.ZERO, stats);
  }

  public static State step(
      final State current,
      final Vec3 throwerPosition,
      final Vec3 throwerVelocity,
      final BoomerangStats stats) {
    Objects.requireNonNull(current, "current must not be null");
    Objects.requireNonNull(throwerPosition, "throwerPosition must not be null");
    Objects.requireNonNull(throwerVelocity, "throwerVelocity must not be null");
    Objects.requireNonNull(stats, "stats must not be null");

    if (current.caught()) {
      return current;
    }
    if (current.phase() == Phase.OUTBOUND) {
      return stepOutbound(current, stats);
    }
    return stepReturning(current, throwerPosition, throwerVelocity, stats);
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
   * Reflects an outbound boomerang off {@code surfaceNormal} up to {@code maxBounces}. Once bounces
   * are exhausted, rebounds cleanly at reduced speed and flips to {@link Phase#RETURNING}.
   * Returning boomerangs pass through blocks unchanged. Throws {@link IllegalArgumentException} if
   * {@code surfaceNormal} is zero-length or non-finite on an outbound hit.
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

    final Vec3 normal = surfaceNormal.normalized();
    final Vec3 velocity = current.velocity();
    final Vec3 reflected = velocity.subtract(normal.scale(2.0 * velocity.dot(normal)));

    if (current.bounceCount() >= stats.maxBounces()) {
      // Crisp terminal wall rebound so non-bouncing boomerangs kick back instead of sticking.
      return new State(
          current.position(),
          reflected.scale(TERMINAL_WALL_RESTITUTION),
          Phase.RETURNING,
          current.distanceTraveled(),
          current.bounceCount(),
          current.mobHitCount(),
          false);
    }

    final double nextDistance =
        current.distanceTraveled() + stats.maxRangeBlocks() * BOUNCE_RANGE_COST_FRACTION;
    final Phase nextPhase =
        nextDistance >= stats.maxRangeBlocks() ? Phase.RETURNING : Phase.OUTBOUND;

    return new State(
        current.position(),
        reflected,
        nextPhase,
        nextDistance,
        current.bounceCount() + 1,
        current.mobHitCount(),
        false);
  }

  private static State stepOutbound(final State current, final BoomerangStats stats) {
    final Vec3 velocity = current.velocity();
    final Vec3 nextPosition = current.position().add(velocity);
    final double nextDistance = current.distanceTraveled() + velocity.length();
    final boolean reachedApex = nextDistance >= stats.maxRangeBlocks();

    final double progress = Math.min(1.0, nextDistance / stats.maxRangeBlocks());
    double speedFactor = 1.0;
    if (progress > OUTBOUND_DECEL_START) {
      final double t = (progress - OUTBOUND_DECEL_START) / (1.0 - OUTBOUND_DECEL_START);
      speedFactor = 1.0 - (1.0 - OUTBOUND_MIN_SPEED_FACTOR) * t * t;
    }
    final Vec3 nextVelocity =
        velocity.length() < MIN_VECTOR_LENGTH
            ? velocity
            : velocity.normalized().scale(stats.launchSpeed() * speedFactor);

    return new State(
        nextPosition,
        nextVelocity,
        reachedApex ? Phase.RETURNING : Phase.OUTBOUND,
        nextDistance,
        current.bounceCount(),
        current.mobHitCount(),
        false);
  }

  private static State stepReturning(
      final State current,
      final Vec3 throwerPosition,
      final Vec3 throwerVelocity,
      final BoomerangStats stats) {
    final Vec3 toThrower = throwerPosition.subtract(current.position());
    final double distance = toThrower.length();
    if (distance <= CATCH_RADIUS_BLOCKS) {
      return caughtState(current, throwerPosition, distance);
    }

    // Clamped pursuit lead anticipates a moving thrower without overshooting.
    final double leadTicks =
        Math.min(MAX_PURSUIT_LEAD_TICKS, (distance / stats.returnSpeed()) * PURSUIT_LEAD_SCALE);
    final Vec3 aimTarget = throwerPosition.add(throwerVelocity.scale(leadTicks));
    final Vec3 toAim = aimTarget.subtract(current.position());
    final Vec3 dir = (toAim.length() < MIN_VECTOR_LENGTH ? toThrower : toAim).normalized();

    final Vec3 v = current.velocity();
    final double vRadial = v.dot(dir);
    final Vec3 vPerp = v.subtract(dir.scale(vRadial));

    // Terraria-style radial whip-back acceleration plus distance-scaled lateral damping.
    final double nextRadial =
        Math.min(stats.returnSpeed(), vRadial + stats.returnSpeed() * RETURN_RADIAL_ACCEL_FACTOR);
    final double farFactor =
        Math.max(0.0, Math.min(1.0, (distance - CLOSE_LOCK_START_BLOCKS) / CLOSE_LOCK_SPAN_BLOCKS));
    final double lateralRetention =
        LATERAL_RETENTION_CLOSE + (LATERAL_RETENTION_FAR - LATERAL_RETENTION_CLOSE) * farFactor;

    Vec3 nextVel = dir.scale(nextRadial).add(vPerp.scale(lateralRetention));
    final double speed = nextVel.length();
    if (speed > stats.returnSpeed()) {
      nextVel = nextVel.scale(stats.returnSpeed() / speed);
    }

    final Vec3 nextPosition = current.position().add(nextVel);
    if (closestDistanceToSegment(current.position(), nextPosition, throwerPosition)
        <= CATCH_RADIUS_BLOCKS) {
      return caughtState(current, throwerPosition, distance);
    }

    return new State(
        nextPosition,
        nextVel,
        Phase.RETURNING,
        current.distanceTraveled() + nextVel.length(),
        current.bounceCount(),
        current.mobHitCount(),
        false);
  }

  private static double closestDistanceToSegment(
      final Vec3 start, final Vec3 end, final Vec3 point) {
    final Vec3 seg = end.subtract(start);
    final double segLenSq = seg.dot(seg);
    final double t =
        segLenSq < MIN_VECTOR_LENGTH
            ? 0.0
            : Math.max(0.0, Math.min(1.0, point.subtract(start).dot(seg) / segLenSq));
    return point.subtract(start.add(seg.scale(t))).length();
  }

  private static State caughtState(
      final State current, final Vec3 throwerPosition, final double remainingDistance) {
    return new State(
        throwerPosition,
        Vec3.ZERO,
        Phase.RETURNING,
        current.distanceTraveled() + remainingDistance,
        current.bounceCount(),
        current.mobHitCount(),
        true);
  }
}
