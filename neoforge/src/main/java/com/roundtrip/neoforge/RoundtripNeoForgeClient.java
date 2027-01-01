package com.roundtrip.neoforge;

import com.roundtrip.Roundtrip;
import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.client.BoomerangEffects;
import com.roundtrip.client.BoomerangRenderer;
import com.roundtrip.registry.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client-only NeoForge entry point for Roundtrip renderers and effects. */
@Mod(value = Roundtrip.MOD_ID, dist = Dist.CLIENT)
public final class RoundtripNeoForgeClient {
  public RoundtripNeoForgeClient(final IEventBus modBus) {
    BoomerangEntity.registerClientTickEffect(BoomerangEffects::spawnFlightTrail);
    modBus.addListener(
        (final EntityRenderersEvent.RegisterRenderers event) ->
            event.registerEntityRenderer(ModEntities.BOOMERANG, BoomerangRenderer::new));
  }
}
