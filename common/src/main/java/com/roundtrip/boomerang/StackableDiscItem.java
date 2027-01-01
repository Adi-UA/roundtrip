package com.roundtrip.boomerang;

import com.roundtrip.boomerang.rules.ThrowRules;
import java.util.Objects;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Stackable spinning disc that never wears down and takes no enchantments. */
public final class StackableDiscItem extends Item implements BoomerangItem {
  private final BoomerangStats stats;

  public StackableDiscItem(final BoomerangStats stats, final Properties properties) {
    super(properties);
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
}
