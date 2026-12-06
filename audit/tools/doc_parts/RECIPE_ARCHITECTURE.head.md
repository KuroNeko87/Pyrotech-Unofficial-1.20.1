# Recipe Architecture

Status: **M0 – original recipe surface fully inventoried; modern design proposed**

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

