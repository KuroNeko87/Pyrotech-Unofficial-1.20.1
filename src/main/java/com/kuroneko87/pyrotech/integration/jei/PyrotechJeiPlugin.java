/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.integration.jei;

import com.kuroneko87.pyrotech.Pyrotech;
import com.kuroneko87.pyrotech.PyrotechModules;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.List;

/**
 * Pyrotech's JEI plugin (1.12 {@code PluginJEI}, the drying racks so far; D-40). JEI is optional: this class is only
 * loaded by JEI (its {@code @JeiPlugin} scan), and no other Pyrotech class refers to the JEI API (checked by
 * {@code tools/harness/JeiBoundaryHarness}).
 *
 * <ul>
 *   <li><b>Recipes</b>: the client's synced recipe manager, i.e. the server's final state (datapacks, CraftTweaker,
 *       KubeJS, then derived recipes; Athenaeum D-A14, D-A46). JEI rebuilds after every {@code /reload}, so removed,
 *       excluded and replaced recipes disappear and new ones appear with it. Listed by id ({@link DryingRackJeiView#displayOrder}).</li>
 *   <li><b>Module {@code tech.basic} off</b> (D-04): no categories, recipes or catalysts, and the racks leave the ingredient
 *       list, even if a datapack or script adds rack recipes (the racks do not work then).</li>
 *   <li><b>Catalysts</b>: each rack for its own category, as 1.12.</li>
 *   <li><b>No recipe transfer</b>: the racks have no menu or slots to fill; items go on with a right click (A3).</li>
 * </ul>
 */
@JeiPlugin
public final class PyrotechJeiPlugin implements IModPlugin {

  public static final ResourceLocation UID = new ResourceLocation(Pyrotech.MOD_ID, "jei");

  @Override
  public ResourceLocation getPluginUid() {

    return UID;
  }

  /** @return whether the drying racks' module is on (D-04) */
  public static boolean enabled() {

    return PyrotechModules.isEnabled(PyrotechModules.TECH_BASIC);
  }

  @Override
  public void registerCategories(IRecipeCategoryRegistration registration) {

    if (!enabled()) {
      return;
    }
    var gui = registration.getJeiHelpers().getGuiHelper();
    registration.addRecipeCategories(
        new DryingRackCategory<>(gui, DryingRackCategory.CRUDE, DryingRackJeiView::crude, PyrotechRegistry.CRUDE_DRYING_RACK.get()),
        new DryingRackCategory<>(gui, DryingRackCategory.DRYING, DryingRackJeiView::drying, PyrotechRegistry.DRYING_RACK.get()));
  }

  @Override
  public void registerRecipes(IRecipeRegistration registration) {

    RecipeManager recipes = Minecraft.getInstance().getConnection() == null ? null : Minecraft.getInstance().getConnection().getRecipeManager();

    if (!enabled() || recipes == null) {
      return;
    }
    registration.addRecipes(DryingRackCategory.CRUDE, DryingRackJeiView.displayOrder(recipes.getAllRecipesFor(PyrotechRegistry.CRUDE_DRYING.get())));
    registration.addRecipes(DryingRackCategory.DRYING, DryingRackJeiView.displayOrder(recipes.getAllRecipesFor(PyrotechRegistry.DRYING.get())));
  }

  @Override
  public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {

    if (!enabled()) {
      return;
    }
    registration.addRecipeCatalyst(PyrotechRegistry.CRUDE_DRYING_RACK.get(), DryingRackCategory.CRUDE);
    registration.addRecipeCatalyst(PyrotechRegistry.DRYING_RACK.get(), DryingRackCategory.DRYING);
  }

  @Override
  public void onRuntimeAvailable(IJeiRuntime runtime) {

    if (!enabled()) {
      // the items stay registered (D-04: worlds and scripts keep their ids) but are not offered
      runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, List.of(
          new ItemStack(PyrotechRegistry.CRUDE_DRYING_RACK.get()), new ItemStack(PyrotechRegistry.DRYING_RACK.get())));
    }
  }
}
