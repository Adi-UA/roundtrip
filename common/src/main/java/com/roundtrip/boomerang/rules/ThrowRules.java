package com.roundtrip.boomerang.rules;

import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.boomerang.BoomerangStats;
import com.roundtrip.registry.ModEntities;
import com.roundtrip.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Right-click throw rules shared by durable boomerangs and stackable discs: wear, launch, throw
 * sound, and cooldown, while remembering the source slot for the return.
 */
public final class ThrowRules {
  private static final int SINGLE_THROW_COOLDOWN_TICKS = 8;
  private static final int STACKABLE_THROW_COOLDOWN_TICKS = 5;
  private static final double VOLLEY_SCAN_RADIUS = 64.0;

  private ThrowRules() {}

  /** Throws one {@code item} from the player's {@code hand}. */
  public static InteractionResultHolder<ItemStack> throwHeld(
      final Item item,
      final BoomerangStats stats,
      final Level level,
      final Player player,
      final InteractionHand hand) {
    final ItemStack held = player.getItemInHand(hand);
    if (held.isEmpty()) {
      return InteractionResultHolder.pass(held);
    }

    if (level instanceof ServerLevel serverLevel) {
      final int sourceSlot =
          hand == InteractionHand.OFF_HAND
              ? CatchRules.OFFHAND_SLOT
              : player.getInventory().selected;
      final boolean shouldReturnItem = !player.getAbilities().instabuild;

      final ItemStack thrownCopy = held.copyWithCount(1);
      if (stats.isDurable() && shouldReturnItem) {
        final EquipmentSlot slot =
            hand == InteractionHand.OFF_HAND ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
        thrownCopy.hurtAndBreak(1, player, thrower -> thrower.broadcastBreakEvent(slot));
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
          return InteractionResultHolder.fail(held);
        }
        if (shouldReturnItem) {
          held.shrink(1);
        }
        final int activeVolleyIndex =
            stats.isStackable() ? countAirborneMatchingDiscs(item, serverLevel, player) : 0;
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
    player.getCooldowns().addCooldown(item, cooldownTicks);
    player.awardStat(Stats.ITEM_USED.get(item));
    return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
  }

  private static int countAirborneMatchingDiscs(
      final Item item, final ServerLevel level, final Player thrower) {
    final AABB box =
        AABB.ofSize(thrower.position(), VOLLEY_SCAN_RADIUS, VOLLEY_SCAN_RADIUS, VOLLEY_SCAN_RADIUS);
    int count = 0;
    for (final BoomerangEntity active : level.getEntities(ModEntities.BOOMERANG, box, e -> true)) {
      if (active.isOwnedBy(thrower.getUUID()) && active.renderedItem().is(item)) {
        count++;
      }
    }
    // Subtract 1 because the newly added disc is already counted in the world list.
    return Math.max(0, count - 1);
  }
}
