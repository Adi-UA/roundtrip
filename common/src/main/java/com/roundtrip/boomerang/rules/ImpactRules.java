package com.roundtrip.boomerang.rules;

import com.roundtrip.boomerang.BoomerangStats;
import com.roundtrip.registry.ModGameRules;
import com.roundtrip.registry.ModSounds;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Combat rules when a thrown boomerang strikes a living mob: gamerule/enchantment damage scaling,
 * knockback, elemental status effects (frost, fire, poison), and per-mob hit cooldowns.
 */
public final class ImpactRules {
  /** Minimum ticks before the same boomerang can damage the same mob again. */
  public static final int MOB_HIT_COOLDOWN_TICKS = 8;

  private static final int FROST_SLOWNESS_TICKS = 60;
  private static final int FROST_FREEZE_TICKS = 80;
  private static final float FIRE_SECONDS_BASE = 4.0F;
  private static final float FIRE_ASPECT_SECONDS_PER_LEVEL = 4.0F;
  private static final int POISON_TICKS = 80;
  private static final float KNOCKBACK_BONUS_PER_LEVEL = 0.5F;
  private static final float SMITE_BONUS_PER_LEVEL = 2.5F;
  private static final float BANE_BONUS_PER_LEVEL = 2.5F;
  private static final int BANE_SLOWNESS_MIN_TICKS = 30;
  private static final int BANE_SLOWNESS_EXTRA_TICKS_PER_LEVEL = 10;
  private static final int BANE_SLOWNESS_AMPLIFIER = 3;

  private ImpactRules() {}

  /** Computes effective hit damage given base stats, damage multiplier %, and Sharpness level. */
  public static float effectiveDamage(
      final float baseDamage, final int damageMultiplierPercent, final int sharpnessLevel) {
    return effectiveDamage(baseDamage, damageMultiplierPercent, sharpnessLevel, 0, 0);
  }

  /**
   * Computes effective hit damage including Sharpness and target-specific Smite / Bane of
   * Arthropods bonuses scaled by the world damage multiplier gamerule.
   */
  public static float effectiveDamage(
      final float baseDamage,
      final int damageMultiplierPercent,
      final int sharpnessLevel,
      final int smiteLevel,
      final int baneOfArthropodsLevel) {
    if (!Float.isFinite(baseDamage) || baseDamage <= 0.0F) {
      throw new IllegalArgumentException("baseDamage must be positive, got " + baseDamage);
    }
    if (damageMultiplierPercent <= 0) {
      throw new IllegalArgumentException(
          "damageMultiplierPercent must be positive, got " + damageMultiplierPercent);
    }
    if (sharpnessLevel < 0 || smiteLevel < 0 || baneOfArthropodsLevel < 0) {
      throw new IllegalArgumentException("enchantment levels must be non-negative");
    }
    final float sharpnessBonus = sharpnessLevel > 0 ? 0.5F * sharpnessLevel + 0.5F : 0.0F;
    final float smiteBonus = smiteLevel * SMITE_BONUS_PER_LEVEL;
    final float baneBonus = baneOfArthropodsLevel * BANE_BONUS_PER_LEVEL;
    return (baseDamage + sharpnessBonus + smiteBonus + baneBonus)
        * (damageMultiplierPercent / 100.0F);
  }

  /** Returns true when {@code targetId} is outside its per-mob hit cooldown at {@code tick}. */
  public static boolean canHitMob(
      final Map<UUID, Integer> lastHitTickByMob, final UUID targetId, final int currentTick) {
    Objects.requireNonNull(lastHitTickByMob, "lastHitTickByMob must not be null");
    Objects.requireNonNull(targetId, "targetId must not be null");
    final Integer lastHitTick = lastHitTickByMob.get(targetId);
    return lastHitTick == null || currentTick - lastHitTick >= MOB_HIT_COOLDOWN_TICKS;
  }

