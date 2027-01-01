package com.roundtrip.boomerang.rules;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ExpandRulesTest {
  @Test
  void enforcesCooldownBetweenSolarBursts() {
    assertFalse(ExpandRules.canTriggerBurst(100L, 100L));
    assertFalse(ExpandRules.canTriggerBurst(100L, 100L + ExpandRules.BURST_COOLDOWN_TICKS - 1));
    assertTrue(ExpandRules.canTriggerBurst(100L, 100L + ExpandRules.BURST_COOLDOWN_TICKS));
    assertTrue(ExpandRules.canTriggerBurst(100L, 50L), "time reset should allow burst");
  }

  @Test
  void enforcesCooldownBetweenTidalVortices() {
    assertFalse(ExpandRules.canTriggerVortex(100L, 100L));
    assertFalse(ExpandRules.canTriggerVortex(100L, 100L + ExpandRules.VORTEX_COOLDOWN_TICKS - 1));
    assertTrue(ExpandRules.canTriggerVortex(100L, 100L + ExpandRules.VORTEX_COOLDOWN_TICKS));
  }

  @Test
  void enforcesCooldownBetweenJadeBlinks() {
    assertFalse(ExpandRules.canTriggerBlink(100L, 100L));
    assertFalse(ExpandRules.canTriggerBlink(100L, 100L + ExpandRules.BLINK_COOLDOWN_TICKS - 1));
    assertTrue(ExpandRules.canTriggerBlink(100L, 100L + ExpandRules.BLINK_COOLDOWN_TICKS));
  }
}
