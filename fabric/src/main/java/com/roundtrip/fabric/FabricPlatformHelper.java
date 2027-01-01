package com.roundtrip.fabric;

import com.roundtrip.boomerang.BoomerangStats;
import com.roundtrip.boomerang.DurableBoomerangItem;
import com.roundtrip.platform.PlatformHelper;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.level.GameRules;

/** Fabric implementation of {@link PlatformHelper}. */
public final class FabricPlatformHelper implements PlatformHelper {
  @Override
  public String loaderName() {
    return "fabric";
  }

  @Override
  public boolean isDevelopmentEnvironment() {
    return FabricLoader.getInstance().isDevelopmentEnvironment();
  }

  @Override
  public GameRules.Key<GameRules.IntegerValue> registerIntGameRule(
      final String name,
      final GameRules.Category category,
      final int defaultValue,
      final BiConsumer<MinecraftServer, GameRules.IntegerValue> onChange) {
    return GameRuleRegistry.register(
        name, category, GameRuleFactory.createIntRule(defaultValue, onChange));
  }

  @Override
  public EnchantmentCategory boomerangEnchantmentCategory() {
    return EnchantmentCategory.WEAPON;
  }

  @Override
  public Item createDurableBoomerang(final BoomerangStats stats, final Item.Properties properties) {
    return new DurableBoomerangItem(stats, properties);
  }
}