  /** Applies damage, knockback, and elemental hit effects to a living target in the world. */
  public static boolean applyHit(
      final ServerLevel level,
      final Entity projectile,
      @Nullable final Entity owner,
      final LivingEntity target,
      final ItemStack weaponStack,
      final BoomerangStats stats,
      final Vec3 projectileVelocity) {
    final int damagePercent = level.getGameRules().get(ModGameRules.DAMAGE_MULTIPLIER_PERCENT);
    final int sharpness = enchantmentLevel(level, weaponStack, Enchantments.SHARPNESS);
    final int smite =
        target.typeHolder().is(EntityTypeTags.SENSITIVE_TO_SMITE)
            ? enchantmentLevel(level, weaponStack, Enchantments.SMITE)
            : 0;
    final int bane =
        target.typeHolder().is(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)
            ? enchantmentLevel(level, weaponStack, Enchantments.BANE_OF_ARTHROPODS)
            : 0;
    final int knockbackLevel = enchantmentLevel(level, weaponStack, Enchantments.KNOCKBACK);
    final int fireAspect = enchantmentLevel(level, weaponStack, Enchantments.FIRE_ASPECT);

    final float damage = effectiveDamage(stats.damage(), damagePercent, sharpness, smite, bane);
    final DamageSource source =
        owner instanceof Player player
            ? level.damageSources().playerAttack(player)
            : level.damageSources().thrown(projectile, owner);

    final boolean hurt = target.hurtServer(level, source, damage);
    if (!hurt) {
      return false;
    }

    applyKnockback(
        target,
        projectileVelocity,
        stats.knockback() + knockbackLevel * KNOCKBACK_BONUS_PER_LEVEL,
        source,
        damage);
    applyHitEffect(level, target, stats.hitEffect(), fireAspect, bane);
    spawnHitBurst(level, target, stats.hitEffect());
    level.playSound(
        null,
        target.getX(),
        target.getY(),
        target.getZ(),
        ModSounds.BOOMERANG_HIT,
        SoundSource.PLAYERS,
        0.75F,
        0.95F + level.getRandom().nextFloat() * 0.2F);
    return true;
  }

  public static int enchantmentLevel(
      final ServerLevel level, final ItemStack stack, final ResourceKey<Enchantment> key) {
    if (stack.isEmpty()) {
      return 0;
    }
    return level
        .registryAccess()
        .lookupOrThrow(Registries.ENCHANTMENT)
        .get(key)
        .map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, stack))
        .orElse(0);
  }

  private static void applyKnockback(
      final LivingEntity target,
      final Vec3 velocity,
      final float strength,
      final DamageSource source,
      final float damage) {
    if (strength <= 0.0F) {
      return;
    }
    final double horizontalLen = Math.hypot(velocity.x, velocity.z);
    if (horizontalLen < 1e-6) {
      return;
    }
    target.knockback(
        strength, -velocity.x / horizontalLen, -velocity.z / horizontalLen, source, damage);
  }

  private static void applyHitEffect(
      final ServerLevel level,
      final LivingEntity target,
      final BoomerangStats.HitEffect effect,
      final int fireAspectLevel,
      final int baneOfArthropodsLevel) {
    switch (effect) {
      case FROST -> {
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, FROST_SLOWNESS_TICKS, 1));
        target.setTicksFrozen(Math.max(target.getTicksFrozen(), FROST_FREEZE_TICKS));
      }
      case FIRE ->
          target.igniteForSeconds(
              FIRE_SECONDS_BASE + fireAspectLevel * FIRE_ASPECT_SECONDS_PER_LEVEL);
      case POISON -> target.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS, 0));
      case NONE -> {}
    }
    if (effect != BoomerangStats.HitEffect.FIRE && fireAspectLevel > 0) {
      target.igniteForSeconds(fireAspectLevel * FIRE_ASPECT_SECONDS_PER_LEVEL);
    }
    if (baneOfArthropodsLevel > 0) {
      final int extraTicks =
          baneOfArthropodsLevel > 1
              ? level
                  .getRandom()
                  .nextInt((baneOfArthropodsLevel - 1) * BANE_SLOWNESS_EXTRA_TICKS_PER_LEVEL + 1)
              : 0;
      target.addEffect(
          new MobEffectInstance(
              MobEffects.SLOWNESS, BANE_SLOWNESS_MIN_TICKS + extraTicks, BANE_SLOWNESS_AMPLIFIER));
    }
  }

  private static void spawnHitBurst(
      final ServerLevel level, final LivingEntity target, final BoomerangStats.HitEffect effect) {
    final var particle =
        switch (effect) {
          case FROST -> net.minecraft.core.particles.ParticleTypes.SNOWFLAKE;
          case FIRE -> net.minecraft.core.particles.ParticleTypes.FLAME;
          case POISON -> net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER;
          case NONE -> net.minecraft.core.particles.ParticleTypes.CRIT;
        };
    level.sendParticles(
        particle,
        target.getX(),
        target.getY() + target.getBbHeight() * 0.5,
        target.getZ(),
        10,
        0.25,
        0.25,
        0.25,
        0.15);
  }
}
