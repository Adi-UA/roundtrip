package com.roundtrip.fabric;

import com.roundtrip.platform.PlatformHelper;
import net.fabricmc.loader.api.FabricLoader;

/** Fabric implementation of {@link PlatformHelper}. */
public final class FabricPlatformHelper implements PlatformHelper {
  @Override
  public String loaderName() {
    return "fabric";
  }

  @Override
  public boolean isDevelopmentEnvironment() {
    return FabricLoader.getInstance().isDevelopmentEnvironment();
  }
}
