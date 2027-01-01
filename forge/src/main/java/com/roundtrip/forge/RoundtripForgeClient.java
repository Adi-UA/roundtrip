package com.roundtrip.forge;

import com.roundtrip.Roundtrip;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;

/** Client-only Forge entry point for Roundtrip renderers and effects. */
@Mod.EventBusSubscriber(modid = Roundtrip.MOD_ID, value = Dist.CLIENT)
public final class RoundtripForgeClient {
  private RoundtripForgeClient() {}
}
