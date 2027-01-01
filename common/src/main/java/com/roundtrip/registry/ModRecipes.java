package com.roundtrip.registry;

import com.roundtrip.Roundtrip;
import com.roundtrip.guide.GuideBookRecipe;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

/** Registers custom crafting recipe serializers needed on 1.20.1. */
public final class ModRecipes {
  public static final RecipeSerializer<GuideBookRecipe> GUIDE_BOOK =
      Registry.register(
          BuiltInRegistries.RECIPE_SERIALIZER,
          Roundtrip.id("guide_book"),
          new SimpleCraftingRecipeSerializer<>(GuideBookRecipe::new));

  private ModRecipes() {}

  public static void register() {}
}
