package com.roundtrip.registry;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.serialization.Codec;
import com.roundtrip.Roundtrip;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;

/**
 * Per-world gamerules ({@code /gamerule roundtrip:<name>}) so server admins and modpack makers can
 * tune boomerang balance without restarting or editing code.
 */
public final class ModGameRules {
  /** Scales all boomerang damage as a percentage (100 = default, 50 = half, 200 = double). */
  public static final GameRule<Integer> DAMAGE_MULTIPLIER_PERCENT =
      integer("damage_multiplier_percent", 100, 10, 500, GameRuleCategory.PLAYER);

  /** Scales all boomerang max throw range as a percentage (100 = default). */
  public static final GameRule<Integer> RANGE_MULTIPLIER_PERCENT =
      integer("range_multiplier_percent", 100, 25, 300, GameRuleCategory.PLAYER);

  /** Hard ceiling on wall bounces for any bouncing disc or Ricochet-enchanted boomerang. */
  public static final GameRule<Integer> MAX_BOUNCE_CAP =
      integer("max_bounce_cap", 8, 0, 16, GameRuleCategory.PLAYER);

  private ModGameRules() {}

  public static void register() {}

  private static GameRule<Integer> integer(
      final String path,
      final int defaultValue,
      final int min,
      final int max,
      final GameRuleCategory category) {
    return Registry.register(
        BuiltInRegistries.GAME_RULE,
        Roundtrip.id(path),
        new GameRule<>(
            category,
            GameRuleType.INT,
            IntegerArgumentType.integer(min, max),
            GameRuleTypeVisitor::visitInteger,
            Codec.intRange(min, max),
            value -> value,
            defaultValue,
            FeatureFlagSet.of()));
  }
}
