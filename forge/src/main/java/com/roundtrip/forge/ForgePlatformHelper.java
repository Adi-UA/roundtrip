package com.roundtrip.forge;

import com.roundtrip.boomerang.BoomerangStats;
import com.roundtrip.boomerang.DurableBoomerangItem;
import com.roundtrip.platform.PlatformHelper;
import java.util.function.BiConsumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.fml.loading.FMLLoader;

/** Forge implementation of {@link PlatformHelper}. */
public final class ForgePlatformHelper implements PlatformHelper {
  // Created once so Forge enum extension never registers duplicate ROUNDTRIP_BOOMERANG constants.
  private static final EnchantmentCategory BOOMERANG_CATEGORY =
      EnchantmentCategory.create(
          "ROUNDTRIP_BOOMERANG", item -> item instanceof DurableBoomerangItem);

  @Override
  public String loaderName() {
    return "forge";
  }

  @Override
  public boolean isDevelopmentEnvironment() {
    return !FMLLoader.isProduction();
  }

  @Override
  public GameRules.Key<GameRules.IntegerValue> registerIntGameRule(
      final String name,
      final GameRules.Category category,
      final int defaultValue,
      final BiConsumer<MinecraftServer, GameRules.IntegerValue> onChange) {
    return GameRules.register(
        name, category, GameRules.IntegerValue.create(defaultValue, onChange));
  }

  @Override
  public EnchantmentCategory boomerangEnchantmentCategory() {
    return BOOMERANG_CATEGORY;
  }

  @Override
  public Item createDurableBoomerang(final BoomerangStats stats, final Item.Properties properties) {
    return new ForgeDurableBoomerangItem(stats, properties);
  }
}
