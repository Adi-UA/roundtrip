package com.roundtrip.boomerang.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.roundtrip.boomerang.BoomerangStats;
import com.roundtrip.boomerang.rules.FlightRules.Phase;
import com.roundtrip.boomerang.rules.FlightRules.State;
import com.roundtrip.boomerang.rules.FlightRules.Vec3;
import org.junit.jupiter.api.Test;

final class FlightRulesTest {
  private static final double EPSILON = 1e-6;
  private static final Vec3 ORIGIN = new Vec3(0.0, 64.0, 0.0);

  private static BoomerangStats standardStats() {
    return new BoomerangStats(
        2.0, 2.5, 6.0, 5.0f, 0.5f, 0, 0, 1, 180, BoomerangStats.HitEffect.NONE);
  }

  private static BoomerangStats bouncingDiscStats(final int maxBounces) {
    return new BoomerangStats(
        2.0, 2.5, 20.0, 8.0f, 0.5f, maxBounces, 0, 5, 0, BoomerangStats.HitEffect.NONE);
  }

  private static BoomerangStats piercingStats(final int pierceCount) {
    return new BoomerangStats(
        2.0, 2.5, 16.0, 6.0f, 0.5f, 0, pierceCount, 1, 200, BoomerangStats.HitEffect.NONE);
  }

  @Test
  void outboundFlightMovesStraightWithZeroGravity() {
    final BoomerangStats stats = standardStats();
    final State launched = FlightRules.launch(ORIGIN, new Vec3(1.0, 0.0, 0.0), stats);

    final State afterOneTick = FlightRules.step(launched, ORIGIN, stats);

    assertEquals(Phase.OUTBOUND, afterOneTick.phase());
    assertEquals(2.0, afterOneTick.position().x(), EPSILON);
    assertEquals(64.0, afterOneTick.position().y(), EPSILON);
    assertEquals(0.0, afterOneTick.position().z(), EPSILON);
    assertEquals(0.0, afterOneTick.velocity().y(), EPSILON);
  }

  @Test
  void transitionsToReturningAtMaxRange() {
    final BoomerangStats stats = standardStats();
    State state = FlightRules.launch(ORIGIN, new Vec3(1.0, 0.0, 0.0), stats);

    state = FlightRules.step(state, ORIGIN, stats);
    assertEquals(Phase.OUTBOUND, state.phase());
    state = FlightRules.step(state, ORIGIN, stats);
    assertEquals(Phase.OUTBOUND, state.phase());
    state = FlightRules.step(state, ORIGIN, stats);
    assertEquals(Phase.RETURNING, state.phase());
  }

  @Test
  void standardBoomerangReturnsImmediatelyOnMobHit() {
    final BoomerangStats stats = standardStats();
    final State launched = FlightRules.launch(ORIGIN, new Vec3(1.0, 0.0, 0.0), stats);

    final State afterHit = FlightRules.onMobHit(launched, stats);

    assertEquals(Phase.RETURNING, afterHit.phase());
    assertEquals(1, afterHit.mobHitCount());
  }

  @Test
  void piercingBoomerangStaysOutboundUntilPierceLimitExceeded() {
    final BoomerangStats stats = piercingStats(2);
    State state = FlightRules.launch(ORIGIN, new Vec3(1.0, 0.0, 0.0), stats);

    state = FlightRules.onMobHit(state, stats);
    assertEquals(Phase.OUTBOUND, state.phase());
    state = FlightRules.onMobHit(state, stats);
    assertEquals(Phase.OUTBOUND, state.phase());
    state = FlightRules.onMobHit(state, stats);
    assertEquals(Phase.RETURNING, state.phase());
    assertEquals(3, state.mobHitCount());
  }

  @Test
  void standardBoomerangReturnsImmediatelyOnBlockHit() {
    final BoomerangStats stats = standardStats();
    final State launched = FlightRules.launch(ORIGIN, new Vec3(1.0, 0.0, 0.0), stats);

    final State afterWall = FlightRules.onBlockHit(launched, new Vec3(-1.0, 0.0, 0.0), stats);

    assertEquals(Phase.RETURNING, afterWall.phase());
    assertEquals(0, afterWall.bounceCount());
  }

