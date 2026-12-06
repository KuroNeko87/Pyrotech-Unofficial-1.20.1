/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.content.tech.basic.recipe;

import com.google.gson.JsonObject;
import com.kuroneko87.athenaeum.api.recipe.RecipeJson;
import com.kuroneko87.pyrotech.config.PyrotechServerConfig;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Crude drying rack recipe (1.12 {@code CrudeDryingRackRecipe}): one ingredient dries into one result over
 * {@code time} ticks at speed 1.
 *
 * <pre>
 * {
 *   "type": "pyrotech:crude_drying",
 *   "ingredient": { "tag": "forge:crops/wheat" },
 *   "result": { "item": "pyrotech:straw", "count": 1 },
 *   "time": 14400,
 *   "inherit": true
 * }
 * </pre>
 * {@code inherit} (optional, default {@code true}; Pyrotech D-35): {@code false} keeps the recipe out of the drying rack
 * (inheritance rule {@code pyrotech:crude_drying_rack_to_drying_rack}). The 1.12 CraftTweaker {@code addRecipe} writes
 * {@code false} unless its {@code inherited} argument is true.
 * {@code time} is the 1.12 {@code dryTimeTicks}; the device applies {@code BASE_RECIPE_DURATION_MODIFIER} at use time
 * (see {@link #durationTicks()}), exactly like 1.12 {@code getTimeTicks()}. Datapacks, CraftTweaker and KubeJS all go
 * through this serializer (RECIPE_ARCHITECTURE §2.1).
 */
public class CrudeDryingRecipe implements Recipe<Container> {

  private final ResourceLocation id;
  private final Ingredient ingredient;
  private final ItemStack result;
  private final int time;
  private final boolean inherit;

  public CrudeDryingRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, int time, boolean inherit) {

    this.id = id;
    this.ingredient = ingredient;
    this.result = result;
    this.time = time;
    this.inherit = inherit;
  }

  /** @return whether the drying rack inherits this recipe (D-35) */
  public boolean inherit() {

    return this.inherit;
  }

  public Ingredient ingredient() {

    return this.ingredient;
  }

  /**
   * @return the recipe time as written (before the device's duration modifier)
   */
  public int time() {

    return this.time;
  }

  /**
   * @return 1.12 {@code CrudeDryingRackRecipe#getTimeTicks}: {@code max(1, (int) (time * BASE_RECIPE_DURATION_MODIFIER))}
   */
  public int durationTicks() {

    return durationTicks(this.time, PyrotechServerConfig.CRUDE_DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER.get());
  }

  /** 1.12 {@code CrudeDryingRackRecipe#getTimeTicks} */
  public static int durationTicks(int time, double baseModifier) {

    return (int) Math.max(1, time * baseModifier);
  }

  public boolean matches(ItemStack stack) {

    return this.ingredient.test(stack);
  }

  @Override
  public boolean matches(Container container, Level level) {

    return container.getContainerSize() > 0 && this.matches(container.getItem(0));
  }

  @Override
  public ItemStack assemble(Container container, RegistryAccess access) {

    return this.result.copy();
  }

  @Override
  public boolean canCraftInDimensions(int width, int height) {

    return true;
  }

  @Override
  public ItemStack getResultItem(RegistryAccess access) {

    return this.result;
  }

  public ItemStack result() {

    return this.result.copy();
  }

  @Override
  public NonNullList<Ingredient> getIngredients() {

    return NonNullList.of(Ingredient.EMPTY, this.ingredient);
  }

  @Override
  public boolean isSpecial() {

    return true; // no recipe book category
  }

  @Override
  public ResourceLocation getId() {

    return this.id;
  }

  @Override
  public RecipeSerializer<?> getSerializer() {

    return PyrotechRegistry.CRUDE_DRYING_SERIALIZER.get();
  }

  @Override
  public RecipeType<?> getType() {

    return PyrotechRegistry.CRUDE_DRYING.get();
  }

  public static final class Serializer implements RecipeSerializer<CrudeDryingRecipe> {

    @Override
    public CrudeDryingRecipe fromJson(ResourceLocation id, JsonObject json) {

      // RecipeJson errors name the recipe, the field and the value. An ingredient whose tag is empty in this pack set is
      // allowed (vanilla behaviour): the recipe then matches nothing.
      Ingredient ingredient = RecipeJson.ingredient(id, json, "ingredient");
      ItemStack result = RecipeJson.itemResult(id, json, "result");
      int time = RecipeJson.intAtLeast(id, json, "time", 0);
      boolean inherit = RecipeJson.bool(id, json, "inherit", true);
      return new CrudeDryingRecipe(id, ingredient, result, time, inherit);
    }

    @Override
    public @Nullable CrudeDryingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {

      Ingredient ingredient = Ingredient.fromNetwork(buffer);
      ItemStack result = buffer.readItem();
      int time = buffer.readVarInt();
      return new CrudeDryingRecipe(id, ingredient, result, time, buffer.readBoolean());
    }

    @Override
    public void toNetwork(FriendlyByteBuf buffer, CrudeDryingRecipe recipe) {

      recipe.ingredient.toNetwork(buffer);
      buffer.writeItem(recipe.result);
      buffer.writeVarInt(recipe.time);
      buffer.writeBoolean(recipe.inherit);
    }
  }
}
