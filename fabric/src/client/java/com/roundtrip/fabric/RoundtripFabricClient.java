package com.roundtrip.fabric;

import net.fabricmc.api.ClientModInitializer;

/** Client-only Fabric entry point for Roundtrip renderers and effects. */
public final class RoundtripFabricClient implements ClientModInitializer {
  @Override
  public void onInitializeClient() {
    // Entity renderers and client effects will register here.
  }
}
