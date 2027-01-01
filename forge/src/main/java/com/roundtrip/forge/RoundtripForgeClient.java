package com.roundtrip.forge;

import com.roundtrip.Roundtrip;
import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.client.ArmRingsLayer;
import com.roundtrip.client.BoomerangEffects;
import com.roundtrip.client.BoomerangRenderer;
import com.roundtrip.client.RoundtripKeybinds;
import com.roundtrip.client.SkyFlashEffect;
import com.roundtrip.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-only Forge entry point for Roundtrip renderers, arm rings, keybinds, and effects. */
@Mod.EventBusSubscriber(modid = Roundtrip.MOD_ID, value = Dist.CLIENT)
public final class RoundtripForgeClient {
  private RoundtripForgeClient() {}

  @SubscribeEvent
  public static void registerRenderers(final EntityRenderersEvent.RegisterRenderers event) {
    BoomerangEntity.registerClientTickEffect(BoomerangEffects::spawnFlightTrail);
    event.registerEntityRenderer(ModEntities.BOOMERANG, BoomerangRenderer::new);
  }

  @SubscribeEvent
  public static void addLayers(final EntityRenderersEvent.AddLayers event) {
    for (final PlayerModelType type : event.getModelTypes()) {
      if (event.getPlayerRenderer(type) instanceof AvatarRenderer<?> renderer) {
        renderer.addLayer(new ArmRingsLayer(renderer));
      }
    }
  }

  @SubscribeEvent
  public static void registerKeyMappings(final RegisterKeyMappingsEvent event) {
    event.register(RoundtripKeybinds.AETHER_BURST);
  }

  @SubscribeEvent
  public static void onClientTick(final TickEvent.ClientTickEvent.Post event) {
    RoundtripKeybinds.onClientTick(Minecraft.getInstance(), RoundtripForge::sendExpandToServer);
  }

  @SubscribeEvent
  public static void onRenderGui(final CustomizeGuiOverlayEvent.Chat event) {
    SkyFlashEffect.render(event.getGuiGraphics(), event.getPartialTick());
  }
}
