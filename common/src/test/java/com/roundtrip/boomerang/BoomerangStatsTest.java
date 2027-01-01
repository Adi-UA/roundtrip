package com.roundtrip.boomerang;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class BoomerangStatsTest {
  @Test
  void singleBoomerangIsDurableAndEnchantable() {
    final BoomerangStats wooden =
        new BoomerangStats(1.2, 1.4, 14.0, 5.0f, 0.5f, 0, 0, 1, 180, BoomerangStats.HitEffect.NONE);

    assertFalse(wooden.isStackable());
    assertTrue(wooden.isDurable());
    assertTrue(wooden.isEnchantable());
  }

  @Test
  void stackableDiscIsUnbreakableAndUnenchantable() {
    final BoomerangStats lightDisc =
        new BoomerangStats(1.8, 2.0, 22.0, 9.0f, 0.6f, 3, 0, 5, 0, BoomerangStats.HitEffect.NONE);

    assertTrue(lightDisc.isStackable());
    assertFalse(lightDisc.isDurable());
    assertFalse(lightDisc.isEnchantable());
  }

  @Test
  void rejectsStackableWeaponWithDurability() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new BoomerangStats(
                1.5, 1.6, 18.0, 7.0f, 0.5f, 2, 0, 3, 100, BoomerangStats.HitEffect.NONE));
  }

  @Test
  void rejectsNonPositiveSpeedOrRangeOrNegativeBounces() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new BoomerangStats(
                0.0, 1.4, 14.0, 5.0f, 0.5f, 0, 0, 1, 100, BoomerangStats.HitEffect.NONE));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new BoomerangStats(
                1.2, 1.4, -2.0, 5.0f, 0.5f, 0, 0, 1, 100, BoomerangStats.HitEffect.NONE));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new BoomerangStats(
                1.2, 1.4, 14.0, 5.0f, 0.5f, -1, 0, 1, 100, BoomerangStats.HitEffect.NONE));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new BoomerangStats(
                1.2, 1.4, 14.0, 5.0f, 0.5f, 0, 0, 0, 0, BoomerangStats.HitEffect.NONE));
  }
}
