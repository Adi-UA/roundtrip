package com.roundtrip.boomerang;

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
    // Validation implemented in follow-up commit.
  }

  /** Returns true when multiple discs can stack together (such as 3-stack or 5-stack discs). */
  public boolean isStackable() {
    throw new UnsupportedOperationException("TODO: implement isStackable");
  }

  /** Returns true when the weapon wears down with use instead of being unbreakable. */
  public boolean isDurable() {
    throw new UnsupportedOperationException("TODO: implement isDurable");
  }

  /** Returns true when the weapon can be enchanted on a table or anvil. */
  public boolean isEnchantable() {
    throw new UnsupportedOperationException("TODO: implement isEnchantable");
  }
}
