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

    state = FlightRules.step(state, ORIGIN, stats); // 2.0
    assertEquals(Phase.OUTBOUND, state.phase());
    state = FlightRules.step(state, ORIGIN, stats); // 4.0
    assertEquals(Phase.OUTBOUND, state.phase());
    state = FlightRules.step(state, ORIGIN, stats); // 6.0 -> maxRangeBlocks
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
    State state = FlightRules.launch(ORIGIN, new Vec3(1.0, 0.0, 1.0), stats);

    // Hit wall facing -X: X flips sign, Z keeps moving forward.
    state = FlightRules.onBlockHit(state, new Vec3(-1.0, 0.0, 0.0), stats);
    assertEquals(Phase.OUTBOUND, state.phase());
    assertEquals(1, state.bounceCount());
    assertTrue(state.velocity().x() < 0.0);
    assertTrue(state.velocity().z() > 0.0);

    // Second bounce still stays outbound.
    state = FlightRules.onBlockHit(state, new Vec3(0.0, 0.0, -1.0), stats);
    assertEquals(Phase.OUTBOUND, state.phase());
    assertEquals(2, state.bounceCount());

    // Third block hit exceeds maxBounces (2) -> returns.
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
  void returningBoomerangHomesTowardMovingThrowerAndCatches() {
    final BoomerangStats stats = standardStats();
    State state =
        new State(
            new Vec3(6.0, 64.0, 0.0), new Vec3(2.0, 0.0, 0.0), Phase.RETURNING, 6.0, 0, 0, false);
    final Vec3 movedThrower = new Vec3(0.0, 64.0, 4.0);

    // First tick moves closer toward the moved thrower without catching yet.
    state = FlightRules.step(state, movedThrower, stats);
    assertFalse(state.caught());
    assertTrue(state.velocity().x() < 0.0);
    assertTrue(state.velocity().z() > 0.0);

    // Continue stepping until caught.
    for (int tick = 0; tick < 10 && !state.caught(); tick++) {
      state = FlightRules.step(state, movedThrower, stats);
    }
    assertTrue(state.caught());
    assertEquals(movedThrower, state.position());
  }

  @Test
  void rejectsZeroLengthAimDirection() {
    assertThrows(
        IllegalArgumentException.class,
        () -> FlightRules.launch(ORIGIN, new Vec3(0.0, 0.0, 0.0), standardStats()));
  }
}
