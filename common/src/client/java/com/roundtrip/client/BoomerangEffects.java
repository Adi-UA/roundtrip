package com.roundtrip.client;

import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.registry.ModItems;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Spawns weapon-themed flight trail particles on the client so every tier feels distinct. */
public final class BoomerangEffects {
  private static final double TRAIL_SPREAD = 0.08;

  private BoomerangEffects() {}

  public static void spawnFlightTrail(final BoomerangEntity entity) {
    final Level level = entity.level();
    final Item item = entity.renderedItem().getItem();
    final ParticleOptions particle = trailParticleFor(item);
    final RandomSource random = level.getRandom();
    final Vec3 pos = entity.position();

    // Wooden boomerangs emit a lighter trail every other tick; luminous tiers emit every tick.
    if (item == ModItems.WOODEN_BOOMERANG && entity.tickCount % 2 != 0) {
      return;
    }

    final double offsetX = (random.nextDouble() - 0.5) * TRAIL_SPREAD;
    final double offsetY = (random.nextDouble() - 0.5) * TRAIL_SPREAD;
    final double offsetZ = (random.nextDouble() - 0.5) * TRAIL_SPREAD;
    level.addParticle(
        particle, pos.x + offsetX, pos.y + 0.12 + offsetY, pos.z + offsetZ, 0.0, 0.0, 0.0);

    // Light Disc gets a second crisp spark for a luminous Terraria-style light ribbon.
    if (item == ModItems.LIGHT_DISC && entity.tickCount % 2 == 0) {
      level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y + 0.12, pos.z, 0.0, 0.0, 0.0);
    }
  }

  private static ParticleOptions trailParticleFor(final Item item) {
    if (item == ModItems.ENCHANTED_BOOMERANG) {
      return ParticleTypes.ENCHANT;
    }
    if (item == ModItems.ICE_BOOMERANG) {
      return ParticleTypes.SNOWFLAKE;
    }
    if (item == ModItems.FLAMARANG) {
      return ParticleTypes.FLAME;
    }
    if (item == ModItems.THORN_CHAKRAM) {
      return ParticleTypes.HAPPY_VILLAGER;
    }
    if (item == ModItems.PRISMARINE_DISC) {
      return ParticleTypes.GLOW;
    }
    if (item == ModItems.LIGHT_DISC) {
      return ParticleTypes.END_ROD;
    }
    return ParticleTypes.WHITE_SMOKE;
  }
}
