package com.roundtrip.forge;

import com.roundtrip.Roundtrip;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** Forge entry point for Roundtrip. */
@Mod(Roundtrip.MOD_ID)
public final class RoundtripForge {
  public RoundtripForge(final FMLJavaModLoadingContext context) {
    Roundtrip.init();
  }
}
