package com.roundtrip.platform;

import java.util.ServiceLoader;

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

  private static PlatformHelper load() {
    return ServiceLoader.load(PlatformHelper.class)
        .findFirst()
        .orElseThrow(() -> new IllegalStateException("No PlatformHelper service found"));
  }
}
