package com.roundtrip.boomerang;

import com.roundtrip.platform.PlatformHelper;
import com.roundtrip.registry.ModTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

/** Enchantment that only durable boomerangs accept, with costs that rise evenly per level. */
public final class BoomerangEnchantment extends Enchantment {
  private final int maxLevel;
  private final int firstLevelCost;
  private final int costPerLevel;
  private final int costRange;

  public BoomerangEnchantment(
      final Rarity rarity,
      final int maxLevel,
      final int firstLevelCost,
      final int costPerLevel,
      final int costRange) {
    super(
        rarity,
        PlatformHelper.INSTANCE.boomerangEnchantmentCategory(),
        new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND});
    this.maxLevel = maxLevel;
    this.firstLevelCost = firstLevelCost;
    this.costPerLevel = costPerLevel;
    this.costRange = costRange;
  }

  @Override
  public int getMaxLevel() {
    return maxLevel;
  }

  @Override
  public int getMinCost(final int level) {
    return firstLevelCost + (level - 1) * costPerLevel;
  }

  @Override
  public int getMaxCost(final int level) {
    return getMinCost(level) + costRange;
  }

  @Override
  public boolean canEnchant(final ItemStack stack) {
    return stack.is(ModTags.ENCHANTABLE_BOOMERANGS);
  }

  /**
   * The enchanting table checks only the category. Where the loader has no boomerang category, this
   * keeps the enchantment off the table so ordinary swords never roll it.
   */
  @Override
  public boolean isTreasureOnly() {
    return category == EnchantmentCategory.WEAPON;
  }
}
