package com.roundtrip.neoforge;

import com.roundtrip.platform.PlatformHelper;
import com.roundtrip.registry.IntegerGameRule;
import net.minecraft.world.level.GameRules;
import net.neoforged.fml.loading.FMLLoader;

/** NeoForge implementation of {@link PlatformHelper}. */
public final class NeoForgePlatformHelper implements PlatformHelper {
  @Override
  public String loaderName() {
    return "neoforge";
  }

  @Override
  public boolean isDevelopmentEnvironment() {
    return !FMLLoader.isProduction();
  }

  @Override
  public GameRules.Key<GameRules.IntegerValue> registerIntegerGameRule(
      final String name,
      final GameRules.Category category,
      final int defaultValue,
      final int min,
      final int max) {
    return GameRules.register(
        name,
        category,
        GameRules.IntegerValue.create(defaultValue, IntegerGameRule.clampOnChange(min, max)));
  }
}
