// Pyrotech scripting fixture for CraftTweaker 1.20.1 (dev/test only, never shipped). Phase "full".
// Installed as <run dir>/scripts/pyrotech_lifecycle.zs by -Ppyrotech.lifecycle=crafttweaker|both.
// Expectations: src/gametest/java/.../scripting/ScriptingExpectations.java; examples: docs/CRAFTTWEAKER_REFERENCE.md.
import mods.pyrotech.CrudeDryingRack;
import mods.pyrotech.DryingRack;
import mods.pyrotech.Stages;
import mods.athenaeum.StageRequirement;
import mods.athenaeum.RecipeInheritance;

// C1 inherited script recipe: crafttweaker:ct_inherited + its drying rack copy crafttweaker:crude_drying_rack/ct_inherited
CrudeDryingRack.addRecipe("ct_inherited", <item:minecraft:bone_meal>, <item:minecraft:bone>, 100, true);
// C2 crude rack only (1.12 default: script recipes are not inherited)
CrudeDryingRack.addRecipe("ct_crude_only", <item:minecraft:charcoal>, <item:minecraft:oak_log>, 100);
// C3 remove a source: its drying rack copy goes too (final state, D-38)
CrudeDryingRack.removeRecipes(<item:minecraft:sponge>);
// C4 exclude one inherited recipe, keep its crude source
RecipeInheritance.exclude("pyrotech:crude_drying_rack_to_drying_rack", "pyrotech:crude_drying_rack/gametest/multi_output");
// C5 replace an inherited recipe: an explicit recipe with the derived id wins
CrudeDryingRack.addRecipe("ct_replaced", <item:minecraft:white_dye>, <item:minecraft:bone_block>, 100, true);
DryingRack.addRecipe("crude_drying_rack/ct_replaced", <item:minecraft:diamond>, <item:minecraft:bone_block>, 7);
// C6 overlap with a different id: both take wheat; the lowest id wins (crafttweaker:... < pyrotech:...)
DryingRack.addRecipe("ct_overlap", <item:minecraft:gold_nugget>, <item:minecraft:wheat>, 5);
// C7 1.12: removing drying rack recipes by output also removes the inherited ones
DryingRack.removeRecipes(<item:pyrotech:plant_fibers_dried>);
// stages and biome speeds
DryingRack.setGameStages(Stages.and([StageRequirement.stage("ct_stage_a"), Stages.not("ct_stage_b")]));
CrudeDryingRack.setGameStages(Stages.or(["ct_crude"]));
CrudeDryingRack.setBiomeSpeed(1.5, "minecraft:desert");
DryingRack.setBiomeSpeed(0.5, ["minecraft:plains", "minecraft:forest"]);
