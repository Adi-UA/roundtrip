package com.roundtrip.boomerang.rules;

import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.boomerang.BoomerangStats;
import com.roundtrip.registry.ModEntities;
import com.roundtrip.registry.ModGameRules;
import com.roundtrip.registry.ModSounds;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Server-side rate limiting, AoE shockwave damage, and feedback rules for the Aether Disc Solar
 * Burst active ability.
 */
public final class ExpandRules {
  public static final double AOE_RADIUS = 4.5;
  public static final float AOE_DAMAGE_MULTIPLIER = 1.25F;
  public static final float AOE_KNOCKBACK = 0.75F;
  public static final long BURST_COOLDOWN_TICKS = 20L;
  private static final double SCAN_DIAMETER = 128.0;
  private static final double BLADE_Y_OFFSET = 0.15;

  private static final Map<UUID, Long> LAST_BURST_TICK_BY_PLAYER = new ConcurrentHashMap<>();

  private ExpandRules() {}

  /** Pure cooldown guard preventing rapid packet spam. */
  public static boolean canTriggerBurst(final long lastBurstTick, final long currentTick) {
    return currentTick < lastBurstTick || (currentTick - lastBurstTick) >= BURST_COOLDOWN_TICKS;
  }

  /**
   * Expands every eligible airborne Aether Disc owned by {@code player} once per throw, returning
   * how many discs triggered.
   */
  public static int triggerForPlayer(final ServerPlayer player) {
    if (!player.isAlive() || player.isSpectator()) {
      return 0;
    }
    final ServerLevel level = (ServerLevel) player.level();
    final long now = level.getGameTime();
    final Long previous = LAST_BURST_TICK_BY_PLAYER.get(player.getUUID());
    if (previous != null && !canTriggerBurst(previous, now)) {
      return 0;
    }

    final AABB box = AABB.ofSize(player.position(), SCAN_DIAMETER, SCAN_DIAMETER, SCAN_DIAMETER);
    int expandedCount = 0;
    for (final BoomerangEntity disc : level.getEntities(ModEntities.BOOMERANG, box, e -> true)) {
      if (disc.isOwnedBy(player.getUUID()) && disc.canSolarBurst()) {
        if (disc.triggerSolarBurst(level, player)) {
          expandedCount++;
        }
      }
    }

    if (expandedCount > 0) {
      LAST_BURST_TICK_BY_PLAYER.put(player.getUUID(), now);
    }
    return expandedCount;
  }

  /**
   * Applies Solar Burst AoE damage, knockback, and burst VFX around {@code disc} through standard
   * vanilla {@code hurtServer} checks so PvP and claim plugins are respected.
   */
  public static void applySolarBurst(
      final ServerLevel level,
      final BoomerangEntity disc,
      final Player owner,
      final BoomerangStats stats,
      final Map<UUID, Integer> lastHitTickByMob) {
    final Vec3 center = disc.position();
    final AABB area = AABB.ofSize(center, AOE_RADIUS * 2.0, AOE_RADIUS * 2.0, AOE_RADIUS * 2.0);
    final int damagePercent = level.getGameRules().get(ModGameRules.DAMAGE_MULTIPLIER_PERCENT);
    final float burstDamage = stats.damage() * AOE_DAMAGE_MULTIPLIER * (damagePercent / 100.0F);
    final DamageSource source = level.damageSources().playerAttack(owner);

    for (final LivingEntity target :
        level.getEntitiesOfClass(
            LivingEntity.class, area, mob -> mob != owner && mob.isAlive() && !mob.isSpectator())) {
      if (target.position().distanceToSqr(center) > AOE_RADIUS * AOE_RADIUS) {
        continue;
      }
      if (target.hurtServer(level, source, burstDamage)) {
        final double dx = target.getX() - center.x;
        final double dz = target.getZ() - center.z;
        final double horiz = Math.hypot(dx, dz);
        if (horiz > 1e-4) {
          target.knockback(AOE_KNOCKBACK, -dx / horiz, -dz / horiz, source, burstDamage);
        }
        lastHitTickByMob.put(target.getUUID(), disc.tickCount);
      }
    }

    level.sendParticles(
        ParticleTypes.END_ROD,
        center.x,
        center.y + BLADE_Y_OFFSET,
        center.z,
        24,
        1.4,
        0.35,
        1.4,
        0.22);
    level.playSound(
        null,
        center.x,
        center.y,
        center.z,
        SoundEvents.AMETHYST_BLOCK_CHIME,
        SoundSource.PLAYERS,
        1.1F,
        1.35F);
    level.playSound(
        null,
        center.x,
        center.y,
        center.z,
        ModSounds.BOOMERANG_BOUNCE,
        SoundSource.PLAYERS,
        0.9F,
        1.45F);
  }
}
