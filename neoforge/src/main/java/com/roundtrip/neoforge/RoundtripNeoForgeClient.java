package com.roundtrip.neoforge;

import com.roundtrip.Roundtrip;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** Client-only NeoForge entry point for Roundtrip renderers and effects. */
@Mod(value = Roundtrip.MOD_ID, dist = Dist.CLIENT)
public final class RoundtripNeoForgeClient {
  public RoundtripNeoForgeClient(final IEventBus modBus) {
    // Entity renderers and client effects will register here.
  }
}
