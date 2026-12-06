# Recipe Architecture

Status: **M0 – original recipe surface fully inventoried; modern design proposed.** A5 implemented the drying types and the inheritance engine; where it differs from the proposal, the "As built" notes and docs/SCRIPTING.md are authoritative.

## 1. Original system (1.12.2)
- **24 custom Forge registries** (`RegistryBuilder<XRecipe>`, `allowModification()`), populated in Java by `*RecipesAdd` classes, then mutated by CraftTweaker, then extended by **inheritance hooks** that copy or derive recipes between devices (e.g. pit kiln → stone kiln → brick kiln; drying rack → stone oven → brick oven; chopping block → sawmill; compacting bin → mechanical compacting bin; bloomery → wither forge; bloom → anvil).
- **312 crafting JSONs** in `assets/pyrotech/recipes`, including 13 custom `IRecipeFactory` serializers.
- Vanilla recipe edits: `VanillaCraftingRecipesRemove` (a config list), furnace additions/removals, and the worktable consuming every crafting recipe through a whitelist/blacklist.
- Campfire recipes are **generated from vanilla smelting food recipes** (custom recipes take priority since 1.6.17, issue #444).
- Wood and ore compat generate chopping/sawmill and bloomery recipes from detected materials.

"Default constructor sites" in the table below is a static count of `new XRecipe(...)` / builder call sites in Java. Loops and inheritance produce more recipes at runtime, so the true runtime count is measured in M3–M5 with a `/pyrotech dump recipes` command.

## 2. Modern design

### 2.1 One RecipeType + serializer per device family
| Modern type | Replaces 1.12 registries | Key JSON fields (all original properties preserved) |
|---|---|---|
| `pyrotech:campfire` | campfire_recipe | ingredient, result, cooking_time |
| `pyrotech:chopping` | chopping_block_recipe | ingredient, result, chops[] & quantities[] (indexed by axe tier) |
| `pyrotech:drying` | drying_rack_recipe | ingredient, result, time; `crude: bool` |
| `pyrotech:crude_drying` | crude_drying_rack_recipe | as above (kept as separate type to keep IDs/semantics distinct) |
| `pyrotech:soaking` | soaking_pot_recipe | ingredient, fluid ingredient {fluid/tag, amount}, result, time, campfire_required |
| `pyrotech:pit_kiln` | kiln_pit_recipe | ingredient, result, time, failure_chance, failure_items[] |
| `pyrotech:kiln` | kiln_stone_recipe, kiln_brick_recipe | + `tier: stone|brick` (one serializer, two RecipeTypes `pyrotech:stone_kiln` / `pyrotech:brick_kiln` so JEI categories and inheritance stay distinct) |
| `pyrotech:stone_oven` / `pyrotech:brick_oven` | oven_* | ingredient, result, time |
| `pyrotech:stone_sawmill` / `pyrotech:brick_sawmill` | mill_* | ingredient, blade ingredient, result, time, wood_chips |
| `pyrotech:stone_crucible` / `pyrotech:brick_crucible` | crucible_* | ingredient, fluid result, time |
| `pyrotech:pit_burn` | pit_recipe | block input (block/tag + state predicate), result, burn_stages, total_time, fluid_produced, failure_chance, failure_items[], requires_refractory, fluid_level_affects_failure |
| `pyrotech:bloomery` / `pyrotech:wither_forge` | bloomery_recipe, wither_forge_recipe | ingredient, result, bloom result, burn_time, experience, failure_chance, bloom_yield{min,max}, slag_count, slag item / material ref, failure_items[{weight,item}], anvil_tiers[], lang key |
| `pyrotech:anvil` | granite_anvil_recipe (all anvil tiers) | ingredient, result, hits, type (hammer/pickaxe), tiers[] |
| `pyrotech:compacting` | compacting_bin_recipe | ingredient, amount, result, tool_uses[] |
| `pyrotech:mechanical_compacting` | mechanical_compacting_bin_recipe | as above |
| `pyrotech:composting` | compost_bin_recipe | ingredient, result, compost_value |
| `pyrotech:barrel` | barrel_recipe | ingredients[], fluid input, fluid result, time |
| `pyrotech:tanning` | tanning_rack_recipe | ingredient, result, rain_failure_item, time |
| `pyrotech:worktable` | worktable_recipe | wraps a crafting recipe (shaped/shapeless JSON) + tools[], tool_damage, stage (D-07) |

The 13 custom crafting serializers (`tool repair`, `leather repair/upgrade/fire protection`, `pelt shearing/scraping`, `tank flush`, `marshmallow stick`, `crafting table`, `chopping block`, `hunters knife shapeless`) become `CustomRecipe`/`ShapedRecipe` subclasses with their own serializers.

### 2.2 Shared building blocks (`lib/recipe`)
`CountedIngredient`, `FluidIngredient` (fluid or fluid tag + amount + optional NBT, so Thirst purity is preserved), `WeightedOutput`, `ChanceOutput`, `TieredValues` (per-tier arrays), and a `BlockInput` (block / block tag + state properties). Every codec reports errors with the recipe ID, field and value (§7.2 of the brief).

### 2.3 Lookup & caching
`RecipeCache<T>` per type: an input-item → candidate-list index, rebuilt on `RecipesUpdatedEvent` / server reload. BEs keep their last matched recipe ID.

### 2.4 Inheritance engine (§10.2 of the brief)
> **As built (A5, supersedes this proposal where they differ):** rules are registered in code on Athenaeum's engine
> (Athenaeum D-A45/D-A46); data controls them through switches (`data/<ns>/athenaeum/recipe_inheritance/<rule>.json`:
> `enabled`, `exclude`), not rule files (data-defined rules remain M7). Only a recipe with the **same id** as a derived one
> replaces it; a recipe with a different id and the same input does not suppress the derived one: the device picks the
> lowest id (Athenaeum API_CONTRACTS §2.1), and `exclude` resolves overlaps (D-38). Durations are applied when a recipe is
> used (D-37). Reference: docs/SCRIPTING.md, docs/RECIPE_ID_MIGRATION.md.

**Revised (D-22):** the generic engine (rule execution, DAG/cycle checks, dedupe, deterministic IDs, RecipeManager post-processing hook) is provided by **Athenaeum** (A5, spiked in A1). Pyrotech supplies the rule *data* below and its own RecipeTypes.

Inheritance becomes **explicit data**: `data/<ns>/pyrotech/inheritance/<rule>.json`:
```json
{ "from": "pyrotech:pit_kiln", "to": "pyrotech:stone_kiln",
  "transform": { "time_multiplier": 0.5, "failure_chance_multiplier": 0.2 },
  "exclude": ["pyrotech:pit_kiln/clay_bucket"], "enabled": true }
```
- The defaults reproduce every original `registerInherited*` hook, with modifiers taken from the original config (e.g. `INHERITED_PIT_KILN_RECIPE_SPEED_MODIFIER`).
- Execution order: after `RecipeManager` finishes applying datapacks **and** scripting changes (CraftTweaker actions; KubeJS `ServerEvents.recipes`), derived recipes are injected into the RecipeManager map under deterministic IDs `pyrotech:inherited/<to>/<source_ns>/<source_path>`. Clients then receive them through the normal recipe sync, so JEI shows them.
- Guards: rules form a DAG (cycles are rejected at load with an error); an explicit recipe with the same output/input in the target type suppresses the derived one; exclusion lists and per-rule disable; derived recipes are never used as inheritance sources unless the rule sets `transitive: true` (which reproduces the original chained behaviour, e.g. pit kiln → stone kiln → brick kiln).
- Cross-mod inheritance (Farmer's Delight cutting → chopping, vanilla smelting food → campfire) uses the same mechanism with `from` naming a foreign RecipeType. Every cross-mod rule ships disabled-by-condition unless the mod is present, and is configurable.

**Implementation risk:** injecting recipes after scripts run needs a hook later than `ServerEvents.recipes` / CraftTweaker's application. The planned approach is a `RecipeManager` reload listener that wraps the vanilla one (registered after it via `AddReloadListenerEvent`), or an `OnDatapackSyncEvent` + `RecipesUpdatedEvent` pair. This is validated with a spike in M1 (see KNOWN_ISSUES KI-02).

## 3. Datapack, scripting & JEI contract
- Datapack: add, replace by ID, or remove via `{"type":"forge:conditional"…}` / an empty override with `forge:false` condition.
- CraftTweaker / KubeJS build the same JSON as datapacks (§11.3).
- JEI reads only `RecipeManager`, so it shows exactly what devices use.


## Original recipe registries (24)

Generated by `audit/tools/gen_docs.py` from `audit/*.csv|json`. Do not edit tables by hand; edit the inventory or the generator.

| ID | 1.12 registry | Module | Class chain | Properties | Default constructor sites | Inheritance hooks | CT classes | JEI files |
|---|---|---|---|---|---|---|---|---|
| RCP-MECHANICAL_COMPACTING_BIN_RECIPE | `pyrotech:mechanical_compacting_bin_recipe` | tech.machine | MechanicalCompactingBinRecipe → CompactingBinRecipeBase | input:Ingredient, output:ItemStack, amount:int, requiredToolUses:int[] | 4 | registerInheritedRecipes | 1 | 2 |
| RCP-KILN_STONE_RECIPE | `pyrotech:kiln_stone_recipe` | tech.machine | StoneKilnRecipe → MachineRecipeBaseKiln → MachineRecipeItemInItemOutBase → MachineRecipeItemInBase → MachineRecipeBase | failureChance:float, failureItems:ItemStack[], output:ItemStack, input:Ingredient, timeTicks:int | 6 | registerInheritedRecipes, registerInheritedRecipes | 2 | 1 |
| RCP-MILL_STONE_RECIPE | `pyrotech:mill_stone_recipe` | tech.machine | StoneSawmillRecipe → MachineRecipeBaseSawmill → MachineRecipeItemInItemOutBase → MachineRecipeItemInBase → MachineRecipeBase | blade:Ingredient, woodChips:int, output:ItemStack, input:Ingredient, timeTicks:int | 4 | registerInheritedRecipes, registerInheritedChoppingBlockRecipes, registerSawmillRecipeWood | 2 | 1 |
| RCP-CRUCIBLE_STONE_RECIPE | `pyrotech:crucible_stone_recipe` | tech.machine | StoneCrucibleRecipe → MachineRecipeItemInFluidOutBase → MachineRecipeItemInBase → MachineRecipeBase | output:FluidStack, input:Ingredient, timeTicks:int | 12 | registerInheritedRecipes | 1 | 1 |
| RCP-OVEN_STONE_RECIPE | `pyrotech:oven_stone_recipe` | tech.machine | StoneOvenRecipe → MachineRecipeItemInItemOutBase → MachineRecipeItemInBase → MachineRecipeBase | output:ItemStack, input:Ingredient, timeTicks:int | 1 | registerInheritedRecipes, registerInheritedDryingRackRecipes | 3 | 1 |
| RCP-KILN_BRICK_RECIPE | `pyrotech:kiln_brick_recipe` | tech.machine | BrickKilnRecipe → MachineRecipeBaseKiln → MachineRecipeItemInItemOutBase → MachineRecipeItemInBase → MachineRecipeBase | failureChance:float, failureItems:ItemStack[], output:ItemStack, input:Ingredient, timeTicks:int | 1 | registerInheritedRecipes | 1 | 1 |
| RCP-MILL_BRICK_RECIPE | `pyrotech:mill_brick_recipe` | tech.machine | BrickSawmillRecipe → MachineRecipeBaseSawmill → MachineRecipeItemInItemOutBase → MachineRecipeItemInBase → MachineRecipeBase | blade:Ingredient, woodChips:int, output:ItemStack, input:Ingredient, timeTicks:int | 3 | registerInheritedRecipes | 1 | 1 |
| RCP-CRUCIBLE_BRICK_RECIPE | `pyrotech:crucible_brick_recipe` | tech.machine | BrickCrucibleRecipe → MachineRecipeItemInFluidOutBase → MachineRecipeItemInBase → MachineRecipeBase | output:FluidStack, input:Ingredient, timeTicks:int | 5 | registerInheritedRecipes | 1 | 1 |
| RCP-OVEN_BRICK_RECIPE | `pyrotech:oven_brick_recipe` | tech.machine | BrickOvenRecipe → MachineRecipeItemInItemOutBase → MachineRecipeItemInBase → MachineRecipeBase | output:ItemStack, input:Ingredient, timeTicks:int | 1 | registerInheritedRecipes | 1 | 1 |
| RCP-PIT_RECIPE | `pyrotech:pit_recipe` | tech.refractory | PitBurnRecipe | inputMatcher:BlockMetaMatcher, output:ItemStack, burnStages:int, totalBurnTimeTicks:int, fluidProduced:FluidStack, failureChance:float, failureItems:ItemStack[], requiresRefractoryBlocks:boolean, fluidLevelAffectsFailureChance:boolean | 4 |  | 1 | 3 |
| RCP-BLOOMERY_RECIPE | `pyrotech:bloomery_recipe` | tech.bloomery | BloomeryRecipe → BloomeryRecipeBase | input:Ingredient, output:ItemStack, outputBloom:ItemStack, burnTimeTicks:int, experience:float, failureChance:float, bloomYieldMin:int, bloomYieldMax:int, slagCount:int, failureItems:FailureItem[], slagItem:ItemStack, anvilTiers:AnvilRecipe.EnumTier[], langKey… | 2 | applyCompatRecipes, registerBloomAnvilRecipe, registerBloomAnvilRecipes, registerBloomAnvilRecipes, registerInheritedRecipes | 1 | 1 |
| RCP-WITHER_FORGE_RECIPE | `pyrotech:wither_forge_recipe` | tech.bloomery | WitherForgeRecipe → BloomeryRecipeBase | input:Ingredient, output:ItemStack, outputBloom:ItemStack, burnTimeTicks:int, experience:float, failureChance:float, bloomYieldMin:int, bloomYieldMax:int, slagCount:int, failureItems:FailureItem[], slagItem:ItemStack, anvilTiers:AnvilRecipe.EnumTier[], langKey… | 2 | registerBloomAnvilRecipes, registerInheritedRecipes | 1 | 1 |
| RCP-KILN_PIT_RECIPE | `pyrotech:kiln_pit_recipe` | tech.basic | KilnPitRecipe | input:Ingredient, output:ItemStack, burnTimeTicks:int, failureChance:float, failureItems:ItemStack[] | 14 | registerInheritedRecipes | 1 | 2 |
| RCP-CRUDE_DRYING_RACK_RECIPE | `pyrotech:crude_drying_rack_recipe` | tech.basic | CrudeDryingRackRecipe → DryingRackRecipeBase | input:Ingredient, output:ItemStack, dryTimeTicks:int | 5 | registerInheritedRecipes | 1 | 1 |
| RCP-DRYING_RACK_RECIPE | `pyrotech:drying_rack_recipe` | tech.basic | DryingRackRecipe → DryingRackRecipeBase | input:Ingredient, output:ItemStack, dryTimeTicks:int | 1 | registerInheritedRecipes, registerInheritedDryingRackRecipes | 2 | 1 |
| RCP-CHOPPING_BLOCK_RECIPE | `pyrotech:chopping_block_recipe` | tech.basic | ChoppingBlockRecipe | input:Ingredient, output:ItemStack, chops:int[], quantities:int[] | 1 | applyCompatRecipes, registerInheritedChoppingBlockRecipes, registerSawmillRecipeWood | 1 | 2 |
| RCP-GRANITE_ANVIL_RECIPE | `pyrotech:granite_anvil_recipe` | tech.basic | AnvilRecipe | input:Ingredient, output:ItemStack, hits:int, type:EnumType, tiers:EnumTier[] | 52 | registerInheritedRecipes, registerInheritedRecipes, applyCompatRecipes, registerBloomAnvilRecipe, registerBloomAnvilRecipes, registerBloomAnvilRecipes, register… | 4 | 2 |
| RCP-COMPACTING_BIN_RECIPE | `pyrotech:compacting_bin_recipe` | tech.basic | CompactingBinRecipe → CompactingBinRecipeBase | input:Ingredient, output:ItemStack, amount:int, requiredToolUses:int[] | 16 | registerInheritedRecipes | 1 | 2 |
| RCP-CAMPFIRE_RECIPE | `pyrotech:campfire_recipe` | tech.basic | CampfireRecipe | input:Ingredient, output:ItemStack, ticks:int | 1 |  | 2 | 2 |
| RCP-WORKTABLE_RECIPE | `pyrotech:worktable_recipe` | tech.basic | WorktableRecipe | recipe:IRecipe, toolList:List<Item>, toolDamage:int, stages:Stages | 0 |  | 1 | 1 |
| RCP-SOAKING_POT_RECIPE | `pyrotech:soaking_pot_recipe` | tech.basic | SoakingPotRecipe | output:ItemStack, inputItem:Ingredient, inputFluid:FluidStack, campfireRequired:boolean, timeTicks:int | 29 |  | 1 | 2 |
| RCP-COMPOST_BIN_RECIPE | `pyrotech:compost_bin_recipe` | tech.basic | CompostBinRecipe → CompostBinRecipeBase | input:ItemStack, output:ItemStack, compostValue:int | 2 |  | 1 | 1 |
| RCP-BARREL_RECIPE | `pyrotech:barrel_recipe` | tech.basic | BarrelRecipe | output:FluidStack, inputItems:Ingredient[], inputFluid:FluidStack, timeTicks:int | 4 |  | 1 | 2 |
| RCP-TANNING_RACK_RECIPE | `pyrotech:tanning_rack_recipe` | tech.basic | TanningRackRecipe | output:ItemStack, inputItem:Ingredient, rainFailureItem:ItemStack, timeTicks:int | 2 |  | 1 | 2 |

## Shipped crafting JSON (`assets/pyrotech/recipes`, 312 files)

| Type | Count |
|---|---|
| `minecraft:crafting_shaped` | 215 |
| `minecraft:crafting_shapeless` | 40 |
| `pyrotech:shearing_pelt` | 17 |
| `pyrotech:hunters_knife_shapeless` | 8 |
| `pyrotech:leather_fire_protection` | 4 |
| `pyrotech:bone_tool_repair` | 4 |
| `pyrotech:flint_tool_repair` | 4 |
| `pyrotech:leather_durable_upgrade` | 4 |
| `pyrotech:leather_repair` | 4 |
| `pyrotech:shearing_pelt_llama` | 4 |
| `pyrotech:tank_flush` | 2 |
| `pyrotech:scraping_pelt` | 2 |
| `None` | 1 |
| `pyrotech:crafting_table` | 1 |
| `pyrotech:chopping_block` | 1 |
| `pyrotech:marshmallow_stick` | 1 |

All 203 conditional recipes use `pyrotech:modules_enabled`. 176 reference the ore dictionary, and 291 carry metadata (`data`), so they need flattening.
