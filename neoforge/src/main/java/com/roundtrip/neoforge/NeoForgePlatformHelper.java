package com.roundtrip.neoforge;

import com.roundtrip.platform.PlatformHelper;
import net.neoforged.fml.loading.FMLLoader;

/** NeoForge implementation of {@link PlatformHelper}. */
public final class NeoForgePlatformHelper implements PlatformHelper {
  @Override
  public String loaderName() {
    return "neoforge";
  }

  @Override
  public boolean isDevelopmentEnvironment() {
    return !FMLLoader.getCurrent().isProduction();
  }
}
