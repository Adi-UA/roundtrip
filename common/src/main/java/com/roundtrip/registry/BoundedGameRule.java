package com.roundtrip.registry;

import com.roundtrip.Roundtrip;
import com.roundtrip.platform.PlatformHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameRules;

/**
 * Whole-number gamerule kept between {@code min} and {@code max}. Reads are clamped too, because
 * vanilla loads saved gamerule values without checking them.
 */
public record BoundedGameRule(GameRules.Key<GameRules.IntegerValue> key, int min, int max) {
  static BoundedGameRule register(
      final String path,
      final int defaultValue,
      final int min,
      final int max,
      final GameRules.Category category) {
    final GameRules.Key<GameRules.IntegerValue> key =
        PlatformHelper.INSTANCE.registerIntGameRule(
            Roundtrip.id(path).toString(),
            category,
            defaultValue,
            (server, value) -> {
              final int clamped = Mth.clamp(value.get(), min, max);
              if (clamped != value.get()) {
                value.set(clamped, server);
              }
            });
    return new BoundedGameRule(key, min, max);
  }

  public int get(final ServerLevel level) {
    return Mth.clamp(level.getGameRules().getInt(key), min, max);
  }
}
