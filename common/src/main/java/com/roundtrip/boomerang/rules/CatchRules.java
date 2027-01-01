package com.roundtrip.boomerang.rules;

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
    throw new UnsupportedOperationException("TODO: implement CatchRules.canMergeInto");
  }

  /**
   * Restores {@code thrownStack} into the player's preferred slot if empty or stack-compatible,
   * otherwise any open inventory slot, or drops it at the player's feet if full.
   */
  public static void returnToPlayer(
      final Player player, final ItemStack thrownStack, final int preferredSlot) {
    throw new UnsupportedOperationException("TODO: implement CatchRules.returnToPlayer");
  }

  /** Drops {@code thrownStack} cleanly as an item entity at {@code position}. */
  public static void dropAt(final Level level, final Vec3 position, final ItemStack thrownStack) {
    throw new UnsupportedOperationException("TODO: implement CatchRules.dropAt");
  }
}
