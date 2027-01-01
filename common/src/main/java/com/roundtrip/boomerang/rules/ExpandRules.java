package com.roundtrip.boomerang.rules;

import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.boomerang.BoomerangStats;
import com.roundtrip.registry.ModEntities;
import com.roundtrip.registry.ModGameRules;
import com.roundtrip.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Server-side rate limiting, mythic AoE shockwaves, tidal maelstrom, and Jade Blink flash-step
 * rules for boomerang active abilities.
 */
public final class ExpandRules {
  public static final int CLIMAX_DELAY_TICKS = 3;
  public static final int TAIL_DELAY_TICKS = 7;

  public static final double AOE_RADIUS = 7.5;
  public static final float AOE_DAMAGE_MULTIPLIER = 2.50F;
  public static final float AOE_KNOCKBACK = 1.15F;
  public static final int SOLAR_BURST_HOLD_TICKS = 10;

  public static final double VORTEX_RADIUS = 7.0;
  public static final float VORTEX_DAMAGE_MULTIPLIER = 2.80F;
  public static final double VORTEX_PULL_SPEED = 0.85;
  public static final int VORTEX_SLOWNESS_TICKS = 80;
  public static final int TIDAL_VORTEX_HOLD_TICKS = 8;

  public static final double BLINK_ARRIVAL_RADIUS = 2.2;
  public static final float BLINK_DAMAGE_MULTIPLIER = 1.80F;
  public static final int BLINK_POISON_TICKS = 60;

  public static final long REQUEST_THROTTLE_TICKS = 4L;
  public static final long BURST_COOLDOWN_TICKS = 20L;
  public static final long VORTEX_COOLDOWN_TICKS = 25L;
  public static final long BLINK_COOLDOWN_TICKS = 30L;

  private static final int MAX_TRACKED_PLAYERS = 256;
  private static final double SCAN_DIAMETER = 128.0;
  private static final double BLADE_Y_OFFSET = 0.15;
  private static final double[] BLINK_Y_OFFSETS = {0.0, 0.5, -0.5, 1.0};

  private static final Map<UUID, Long> LAST_REQUEST_TICK_BY_PLAYER = new ConcurrentHashMap<>();
  private static final Map<UUID, Long> LAST_BURST_TICK_BY_PLAYER = new ConcurrentHashMap<>();
  private static final Map<UUID, Long> LAST_VORTEX_TICK_BY_PLAYER = new ConcurrentHashMap<>();
  private static final Map<UUID, Long> LAST_BLINK_TICK_BY_PLAYER = new ConcurrentHashMap<>();

  private ExpandRules() {}

