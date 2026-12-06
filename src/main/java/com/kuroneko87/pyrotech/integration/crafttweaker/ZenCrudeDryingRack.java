/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.integration.crafttweaker;

import com.blamejared.crafttweaker.api.annotation.ZenRegister;
import com.blamejared.crafttweaker.api.ingredient.IIngredient;
import com.blamejared.crafttweaker.api.item.IItemStack;
import com.kuroneko87.athenaeum.integration.crafttweaker.ZenStageRequirement;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.CrudeDryingRecipe;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import org.openzen.zencode.java.ZenCodeType;

/**
 * {@code mods.pyrotech.CrudeDryingRack}: the 1.12 methods with their 1.12 names and arguments (D-33).
 *
 * <pre>
 * import mods.pyrotech.CrudeDryingRack;
 * import mods.pyrotech.Stages;
 * CrudeDryingRack.addRecipe("my_recipe", &lt;item:minecraft:paper&gt;, &lt;item:pyrotech:pulp&gt;, 600, true);
 * CrudeDryingRack.removeRecipes(&lt;item:minecraft:sponge&gt;);
 * CrudeDryingRack.setGameStages(Stages.and([StageRequirement.stage("stage_a"), Stages.not("stage_b")])); // import mods.athenaeum.StageRequirement
 * CrudeDryingRack.setBiomeSpeed(1.5, "minecraft:desert");
 * </pre>
 * Removals act on the crude recipes as they are when scripts run; their drying rack copies follow (the rack derives from the final crude set, D-38). Everything is rebuilt on {@code /reload}.
 */
@ZenRegister
@ZenCodeType.Name("mods.pyrotech.CrudeDryingRack")
public final class ZenCrudeDryingRack {

  /** @param inherited 1.12 default false (D-35) */
  @ZenCodeType.Method
  public static void addRecipe(String name, IItemStack output, IIngredient input, int dryTimeTicks, @ZenCodeType.OptionalBoolean boolean inherited) {

    CrudeDryingManager.INSTANCE.addRecipe(name, output, input, dryTimeTicks, inherited);
  }

  @ZenCodeType.Method
  public static void removeRecipes(IIngredient output) {

    RecipeScripts.removeByOutput(CrudeDryingManager.INSTANCE, output, CrudeDryingRecipe::result);
  }

  @ZenCodeType.Method
  public static void removeAllRecipes() {

    RecipeScripts.removeAll(CrudeDryingManager.INSTANCE);
  }

  @ZenCodeType.Method
  public static void setGameStages(ZenStageRequirement stages) {

    DeviceScripts.setGameStages(PyrotechRegistry.CRUDE_DRYING_RACK.getId(), stages, "CrudeDryingRack");
  }

  @ZenCodeType.Method
  public static void setBiomeSpeed(float speed, String biome) {

    DeviceScripts.setBiomeSpeed(PyrotechRegistry.CRUDE_DRYING_RACK.getId(), speed, new String[]{biome}, "CrudeDryingRack");
  }

  @ZenCodeType.Method
  public static void setBiomeSpeed(float speed, String[] biomes) {

    DeviceScripts.setBiomeSpeed(PyrotechRegistry.CRUDE_DRYING_RACK.getId(), speed, biomes, "CrudeDryingRack");
  }

  private ZenCrudeDryingRack() {
  }
}
