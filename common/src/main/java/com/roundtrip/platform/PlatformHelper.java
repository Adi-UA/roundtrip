package com.roundtrip.platform;

import java.util.ServiceLoader;
import java.util.function.BiConsumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;

/**
 * Small bridge for loader-specific calls that cannot live in plain common code. Each loader
 * registers one implementation under {@code META-INF/services/}.
 */
public interface PlatformHelper {
  PlatformHelper INSTANCE = load();

  /** Returns the active mod loader name (fabric, neoforge, or forge). */
  String loaderName();

  /** Returns true when running in a development workspace. */
  boolean isDevelopmentEnvironment();

  /** Registers a whole-number gamerule; {@code onChange} runs each time the value is set. */
  GameRules.Key<GameRules.IntegerValue> registerIntGameRule(
      String name,
      GameRules.Category category,
      int defaultValue,
      BiConsumer<MinecraftServer, GameRules.IntegerValue> onChange);

  private static PlatformHelper load() {
    return ServiceLoader.load(PlatformHelper.class)
        .findFirst()
        .orElseThrow(() -> new IllegalStateException("No PlatformHelper service found"));
  }
}
