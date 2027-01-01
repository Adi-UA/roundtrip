package com.roundtrip.boomerang;

import java.util.Objects;

/**
 * Immutable stat card defining a single boomerang or spinning disc type. Contains pure gameplay
 * numbers with no Minecraft dependencies so flight rules and tests stay portable across versions.
 */
public record BoomerangStats(
    double launchSpeed,
    double returnSpeed,
    double maxRangeBlocks,
    float damage,
    float knockback,
    int maxBounces,
    int pierceCount,
    int maxStackSize,
    int durability,
    HitEffect hitEffect) {

  /** Elemental status effect applied when a boomerang hits a mob. */
  public enum HitEffect {
    NONE,
    FROST,
    FIRE,
    POISON
  }

  public BoomerangStats {
    requirePositive(launchSpeed, "launchSpeed");
    requirePositive(returnSpeed, "returnSpeed");
    requirePositive(maxRangeBlocks, "maxRangeBlocks");
    requirePositive(damage, "damage");
    requireNonNegative(knockback, "knockback");
    requireNonNegative(maxBounces, "maxBounces");
    requireNonNegative(pierceCount, "pierceCount");
    if (maxStackSize < 1) {
      throw new IllegalArgumentException("maxStackSize must be at least 1, got " + maxStackSize);
    }
    requireNonNegative(durability, "durability");
    if (maxStackSize > 1 && durability > 0) {
      throw new IllegalArgumentException("Stackable discs must have durability 0");
    }
    Objects.requireNonNull(hitEffect, "hitEffect must not be null");
  }

  /** Returns true when multiple discs can stack together (such as 3-stack or 5-stack discs). */
  public boolean isStackable() {
    return maxStackSize > 1;
  }

  /** Returns true when the weapon wears down with use instead of being unbreakable. */
  public boolean isDurable() {
    return durability > 0;
  }

  /** Returns true when the weapon can be enchanted on a table or anvil. */
  public boolean isEnchantable() {
    return !isStackable();
  }

  private static void requirePositive(final double value, final String name) {
    if (!Double.isFinite(value) || value <= 0.0) {
      throw new IllegalArgumentException(name + " must be positive, got " + value);
    }
  }

  private static void requireNonNegative(final double value, final String name) {
    if (!Double.isFinite(value) || value < 0.0) {
      throw new IllegalArgumentException(name + " must be non-negative, got " + value);
    }
  }
}
