package com.roundtrip.boomerang.rules;

import com.roundtrip.boomerang.BoomerangStats;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Combat rules when a thrown boomerang strikes a living mob: gamerule/enchantment damage scaling,
 * knockback, elemental status effects (frost, fire, poison), and per-mob hit cooldowns.
 */
public final class ImpactRules {
  /** Minimum ticks before the same boomerang can damage the same mob again. */
  public static final int MOB_HIT_COOLDOWN_TICKS = 8;

  private ImpactRules() {}

  /** Computes effective hit damage given base stats, damage multiplier %, and Sharpness level. */
  public static float effectiveDamage(
      final float baseDamage, final int damageMultiplierPercent, final int sharpnessLevel) {
    throw new UnsupportedOperationException("TODO: implement ImpactRules.effectiveDamage");
  }

  /** Returns true when {@code targetId} is outside its per-mob hit cooldown at {@code tick}. */
  public static boolean canHitMob(
      final Map<UUID, Integer> lastHitTickByMob, final UUID targetId, final int currentTick) {
    throw new UnsupportedOperationException("TODO: implement ImpactRules.canHitMob");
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
    throw new UnsupportedOperationException("TODO: implement ImpactRules.applyHit");
  }
}