  /** Unconditional per-player packet throttle checked before scanning the world. */
  public static boolean canAcceptRequest(final long lastRequestTick, final long currentTick) {
    return canTriggerWithCooldown(lastRequestTick, currentTick, REQUEST_THROTTLE_TICKS);
  }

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
    return triggerForOwner((ServerLevel) player.level(), player);
  }

  /**
   * Shared server-side dispatcher enforcing unconditional packet throttling, a single AABB scan,
   * and deterministic Aether > Tideglass > Jade priority.
   */
  public static int triggerForOwner(final ServerLevel level, final LivingEntity owner) {
    if (!owner.isAlive() || owner.isSpectator()) {
      return 0;
    }
    final long now = level.getGameTime();
    final UUID ownerId = owner.getUUID();
    final Long previousRequest = LAST_REQUEST_TICK_BY_PLAYER.get(ownerId);
    if (previousRequest != null && !canAcceptRequest(previousRequest, now)) {
      return 0;
    }
    LAST_REQUEST_TICK_BY_PLAYER.put(ownerId, now);
    pruneIfOversized(LAST_REQUEST_TICK_BY_PLAYER, now, REQUEST_THROTTLE_TICKS);

    final AABB box = AABB.ofSize(owner.position(), SCAN_DIAMETER, SCAN_DIAMETER, SCAN_DIAMETER);
    final List<BoomerangEntity> aetherDiscs = new ArrayList<>();
    final List<BoomerangEntity> tideglassDiscs = new ArrayList<>();
    BoomerangEntity firstJade = null;
    for (final BoomerangEntity entity :
        level.getEntities(ModEntities.BOOMERANG, box, e -> e.isOwnedBy(ownerId))) {
      if (entity.canSolarBurst()) {
        aetherDiscs.add(entity);
      } else if (entity.canTidalVortex()) {
        tideglassDiscs.add(entity);
      } else if (firstJade == null && entity.canJadeBlink()) {
        firstJade = entity;
      }
    }

    // 1. Aether Disc Solar Burst
    if (!aetherDiscs.isEmpty()) {
      final Long previousBurst = LAST_BURST_TICK_BY_PLAYER.get(ownerId);
      if (previousBurst == null || canTriggerBurst(previousBurst, now)) {
        int expandedCount = 0;
        for (final BoomerangEntity disc : aetherDiscs) {
          if (disc.triggerSolarBurst(level, owner)) {
            expandedCount++;
          }
        }
        if (expandedCount > 0) {
          LAST_BURST_TICK_BY_PLAYER.put(ownerId, now);
          pruneIfOversized(LAST_BURST_TICK_BY_PLAYER, now, BURST_COOLDOWN_TICKS);
          return expandedCount;
        }
      }
    }

    // 2. Tideglass Disc Tidal Vortex
    if (!tideglassDiscs.isEmpty()) {
      final Long previousVortex = LAST_VORTEX_TICK_BY_PLAYER.get(ownerId);
      if (previousVortex == null || canTriggerVortex(previousVortex, now)) {
        int vortexCount = 0;
        for (final BoomerangEntity disc : tideglassDiscs) {
          if (disc.triggerTidalVortex(level, owner)) {
            vortexCount++;
          }
        }
        if (vortexCount > 0) {
          LAST_VORTEX_TICK_BY_PLAYER.put(ownerId, now);
          pruneIfOversized(LAST_VORTEX_TICK_BY_PLAYER, now, VORTEX_COOLDOWN_TICKS);
          return vortexCount;
        }
      }
    }

    // 3. Jade Chakram Blink
    if (firstJade != null) {
      final Long previousBlink = LAST_BLINK_TICK_BY_PLAYER.get(ownerId);
      if (previousBlink == null || canTriggerBlink(previousBlink, now)) {
        if (firstJade.triggerJadeBlink(level, owner)) {
          LAST_BLINK_TICK_BY_PLAYER.put(ownerId, now);
          pruneIfOversized(LAST_BLINK_TICK_BY_PLAYER, now, BLINK_COOLDOWN_TICKS);
          return 1;
        }
      }
    }
    return 0;
  }

  private static void pruneIfOversized(
      final Map<UUID, Long> map, final long now, final long cooldown) {
    if (map.size() > MAX_TRACKED_PLAYERS) {
      map.entrySet().removeIf(entry -> canTriggerWithCooldown(entry.getValue(), now, cooldown));
    }
  }

  /**
   * Finds a loaded, collision-free, build-height- and world-border-safe teleport destination near
   * {@code targetPos} so Jade Blink never suffocates the player or clips through ceilings/walls.
   */
  @Nullable
  public static Vec3 findSafeBlinkDestination(
      final ServerLevel level, final LivingEntity entity, final Vec3 targetPos) {
    final double minY = level.getMinY();
    final double maxY = level.getMaxY();
    final Vec3 currentPos = entity.position();
    final AABB baseBox = entity.getBoundingBox();
    for (final double yOffset : BLINK_Y_OFFSETS) {
      final Vec3 candidate = new Vec3(targetPos.x, targetPos.y + yOffset, targetPos.z);
      if (candidate.y < minY || candidate.y + entity.getBbHeight() > maxY) {
        continue;
      }
      if (!level.isLoaded(BlockPos.containing(candidate))) {
        continue;
      }
      if (yOffset != 0.0
          && level
                  .clip(
                      new ClipContext(
                          targetPos,
                          candidate,
                          ClipContext.Block.COLLIDER,
                          ClipContext.Fluid.NONE,
                          entity))
                  .getType()
              == HitResult.Type.BLOCK) {
        continue;
      }
      final AABB moved =
          baseBox.move(
              candidate.x - currentPos.x, candidate.y - currentPos.y, candidate.z - currentPos.z);
      if (level.getWorldBorder().isWithinBounds(moved) && level.noCollision(entity, moved)) {
        return candidate;
      }
    }
    return null;
  }

  /**
   * Unleashes the Jade Blink arrival slash, draws a luminous emerald dash-beam between departure
   * and arrival, and plays layered warp audio.
   */
  public static void applyJadeBlink(
      final ServerLevel level,
      final LivingEntity owner,
      final BoomerangStats stats,
      final Vec3 fromPos,
      final Vec3 toPos) {
    // Tight local departure vanish ring right around the player's silhouette.
    final int vanishRingPoints = 8;
    for (int i = 0; i < vanishRingPoints; i++) {
      final double a = (Math.PI * 2.0 * i) / vanishRingPoints;
      final double rx = Math.cos(a) * 0.50;
      final double rz = Math.sin(a) * 0.50;
      level.sendParticles(
          ParticleTypes.PORTAL,
          fromPos.x + rx,
          fromPos.y + 0.9,
          fromPos.z + rz,
          0,
          -rx * 0.28,
          0.14,
          -rz * 0.28,
          1.0);
    }

    // Sleek, tight jade flash-step trail connecting departure to arrival.
    final double totalDist = fromPos.distanceTo(toPos);
    final int beamSteps = Math.clamp((int) Math.ceil(totalDist * 1.4), 3, 16);
    for (int i = 0; i <= beamSteps; i++) {
      final double t = (double) i / beamSteps;
      final double x = fromPos.x + (toPos.x - fromPos.x) * t;
      final double y = fromPos.y + 1.0 + (toPos.y - fromPos.y) * t;
      final double z = fromPos.z + (toPos.z - fromPos.z) * t;
      level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 1, 0.06, 0.10, 0.06, 0.02);
    }

    // Tight arrival emerald slash (hurtServer-gated for PvP & claim safety).
    final AABB area =
        AABB.ofSize(
            toPos,
            BLINK_ARRIVAL_RADIUS * 2.0,
            BLINK_ARRIVAL_RADIUS * 2.0,
            BLINK_ARRIVAL_RADIUS * 2.0);
    final int damagePercent = level.getGameRules().get(ModGameRules.DAMAGE_MULTIPLIER_PERCENT);
    final float slashDamage = stats.damage() * BLINK_DAMAGE_MULTIPLIER * (damagePercent / 100.0F);
    final DamageSource source = ownerDamageSource(level, owner);

    for (final LivingEntity target :
        level.getEntitiesOfClass(
            LivingEntity.class, area, mob -> mob != owner && mob.isAlive() && !mob.isSpectator())) {
      if (target.position().distanceToSqr(toPos) > BLINK_ARRIVAL_RADIUS * BLINK_ARRIVAL_RADIUS) {
        continue;
      }
      if (target.hurtServer(level, source, slashDamage)) {
        final double dx = target.getX() - toPos.x;
        final double dz = target.getZ() - toPos.z;
        final double horiz = Math.hypot(dx, dz);
        if (horiz > 1e-4) {
          target.knockback(0.50F, -dx / horiz, -dz / horiz, source, slashDamage);
        }
        target.addEffect(new MobEffectInstance(MobEffects.POISON, BLINK_POISON_TICKS, 1));
      }
    }

    // Compact local arrival radial ring right around the player & chakram.
    final int arrivalRingPoints = 10;
    for (int i = 0; i < arrivalRingPoints; i++) {
      final double a = (Math.PI * 2.0 * i) / arrivalRingPoints;
      final double dx = Math.cos(a);
      final double dz = Math.sin(a);
      level.sendParticles(
          ParticleTypes.END_ROD,
          toPos.x,
          toPos.y + 0.95,
          toPos.z,
          0,
          dx * 0.22,
          0.03,
          dz * 0.22,
          1.0);
      level.sendParticles(
          ParticleTypes.HAPPY_VILLAGER,
          toPos.x + dx * 0.45,
          toPos.y + 0.95,
          toPos.z + dz * 0.45,
          1,
          0.08,
          0.16,
          0.08,
          0.04);
    }
    level.playSound(
        null,
        toPos.x,
        toPos.y,
        toPos.z,
        SoundEvents.ENDERMAN_TELEPORT,
        SoundSource.PLAYERS,
        1.0F,
        1.2F);
    level.playSound(
        null,
        toPos.x,
        toPos.y,
        toPos.z,
        SoundEvents.AMETHYST_BLOCK_RESONATE,
        SoundSource.PLAYERS,
        1.0F,
        1.35F);
  }

  /**
   * Beat 1 (Anticipation): Plays a subtle rising charge/suction cue while the visual compression
   * ring pulls inward, priming the player for the synchronized climax detonation 150ms later.
   */
  public static void playAnticipationCue(
      final ServerLevel level, final Vec3 center, final boolean isAetherSolar) {
    if (isAetherSolar) {
      level.playSound(
          null,
          center.x,
          center.y,
          center.z,
          SoundEvents.AMETHYST_BLOCK_CHIME,
          SoundSource.PLAYERS,
          0.75F,
          0.85F);
    } else {
      level.playSound(
          null,
          center.x,
          center.y,
          center.z,
          SoundEvents.CONDUIT_ATTACK_TARGET,
          SoundSource.PLAYERS,
          0.75F,
          0.85F);
    }
  }

  /**
   * Beat 3 (Harmonic Tail): Delicate crystalline decay chime as the rings cool and dissipate,
   * giving spatial resonance without muddying follow-up actions.
   */
  public static void playHarmonicTail(
      final ServerLevel level, final Vec3 center, final boolean isAetherSolar) {
    level.playSound(
        null,
        center.x,
        center.y,
        center.z,
        isAetherSolar ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.AMETHYST_BLOCK_CHIME,
        SoundSource.PLAYERS,
        isAetherSolar ? 0.65F : 0.55F,
        isAetherSolar ? 1.65F : 1.45F);
  }

  /**
   * Beat 2 (Climax): Pulls nearby mobs inward toward {@code disc} in a swirling aqua maelstrom,
   * lifts and slows them, extinguishes fire, and fires the synchronized impact transient.
   */
  public static void applyTidalVortex(
      final ServerLevel level,
      final BoomerangEntity disc,
      final LivingEntity owner,
      final BoomerangStats stats,
      final Map<UUID, Integer> lastHitTickByMob) {
    final Vec3 center = disc.position();
    final AABB area =
        AABB.ofSize(center, VORTEX_RADIUS * 2.0, VORTEX_RADIUS * 2.0, VORTEX_RADIUS * 2.0);
    final int damagePercent = level.getGameRules().get(ModGameRules.DAMAGE_MULTIPLIER_PERCENT);
    final float popDamage = stats.damage() * VORTEX_DAMAGE_MULTIPLIER * (damagePercent / 100.0F);
    final DamageSource source = ownerDamageSource(level, owner);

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
          target.setDeltaMovement(pull.x, Math.max(0.24, pull.y + 0.18), pull.z);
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
        48,
        2.6,
        0.6,
        2.6,
        0.22);
    level.sendParticles(
        ParticleTypes.GLOW, center.x, center.y + BLADE_Y_OFFSET, center.z, 28, 2.2, 0.5, 2.2, 0.16);
    level.sendParticles(
        ParticleTypes.NAUTILUS,
        center.x,
        center.y + BLADE_Y_OFFSET,
        center.z,
        20,
        2.0,
        0.5,
        2.0,
        0.2);
    level.playSound(
        null,
        center.x,
        center.y,
        center.z,
        SoundEvents.TRIDENT_RIPTIDE_3.value(),
        SoundSource.PLAYERS,
        1.0F,
        1.15F);
    level.playSound(
        null,
        center.x,
        center.y,
        center.z,
        SoundEvents.CONDUIT_ACTIVATE,
        SoundSource.PLAYERS,
        0.85F,
        1.35F);
  }

  /**
   * Unleashes a colossal 15-block diameter Solar Burst shockwave around {@code disc} through
   * standard vanilla {@code hurtServer} checks so PvP and claim plugins are respected.
   */
  public static void applySolarBurst(
      final ServerLevel level,
      final BoomerangEntity disc,
      final LivingEntity owner,
      final BoomerangStats stats,
      final Map<UUID, Integer> lastHitTickByMob) {
    final Vec3 center = disc.position();
    final AABB area = AABB.ofSize(center, AOE_RADIUS * 2.0, AOE_RADIUS * 2.0, AOE_RADIUS * 2.0);
    final int damagePercent = level.getGameRules().get(ModGameRules.DAMAGE_MULTIPLIER_PERCENT);
    final float burstDamage = stats.damage() * AOE_DAMAGE_MULTIPLIER * (damagePercent / 100.0F);
    final DamageSource source = ownerDamageSource(level, owner);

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
        52,
        2.8,
        0.65,
        2.8,
        0.32);
    level.sendParticles(
        ParticleTypes.GLOW, center.x, center.y + BLADE_Y_OFFSET, center.z, 28, 2.2, 0.5, 2.2, 0.22);
    level.playSound(
        null,
        center.x,
        center.y,
        center.z,
        SoundEvents.BEACON_ACTIVATE,
        SoundSource.PLAYERS,
        1.1F,
        1.35F);
    level.playSound(
        null,
        center.x,
        center.y,
        center.z,
        SoundEvents.TRIDENT_THUNDER.value(),
        SoundSource.PLAYERS,
        0.75F,
        1.45F);
    level.playSound(
        null,
        center.x,
        center.y,
        center.z,
        ModSounds.BOOMERANG_BOUNCE,
        SoundSource.PLAYERS,
        0.95F,
        1.5F);
  }

  private static DamageSource ownerDamageSource(final ServerLevel level, final LivingEntity owner) {
    return owner instanceof Player player
        ? level.damageSources().playerAttack(player)
        : level.damageSources().mobAttack(owner);
  }
}
