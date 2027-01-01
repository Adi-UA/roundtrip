package com.roundtrip.neoforge;

import com.roundtrip.platform.PlatformHelper;
import java.util.function.BiConsumer;
import net.minecraft.server.MinecraftServer;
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
  public GameRules.Key<GameRules.IntegerValue> registerIntGameRule(
      final String name,
      final GameRules.Category category,
      final int defaultValue,
      final BiConsumer<MinecraftServer, GameRules.IntegerValue> onChange) {
    return GameRules.register(
        name, category, GameRules.IntegerValue.create(defaultValue, onChange));
  }
}
