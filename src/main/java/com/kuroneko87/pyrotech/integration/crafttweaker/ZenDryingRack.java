/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.integration.crafttweaker;

import com.blamejared.crafttweaker.api.annotation.ZenRegister;
import com.blamejared.crafttweaker.api.ingredient.IIngredient;
import com.blamejared.crafttweaker.api.item.IItemStack;
import com.kuroneko87.athenaeum.integration.crafttweaker.ZenStageRequirement;
import com.blamejared.crafttweaker.api.CraftTweakerAPI;
import com.kuroneko87.athenaeum.integration.crafttweaker.ScriptAction;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRackScriptRemovals;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRecipe;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import org.openzen.zencode.java.ZenCodeType;

/**
 * {@code mods.pyrotech.DryingRack}: the 1.12 methods with their 1.12 names and arguments (D-33).
 *
 * <pre>
 * import mods.pyrotech.DryingRack;
 * import mods.pyrotech.Stages;
 * DryingRack.addRecipe("my_recipe", &lt;item:minecraft:paper&gt;, &lt;item:pyrotech:pulp&gt;, 600, true);
 * DryingRack.removeRecipes(&lt;item:minecraft:sponge&gt;);
 * DryingRack.setGameStages(Stages.and([StageRequirement.stage("stage_a"), Stages.not("stage_b")])); // import mods.athenaeum.StageRequirement
 * DryingRack.setBiomeSpeed(1.5, "minecraft:desert");
 * </pre>
 * As in 1.12, {@code removeRecipes} and {@code removeAllRecipes} also remove the recipes inherited from the crude rack (they ran after inheritance in 1.12; here the inheritance rule skips the matching crude sources, D-38). Everything is rebuilt on {@code /reload}.
 */
@ZenRegister
@ZenCodeType.Name("mods.pyrotech.DryingRack")
public final class ZenDryingRack {

  /** @param inherited 1.12 default false (D-35) */
  @ZenCodeType.Method
  public static void addRecipe(String name, IItemStack output, IIngredient input, int dryTimeTicks, @ZenCodeType.OptionalBoolean boolean inherited) {

    DryingManager.INSTANCE.addRecipe(name, output, input, dryTimeTicks, inherited);
  }

  @ZenCodeType.Method
  public static void removeRecipes(IIngredient output) {

    RecipeScripts.removeByOutput(DryingManager.INSTANCE, output, DryingRecipe::result);
    var vanilla = output.asVanillaIngredient();
    CraftTweakerAPI.apply(new ScriptAction("Removing inherited drying rack recipes for " + output.getCommandString(),
        () -> DryingRackScriptRemovals.removeOutputs(vanilla))); // 1.12: also removed the inherited copies
  }

  @ZenCodeType.Method
  public static void removeAllRecipes() {

    RecipeScripts.removeAll(DryingManager.INSTANCE);
    CraftTweakerAPI.apply(new ScriptAction("Removing all inherited drying rack recipes", DryingRackScriptRemovals::removeAll)); // 1.12: inherited too
  }

  @ZenCodeType.Method
  public static void setGameStages(ZenStageRequirement stages) {

    DeviceScripts.setGameStages(PyrotechRegistry.DRYING_RACK.getId(), stages, "DryingRack");
  }

  @ZenCodeType.Method
  public static void setBiomeSpeed(float speed, String biome) {

    DeviceScripts.setBiomeSpeed(PyrotechRegistry.DRYING_RACK.getId(), speed, new String[]{biome}, "DryingRack");
  }

  @ZenCodeType.Method
  public static void setBiomeSpeed(float speed, String[] biomes) {

    DeviceScripts.setBiomeSpeed(PyrotechRegistry.DRYING_RACK.getId(), speed, biomes, "DryingRack");
  }

  private ZenDryingRack() {
  }
}
