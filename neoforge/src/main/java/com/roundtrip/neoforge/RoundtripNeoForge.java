package com.roundtrip.neoforge;

import com.roundtrip.Roundtrip;
import com.roundtrip.boomerang.rules.ExpandRules;
import com.roundtrip.network.LightDiscExpandPayload;
import com.roundtrip.registry.ModCreativeTab;
import com.roundtrip.registry.ModGameRules;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** NeoForge entry point for Roundtrip. */
@Mod(Roundtrip.MOD_ID)
public final class RoundtripNeoForge {
  public RoundtripNeoForge(final IEventBus modBus) {
    Roundtrip.init();
    modBus.addListener(RoundtripNeoForge::register);
    modBus.addListener(RoundtripNeoForge::registerPayloads);
    modBus.addListener(
        (final FMLCommonSetupEvent event) -> event.enqueueWork(ModGameRules::register));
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

  private static void registerPayloads(final RegisterPayloadHandlersEvent event) {
    event
        .registrar("1")
        .playToServer(
            LightDiscExpandPayload.TYPE,
            LightDiscExpandPayload.STREAM_CODEC,
            (payload, context) -> {
              if (context.player() instanceof ServerPlayer serverPlayer) {
                ExpandRules.triggerForPlayer(serverPlayer);
              }
            });
  }
}
