package com.roundtrip.boomerang.rules;

import com.roundtrip.registry.ModSounds;
import net.minecraft.sounds.SoundSource;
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
            1.05F + player.getRandom().nextFloat() * 0.15F);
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
      if (ItemStack.isSameItemSameComponents(offhand, toReturn)
          && canMergeInto(offhand.getCount(), toReturn.getCount(), offhand.getMaxStackSize())) {
        offhand.grow(toReturn.getCount());
        return true;
      }
      return false;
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
    if (ItemStack.isSameItemSameComponents(existing, toReturn)
        && canMergeInto(existing.getCount(), toReturn.getCount(), existing.getMaxStackSize())) {
      existing.grow(toReturn.getCount());
      return true;
    }
    return false;
  }
}
