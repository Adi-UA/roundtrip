package com.roundtrip.forge;

import com.roundtrip.Roundtrip;
import com.roundtrip.boomerang.rules.ExpandRules;
import com.roundtrip.network.LightDiscExpandPayload;
import com.roundtrip.registry.ModCreativeTab;
import com.roundtrip.registry.ModGameRules;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.RegisterEvent;

/** Forge entry point for Roundtrip. */
@Mod(Roundtrip.MOD_ID)
public final class RoundtripForge {
  public static final Channel<CustomPacketPayload> CHANNEL =
      ChannelBuilder.named(Roundtrip.id("main"))
          .networkProtocolVersion(1)
          .payloadChannel()
          .play()
          .serverbound()
          .addMain(
              LightDiscExpandPayload.TYPE,
              LightDiscExpandPayload.STREAM_CODEC,
              (payload, context) -> {
                final ServerPlayer sender = context.getSender();
                if (sender != null) {
                  ExpandRules.triggerForPlayer(sender);
                }
              })
          .build();

  public RoundtripForge(final FMLJavaModLoadingContext context) {
    Roundtrip.init();
    final IEventBus modBus = context.getModEventBus();
    modBus.addListener(RoundtripForge::register);
    modBus.addListener(
        (final FMLCommonSetupEvent event) -> event.enqueueWork(ModGameRules::register));
  }

  public static void sendExpandToServer() {
    CHANNEL.send(new LightDiscExpandPayload(), PacketDistributor.SERVER.noArg());
  }

  private static void register(final RegisterEvent event) {
    final Runnable registration = Roundtrip.REGISTRATIONS.get(event.getRegistryKey());
    if (registration != null) {
      registration.run();
    }
    if (event.getRegistryKey().equals(Registries.CREATIVE_MODE_TAB)) {
      event.register(
          Registries.CREATIVE_MODE_TAB,
          ModCreativeTab.MAIN.location(),
          () ->
              CreativeModeTab.builder()
                  .title(ModCreativeTab.TITLE)
                  .icon(ModCreativeTab::icon)
                  .displayItems(
                      (params, output) -> ModCreativeTab.contents().forEach(output::accept))
                  .build());
    }
  }
}
