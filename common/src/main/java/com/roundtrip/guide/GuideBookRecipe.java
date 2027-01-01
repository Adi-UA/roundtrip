package com.roundtrip.guide;

import com.roundtrip.registry.ModRecipes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Shapeless Book + Planks + Stick recipe returning the populated Roundtrip Guide written book. */
public final class GuideBookRecipe extends CustomRecipe {
  public GuideBookRecipe(final ResourceLocation id, final CraftingBookCategory category) {
    super(id, category);
  }

  @Override
  public boolean matches(final CraftingContainer container, final Level level) {
    boolean hasBook = false;
    boolean hasPlanks = false;
    boolean hasStick = false;
    for (int i = 0; i < container.getContainerSize(); i++) {
      final ItemStack stack = container.getItem(i);
      if (stack.isEmpty()) {
        continue;
      }
      if (stack.is(Items.BOOK) && !hasBook) {
        hasBook = true;
      } else if (stack.is(ItemTags.PLANKS) && !hasPlanks) {
        hasPlanks = true;
      } else if (stack.is(Items.STICK) && !hasStick) {
        hasStick = true;
      } else {
        return false;
      }
    }
    return hasBook && hasPlanks && hasStick;
  }

  @Override
  public ItemStack assemble(
      final CraftingContainer container, final RegistryAccess registryAccess) {
    return GuideBook.create();
  }

  @Override
  public boolean canCraftInDimensions(final int width, final int height) {
    return width * height >= 3;
  }

  @Override
  public RecipeSerializer<?> getSerializer() {
    return ModRecipes.GUIDE_BOOK;
  }
}
