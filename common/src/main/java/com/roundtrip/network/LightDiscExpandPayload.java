package com.roundtrip.network;

import com.roundtrip.Roundtrip;
import net.minecraft.resources.ResourceLocation;

/**
 * Empty client-to-server message sent when a player presses the special ability key while one of
 * their weapons is airborne. The server decides which ability runs.
 */
public record LightDiscExpandPayload() {
  public static final ResourceLocation ID = Roundtrip.id("light_disc_expand");
}
