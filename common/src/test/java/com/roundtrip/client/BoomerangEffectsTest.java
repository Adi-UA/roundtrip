package com.roundtrip.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class BoomerangEffectsTest {
  @Test
  void trailStaysHiddenDuringTheLaunchTick() {
    assertFalse(BoomerangEffects.shouldSpawnTrail(1, 25.0));
    assertTrue(BoomerangEffects.shouldSpawnTrail(2, 25.0));
  }

  @Test
  void trailStaysHiddenCloseToTheCamera() {
    assertFalse(BoomerangEffects.shouldSpawnTrail(20, 6.75));
    assertTrue(BoomerangEffects.shouldSpawnTrail(20, 6.77));
  }
}
