package com.roundtrip.boomerang;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Thin Minecraft entity representing a boomerang or spinning disc in flight. Delegates trajectory
 * math to {@code FlightRules}, mob hits to {@code ImpactRules}, and inventory return to {@code
 * CatchRules}.
 */
public class BoomerangEntity extends Entity {
  public BoomerangEntity(final EntityType<? extends BoomerangEntity> type, final Level level) {
    super(type, level);
  }

  public ItemStack renderedItem() {
    throw new UnsupportedOperationException("TODO: implement BoomerangEntity.renderedItem");
  }

  @Override
  protected void defineSynchedData(final SynchedEntityData.Builder builder) {
    // Synced item stack wired in implementation commit.
  }

  @Override
  public boolean hurtServer(
      final ServerLevel level, final DamageSource source, final float amount) {
    return false;
  }

  @Override
  protected void readAdditionalSaveData(final ValueInput input) {
    // Save/load wired in implementation commit.
  }

  @Override
  protected void addAdditionalSaveData(final ValueOutput output) {
    // Save/load wired in implementation commit.
  }
}
