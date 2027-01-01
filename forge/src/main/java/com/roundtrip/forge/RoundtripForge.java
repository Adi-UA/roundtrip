package com.roundtrip.forge;

import com.roundtrip.Roundtrip;
import com.roundtrip.boomerang.rules.ExpandRules;
import com.roundtrip.network.LightDiscExpandPayload;
import com.roundtrip.registry.ModCreativeTab;
import com.roundtrip.registry.ModGameRules;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.RegisterEvent;

/** Forge entry point for Roundtrip. */
@Mod(Roundtrip.MOD_ID)
public final class RoundtripForge {
  private static final String PROTOCOL_VERSION = "1";
  private static final SimpleChannel CHANNEL =
      NetworkRegistry.newSimpleChannel(
          Roundtrip.id("main"),
          () -> PROTOCOL_VERSION,
          PROTOCOL_VERSION::equals,
          PROTOCOL_VERSION::equals);

  public RoundtripForge(final FMLJavaModLoadingContext context) {
    Roundtrip.init();
    registerMessages();
    final IEventBus modBus = context.getModEventBus();
    modBus.addListener(RoundtripForge::register);
    modBus.addListener(
        (final FMLCommonSetupEvent event) -> event.enqueueWork(ModGameRules::register));
  }

  public static void sendExpandToServer() {
    CHANNEL.sendToServer(new LightDiscExpandPayload());
  }

  private static void registerMessages() {
    CHANNEL
        .messageBuilder(LightDiscExpandPayload.class, 0, NetworkDirection.PLAY_TO_SERVER)
        .encoder((payload, buffer) -> {})
        .decoder(buffer -> new LightDiscExpandPayload())
        .consumerMainThread(
            (payload, context) -> {
              final ServerPlayer sender = context.get().getSender();
              if (sender != null) {
                ExpandRules.triggerForPlayer(sender);
              }
            })
        .add();
  }

  private static void register(final RegisterEvent event) {
    final Runnable registration = Roundtrip.REGISTRATIONS.get(event.getRegistryKey());
    if (registration != null) {
      registration.run();
    }
    event.register(
        Registries.CREATIVE_MODE_TAB,
        ModCreativeTab.MAIN.location(),
        () ->
            CreativeModeTab.builder()
                .title(ModCreativeTab.TITLE)
                .icon(ModCreativeTab::icon)
                .displayItems((params, output) -> ModCreativeTab.contents().forEach(output::accept))
                .build());
  }
}
