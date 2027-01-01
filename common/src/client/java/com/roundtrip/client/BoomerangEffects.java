package com.roundtrip.client;

import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.registry.ModItems;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Spawns sleek, lag-free weapon-themed flight trail particles on the client. */
public final class BoomerangEffects {
  private static final double SPIN_RING_RADIUS = 0.20;

  private BoomerangEffects() {}

  public static void spawnFlightTrail(final BoomerangEntity entity) {
    // Wait 2 ticks after launch so particles never spawn directly in front of the player's eyes.
    if (entity.tickCount < 2) {
      return;
    }
    final Level level = entity.level();
    final Item item = entity.renderedItem().getItem();
    if (item == ModItems.WOODEN_BOOMERANG && entity.tickCount % 2 != 0) {
      return;
    }

    final Vec3 pos = entity.position();
    final double angle = entity.tickCount * 0.9;
    final double ringX = Math.cos(angle) * SPIN_RING_RADIUS;
    final double ringZ = Math.sin(angle) * SPIN_RING_RADIUS;

    level.addParticle(
        primaryParticleFor(item), pos.x + ringX, pos.y + 0.15, pos.z + ringZ, 0.0, 0.0, 0.0);

    final ParticleOptions accent = accentParticleFor(item);
    if (accent != null && entity.tickCount % 3 == 0) {
      level.addParticle(accent, pos.x, pos.y + 0.15, pos.z, 0.0, 0.01, 0.0);
    }
  }

  private static ParticleOptions primaryParticleFor(final Item item) {
    if (item == ModItems.ENCHANTED_BOOMERANG || item == ModItems.PRISMARINE_DISC) {
      return ParticleTypes.GLOW;
    }
    if (item == ModItems.ICE_BOOMERANG) {
      return ParticleTypes.SNOWFLAKE;
    }
    if (item == ModItems.FLAMARANG) {
      return ParticleTypes.SMALL_FLAME;
    }
    if (item == ModItems.THORN_CHAKRAM) {
      return ParticleTypes.HAPPY_VILLAGER;
    }
    if (item == ModItems.LIGHT_DISC) {
      return ParticleTypes.END_ROD;
    }
    return ParticleTypes.WHITE_SMOKE;
  }

  private static ParticleOptions accentParticleFor(final Item item) {
    if (item == ModItems.ENCHANTED_BOOMERANG) {
      return ParticleTypes.ENCHANT;
    }
    if (item == ModItems.LIGHT_DISC) {
      return ParticleTypes.ELECTRIC_SPARK;
    }
    return null;
  }
}
