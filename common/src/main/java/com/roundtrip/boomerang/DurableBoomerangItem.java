package com.roundtrip.boomerang;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.roundtrip.boomerang.rules.ThrowRules;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Single boomerang that wears down and takes enchantments. Minecraft 1.20.1 offers weapon
 * enchantments only to {@link SwordItem}, so this extends it and turns off the sword's melee bonus,
 * tool speed, and extra wear.
 */
public class DurableBoomerangItem extends SwordItem implements BoomerangItem {
  private static final int ENCHANTABILITY = 14;

  private final BoomerangStats stats;

  public DurableBoomerangItem(final BoomerangStats stats, final Properties properties) {
    super(Tiers.WOOD, 0, 0.0F, properties);
    this.stats = Objects.requireNonNull(stats, "stats must not be null");
  }

  @Override
  public BoomerangStats stats() {
    return stats;
  }

  @Override
  public InteractionResultHolder<ItemStack> use(
      final Level level, final Player player, final InteractionHand hand) {
    return ThrowRules.throwHeld(this, stats, level, player, hand);
  }

  @Override
  public int getEnchantmentValue() {
    return ENCHANTABILITY;
  }

  @Override
  public boolean isValidRepairItem(final ItemStack damaged, final ItemStack material) {
    return false;
  }

  @Override
  public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(
      final EquipmentSlot slot) {
    return ImmutableMultimap.of();
  }

  @Override
  public boolean canAttackBlock(
      final BlockState state, final Level level, final BlockPos pos, final Player player) {
    return true;
  }

  @Override
  public float getDestroySpeed(final ItemStack stack, final BlockState state) {
    return 1.0F;
  }

  @Override
  public boolean isCorrectToolForDrops(final BlockState state) {
    return false;
  }

  @Override
  public boolean hurtEnemy(
      final ItemStack stack, final LivingEntity target, final LivingEntity attacker) {
    return false;
  }

  @Override
  public boolean mineBlock(
      final ItemStack stack,
      final Level level,
      final BlockState state,
      final BlockPos pos,
      final LivingEntity miner) {
    return false;
  }
}
