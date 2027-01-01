package com.roundtrip.fabric;

import com.roundtrip.Roundtrip;
import com.roundtrip.boomerang.rules.ExpandRules;
import com.roundtrip.network.LightDiscExpandPayload;
import com.roundtrip.registry.ModCreativeTab;
import com.roundtrip.registry.ModGameRules;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** Fabric entry point for Roundtrip. */
public final class RoundtripFabric implements ModInitializer {
  @Override
  public void onInitialize() {
    Roundtrip.init();
    ModGameRules.register();
    Roundtrip.REGISTRATIONS.values().forEach(Runnable::run);
    Registry.register(
        BuiltInRegistries.CREATIVE_MODE_TAB,
        ModCreativeTab.MAIN,
        FabricItemGroup.builder()
            .title(ModCreativeTab.TITLE)
            .icon(ModCreativeTab::icon)
            .displayItems((params, output) -> ModCreativeTab.contents().forEach(output::accept))
            .build());

    PayloadTypeRegistry.playC2S()
        .register(LightDiscExpandPayload.TYPE, LightDiscExpandPayload.STREAM_CODEC);
    ServerPlayNetworking.registerGlobalReceiver(
        LightDiscExpandPayload.TYPE,
        (payload, context) ->
            context.server().execute(() -> ExpandRules.triggerForPlayer(context.player())));
  }
}
