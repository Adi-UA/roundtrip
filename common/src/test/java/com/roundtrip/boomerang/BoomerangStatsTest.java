package com.roundtrip.boomerang;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.roundtrip.boomerang.BoomerangStats.HitEffect;
import org.junit.jupiter.api.Test;

final class BoomerangStatsTest {
  private static BoomerangStats statsWith(
      final double launchSpeed,
      final double returnSpeed,
      final double maxRangeBlocks,
      final float damage,
      final float knockback,
      final int maxBounces,
      final int pierceCount,
      final int maxStackSize,
      final int durability,
      final HitEffect hitEffect) {
    return new BoomerangStats(
        launchSpeed,
        returnSpeed,
        maxRangeBlocks,
        damage,
        knockback,
        maxBounces,
        pierceCount,
        maxStackSize,
        durability,
        hitEffect);
  }

  @Test
  void singleBoomerangIsDurableAndEnchantable() {
    final BoomerangStats wooden =
        statsWith(1.2, 1.4, 14.0, 5.0f, 0.5f, 0, 0, 1, 180, HitEffect.NONE);

    assertFalse(wooden.isStackable());
    assertTrue(wooden.isDurable());
    assertTrue(wooden.isEnchantable());
  }

  @Test
  void stackableDiscIsUnbreakableAndUnenchantable() {
    final BoomerangStats lightDisc =
        statsWith(1.8, 2.0, 22.0, 9.0f, 0.6f, 3, 0, 5, 0, HitEffect.NONE);

    assertTrue(lightDisc.isStackable());
    assertFalse(lightDisc.isDurable());
    assertFalse(lightDisc.isEnchantable());
  }

  @Test
  void rejectsStackableWeaponWithDurability() {
    assertThrows(
        IllegalArgumentException.class,
        () -> statsWith(1.5, 1.6, 18.0, 7.0f, 0.5f, 2, 0, 3, 100, HitEffect.NONE));
  }

  @Test
  void rejectsNonPositiveOrNonFiniteLaunchSpeed() {
    assertThrows(
        IllegalArgumentException.class,
        () -> statsWith(0.0, 1.4, 14.0, 5.0f, 0.5f, 0, 0, 1, 100, HitEffect.NONE));
    assertThrows(
        IllegalArgumentException.class,
        () -> statsWith(Double.NaN, 1.4, 14.0, 5.0f, 0.5f, 0, 0, 1, 100, HitEffect.NONE));
  }

  @Test
  void rejectsNonPositiveOrNonFiniteReturnSpeed() {
    assertThrows(
        IllegalArgumentException.class,
        () -> statsWith(1.2, 0.0, 14.0, 5.0f, 0.5f, 0, 0, 1, 100, HitEffect.NONE));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            statsWith(
                1.2, Double.POSITIVE_INFINITY, 14.0, 5.0f, 0.5f, 0, 0, 1, 100, HitEffect.NONE));
  }

  @Test
  void rejectsNonPositiveMaxRange() {
    assertThrows(
        IllegalArgumentException.class,
        () -> statsWith(1.2, 1.4, -2.0, 5.0f, 0.5f, 0, 0, 1, 100, HitEffect.NONE));
  }

  @Test
  void rejectsNonPositiveDamage() {
    assertThrows(
        IllegalArgumentException.class,
        () -> statsWith(1.2, 1.4, 14.0, 0.0f, 0.5f, 0, 0, 1, 100, HitEffect.NONE));
  }

  @Test
  void rejectsNegativeKnockbackBouncesPierceOrDurability() {
    assertThrows(
        IllegalArgumentException.class,
        () -> statsWith(1.2, 1.4, 14.0, 5.0f, -0.1f, 0, 0, 1, 100, HitEffect.NONE));
    assertThrows(
        IllegalArgumentException.class,
        () -> statsWith(1.2, 1.4, 14.0, 5.0f, 0.5f, -1, 0, 1, 100, HitEffect.NONE));
    assertThrows(
        IllegalArgumentException.class,
        () -> statsWith(1.2, 1.4, 14.0, 5.0f, 0.5f, 0, -1, 1, 100, HitEffect.NONE));
    assertThrows(
        IllegalArgumentException.class,
        () -> statsWith(1.2, 1.4, 14.0, 5.0f, 0.5f, 0, 0, 1, -1, HitEffect.NONE));
  }

  @Test
  void rejectsInvalidStackSizeOrNullHitEffect() {
    assertThrows(
        IllegalArgumentException.class,
        () -> statsWith(1.2, 1.4, 14.0, 5.0f, 0.5f, 0, 0, 0, 0, HitEffect.NONE));
    assertThrows(
        NullPointerException.class,
        () -> statsWith(1.2, 1.4, 14.0, 5.0f, 0.5f, 0, 0, 1, 100, null));
  }
}
