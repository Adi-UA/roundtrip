package com.roundtrip.boomerang.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.roundtrip.boomerang.BoomerangStats;
import com.roundtrip.boomerang.BoomerangStats.HitEffect;
import org.junit.jupiter.api.Test;

final class CatchRulesTest {
  @Test
  void allowsMergingWithinMaxStackSize() {
    assertTrue(CatchRules.canMergeInto(0, 1, 5));
    assertTrue(CatchRules.canMergeInto(4, 1, 5));
    assertTrue(CatchRules.canMergeInto(2, 1, 3));
  }

  @Test
  void rejectsMergeWhenStackIsFullOrInputsInvalid() {
    assertFalse(CatchRules.canMergeInto(5, 1, 5));
    assertFalse(CatchRules.canMergeInto(1, 1, 1));
    assertFalse(CatchRules.canMergeInto(-1, 1, 5));
    assertFalse(CatchRules.canMergeInto(1, 0, 5));
    assertFalse(CatchRules.canMergeInto(1, 1, 0));
  }

  @Test
  void stackableVolleyCatchPitchAscendsAndClampsCleanly() {
    final float first = CatchRules.catchPitchFor(1, 5, 0.5F);
    final float third = CatchRules.catchPitchFor(3, 5, 0.5F);
    final float fifth = CatchRules.catchPitchFor(5, 5, 0.5F);
    final float clamped = CatchRules.catchPitchFor(99, 5, 0.5F);
    final float single = CatchRules.catchPitchFor(1, 1, 0.0F);

    assertTrue(first < third && third < fifth, "volley catch pitch should ascend as stack refills");
    assertEquals(fifth, clamped, 1e-6F, "catch pitch should clamp at maxStackSize");
    assertEquals(1.05F, single, 1e-6F, "single boomerang catch pitch uses base pitch");
  }

  @Test
  void stackableVolleyThrowPitchAscendsAndClampsCleanly() {
    final BoomerangStats disc =
        new BoomerangStats(1.75, 2.15, 24.0, 10.0F, 0.6F, 3, 0, 5, 0, HitEffect.NONE);
    final BoomerangStats single =
        new BoomerangStats(1.05, 1.35, 8.5, 5.0F, 0.45F, 0, 0, 1, 180, HitEffect.NONE);

    final float first = CatchRules.throwPitchFor(disc, 0, 0.5F);
    final float third = CatchRules.throwPitchFor(disc, 2, 0.5F);
    final float fifth = CatchRules.throwPitchFor(disc, 4, 0.5F);
    final float clamped = CatchRules.throwPitchFor(disc, 20, 0.5F);
    final float singlePitch = CatchRules.throwPitchFor(single, 0, 0.5F);

    assertTrue(first < third && third < fifth, "volley throw pitch should ascend cleanly");
    assertEquals(fifth, clamped, 1e-6F, "throw pitch should clamp at maxStackSize - 1");
    assertEquals(1.05F, singlePitch, 1e-6F, "single boomerang throw pitch uses jitter range");
  }
}
