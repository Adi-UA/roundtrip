package com.roundtrip.registry;

import net.minecraft.world.level.GameRules;

/**
 * Per-world gamerules ({@code /gamerule roundtrip:<name>}) so server admins and modpack makers can
 * tune boomerang balance without restarting or editing code.
 */
public final class ModGameRules {
  /** Scales all boomerang damage as a percentage (100 = default, 50 = half, 200 = double). */
  public static final BoundedGameRule DAMAGE_MULTIPLIER_PERCENT =
      BoundedGameRule.register(
          "damage_multiplier_percent", 100, 10, 500, GameRules.Category.PLAYER);

  /** Scales all boomerang max throw range as a percentage (100 = default). */
  public static final BoundedGameRule RANGE_MULTIPLIER_PERCENT =
      BoundedGameRule.register("range_multiplier_percent", 100, 25, 300, GameRules.Category.PLAYER);

  /** Hard ceiling on wall bounces for any bouncing disc or Ricochet-enchanted boomerang. */
  public static final BoundedGameRule MAX_BOUNCE_CAP =
      BoundedGameRule.register("max_bounce_cap", 8, 0, 16, GameRules.Category.PLAYER);

  private ModGameRules() {}

  public static void register() {}
}
