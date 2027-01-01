package com.roundtrip.boomerang;

import com.roundtrip.boomerang.rules.CatchRules;
import com.roundtrip.registry.ModEntities;
import com.roundtrip.registry.ModItems;
import com.roundtrip.registry.ModSounds;
import java.util.Objects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Held boomerang or spinning disc item. Reads its {@link BoomerangStats} card to launch a {@link
 * BoomerangEntity} on right-click while remembering the source slot for return.
 */
public class BoomerangItem extends Item {
  private static final int SINGLE_THROW_COOLDOWN_TICKS = 8;
  private static final int STACKABLE_THROW_COOLDOWN_TICKS = 5;
  private static final int HELD_MOTE_INTERVAL_TICKS = 8;
  private static final double HELD_MOTE_ORBIT_RADIUS = 1.05;
  private static final double HELD_MOTE_HEIGHT_RATIO = 0.48;
  private static final float MIN_MOTE_EYE_HEIGHT = 1.0F;
  private static final double HELD_MOTE_ANGULAR_SPEED = 0.14;
  private static final double VOLLEY_SCAN_RADIUS = 64.0;

  private final BoomerangStats stats;

  public BoomerangItem(final BoomerangStats stats, final Properties properties) {
    super(properties);
    this.stats = Objects.requireNonNull(stats, "stats must not be null");
  }

  public BoomerangStats stats() {
    return stats;
  }

  @Override
  public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
    final ItemStack held = player.getItemInHand(hand);
    if (held.isEmpty()) {
      return InteractionResult.PASS;
    }

    final ItemStack cooldownTarget = held.copyWithCount(1);
    if (level instanceof ServerLevel serverLevel) {
      final int sourceSlot =
          hand == InteractionHand.OFF_HAND
              ? CatchRules.OFFHAND_SLOT
              : player.getInventory().getSelectedSlot();
      final boolean shouldReturnItem = !player.hasInfiniteMaterials();

      final ItemStack thrownCopy = held.copyWithCount(1);
      if (stats.isDurable() && shouldReturnItem) {
        final ServerPlayer serverPlayer = player instanceof ServerPlayer sp ? sp : null;
        final EquipmentSlot slot =
            hand == InteractionHand.OFF_HAND ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
        thrownCopy.hurtAndBreak(
            1, serverLevel, serverPlayer, broken -> player.onEquippedItemBroken(broken, slot));
      }

      if (thrownCopy.isEmpty()) {
        if (shouldReturnItem) {
          held.shrink(1);
        }
      } else {
        final BoomerangEntity entity =
            BoomerangEntity.launch(
                serverLevel, player, thrownCopy, stats, sourceSlot, shouldReturnItem);
        // Only consume the held weapon if the server actually accepted the spawned entity.
        if (!serverLevel.addFreshEntity(entity)) {
          return InteractionResult.FAIL;
        }
        if (shouldReturnItem) {
          held.shrink(1);
        }
        final int activeVolleyIndex =
            stats.isStackable() ? countAirborneMatchingDiscs(serverLevel, player) : 0;
        final float throwPitch =
            CatchRules.throwPitchFor(stats, activeVolleyIndex, serverLevel.getRandom().nextFloat());
        serverLevel.playSound(
            null,
            player.getX(),
            player.getY(),
            player.getZ(),
            ModSounds.BOOMERANG_THROW,
            SoundSource.PLAYERS,
            0.7F,
            throwPitch);
      }
    }

    final int cooldownTicks =
        stats.isStackable() ? STACKABLE_THROW_COOLDOWN_TICKS : SINGLE_THROW_COOLDOWN_TICKS;
    player.getCooldowns().addCooldown(cooldownTarget, cooldownTicks);
    player.awardStat(Stats.ITEM_USED.get(this));
    return InteractionResult.SUCCESS;
  }

  @Override
  public void inventoryTick(
      final ItemStack stack,
      final ServerLevel level,
      final Entity holder,
      @Nullable final EquipmentSlot slot) {
    if (this != ModItems.LIGHT_DISC
        || (slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND)
        || holder.isInvisible()
        || holder.isSpectator()
        || holder.getEyeHeight() < MIN_MOTE_EYE_HEIGHT) {
      return;
    }
    // Avoid spawning overlapping motes when dual-wielding Light Discs in both hands.
    if (slot == EquipmentSlot.OFFHAND
        && holder instanceof LivingEntity living
        && living.getMainHandItem().is(ModItems.LIGHT_DISC)) {
      return;
    }
    if (holder.tickCount % HELD_MOTE_INTERVAL_TICKS != 0) {
      return;
    }
    // Orbiting light motes stay at waist height outside the wielder's first-person sightline.
    final double angle = holder.tickCount * HELD_MOTE_ANGULAR_SPEED;
    final double x = holder.getX() + Math.cos(angle) * HELD_MOTE_ORBIT_RADIUS;
    final double y = holder.getY() + holder.getBbHeight() * HELD_MOTE_HEIGHT_RATIO;
    final double z = holder.getZ() + Math.sin(angle) * HELD_MOTE_ORBIT_RADIUS;
    level.sendParticles(ParticleTypes.END_ROD, x, y, z, 1, 0.0, 0.02, 0.0, 0.0);
  }

  private int countAirborneMatchingDiscs(final ServerLevel level, final Player thrower) {
    final AABB box =
        AABB.ofSize(thrower.position(), VOLLEY_SCAN_RADIUS, VOLLEY_SCAN_RADIUS, VOLLEY_SCAN_RADIUS);
    int count = 0;
    for (final BoomerangEntity active : level.getEntities(ModEntities.BOOMERANG, box, e -> true)) {
      if (active.isOwnedBy(thrower.getUUID()) && active.renderedItem().is(this)) {
        count++;
      }
    }
    // Subtract 1 because the newly added disc is already counted in the world list.
    return Math.max(0, count - 1);
  }
}
