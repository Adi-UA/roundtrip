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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Server-side rate limiting, AoE shockwave, tidal vortex, and safe blink-teleport rules for
 * boomerang active abilities (Aether Disc Solar Burst, Tideglass Disc Tidal Vortex, and Jade
 * Chakram Blink).
 */
public final class ExpandRules {
  public static final double AOE_RADIUS = 4.5;
  public static final float AOE_DAMAGE_MULTIPLIER = 1.25F;
  public static final float AOE_KNOCKBACK = 0.75F;
  public static final double VORTEX_RADIUS = 5.0;
  public static final float VORTEX_DAMAGE_MULTIPLIER = 0.50F;
  public static final double VORTEX_PULL_SPEED = 0.65;
  public static final int VORTEX_SLOWNESS_TICKS = 60;
  public static final long BURST_COOLDOWN_TICKS = 20L;
  public static final long VORTEX_COOLDOWN_TICKS = 25L;
  public static final long BLINK_COOLDOWN_TICKS = 30L;
  private static final double SCAN_DIAMETER = 128.0;
  private static final double BLADE_Y_OFFSET = 0.15;
  private static final double[] BLINK_Y_OFFSETS = {0.0, 0.5, -0.5, 1.0};

  private static final Map<UUID, Long> LAST_BURST_TICK_BY_PLAYER = new ConcurrentHashMap<>();
  private static final Map<UUID, Long> LAST_VORTEX_TICK_BY_PLAYER = new ConcurrentHashMap<>();
  private static final Map<UUID, Long> LAST_BLINK_TICK_BY_PLAYER = new ConcurrentHashMap<>();

  private ExpandRules() {}

  /** Pure cooldown guard preventing rapid packet spam. */
  public static boolean canTriggerBurst(final long lastBurstTick, final long currentTick) {
    return canTriggerWithCooldown(lastBurstTick, currentTick, BURST_COOLDOWN_TICKS);
  }

  /** Pure cooldown guard for Tideglass Disc Tidal Vortex pulls. */
  public static boolean canTriggerVortex(final long lastVortexTick, final long currentTick) {
    return canTriggerWithCooldown(lastVortexTick, currentTick, VORTEX_COOLDOWN_TICKS);
  }

  /** Pure cooldown guard for Jade Chakram blink teleports. */
  public static boolean canTriggerBlink(final long lastBlinkTick, final long currentTick) {
    return canTriggerWithCooldown(lastBlinkTick, currentTick, BLINK_COOLDOWN_TICKS);
  }

  private static boolean canTriggerWithCooldown(
      final long lastTick, final long currentTick, final long cooldown) {
    return currentTick < lastTick || (currentTick - lastTick) >= cooldown;
  }

  /**
   * Triggers the active ability for airborne weapons owned by {@code player}: Aether Disc Solar
   * Burst, Tideglass Disc Tidal Vortex, or Jade Chakram Blink.
   */
  public static int triggerForPlayer(final ServerPlayer player) {
    if (!player.isAlive() || player.isSpectator()) {
      return 0;
    }
    final ServerLevel level = (ServerLevel) player.level();
    final long now = level.getGameTime();
    final AABB box = AABB.ofSize(player.position(), SCAN_DIAMETER, SCAN_DIAMETER, SCAN_DIAMETER);

    // 1. Aether Disc Solar Burst
    final Long previousBurst = LAST_BURST_TICK_BY_PLAYER.get(player.getUUID());
    int expandedCount = 0;
    if (previousBurst == null || canTriggerBurst(previousBurst, now)) {
      for (final BoomerangEntity disc : level.getEntities(ModEntities.BOOMERANG, box, e -> true)) {
        if (disc.isOwnedBy(player.getUUID()) && disc.canSolarBurst()) {
          if (disc.triggerSolarBurst(level, player)) {
            expandedCount++;
          }
        }
      }
      if (expandedCount > 0) {
        LAST_BURST_TICK_BY_PLAYER.put(player.getUUID(), now);
        return expandedCount;
      }
    }

    // 2. Tideglass Disc Tidal Vortex
    final Long previousVortex = LAST_VORTEX_TICK_BY_PLAYER.get(player.getUUID());
    int vortexCount = 0;
    if (previousVortex == null || canTriggerVortex(previousVortex, now)) {
      for (final BoomerangEntity disc : level.getEntities(ModEntities.BOOMERANG, box, e -> true)) {
        if (disc.isOwnedBy(player.getUUID()) && disc.canTidalVortex()) {
          if (disc.triggerTidalVortex(level, player)) {
            vortexCount++;
          }
        }
      }
      if (vortexCount > 0) {
        LAST_VORTEX_TICK_BY_PLAYER.put(player.getUUID(), now);
        return vortexCount;
      }
    }

    // 3. Jade Chakram Blink
    final Long previousBlink = LAST_BLINK_TICK_BY_PLAYER.get(player.getUUID());
    if (previousBlink != null && !canTriggerBlink(previousBlink, now)) {
      return 0;
    }
    for (final BoomerangEntity chakram : level.getEntities(ModEntities.BOOMERANG, box, e -> true)) {
      if (chakram.isOwnedBy(player.getUUID()) && chakram.canJadeBlink()) {
        if (chakram.triggerJadeBlink(level, player)) {
          LAST_BLINK_TICK_BY_PLAYER.put(player.getUUID(), now);
          return 1;
        }
      }
    }
    return 0;
  }

