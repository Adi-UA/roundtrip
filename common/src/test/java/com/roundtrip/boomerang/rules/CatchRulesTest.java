package com.roundtrip.boomerang.rules;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
}
