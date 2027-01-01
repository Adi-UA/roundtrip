package com.roundtrip.forge;

import com.roundtrip.Roundtrip;
import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.client.BoomerangEffects;
import com.roundtrip.client.BoomerangRenderer;
import com.roundtrip.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-only Forge entry point for Roundtrip renderers and effects. */
@Mod.EventBusSubscriber(modid = Roundtrip.MOD_ID, value = Dist.CLIENT)
public final class RoundtripForgeClient {
  private RoundtripForgeClient() {}

  @SubscribeEvent
  public static void registerRenderers(final EntityRenderersEvent.RegisterRenderers event) {
    BoomerangEntity.registerClientTickEffect(BoomerangEffects::spawnFlightTrail);
    event.registerEntityRenderer(ModEntities.BOOMERANG, BoomerangRenderer::new);
  }
}
