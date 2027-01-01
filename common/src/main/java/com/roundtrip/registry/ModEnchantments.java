package com.roundtrip.registry;

import com.roundtrip.Roundtrip;
import com.roundtrip.boomerang.BoomerangEnchantment;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;

/** Registers the two boomerang enchantments. */
public final class ModEnchantments {
  /** Increases boomerang throw range and flight speed. */
  public static final Enchantment WINDTHROW =
      register("windthrow", new BoomerangEnchantment(Rarity.UNCOMMON, 3, 5, 10, 20));

  /** Grants extra wall bounces to durable boomerangs. */
  public static final Enchantment RICOCHET =
      register("ricochet", new BoomerangEnchantment(Rarity.RARE, 2, 12, 15, 18));

  private ModEnchantments() {}

  public static void register() {}

  private static Enchantment register(final String path, final Enchantment enchantment) {
    return Registry.register(BuiltInRegistries.ENCHANTMENT, Roundtrip.id(path), enchantment);
  }
}
