package com.roundtrip.registry;

import com.google.common.collect.ImmutableSet;
import com.roundtrip.Roundtrip;
import com.roundtrip.boomerang.BoomerangEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;

/** Registers thrown boomerang entities. */
public final class ModEntities {
  private static final boolean SAVED = true;
  private static final boolean SUMMONABLE = true;
  private static final boolean FIRE_IMMUNE = false;
  private static final boolean SPAWNS_FAR_FROM_PLAYER = true;
  private static final int TRACKING_RANGE_CHUNKS = 8;
  private static final int UPDATE_INTERVAL_TICKS = 1;

  /** Built without {@link EntityType.Builder}, which logs a data fixer error for modded types. */
  public static final EntityType<BoomerangEntity> BOOMERANG =
      Registry.register(
          BuiltInRegistries.ENTITY_TYPE,
          Roundtrip.id("boomerang"),
          new EntityType<>(
              BoomerangEntity::new,
              MobCategory.MISC,
              SAVED,
              SUMMONABLE,
              FIRE_IMMUNE,
              SPAWNS_FAR_FROM_PLAYER,
              ImmutableSet.of(),
              EntityDimensions.scalable(0.6F, 0.25F),
              TRACKING_RANGE_CHUNKS,
              UPDATE_INTERVAL_TICKS,
              FeatureFlags.DEFAULT_FLAGS));

  private ModEntities() {}

  public static void register() {}
}
