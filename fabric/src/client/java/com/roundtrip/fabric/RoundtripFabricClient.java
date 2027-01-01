package com.roundtrip.fabric;

import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.client.ArmRingsLayer;
import com.roundtrip.client.BoomerangEffects;
import com.roundtrip.client.BoomerangRenderer;
import com.roundtrip.client.RoundtripKeybinds;
import com.roundtrip.network.LightDiscExpandPayload;
import com.roundtrip.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;

/** Client-only Fabric entry point for Roundtrip renderers, arm rings, keybinds, and effects. */
public final class RoundtripFabricClient implements ClientModInitializer {
  @Override
  public void onInitializeClient() {
    BoomerangEntity.registerClientTickEffect(BoomerangEffects::spawnFlightTrail);
    EntityRendererRegistry.register(ModEntities.BOOMERANG, BoomerangRenderer::new);

    LivingEntityFeatureRendererRegistrationCallback.EVENT.register(
        (entityType, renderer, helper, context) -> {
          if (renderer instanceof PlayerRenderer playerRenderer) {
            helper.register(new ArmRingsLayer(playerRenderer));
          }
        });

    KeyBindingHelper.registerKeyBinding(RoundtripKeybinds.AETHER_BURST);
    ClientTickEvents.END_CLIENT_TICK.register(
        mc ->
            RoundtripKeybinds.onClientTick(
                mc,
                () ->
                    ClientPlayNetworking.send(LightDiscExpandPayload.ID, PacketByteBufs.empty())));
  }
}
