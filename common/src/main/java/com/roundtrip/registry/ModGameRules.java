package com.roundtrip.registry;

import com.roundtrip.Roundtrip;
import com.roundtrip.platform.PlatformHelper;
import net.minecraft.world.level.GameRules;

/**
 * Per-world gamerules ({@code /gamerule roundtrip:<name>}) so server admins and modpack makers can
 * tune boomerang balance without restarting or editing code.
 */
public final class ModGameRules {
  /** Scales all boomerang damage as a percentage (100 = default, 50 = half, 200 = double). */
  public static final IntegerGameRule DAMAGE_MULTIPLIER_PERCENT =
      integer("damage_multiplier_percent", 100, 10, 500);

  /** Scales all boomerang max throw range as a percentage (100 = default). */
  public static final IntegerGameRule RANGE_MULTIPLIER_PERCENT =
      integer("range_multiplier_percent", 100, 25, 300);

  /** Hard ceiling on wall bounces for any bouncing disc or Ricochet-enchanted boomerang. */
  public static final IntegerGameRule MAX_BOUNCE_CAP = integer("max_bounce_cap", 8, 0, 16);

  private ModGameRules() {}

  public static void register() {}

  private static IntegerGameRule integer(
      final String path, final int defaultValue, final int min, final int max) {
    final String name = Roundtrip.id(path).toString();
    return new IntegerGameRule(
        PlatformHelper.INSTANCE.registerIntegerGameRule(
            name, GameRules.Category.PLAYER, defaultValue, min, max),
        min,
        max);
  }
}
