package com.roundtrip.forge;

import com.roundtrip.Roundtrip;
import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.client.ArmRingsLayer;
import com.roundtrip.client.BoomerangEffects;
import com.roundtrip.client.BoomerangRenderer;
import com.roundtrip.client.RoundtripKeybinds;
import com.roundtrip.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only Forge entry point for Roundtrip renderers, arm rings, keybinds, and effects. */
@Mod.EventBusSubscriber(
    modid = Roundtrip.MOD_ID,
    bus = Mod.EventBusSubscriber.Bus.MOD,
    value = Dist.CLIENT)
public final class RoundtripForgeClient {
  private RoundtripForgeClient() {}

  @SubscribeEvent
  public static void registerRenderers(final EntityRenderersEvent.RegisterRenderers event) {
    BoomerangEntity.registerClientTickEffect(BoomerangEffects::spawnFlightTrail);
    event.registerEntityRenderer(ModEntities.BOOMERANG, BoomerangRenderer::new);
  }

  @SubscribeEvent
  public static void addLayers(final EntityRenderersEvent.AddLayers event) {
    for (final PlayerSkin.Model skin : event.getSkins()) {
      if (event.getPlayerSkin(skin) instanceof PlayerRenderer renderer) {
        renderer.addLayer(new ArmRingsLayer(renderer));
      }
    }
  }

  @SubscribeEvent
  public static void registerKeyMappings(final RegisterKeyMappingsEvent event) {
    event.register(RoundtripKeybinds.AETHER_BURST);
  }

  /** Ticks arrive on Forge's game bus, while the events above use the mod's own bus. */
  @SubscribeEvent
  public static void listenForTicks(final FMLClientSetupEvent event) {
    MinecraftForge.EVENT_BUS.addListener(RoundtripForgeClient::onClientTick);
  }

  private static void onClientTick(final TickEvent.ClientTickEvent.Post event) {
    RoundtripKeybinds.onClientTick(Minecraft.getInstance(), RoundtripForge::sendExpandToServer);
  }
}
