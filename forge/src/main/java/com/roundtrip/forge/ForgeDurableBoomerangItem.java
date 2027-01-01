package com.roundtrip.forge;

import com.roundtrip.boomerang.BoomerangStats;
import com.roundtrip.boomerang.DurableBoomerangItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolAction;

/** Durable boomerang that also declines Forge's sword sweep and sword digging. */
public final class ForgeDurableBoomerangItem extends DurableBoomerangItem {
  public ForgeDurableBoomerangItem(final BoomerangStats stats, final Properties properties) {
    super(stats, properties);
  }

  @Override
  public boolean canPerformAction(final ItemStack stack, final ToolAction action) {
    return false;
  }
}
