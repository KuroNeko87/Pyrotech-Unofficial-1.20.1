/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.integration.crafttweaker;

import com.blamejared.crafttweaker.api.annotation.ZenRegister;
import com.blamejared.crafttweaker.api.ingredient.IIngredient;
import com.blamejared.crafttweaker.api.item.IItemStack;
import com.blamejared.crafttweaker.api.recipe.manager.base.IRecipeManager;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRecipe;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import net.minecraft.world.item.crafting.RecipeType;
import org.openzen.zencode.java.ZenCodeType;

/**
 * {@code <recipetype:pyrotech:drying>}: CraftTweaker's generic methods plus the typed 1.12 {@code addRecipe}. Generic
 * removals see only recipes that exist while scripts run, i.e. not the inherited ones (D-38): use
 * {@code mods.pyrotech.DryingRack.removeRecipes} / {@code removeAllRecipes} (1.12 behaviour) or
 * {@code mods.athenaeum.RecipeInheritance.exclude} for those.
 */
@ZenRegister
@ZenCodeType.Name("mods.pyrotech.DryingManager")
public enum DryingManager implements IRecipeManager<DryingRecipe> {

  INSTANCE;

  /** @param inherited whether the stone oven will inherit it (1.12; the stone oven is not ported yet) */
  @ZenCodeType.Method
  public void addRecipe(String name, IItemStack output, IIngredient input, int dryTimeTicks, @ZenCodeType.OptionalBoolean boolean inherited) {

    RecipeScripts.addDrying(this, PyrotechRegistry.DRYING_SERIALIZER.get(), "pyrotech:drying", name, output, input, dryTimeTicks, inherited);
  }

  @Override
  public RecipeType<DryingRecipe> getRecipeType() {

    return PyrotechRegistry.DRYING.get();
  }
}
