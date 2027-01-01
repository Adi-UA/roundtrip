package com.roundtrip.registry;

import com.roundtrip.Roundtrip;
import com.roundtrip.boomerang.BoomerangEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Registers thrown boomerang entities. */
public final class ModEntities {
  private static final ResourceKey<EntityType<?>> BOOMERANG_KEY =
      ResourceKey.create(Registries.ENTITY_TYPE, Roundtrip.id("boomerang"));

  public static final EntityType<BoomerangEntity> BOOMERANG =
      Registry.register(
          BuiltInRegistries.ENTITY_TYPE,
          BOOMERANG_KEY,
          EntityType.Builder.<BoomerangEntity>of(BoomerangEntity::new, MobCategory.MISC)
              .sized(0.6F, 0.25F)
              .noLootTable()
              .clientTrackingRange(8)
              .updateInterval(1)
              .build(BOOMERANG_KEY));

  private ModEntities() {}

  public static void register() {}
}
