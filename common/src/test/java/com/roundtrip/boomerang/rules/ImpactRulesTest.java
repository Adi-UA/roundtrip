package com.roundtrip.boomerang.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

final class ImpactRulesTest {
  private static final float EPSILON = 1e-5F;

  @Test
  void effectiveDamageScalesWithMultiplierAndSharpness() {
    assertEquals(10.0F, ImpactRules.effectiveDamage(10.0F, 100, 0), EPSILON);
    assertEquals(5.0F, ImpactRules.effectiveDamage(10.0F, 50, 0), EPSILON);
    // Sharpness I adds 1.0, Sharpness III adds 2.0, scaled by 150%.
    assertEquals(11.0F, ImpactRules.effectiveDamage(10.0F, 100, 1), EPSILON);
    assertEquals(18.0F, ImpactRules.effectiveDamage(10.0F, 150, 3), EPSILON);
  }

  @Test
  void effectiveDamageAddsSmiteAndBaneOfArthropodsBonuses() {
    assertEquals(22.5F, ImpactRules.effectiveDamage(10.0F, 100, 0, 5, 0), EPSILON);
    assertEquals(15.0F, ImpactRules.effectiveDamage(10.0F, 100, 0, 0, 2), EPSILON);
    assertEquals(26.25F, ImpactRules.effectiveDamage(10.0F, 150, 0, 3, 0), EPSILON);
  }

  @Test
  void effectiveDamageRejectsInvalidInputs() {
    assertThrows(IllegalArgumentException.class, () -> ImpactRules.effectiveDamage(0.0F, 100, 0));
    assertThrows(
        IllegalArgumentException.class, () -> ImpactRules.effectiveDamage(Float.NaN, 100, 0));
    assertThrows(
        IllegalArgumentException.class,
        () -> ImpactRules.effectiveDamage(Float.POSITIVE_INFINITY, 100, 0));
    assertThrows(IllegalArgumentException.class, () -> ImpactRules.effectiveDamage(5.0F, 0, 0));
    assertThrows(IllegalArgumentException.class, () -> ImpactRules.effectiveDamage(5.0F, 100, -1));
    assertThrows(
        IllegalArgumentException.class, () -> ImpactRules.effectiveDamage(5.0F, 100, 0, -1, 0));
    assertThrows(
        IllegalArgumentException.class, () -> ImpactRules.effectiveDamage(5.0F, 100, 0, 0, -1));
  }

  @Test
  void mobCooldownBlocksImmediateRehitAndAllowsHitAfterWindow() {
    final UUID zombie = UUID.randomUUID();
    final Map<UUID, Integer> hits = Map.of(zombie, 10);

    assertTrue(ImpactRules.canHitMob(Map.of(), zombie, 10));
    assertFalse(ImpactRules.canHitMob(hits, zombie, 10 + ImpactRules.MOB_HIT_COOLDOWN_TICKS - 1));
    assertTrue(ImpactRules.canHitMob(hits, zombie, 10 + ImpactRules.MOB_HIT_COOLDOWN_TICKS));
  }
}
