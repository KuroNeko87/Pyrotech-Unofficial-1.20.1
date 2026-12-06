/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.integration.crafttweaker;

import com.blamejared.crafttweaker.api.CraftTweakerAPI;
import com.blamejared.crafttweaker.api.CraftTweakerConstants;
import com.blamejared.crafttweaker.api.action.recipe.ActionAddRecipe;
import com.blamejared.crafttweaker.api.action.recipe.ActionRemoveRecipe;
import com.blamejared.crafttweaker.api.ingredient.IIngredient;
import com.blamejared.crafttweaker.api.item.IItemStack;
import com.blamejared.crafttweaker.api.recipe.manager.base.IRecipeManager;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.Function;

/**
 * Shared script helpers: typed {@code addRecipe} methods build the <b>same JSON</b> a datapack would contain and read
 * it with the recipe's own serializer, so scripts get the datapack validation and error messages (RECIPE_ARCHITECTURE).
 */
final class RecipeScripts {

  /** Adds a drying-type recipe ({@code ingredient}, {@code result}, {@code time}, {@code inherit}) under {@code crafttweaker:<name>}. */
  static <T extends Recipe<?>> void addDrying(IRecipeManager<T> manager, RecipeSerializer<T> serializer, String type, String name,
                                              IItemStack output, IIngredient input, int time, boolean inherit) {

    ResourceLocation id = CraftTweakerConstants.rl(manager.fixRecipeName(name));
    JsonObject json = new JsonObject();
    json.addProperty("type", type);
    json.add("ingredient", input.asVanillaIngredient().toJson());
    json.add("result", itemJson(output.getImmutableInternal()));
    json.addProperty("time", time);
    json.addProperty("inherit", inherit);
    T recipe = serializer.fromJson(id, json); // datapack validation (RecipeJson): errors name the recipe, field and value
    CraftTweakerAPI.apply(new ActionAddRecipe<>(manager, recipe));
  }

  /** 1.12 {@code removeRecipes(output)}: every recipe of the manager whose result matches. */
  static <T extends Recipe<?>> void removeByOutput(IRecipeManager<T> manager, IIngredient output, Function<T, ItemStack> result) {

    var vanilla = output.asVanillaIngredient();
    CraftTweakerAPI.apply(new ActionRemoveRecipe<>(manager, recipe -> vanilla.test(result.apply(recipe))));
  }

  /** 1.12 {@code removeAllRecipes()}. */
  static <T extends Recipe<?>> void removeAll(IRecipeManager<T> manager) {

    CraftTweakerAPI.apply(new ActionRemoveRecipe<>(manager, recipe -> true));
  }

  static JsonObject itemJson(ItemStack stack) {

    JsonObject json = new JsonObject();
    json.addProperty("item", String.valueOf(ForgeRegistries.ITEMS.getKey(stack.getItem())));
    json.addProperty("count", stack.getCount());

    if (stack.hasTag()) {
      json.add("nbt", JsonParser.parseString(new com.google.gson.JsonPrimitive(stack.getTag().toString()).toString()));
    }
    return json;
  }

  private RecipeScripts() {
  }
}
