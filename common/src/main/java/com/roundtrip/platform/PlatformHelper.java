package com.roundtrip.platform;

import java.util.ServiceLoader;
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

  /** Registers a gamerule; vanilla keeps its own registration method private in this version. */
  GameRules.Key<GameRules.IntegerValue> registerIntegerGameRule(
      String name, GameRules.Category category, int defaultValue, int min, int max);

  private static PlatformHelper load() {
    return ServiceLoader.load(PlatformHelper.class)
        .findFirst()
        .orElseThrow(() -> new IllegalStateException("No PlatformHelper service found"));
  }
}
