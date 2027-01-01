package com.roundtrip.fabric;

import com.roundtrip.Roundtrip;
import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.client.ArmRingsLayer;
import com.roundtrip.client.BoomerangEffects;
import com.roundtrip.client.BoomerangRenderer;
import com.roundtrip.client.RoundtripKeybinds;
import com.roundtrip.client.SkyFlashEffect;
import com.roundtrip.network.LightDiscExpandPayload;
import com.roundtrip.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;

/** Client-only Fabric entry point for Roundtrip renderers, arm rings, keybinds, and effects. */
public final class RoundtripFabricClient implements ClientModInitializer {
  @Override
  public void onInitializeClient() {
    BoomerangEntity.registerClientTickEffect(BoomerangEffects::spawnFlightTrail);
    EntityRenderers.register(ModEntities.BOOMERANG, BoomerangRenderer::new);

    LivingEntityRenderLayerRegistrationCallback.EVENT.register(
        (entityType, renderer, helper, context) -> {
          if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
            helper.register(new ArmRingsLayer(avatarRenderer));
          }
        });

    KeyMappingHelper.registerKeyMapping(RoundtripKeybinds.AETHER_BURST);
    ClientTickEvents.END_CLIENT_TICK.register(
        mc ->
            RoundtripKeybinds.onClientTick(
                mc, () -> ClientPlayNetworking.send(new LightDiscExpandPayload())));
    HudElementRegistry.addFirst(
        Roundtrip.id("sky_flash"),
        (graphics, tickCounter) ->
            SkyFlashEffect.render(graphics, tickCounter.getGameTimeDeltaPartialTick(true)));
  }
}
