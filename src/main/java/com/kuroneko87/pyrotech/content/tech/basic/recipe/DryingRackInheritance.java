/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.content.tech.basic.recipe;

import com.kuroneko87.athenaeum.api.recipe.inherit.InheritanceRule;
import com.kuroneko87.athenaeum.api.recipe.inherit.RecipeInheritance;
import com.kuroneko87.pyrotech.Pyrotech;
import com.kuroneko87.pyrotech.config.PyrotechCommonConfig;
import net.minecraft.resources.ResourceLocation;

/**
 * Crude drying rack recipes become drying rack recipes (1.12 {@code DryingRackRecipesAdd.registerInheritedRecipes},
 * D-34), on Athenaeum's inheritance engine.
 *
 * <ul>
 *   <li><b>Ids</b> (1.12): {@code <source ns>:crude_drying_rack/<source path>}, e.g. {@code pyrotech:crude_drying/straw}
 *       becomes {@code pyrotech:crude_drying_rack/crude_drying/straw}.</li>
 *   <li><b>Duration</b> (1.12 {@code INHERIT_TRANSFORMER}): {@code (int) (crude.getTimeTicks() * max(0, INHERITED_..._MODIFIER))},
 *       where the crude time includes the crude rack's {@code BASE_RECIPE_DURATION_MODIFIER}; then the drying rack's own
 *       base modifier. The derived recipe keeps the crude time and applies these SERVER config values when used
 *       ({@link DryingRecipe#durationTicks()}, D-37), so they apply from the first load and change without a reload.</li>
 *   <li><b>Switches</b>, highest first: the COMMON config {@code INHERIT_CRUDE_DRYING_RACK_RECIPES} in
 *       {@code pyrotech-common.toml} (off = off; COMMON because it is read while recipes load, before SERVER configs exist,
 *       D-37); the data
 *       or script switch {@code data/pyrotech/athenaeum/recipe_inheritance/crude_drying_rack_to_drying_rack.json}
 *       ({@code enabled}, {@code exclude}); the recipe's own {@code "inherit": false}.</li>
 *   <li><b>Final state</b>: derived after datapacks, KubeJS and CraftTweaker, so a crude recipe they remove or change
 *       is removed or changed here too (1.12 kept the drying copy of a crude recipe removed by script: deliberate
 *       difference, docs/DECISION_LOG.md D-38).</li>
 * </ul>
 */
public final class DryingRackInheritance {

  public static final ResourceLocation RULE_ID = new ResourceLocation(Pyrotech.MOD_ID, "crude_drying_rack_to_drying_rack");
  public static final String PARENT = "crude_drying_rack";

  public static void register() {

    RecipeInheritance.register(InheritanceRule.<CrudeDryingRecipe, DryingRecipe>builder(RULE_ID,
            com.kuroneko87.pyrotech.registry.PyrotechRegistry.CRUDE_DRYING, com.kuroneko87.pyrotech.registry.PyrotechRegistry.DRYING,
            CrudeDryingRecipe.class, PARENT)
        .enabledWhen(PyrotechCommonConfig.DRYING_RACK_INHERIT_CRUDE_DRYING_RACK_RECIPES::get)
        .filter(crude -> crude.inherit() && !DryingRackScriptRemovals.removes(crude.result())) // D-35; 1.12 DryingRack removals (D-38)
        .transform((crude, id, access) -> transform(crude, id))
        .build());
  }

  /** The 1.12 transformer; the duration modifiers apply when the recipe is used. */
  public static DryingRecipe transform(CrudeDryingRecipe crude, ResourceLocation id) {

    return new DryingRecipe(id, crude.ingredient(), crude.result(), crude.time(), true, true);
  }

  private DryingRackInheritance() {
  }
}
