package com.roundtrip.forge;

import com.roundtrip.platform.PlatformHelper;
import net.minecraftforge.fml.loading.FMLLoader;

/** Forge implementation of {@link PlatformHelper}. */
public final class ForgePlatformHelper implements PlatformHelper {
  @Override
  public String loaderName() {
    return "forge";
  }

  @Override
  public boolean isDevelopmentEnvironment() {
    return !FMLLoader.isProduction();
  }
}
