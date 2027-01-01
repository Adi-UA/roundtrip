package com.roundtrip.registry;

import com.roundtrip.Roundtrip;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;

/** Shared item tags and custom data-driven enchantment keys. */
public final class ModTags {
  /** All Roundtrip boomerangs and discs (durable and stackable). */
  public static final TagKey<Item> BOOMERANGS =
      TagKey.create(Registries.ITEM, Roundtrip.id("boomerangs"));

  /** Durable single boomerangs that accept vanilla melee and Roundtrip enchantments. */
  public static final TagKey<Item> ENCHANTABLE_BOOMERANGS =
      TagKey.create(Registries.ITEM, Roundtrip.id("enchantable/boomerang"));

  /** Increases boomerang throw range and flight speed. */
  public static final ResourceKey<Enchantment> WINDTHROW =
      ResourceKey.create(Registries.ENCHANTMENT, Roundtrip.id("windthrow"));

  /** Grants extra wall bounces to durable boomerangs. */
  public static final ResourceKey<Enchantment> RICOCHET =
      ResourceKey.create(Registries.ENCHANTMENT, Roundtrip.id("ricochet"));

  private ModTags() {}
}
