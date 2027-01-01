package com.roundtrip.neoforge;

import com.roundtrip.Roundtrip;
import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.client.ArmRingsLayer;
import com.roundtrip.client.BoomerangEffects;
import com.roundtrip.client.BoomerangRenderer;
import com.roundtrip.client.RoundtripKeybinds;
import com.roundtrip.client.SkyFlashEffect;
import com.roundtrip.network.LightDiscExpandPayload;
import com.roundtrip.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.player.PlayerModelType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only NeoForge entry point for Roundtrip renderers, arm rings, keybinds, and effects. */
@Mod(value = Roundtrip.MOD_ID, dist = Dist.CLIENT)
public final class RoundtripNeoForgeClient {
  public RoundtripNeoForgeClient(final IEventBus modBus) {
    BoomerangEntity.registerClientTickEffect(BoomerangEffects::spawnFlightTrail);
    modBus.addListener(
        (final EntityRenderersEvent.RegisterRenderers event) ->
            event.registerEntityRenderer(ModEntities.BOOMERANG, BoomerangRenderer::new));
    modBus.addListener(RoundtripNeoForgeClient::addLayers);
    modBus.addListener(
        (final RegisterKeyMappingsEvent event) -> event.register(RoundtripKeybinds.AETHER_BURST));
    modBus.addListener(
        (final RegisterGuiLayersEvent event) ->
            event.registerBelowAll(
                Roundtrip.id("sky_flash"),
                (graphics, tickCounter) ->
                    SkyFlashEffect.render(
                        graphics, tickCounter.getGameTimeDeltaPartialTick(true))));
    NeoForge.EVENT_BUS.addListener(
        (final ClientTickEvent.Post event) ->
            RoundtripKeybinds.onClientTick(
                Minecraft.getInstance(),
                () -> ClientPacketDistributor.sendToServer(new LightDiscExpandPayload())));
  }

  private static void addLayers(final EntityRenderersEvent.AddLayers event) {
    for (final PlayerModelType skin : event.getSkins()) {
      final AvatarRenderer<?> renderer = event.getPlayerRenderer(skin);
      if (renderer != null) {
        renderer.addLayer(new ArmRingsLayer(renderer));
      }
    }
  }
}
