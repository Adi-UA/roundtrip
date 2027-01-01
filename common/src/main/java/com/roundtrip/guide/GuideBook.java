package com.roundtrip.guide;

import net.minecraft.world.item.ItemStack;

/** Builds the lore-friendly Roundtrip Guide as a vanilla translatable written book. */
public final class GuideBook {
  public static final int PAGE_COUNT = 6;
  public static final String AUTHOR = "Roundtrip";

  private GuideBook() {}

  public static ItemStack create() {
    throw new UnsupportedOperationException("TODO: implement GuideBook.create");
  }
}