  @Test
  void bouncingDiscReflectsAcrossSurfaceNormalUpToLimit() {
    final BoomerangStats stats = bouncingDiscStats(2);
    final double diagSpeed = Math.sqrt(2.0);
    State state = FlightRules.launch(ORIGIN, new Vec3(1.0, 0.0, 1.0), stats);

    // Bounce 1 off wall facing -X: velocity (sqrt(2), 0, sqrt(2)) -> (-sqrt(2), 0, sqrt(2)).
    state = FlightRules.onBlockHit(state, new Vec3(-1.0, 0.0, 0.0), stats);
    assertEquals(Phase.OUTBOUND, state.phase());
    assertEquals(1, state.bounceCount());
    assertEquals(-diagSpeed, state.velocity().x(), EPSILON);
    assertEquals(0.0, state.velocity().y(), EPSILON);
    assertEquals(diagSpeed, state.velocity().z(), EPSILON);

    // Bounce 2 off wall facing -Z: velocity -> (-sqrt(2), 0, -sqrt(2)).
    state = FlightRules.onBlockHit(state, new Vec3(0.0, 0.0, -1.0), stats);
    assertEquals(Phase.OUTBOUND, state.phase());
    assertEquals(2, state.bounceCount());
    assertEquals(-diagSpeed, state.velocity().x(), EPSILON);
    assertEquals(0.0, state.velocity().y(), EPSILON);
    assertEquals(-diagSpeed, state.velocity().z(), EPSILON);

    // Third block hit exceeds maxBounces (2) -> flips to returning.
    state = FlightRules.onBlockHit(state, new Vec3(1.0, 0.0, 0.0), stats);
    assertEquals(Phase.RETURNING, state.phase());
    assertEquals(2, state.bounceCount());
  }

  @Test
  void returningBoomerangIgnoresBlockHits() {
    final BoomerangStats stats = bouncingDiscStats(3);
    final State returning =
        new State(
            new Vec3(10.0, 64.0, 0.0),
            new Vec3(-2.0, 0.0, 0.0),
            Phase.RETURNING,
            10.0,
            0,
            0,
            false);

    final State afterWall = FlightRules.onBlockHit(returning, new Vec3(1.0, 0.0, 0.0), stats);

    assertEquals(returning, afterWall);
  }

  @Test
  void returningBoomerangSteersSmoothlyTowardMovingThrower() {
    final BoomerangStats stats = standardStats(); // returnSpeed = 2.5
    final State returning =
        new State(
            new Vec3(10.0, 64.0, 0.0),
            new Vec3(-2.5, 0.0, 0.0),
            Phase.RETURNING,
            10.0,
            0,
            0,
            false);

    // Tick 1: already aligned toward ORIGIN along -X -> keeps full returnSpeed (-2.5, 0, 0).
    final State tick1 = FlightRules.step(returning, ORIGIN, stats);
    assertFalse(tick1.caught());
    assertEquals(-2.5, tick1.velocity().x(), EPSILON);
    assertEquals(0.0, tick1.velocity().y(), EPSILON);
    assertEquals(0.0, tick1.velocity().z(), EPSILON);
    assertEquals(7.5, tick1.position().x(), EPSILON);

    // Tick 2: thrower moves to (7.5, 64, 10) -> velocity smoothly curves toward +Z without
    // snapping.
    final State tick2 = FlightRules.step(tick1, new Vec3(7.5, 64.0, 10.0), stats);
    assertFalse(tick2.caught());
    assertTrue(tick2.velocity().z() > 0.0, "velocity should bend toward moved thrower (+Z)");
    assertTrue(tick2.velocity().x() < 0.0, "smooth curve retains part of prior -X momentum");
    assertTrue(tick2.velocity().length() <= stats.returnSpeed() + EPSILON);
  }

  @Test
  void returningBoomerangCatchesWhenWithinCatchRange() {
    final BoomerangStats stats = standardStats(); // returnSpeed = 2.5, catchRadius = 1.25 -> 3.75
    final State nearby =
        new State(
            new Vec3(3.0, 64.0, 0.0), new Vec3(-2.5, 0.0, 0.0), Phase.RETURNING, 8.0, 0, 0, false);

    final State caught = FlightRules.step(nearby, ORIGIN, stats);

    assertTrue(caught.caught());
    assertEquals(ORIGIN, caught.position());
    assertEquals(new Vec3(0.0, 0.0, 0.0), caught.velocity());
  }

  @Test
  void rejectsZeroLengthOrNonFiniteVectors() {
    final BoomerangStats stats = standardStats();
    assertThrows(
        IllegalArgumentException.class,
        () -> FlightRules.launch(ORIGIN, new Vec3(0.0, 0.0, 0.0), stats));
    assertThrows(
        IllegalArgumentException.class,
        () -> FlightRules.launch(ORIGIN, new Vec3(Double.NaN, 0.0, 0.0), stats));
    assertThrows(
        IllegalArgumentException.class,
        () -> FlightRules.launch(ORIGIN, new Vec3(Double.POSITIVE_INFINITY, 0.0, 0.0), stats));
  }

  @Test
  void stateRejectsNullPhase() {
    assertThrows(
        NullPointerException.class,
        () -> new State(ORIGIN, new Vec3(1.0, 0.0, 0.0), null, 0.0, 0, 0, false));
  }
}
