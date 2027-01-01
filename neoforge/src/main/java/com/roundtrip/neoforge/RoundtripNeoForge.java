package com.roundtrip.neoforge;

import com.roundtrip.Roundtrip;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** NeoForge entry point for Roundtrip. */
@Mod(Roundtrip.MOD_ID)
public final class RoundtripNeoForge {
  public RoundtripNeoForge(final IEventBus modBus) {
    Roundtrip.init();
  }
}
