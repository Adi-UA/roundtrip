package com.roundtrip;

import com.roundtrip.registry.ModEnchantments;
import com.roundtrip.registry.ModEntities;
import com.roundtrip.registry.ModItems;
import com.roundtrip.registry.ModRecipes;
import com.roundtrip.registry.ModSounds;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared entry point, identifier helper, and registry map for Roundtrip across all loaders. */
public final class Roundtrip {
  public static final String MOD_ID = "roundtrip";
  public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

  /**
   * Registry callbacks in vanilla order. Fabric invokes all of them at startup; Forge invokes each
   * one inside that registry's {@code RegisterEvent}.
   */
  public static final Map<ResourceKey<? extends Registry<?>>, Runnable> REGISTRATIONS =
      registrations();

  private Roundtrip() {}

  public static ResourceLocation id(final String path) {
    return new ResourceLocation(MOD_ID, path);
  }

  public static void init() {
    LOGGER.info("Roundtrip initializing");
  }

  private static Map<ResourceKey<? extends Registry<?>>, Runnable> registrations() {
    final Map<ResourceKey<? extends Registry<?>>, Runnable> map = new LinkedHashMap<>();
    map.put(Registries.SOUND_EVENT, ModSounds::register);
    map.put(Registries.ENTITY_TYPE, ModEntities::register);
    map.put(Registries.ENCHANTMENT, ModEnchantments::register);
    map.put(Registries.ITEM, ModItems::register);
    map.put(Registries.RECIPE_SERIALIZER, ModRecipes::register);
    return map;
  }
}
