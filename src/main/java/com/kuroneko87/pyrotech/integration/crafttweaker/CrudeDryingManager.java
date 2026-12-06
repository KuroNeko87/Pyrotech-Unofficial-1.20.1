/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.integration.crafttweaker;

import com.blamejared.crafttweaker.api.annotation.ZenRegister;
import com.blamejared.crafttweaker.api.ingredient.IIngredient;
import com.blamejared.crafttweaker.api.item.IItemStack;
import com.blamejared.crafttweaker.api.recipe.manager.base.IRecipeManager;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.CrudeDryingRecipe;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import net.minecraft.world.item.crafting.RecipeType;
import org.openzen.zencode.java.ZenCodeType;

/**
 * {@code <recipetype:pyrotech:crude_drying>}: CraftTweaker's generic methods ({@code remove}, {@code removeByName},
 * {@code removeAll}, {@code addJsonRecipe}, ...) plus the typed 1.12 {@code addRecipe}.
 */
@ZenRegister
@ZenCodeType.Name("mods.pyrotech.CrudeDryingManager")
public enum CrudeDryingManager implements IRecipeManager<CrudeDryingRecipe> {

  INSTANCE;

  /**
   * @param inherited 1.12 default false: script recipes reach the drying rack only when asked ({@code "inherit"}, D-35)
   */
  @ZenCodeType.Method
  public void addRecipe(String name, IItemStack output, IIngredient input, int dryTimeTicks, @ZenCodeType.OptionalBoolean boolean inherited) {

    RecipeScripts.addDrying(this, PyrotechRegistry.CRUDE_DRYING_SERIALIZER.get(), "pyrotech:crude_drying", name, output, input, dryTimeTicks, inherited);
  }

  @Override
  public RecipeType<CrudeDryingRecipe> getRecipeType() {

    return PyrotechRegistry.CRUDE_DRYING.get();
  }
}
