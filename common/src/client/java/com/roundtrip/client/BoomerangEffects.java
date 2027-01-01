package com.roundtrip.client;

import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.registry.ModItems;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Spawns lush, weapon-themed flight trail particles on the client so every tier pops in motion. */
public final class BoomerangEffects {
  private static final double TRAIL_SPREAD = 0.12;
  private static final double SPIN_RING_RADIUS = 0.22;

  private BoomerangEffects() {}

  public static void spawnFlightTrail(final BoomerangEntity entity) {
    // Wait 2 ticks after launch so particles never spawn directly in front of the player's eyes.
    if (entity.tickCount < 2) {
      return;
    }
    final Level level = entity.level();
    final Item item = entity.renderedItem().getItem();
    final ParticleOptions primary = primaryParticleFor(item);
    final RandomSource random = level.getRandom();
    final Vec3 pos = entity.position();

    final double angle = entity.tickCount * 0.9;
    final double ringX = Math.cos(angle) * SPIN_RING_RADIUS;
    final double ringZ = Math.sin(angle) * SPIN_RING_RADIUS;

    if (item == ModItems.WOODEN_BOOMERANG) {
      if (entity.tickCount % 2 == 0) {
        level.addParticle(primary, pos.x + ringX, pos.y + 0.15, pos.z + ringZ, 0.0, 0.0, 0.0);
      }
      return;
    }

    // Spawn a crisp spinning edge trail for magical and elemental tiers.
    for (int i = 0; i < 2; i++) {
      final double ox = (random.nextDouble() - 0.5) * TRAIL_SPREAD;
      final double oy = (random.nextDouble() - 0.5) * TRAIL_SPREAD;
      final double oz = (random.nextDouble() - 0.5) * TRAIL_SPREAD;
      level.addParticle(
          primary,
          pos.x + (i == 0 ? ringX : -ringX) + ox,
          pos.y + 0.15 + oy,
          pos.z + (i == 0 ? ringZ : -ringZ) + oz,
          0.0,
          0.0,
          0.0);
    }

    final ParticleOptions accent = accentParticleFor(item);
    if (accent != null && entity.tickCount % 2 == 0) {
      level.addParticle(accent, pos.x, pos.y + 0.15, pos.z, 0.0, 0.01, 0.0);
    }
  }

  private static ParticleOptions primaryParticleFor(final Item item) {
    if (item == ModItems.ENCHANTED_BOOMERANG) {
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
    if (item == ModItems.PRISMARINE_DISC) {
      return ParticleTypes.GLOW;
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
    if (item == ModItems.FLAMARANG) {
      return ParticleTypes.SMALL_FLAME;
    }
    if (item == ModItems.LIGHT_DISC || item == ModItems.PRISMARINE_DISC) {
      return ParticleTypes.ELECTRIC_SPARK;
    }
    return null;
  }
}
