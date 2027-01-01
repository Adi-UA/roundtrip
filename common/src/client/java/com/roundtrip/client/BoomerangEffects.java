package com.roundtrip.client;

import com.roundtrip.boomerang.BoomerangEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Spawns readable, camera-safe weapon-themed flight trail particles on the client. Keeps particle
 * counts light so the spinning silhouette stays clear and suppresses particles close to the
 * player's eyes on both launch and catch.
 */
public final class BoomerangEffects {
  private static final int MIN_TRAIL_TICK = 2;
  private static final double MIN_CAMERA_DISTANCE = 2.6;
  static final double MIN_CAMERA_DISTANCE_SQR = MIN_CAMERA_DISTANCE * MIN_CAMERA_DISTANCE;

  private static final double HELIX_RADIUS = 0.22;
  private static final double RADIANT_ORBIT_RADIUS = 0.36;
  private static final double TRAIL_BACK_OFFSET = 0.30;
  private static final double BLADE_Y_OFFSET = 0.15;

  private static final DustParticleOptions WIND_PUFF = dust(0xE6E6E6, 0.60F);
  private static final DustParticleOptions ICE_MIST = dust(0xB8E8F7, 0.70F);
  private static final DustParticleOptions THORN_EMERALD = dust(0x8BD99F, 0.75F);
  private static final DustParticleOptions PRISMARINE_AQUA = dust(0x94E6E2, 0.75F);
  private static final DustParticleOptions RADIANT_GOLD = dust(0xFFF0BD, 0.85F);

  private BoomerangEffects() {}

  private static DustParticleOptions dust(final int rgb, final float scale) {
    return new DustParticleOptions(Vec3.fromRGB24(rgb).toVector3f(), scale);
  }

  /** Pure guard keeping trail particles out of the local player's eyes on throw and catch. */
  public static boolean shouldSpawnTrail(final int entityTickCount, final double cameraDistSqr) {
    return entityTickCount >= MIN_TRAIL_TICK && cameraDistSqr >= MIN_CAMERA_DISTANCE_SQR;
  }

  public static void spawnFlightTrail(final BoomerangEntity entity) {
    final Vec3 pos = entity.position();
    final Vec3 cameraPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
    if (!shouldSpawnTrail(entity.tickCount, pos.distanceToSqr(cameraPos))) {
      return;
    }

    final Level level = entity.level();
    final BoomerangVisualProfile profile =
        BoomerangVisualProfile.forItem(entity.renderedItem().getItem());
    final int tick = entity.tickCount;
    final double y = pos.y + BLADE_Y_OFFSET;

    switch (profile.trailStyle()) {
      case WIND -> spawnWindTrail(level, pos.x, y, pos.z, tick);
      case ARCANE -> spawnArcaneTrail(level, pos.x, y, pos.z, tick);
      case FROST -> spawnFrostTrail(level, pos.x, y, pos.z, tick);
      case MOLTEN -> spawnMoltenTrail(level, pos.x, y, pos.z, tick);
      case THORN -> spawnThornTrail(level, pos.x, y, pos.z, tick);
      case PRISMARINE -> spawnPrismarineTrail(level, pos.x, y, pos.z, tick);
      case RADIANT -> spawnRadiantTrail(level, entity, pos, y, tick);
    }
  }

  private static void spawnWindTrail(
      final Level level, final double x, final double y, final double z, final int tick) {
    if (tick % 3 == 0) {
      level.addParticle(WIND_PUFF, x, y, z, 0.0, 0.0, 0.0);
    }
  }

  private static void spawnArcaneTrail(
      final Level level, final double x, final double y, final double z, final int tick) {
    if (tick % 2 == 0) {
      final double angle = tick * 0.7;
      level.addParticle(
          ParticleTypes.GLOW,
          x + Math.cos(angle) * HELIX_RADIUS,
          y,
          z + Math.sin(angle) * HELIX_RADIUS,
          0.0,
          0.0,
          0.0);
    }
    if (tick % 3 == 0) {
      level.addParticle(ParticleTypes.ENCHANT, x, y + 0.08, z, 0.0, 0.02, 0.0);
    }
  }

  private static void spawnFrostTrail(
      final Level level, final double x, final double y, final double z, final int tick) {
    // Hanging frost curtain: snowflakes drift gently downward behind the blade.
    level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, 0.0, -0.025, 0.0);
    if (tick % 2 == 0) {
      level.addParticle(ICE_MIST, x, y - 0.04, z, 0.0, -0.01, 0.0);
    }
  }

  private static void spawnMoltenTrail(
      final Level level, final double x, final double y, final double z, final int tick) {
    final double angle = tick * 1.1;
    final double rx = Math.cos(angle) * HELIX_RADIUS;
    final double rz = Math.sin(angle) * HELIX_RADIUS;
    level.addParticle(ParticleTypes.SMALL_FLAME, x + rx, y, z + rz, 0.0, 0.0, 0.0);
    if (tick % 5 == 0) {
      level.addParticle(ParticleTypes.LAVA, x, y, z, 0.0, 0.0, 0.0);
    }
  }

  private static void spawnThornTrail(
      final Level level, final double x, final double y, final double z, final int tick) {
    final double angle = tick * 1.25;
    final double rx = Math.cos(angle) * HELIX_RADIUS;
    final double rz = Math.sin(angle) * HELIX_RADIUS;
    level.addParticle(THORN_EMERALD, x + rx, y, z + rz, 0.0, 0.0, 0.0);
    if (tick % 3 == 0) {
      level.addParticle(ParticleTypes.HAPPY_VILLAGER, x - rx, y, z - rz, 0.0, 0.0, 0.0);
    }
  }

  private static void spawnPrismarineTrail(
      final Level level, final double x, final double y, final double z, final int tick) {
    level.addParticle(PRISMARINE_AQUA, x, y, z, 0.0, 0.0, 0.0);
    if (tick % 2 == 0) {
      level.addParticle(ParticleTypes.GLOW, x, y, z, 0.0, 0.01, 0.0);
    }
    if (tick % 4 == 0) {
      level.addParticle(ParticleTypes.NAUTILUS, x, y + 0.06, z, 0.0, 0.02, 0.0);
    }
  }

  private static void spawnRadiantTrail(
      final Level level,
      final BoomerangEntity entity,
      final Vec3 pos,
      final double y,
      final int tick) {
    // Trail ribbon spawns cleanly behind the flight vector so sparkles stay behind the blade.
    final Vec3 vel = entity.getDeltaMovement();
    final double lenSqr = vel.lengthSqr();
    double backX = 0.0;
    double backY = 0.0;
    double backZ = 0.0;
    if (lenSqr > 1e-4) {
      final double scale = -TRAIL_BACK_OFFSET / Math.sqrt(lenSqr);
      backX = vel.x * scale;
      backY = vel.y * scale;
      backZ = vel.z * scale;
    }
    level.addParticle(RADIANT_GOLD, pos.x + backX, y + backY, pos.z + backZ, 0.0, 0.0, 0.0);

    // Alternating opposite orbiting motes circling the spinning disc at low particle cost.
    if (tick % 2 == 0) {
      final double sign = ((tick / 2) % 2 == 0) ? 1.0 : -1.0;
      final double angle = tick * 1.15;
      final double ox = Math.cos(angle) * RADIANT_ORBIT_RADIUS * sign;
      final double oz = Math.sin(angle) * RADIANT_ORBIT_RADIUS * sign;
      level.addParticle(ParticleTypes.END_ROD, pos.x + ox, y, pos.z + oz, 0.0, 0.0, 0.0);
    }
  }
}
