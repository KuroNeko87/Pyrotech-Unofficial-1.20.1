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

/**
 * Drying rack recipe (1.12 {@code DryingRackRecipe}): one ingredient dries into one result over {@code time} ticks at
 * speed 1. Same JSON shape as {@link CrudeDryingRecipe}, type {@code pyrotech:drying}:
 *
 * <pre>
 * { "type": "pyrotech:drying", "ingredient": {...}, "result": {...}, "time": 6000, "inherit": true }
 * </pre>
 * Pyrotech ships no drying recipes of its own (1.12 {@code DryingRackRecipesAdd.apply} was empty): the rack's recipes
 * are the crude rack's, inherited by the rule {@code pyrotech:crude_drying_rack_to_drying_rack}
 * ({@link DryingRackInheritance}). {@code inherit} is read for the 1.12 chain into the stone oven, which arrives with
 * that device. The device applies {@code BASE_RECIPE_DURATION_MODIFIER} at use time ({@link #durationTicks()}), as 1.12.
 *
 * <p>An inherited recipe ({@link #inheritedFromCrude()}) keeps the crude recipe's written time and applies the 1.12
 * transformer's modifiers when used, with the current config (D-37): {@code (int) (crude.getTimeTicks() *
 * max(0, INHERITED_CRUDE_DRYING_RACK_RECIPE_DURATION_MODIFIER))}. 1.12 computed this once at startup; computing it at
 * use gives the same numbers and lets per-world SERVER config apply from the first load.
 */
public class DryingRecipe implements Recipe<Container> {

  private final ResourceLocation id;
  private final Ingredient ingredient;
  private final ItemStack result;
  private final int time;
  private final boolean inherit;
  private final boolean inheritedFromCrude;

  public DryingRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, int time, boolean inherit) {

    this(id, ingredient, result, time, inherit, false);
  }

  public DryingRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, int time, boolean inherit, boolean inheritedFromCrude) {

    this.id = id;
    this.ingredient = ingredient;
    this.result = result;
    this.time = time;
    this.inherit = inherit;
    this.inheritedFromCrude = inheritedFromCrude;
  }

  /** @return true for recipes made by {@link DryingRackInheritance} ({@link #time()} is then the crude recipe's time) */
  public boolean inheritedFromCrude() {

    return this.inheritedFromCrude;
  }

  public Ingredient ingredient() {

    return this.ingredient;
  }

  /** @return the recipe time as written or inherited (before the device's duration modifier) */
  public int time() {

    return this.time;
  }

  public boolean inherit() {

    return this.inherit;
  }

  /**
   * @return 1.12 {@code DryingRackRecipe#getTimeTicks}: {@code max(1, (int) (time * BASE_RECIPE_DURATION_MODIFIER))}, where an
   * inherited recipe's time is first the 1.12 transformer's
   */
  public int durationTicks() {

    return durationTicks(this.baseTime(), PyrotechServerConfig.DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER.get());
  }

  /** @return the time the 1.12 drying rack recipe would hold (inherited: transformed with the current modifiers) */
  public int baseTime() {

    if (!this.inheritedFromCrude) {
      return this.time;
    }
    return inheritedTime(CrudeDryingRecipe.durationTicks(this.time, PyrotechServerConfig.CRUDE_DRYING_RACK_BASE_RECIPE_DURATION_MODIFIER.get()),
        PyrotechServerConfig.DRYING_RACK_INHERITED_CRUDE_DRYING_RACK_RECIPE_DURATION_MODIFIER.get());
  }

  /** 1.12 {@code DryingRackRecipesAdd.INHERIT_TRANSFORMER} duration: {@code (int) (crudeTimeTicks * max(0, modifier))} */
  public static int inheritedTime(int crudeTimeTicks, double modifier) {

    return (int) (crudeTimeTicks * Math.max(0, modifier));
  }

  /** 1.12 {@code DryingRackRecipe#getTimeTicks} */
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

    return true;
  }

  @Override
  public ResourceLocation getId() {

    return this.id;
  }

  @Override
  public RecipeSerializer<?> getSerializer() {

    return PyrotechRegistry.DRYING_SERIALIZER.get();
  }

  @Override
  public RecipeType<?> getType() {

    return PyrotechRegistry.DRYING.get();
  }

  public static final class Serializer implements RecipeSerializer<DryingRecipe> {

    @Override
    public DryingRecipe fromJson(ResourceLocation id, JsonObject json) {

      return new DryingRecipe(id, RecipeJson.ingredient(id, json, "ingredient"), RecipeJson.itemResult(id, json, "result"),
          RecipeJson.intAtLeast(id, json, "time", 0), RecipeJson.bool(id, json, "inherit", true));
    }

    @Override
    public DryingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {

      return new DryingRecipe(id, Ingredient.fromNetwork(buffer), buffer.readItem(), buffer.readVarInt(), buffer.readBoolean(), buffer.readBoolean());
    }

    @Override
    public void toNetwork(FriendlyByteBuf buffer, DryingRecipe recipe) {

      recipe.ingredient.toNetwork(buffer);
      buffer.writeItem(recipe.result);
      buffer.writeVarInt(recipe.time);
      buffer.writeBoolean(recipe.inherit);
      buffer.writeBoolean(recipe.inheritedFromCrude);
    }
  }
}
