package com.roundtrip.registry;

import com.roundtrip.Roundtrip;
import com.roundtrip.boomerang.BoomerangStats;
import com.roundtrip.boomerang.BoomerangStats.HitEffect;
import com.roundtrip.boomerang.StackableDiscItem;
import com.roundtrip.platform.PlatformHelper;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

/** Registers all seven v1 boomerangs and spinning discs with their stat cards. */
public final class ModItems {
  public static final Item WOODEN_BOOMERANG =
      registerBoomerang(
          "wooden_boomerang",
          new BoomerangStats(1.05, 1.35, 8.5, 5.0F, 0.45F, 0, 0, 1, 180, HitEffect.NONE),
          new Item.Properties());

  public static final Item ENCHANTED_BOOMERANG =
      registerBoomerang(
          "enchanted_boomerang",
          new BoomerangStats(1.30, 1.65, 12.5, 7.0F, 0.65F, 0, 0, 1, 360, HitEffect.NONE),
          new Item.Properties().rarity(Rarity.UNCOMMON));

  public static final Item ICE_BOOMERANG =
      registerBoomerang(
          "ice_boomerang",
          new BoomerangStats(1.35, 1.70, 14.5, 7.5F, 0.55F, 0, 0, 1, 420, HitEffect.FROST),
          new Item.Properties().rarity(Rarity.UNCOMMON));

  public static final Item FLAMARANG =
      registerBoomerang(
          "flamarang",
          new BoomerangStats(1.45, 1.80, 17.5, 9.0F, 0.70F, 0, 0, 1, 560, HitEffect.FIRE),
          new Item.Properties().rarity(Rarity.RARE).fireResistant());

  public static final Item THORN_CHAKRAM =
      registerBoomerang(
          "thorn_chakram",
          new BoomerangStats(1.40, 1.75, 19.0, 8.0F, 0.50F, 4, 0, 1, 480, HitEffect.POISON),
          new Item.Properties().rarity(Rarity.UNCOMMON));

  /** Mid-game stackable disc (up to 3 in the air at once; unbreakable and unenchantable). */
  public static final Item PRISMARINE_DISC =
      registerBoomerang(
          "prismarine_disc",
          new BoomerangStats(1.50, 1.85, 16.0, 7.5F, 0.50F, 2, 0, 3, 0, HitEffect.NONE),
          new Item.Properties().rarity(Rarity.UNCOMMON));

  /** Late-game stackable disc (up to 5 in the air at once; unbreakable and unenchantable). */
  public static final Item LIGHT_DISC =
      registerBoomerang(
          "light_disc",
          new BoomerangStats(1.52, 1.88, 24.0, 10.0F, 0.60F, 4, 0, 5, 0, HitEffect.NONE),
          new Item.Properties().rarity(Rarity.EPIC));

  private ModItems() {}

  public static void register() {}

  private static Item registerBoomerang(
      final String path, final BoomerangStats stats, final Item.Properties properties) {
    final Item item =
        stats.isDurable()
            ? PlatformHelper.INSTANCE.createDurableBoomerang(
                stats, properties.durability(stats.durability()))
            : new StackableDiscItem(stats, properties.stacksTo(stats.maxStackSize()));
    return Registry.register(BuiltInRegistries.ITEM, Roundtrip.id(path), item);
  }
}
