package com.roundtrip.boomerang;

import java.util.Objects;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * Held boomerang or spinning disc item. Reads its {@link BoomerangStats} card to launch a {@link
 * BoomerangEntity} on right-click while remembering the source slot for return.
 */
public class BoomerangItem extends Item {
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
    throw new UnsupportedOperationException("TODO: implement BoomerangItem.use");
  }
}
