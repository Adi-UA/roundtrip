package com.roundtrip.boomerang.rules;

import com.roundtrip.boomerang.BoomerangStats;
import com.roundtrip.registry.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Inventory return and safety recovery rules so thrown boomerangs snap back into their source
 * hotbar/offhand slot, merge stackable discs cleanly, and never vanish on death or logout.
 */
public final class CatchRules {
  /** Special slot index indicating the weapon was thrown from the player's offhand. */
  public static final int OFFHAND_SLOT = -1;

  /** Sentinel indicating no preferred slot was recorded. */
  public static final int NO_PREFERRED_SLOT = -2;

  private static final float VOLLEY_THROW_BASE_PITCH = 0.92F;
  private static final float VOLLEY_THROW_PITCH_STEP = 0.09F;
  private static final float VOLLEY_CATCH_BASE_PITCH = 1.00F;
  private static final float VOLLEY_CATCH_PITCH_STEP = 0.07F;

  private CatchRules() {}

  /**
   * Pure check for whether an incoming stack can merge into an existing stack in a slot (same item
   * type and room remaining under {@code maxStackSize}).
   */
  public static boolean canMergeInto(
      final int existingCount, final int incomingCount, final int maxStackSize) {
    if (existingCount < 0 || incomingCount <= 0 || maxStackSize < 1) {
      return false;
    }
    return existingCount + incomingCount <= maxStackSize;
  }

  /**
   * Restores {@code thrownStack} into the player's preferred slot if empty or stack-compatible,
   * otherwise any open inventory slot, or drops it at the player's feet if full.
   */
  public static void returnToPlayer(
      final Player player, final ItemStack thrownStack, final int preferredSlot) {
    if (thrownStack.isEmpty()) {
      return;
    }
    final ItemStack toReturn = thrownStack.copy();
    final boolean stored =
        tryPlaceInPreferredSlot(player, toReturn, preferredSlot)
            || player.getInventory().add(toReturn);

    if (!stored) {
      dropAt(player.level(), player.position(), toReturn);
      return;
    }

    final float catchPitch = catchPitchFor(player, thrownStack, preferredSlot);
    player
        .level()
        .playSound(
            null,
            player.getX(),
            player.getY(),
            player.getZ(),
            ModSounds.BOOMERANG_CATCH,
            SoundSource.PLAYERS,
            0.65F,
            catchPitch);
  }

  /**
   * Computes throw sound pitch; stackable discs step up in a crisp musical chord based on how many
   * discs are already airborne in the current volley (works identically in Survival and Creative).
   */
  public static float throwPitchFor(
      final BoomerangStats stats, final int activeVolleyIndex, final float randomUnit) {
    if (!stats.isStackable()) {
      return 0.95F + randomUnit * 0.2F;
    }
    final int step = Mth.clamp(activeVolleyIndex, 0, stats.maxStackSize() - 1);
    return VOLLEY_THROW_BASE_PITCH + step * VOLLEY_THROW_PITCH_STEP;
  }

  /**
   * Computes catch chime pitch; stackable discs step upward as each disc merges back into the
   * volley stack.
   */
  public static float catchPitchFor(
      final int returnedStackCount, final int maxStackSize, final float randomUnit) {
    if (maxStackSize <= 1) {
      return 1.05F + randomUnit * 0.15F;
    }
    final int step = Mth.clamp(returnedStackCount - 1, 0, maxStackSize - 1);
    return VOLLEY_CATCH_BASE_PITCH + step * VOLLEY_CATCH_PITCH_STEP;
  }

  private static float catchPitchFor(
      final Player player, final ItemStack thrownStack, final int preferredSlot) {
    final int maxStack = thrownStack.getMaxStackSize();
    int currentCount = 1;
    if (maxStack > 1) {
      currentCount = matchingStackCountInSlot(player, thrownStack, preferredSlot);
      if (currentCount == 0) {
        final Inventory inventory = player.getInventory();
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
          final ItemStack candidate = inventory.getItem(i);
          if (ItemStack.isSameItemSameTags(candidate, thrownStack)) {
            currentCount = Math.max(currentCount, candidate.getCount());
          }
        }
      }
    }
    return catchPitchFor(Math.max(1, currentCount), maxStack, player.getRandom().nextFloat());
  }

  private static int matchingStackCountInSlot(
      final Player player, final ItemStack thrownStack, final int preferredSlot) {
    if (preferredSlot == OFFHAND_SLOT) {
      final ItemStack offhand = player.getItemInHand(InteractionHand.OFF_HAND);
      return ItemStack.isSameItemSameTags(offhand, thrownStack) ? offhand.getCount() : 0;
    }
    if (preferredSlot >= 0 && preferredSlot < Inventory.INVENTORY_SIZE) {
      final ItemStack slotStack = player.getInventory().getItem(preferredSlot);
      return ItemStack.isSameItemSameTags(slotStack, thrownStack) ? slotStack.getCount() : 0;
    }
    return 0;
  }

  /** Drops {@code thrownStack} cleanly as an item entity at {@code position}. */
  public static void dropAt(final Level level, final Vec3 position, final ItemStack thrownStack) {
    if (thrownStack.isEmpty()) {
      return;
    }
    final ItemEntity drop =
        new ItemEntity(level, position.x, position.y, position.z, thrownStack.copy());
    drop.setNoPickUpDelay();
    level.addFreshEntity(drop);
  }

  private static boolean tryPlaceInPreferredSlot(
      final Player player, final ItemStack toReturn, final int preferredSlot) {
    if (preferredSlot == OFFHAND_SLOT) {
      final ItemStack offhand = player.getItemInHand(InteractionHand.OFF_HAND);
      if (offhand.isEmpty()) {
        player.setItemInHand(InteractionHand.OFF_HAND, toReturn);
        return true;
      }
      return tryMerge(offhand, toReturn);
    }

    final Inventory inventory = player.getInventory();
    if (preferredSlot < 0 || preferredSlot >= Inventory.INVENTORY_SIZE) {
      return false;
    }
    final ItemStack existing = inventory.getItem(preferredSlot);
    if (existing.isEmpty()) {
      inventory.setItem(preferredSlot, toReturn);
      return true;
    }
    return tryMerge(existing, toReturn);
  }

  private static boolean tryMerge(final ItemStack existing, final ItemStack incoming) {
    if (!ItemStack.isSameItemSameTags(existing, incoming)
        || !canMergeInto(existing.getCount(), incoming.getCount(), existing.getMaxStackSize())) {
      return false;
    }
    existing.grow(incoming.getCount());
    return true;
  }
}
