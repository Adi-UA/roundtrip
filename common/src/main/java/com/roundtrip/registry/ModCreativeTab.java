package com.roundtrip.registry;

import com.roundtrip.Roundtrip;
import com.roundtrip.guide.GuideBook;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/** Creative-inventory tab definition shared by Fabric, NeoForge, and Forge. */
public final class ModCreativeTab {
  public static final ResourceKey<CreativeModeTab> MAIN =
      ResourceKey.create(Registries.CREATIVE_MODE_TAB, Roundtrip.id("main"));

  public static final Component TITLE = Component.translatable("itemGroup.roundtrip");

  private ModCreativeTab() {}

  public static ItemStack icon() {
    return new ItemStack(ModItems.LIGHT_DISC);
  }

  public static List<ItemStack> contents() {
    return List.of(
        new ItemStack(ModItems.WOODEN_BOOMERANG),
        new ItemStack(ModItems.ENCHANTED_BOOMERANG),
        new ItemStack(ModItems.ICE_BOOMERANG),
        new ItemStack(ModItems.FLAMARANG),
        new ItemStack(ModItems.THORN_CHAKRAM),
        new ItemStack(ModItems.PRISMARINE_DISC),
        new ItemStack(ModItems.LIGHT_DISC),
        GuideBook.create());
  }
}
