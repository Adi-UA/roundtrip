package com.roundtrip.network;

import com.roundtrip.Roundtrip;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client-to-server payload sent when a player presses the Aether Disc Solar Burst keybind to expand
 * their airborne Aether Discs for an AoE burst and immediate return.
 */
public record LightDiscExpandPayload() implements CustomPacketPayload {
  public static final Type<LightDiscExpandPayload> TYPE =
      new Type<>(Roundtrip.id("light_disc_expand"));

  public static final StreamCodec<RegistryFriendlyByteBuf, LightDiscExpandPayload> STREAM_CODEC =
      StreamCodec.unit(new LightDiscExpandPayload());

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }
}
