package com.roundtrip.fabric;

import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.client.BoomerangEffects;
import com.roundtrip.client.BoomerangRenderer;
import com.roundtrip.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Client-only Fabric entry point for Roundtrip renderers and effects. */
public final class RoundtripFabricClient implements ClientModInitializer {
  @Override
  public void onInitializeClient() {
    BoomerangEntity.registerClientTickEffect(BoomerangEffects::spawnFlightTrail);
    EntityRenderers.register(ModEntities.BOOMERANG, BoomerangRenderer::new);
  }
}
