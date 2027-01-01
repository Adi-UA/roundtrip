package com.roundtrip.boomerang;

import com.roundtrip.boomerang.rules.CatchRules;
import com.roundtrip.registry.ModSounds;
import java.util.Objects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Held boomerang or spinning disc item. Reads its {@link BoomerangStats} card to launch a {@link
 * BoomerangEntity} on right-click while remembering the source slot for return.
 */
public class BoomerangItem extends Item {
  private static final int SINGLE_THROW_COOLDOWN_TICKS = 8;
  private static final int STACKABLE_THROW_COOLDOWN_TICKS = 5;

  private final BoomerangStats stats;

  public BoomerangItem(final BoomerangStats stats, final Properties properties) {
    super(properties);
    this.stats = Objects.requireNonNull(stats, "stats must not be null");
  }

  public BoomerangStats stats() {
    return stats;
  }

  @Override
  public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
    final ItemStack held = player.getItemInHand(hand);
    if (held.isEmpty()) {
      return InteractionResult.PASS;
    }

    if (level instanceof ServerLevel serverLevel) {
      final int sourceSlot =
          hand == InteractionHand.OFF_HAND
              ? CatchRules.OFFHAND_SLOT
              : player.getInventory().getSelectedSlot();
      final boolean shouldReturnItem = !player.hasInfiniteMaterials();

      final ItemStack thrownCopy = held.copyWithCount(1);
      if (stats.isDurable() && shouldReturnItem) {
        final ServerPlayer serverPlayer = player instanceof ServerPlayer sp ? sp : null;
        final EquipmentSlot slot =
            hand == InteractionHand.OFF_HAND ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
        thrownCopy.hurtAndBreak(
            1, serverLevel, serverPlayer, broken -> player.onEquippedItemBroken(broken, slot));
      }

      if (shouldReturnItem) {
        held.shrink(1);
      }

      if (!thrownCopy.isEmpty()) {
        final BoomerangEntity entity =
            BoomerangEntity.launch(
                serverLevel, player, thrownCopy, stats, sourceSlot, shouldReturnItem);
        serverLevel.addFreshEntity(entity);
        serverLevel.playSound(
            null,
            player.getX(),
            player.getY(),
            player.getZ(),
            ModSounds.BOOMERANG_THROW,
            SoundSource.PLAYERS,
            0.7F,
            0.95F + serverLevel.getRandom().nextFloat() * 0.2F);
      }
    }

    final int cooldownTicks =
        stats.isStackable() ? STACKABLE_THROW_COOLDOWN_TICKS : SINGLE_THROW_COOLDOWN_TICKS;
    player.getCooldowns().addCooldown(held, cooldownTicks);
    player.awardStat(Stats.ITEM_USED.get(this));
    return InteractionResult.SUCCESS;
  }
}
