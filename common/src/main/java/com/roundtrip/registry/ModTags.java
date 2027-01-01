package com.roundtrip.registry;

import com.roundtrip.Roundtrip;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** Shared item tags. */
public final class ModTags {
  /** All Roundtrip boomerangs and discs (durable and stackable). */
  public static final TagKey<Item> BOOMERANGS =
      TagKey.create(Registries.ITEM, Roundtrip.id("boomerangs"));

  /** Durable single boomerangs that accept vanilla melee and Roundtrip enchantments. */
  public static final TagKey<Item> ENCHANTABLE_BOOMERANGS =
      TagKey.create(Registries.ITEM, Roundtrip.id("enchantable/boomerang"));

  private ModTags() {}
}