  /**
   * Finds a collision-free, world-border-safe teleport destination near {@code targetPos} so Jade
   * Blink never suffocates the player inside solid blocks or clips through walls.
   */
  @Nullable
  public static Vec3 findSafeBlinkDestination(
      final ServerLevel level, final Player player, final Vec3 targetPos) {
    if (!level.getWorldBorder().isWithinBounds(targetPos.x, targetPos.z)) {
      return null;
    }
    final Vec3 currentPos = player.position();
    final AABB baseBox = player.getBoundingBox();
    for (final double yOffset : BLINK_Y_OFFSETS) {
      final Vec3 candidate = new Vec3(targetPos.x, targetPos.y + yOffset, targetPos.z);
      final AABB moved =
          baseBox.move(
              candidate.x - currentPos.x, candidate.y - currentPos.y, candidate.z - currentPos.z);
      if (level.noCollision(player, moved)) {
        return candidate;
      }
    }
    return null;
  }

  /** Emits jade departure/arrival particles and crisp warp sound for Jade Blink. */
  public static void playJadeBlinkEffects(
      final ServerLevel level, final Vec3 fromPos, final Vec3 toPos) {
    level.sendParticles(
        ParticleTypes.HAPPY_VILLAGER,
        fromPos.x,
        fromPos.y + 1.0,
        fromPos.z,
        12,
        0.35,
        0.6,
        0.35,
        0.1);
    level.sendParticles(
        ParticleTypes.HAPPY_VILLAGER, toPos.x, toPos.y + 1.0, toPos.z, 18, 0.45, 0.7, 0.45, 0.12);
    level.sendParticles(
        ParticleTypes.PORTAL, toPos.x, toPos.y + 1.0, toPos.z, 14, 0.35, 0.6, 0.35, 0.15);
    level.playSound(
        null,
        toPos.x,
        toPos.y,
        toPos.z,
        SoundEvents.ENDERMAN_TELEPORT,
        SoundSource.PLAYERS,
        0.9F,
        1.25F);
  }

  /**
   * Pulls nearby mobs inward toward {@code disc} in a swirling aqua vortex, applies brief Slowness,
   * extinguishes fire, and gates every effect behind vanilla {@code hurtServer} for PvP/claim
   * safety.
   */
  public static void applyTidalVortex(
      final ServerLevel level,
      final BoomerangEntity disc,
      final Player owner,
      final BoomerangStats stats,
      final Map<UUID, Integer> lastHitTickByMob) {
    final Vec3 center = disc.position();
    final AABB area =
        AABB.ofSize(center, VORTEX_RADIUS * 2.0, VORTEX_RADIUS * 2.0, VORTEX_RADIUS * 2.0);
    final int damagePercent = level.getGameRules().get(ModGameRules.DAMAGE_MULTIPLIER_PERCENT);
    final float popDamage = stats.damage() * VORTEX_DAMAGE_MULTIPLIER * (damagePercent / 100.0F);
    final DamageSource source = level.damageSources().playerAttack(owner);

    for (final LivingEntity target :
        level.getEntitiesOfClass(
            LivingEntity.class, area, mob -> mob != owner && mob.isAlive() && !mob.isSpectator())) {
      if (target.position().distanceToSqr(center) > VORTEX_RADIUS * VORTEX_RADIUS) {
        continue;
      }
      if (target.hurtServer(level, source, popDamage)) {
        final Vec3 toCenter = center.subtract(target.position());
        final double dist = toCenter.length();
        if (dist > 0.25) {
          final Vec3 pull = toCenter.scale(VORTEX_PULL_SPEED / dist);
          target.setDeltaMovement(pull.x, Math.max(0.15, pull.y + 0.12), pull.z);
          target.syncVelocity = true;
        }
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, VORTEX_SLOWNESS_TICKS, 1));
        target.clearFire();
        lastHitTickByMob.put(target.getUUID(), disc.tickCount);
      }
    }

    level.sendParticles(
        ParticleTypes.SPLASH,
        center.x,
        center.y + BLADE_Y_OFFSET,
        center.z,
        26,
        1.3,
        0.35,
        1.3,
        0.15);
    level.sendParticles(
        ParticleTypes.GLOW, center.x, center.y + BLADE_Y_OFFSET, center.z, 16, 1.1, 0.3, 1.1, 0.12);
    level.playSound(
        null,
        center.x,
        center.y,
        center.z,
        SoundEvents.TRIDENT_RIPTIDE_1.value(),
        SoundSource.PLAYERS,
        0.85F,
        1.25F);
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
