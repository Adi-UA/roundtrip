package com.roundtrip.fabric;

import com.roundtrip.Roundtrip;
import net.fabricmc.api.ModInitializer;

/** Fabric entry point for Roundtrip. */
public final class RoundtripFabric implements ModInitializer {
  @Override
  public void onInitialize() {
    Roundtrip.init();
  }
}
