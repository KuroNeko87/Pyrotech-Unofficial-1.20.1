# Pyrotech scripting and datapacks (implemented devices)

Hand-written reference for what exists now (A5.4: crude drying rack, drying rack). The generated inventory of every 1.12
method is `CRAFTTWEAKER_REFERENCE.md`; recipe id changes are in `RECIPE_ID_MIGRATION.md`; Athenaeum's shared formats
(stage requirements, inheritance switches) are in `../Athenaeum/docs/SCRIPTING.md`.

CraftTweaker and KubeJS are both optional. Datapacks are the common format: KubeJS writes the same JSON, and the
CraftTweaker methods build that JSON and read it with the recipe's own serializer (same validation and error messages).
Everything is rebuilt on `/reload`.

## 1. Recipe types

| Type | Device | JSON |
|---|---|---|
| `pyrotech:crude_drying` | crude drying rack | `{"ingredient": ..., "result": {...}, "time": 14400, "inherit": true}` |
| `pyrotech:drying` | drying rack | same fields; Pyrotech ships none: the rack inherits the crude rack's |

`time` is the 1.12 `dryTimeTicks`; each device applies its `BASE_RECIPE_DURATION_MODIFIER` when the recipe is used.
`inherit` (default `true`): `false` keeps a crude recipe out of the drying rack (D-35).

Inherited drying recipes: rule `pyrotech:crude_drying_rack_to_drying_rack`, ids `<source ns>:crude_drying_rack/<source
path>`, duration `(int) (crude ticks × max(0, INHERITED_CRUDE_DRYING_RACK_RECIPE_DURATION_MODIFIER))` then the drying
rack's base modifier, applied when used (D-37). Switches: `INHERIT_CRUDE_DRYING_RACK_RECIPES` in `pyrotech-common.toml`
(installation-wide, see §6), then the data switch `data/pyrotech/athenaeum/recipe_inheritance/crude_drying_rack_to_drying_rack.json`.

## 2. CraftTweaker (1.12 names kept)

```zenscript
import mods.pyrotech.CrudeDryingRack;
import mods.pyrotech.DryingRack;
import mods.pyrotech.Stages;
import mods.athenaeum.StageRequirement;
import mods.athenaeum.RecipeInheritance;
```

| 1.12 method | Port | Notes |
|---|---|---|
| `CrudeDryingRack.addRecipe(name, output, input, dryTimeTicks, [inherited=false])` | same | id `crafttweaker:<name>`; `inherited` writes `"inherit"`; inherited copy `crafttweaker:crude_drying_rack/<name>` (as 1.12) |
| `CrudeDryingRack.removeRecipes(output)` | same | removes the crude recipes; their drying copies follow (D-38: 1.12 kept them) |
| `CrudeDryingRack.removeAllRecipes()` | same | likewise |
| `DryingRack.addRecipe(name, output, input, dryTimeTicks, [inherited=false])` | same | `inherited` is for the stone oven chain (not ported yet) |
| `DryingRack.removeRecipes(output)` | same | **also removes inherited copies** with that output, as in 1.12 |
| `DryingRack.removeAllRecipes()` | same | also removes every inherited recipe, as in 1.12 |
| `<Device>.setGameStages(stages)` | same | `stages` from `mods.pyrotech.Stages.and / or / not` (returns `mods.athenaeum.StageRequirement`) |
| `<Device>.setBiomeSpeed(speed, biome)`, `(speed, biomes[])` | same | adds to the device's biome speed table (§4) |
| — | `<recipetype:pyrotech:crude_drying>`, `<recipetype:pyrotech:drying>` | CraftTweaker's generic manager methods (`remove`, `removeByName`, `removeByModid`, `removeAll`, `addJsonRecipe`) plus a typed `addRecipe` |

API parity, not literal ZenScript compatibility: ZenCode imports, brackets (`<item:minecraft:paper>`) and arrays are
CraftTweaker 14 syntax. `Stages.and([...])` takes an array of names **or** of requirements; to mix, wrap names with
`StageRequirement.stage("x")` (1.12's `Object[]` arrays are not typed by ZenCode).

### Examples
```zenscript
// inherited into the drying rack (crafttweaker:crude_drying_rack/my_paper)
CrudeDryingRack.addRecipe("my_paper", <item:minecraft:paper>, <item:pyrotech:pulp>, 600, true);
// crude rack only (1.12 default)
CrudeDryingRack.addRecipe("my_charcoal", <item:minecraft:charcoal>, <item:minecraft:oak_log>, 1200);
// remove a crude recipe and its drying copy
CrudeDryingRack.removeRecipes(<item:minecraft:sponge>);
// keep the crude paper recipe, drop only its drying copy
RecipeInheritance.exclude("pyrotech:crude_drying_rack_to_drying_rack", "pyrotech:crude_drying_rack/crude_drying/paper");
// replace an inherited recipe: give yours the derived id
CrudeDryingRack.addRecipe("bones", <item:minecraft:white_dye>, <item:minecraft:bone_block>, 100, true);
DryingRack.addRecipe("crude_drying_rack/bones", <item:minecraft:diamond>, <item:minecraft:bone_block>, 7);
// no drying rack inheritance at all
RecipeInheritance.setEnabled("pyrotech:crude_drying_rack_to_drying_rack", false);
// gating and biome speeds
DryingRack.setGameStages(Stages.and([StageRequirement.stage("iron_age"), Stages.not("hardmode")]));
CrudeDryingRack.setBiomeSpeed(1.5, "minecraft:desert");
DryingRack.setBiomeSpeed(0.5, ["minecraft:plains", "minecraft:forest"]);
```
Generic manager removals (`<recipetype:pyrotech:drying>.removeByName(...)`) run before inheritance, so they cannot see
inherited recipes; use `DryingRack.removeRecipes`, `exclude` or a source removal.

## 3. KubeJS (no plugin)

```js
ServerEvents.recipes(event => {
  // inherited (default) and crude-only additions
  event.custom({ type: 'pyrotech:crude_drying', ingredient: { item: 'minecraft:kelp' }, result: { item: 'minecraft:dried_kelp' }, time: 100 }).id('mypack:kelp')
  event.custom({ type: 'pyrotech:crude_drying', ingredient: { item: 'minecraft:cactus' }, result: { item: 'minecraft:green_dye' }, time: 100, inherit: false }).id('mypack:cactus')
  // remove a source and its drying copy
  event.remove({ id: 'pyrotech:crude_drying/sponge' })
  // replace an inherited recipe: same id
  event.custom({ type: 'pyrotech:drying', ingredient: { item: 'minecraft:wheat' }, result: { item: 'pyrotech:straw', count: 2 }, time: 7200 })
    .id('pyrotech:crude_drying_rack/crude_drying/straw')
})

ServerEvents.highPriorityData(event => {
  // the inheritance switch (replaces Pyrotech's default file; CraftTweaker exclusions add to it)
  event.addJson('pyrotech:athenaeum/recipe_inheritance/crude_drying_rack_to_drying_rack',
    { enabled: true, exclude: ['pyrotech:crude_drying_rack/crude_drying/paper'] })
  // gating and biome speeds
  event.addJson('pyrotech:athenaeum/stage_requirements/drying_rack', { all_of: ['iron_age'] })
  event.addJson('pyrotech:pyrotech/biome_speeds/drying_rack', { 'minecraft:plains': 2.0 })
})
```
Removing an inherited recipe by id (`event.remove({id: 'pyrotech:crude_drying_rack/...'})`) finds nothing: recipes are
inherited after KubeJS runs. Use `exclude`.

## 4. Datapacks
| Purpose | File |
|---|---|
| recipes | `data/<ns>/recipes/<path>.json` with `"type": "pyrotech:crude_drying"` or `"pyrotech:drying"` |
| inheritance switch | `data/pyrotech/athenaeum/recipe_inheritance/crude_drying_rack_to_drying_rack.json` |
| gating | `data/pyrotech/athenaeum/stage_requirements/{crude_drying_rack,drying_rack}.json` |
| biome speeds | `data/pyrotech/pyrotech/biome_speeds/{crude_drying_rack,drying_rack}.json`, e.g. `{"minecraft:desert": 1.5}` |

Biome speed precedence for one biome, highest first: script `setBiomeSpeed`, datapack (top-most file), server config
`BIOME_SPEEDS`.

## 5. Overlapping recipes
- **Replacement (same id):** a recipe with the id of an inherited recipe replaces it.
- **Selection (different ids, same input):** the drying rack uses the matching recipe with the **lowest id**. Inherited ids
  `pyrotech:crude_drying_rack/...` sort before `pyrotech:drying/...`, so an explicit `pyrotech:drying/...` recipe for the
  same input loses until the inherited one is excluded. "Lowest" compares the full id text `namespace:path`, so
  `crafttweaker:...` recipes sort before `pyrotech:...` ones and win a tie on input. There is no priority field
  (deferred, D-A47). Full algorithm: Athenaeum docs/API_CONTRACTS.md §2.1. JEI lists recipes in the same order (A5.5), so
  the first recipe JEI shows for an input is the one the rack uses.

Worked example (pulp): Pyrotech inherits `pyrotech:crude_drying_rack/crude_drying/paper` (pulp → paper). A pack adds
`pyrotech:drying/pulp_to_map` (pulp → map). Without an exclusion the rack keeps making paper; add
`"exclude": ["pyrotech:crude_drying_rack/crude_drying/paper"]` and it makes maps.

## 6. Configuration scope
`pyrotech-common.toml` is installation-wide: one file for every world of that game or server folder. Per-world control of
inheritance goes through the data switch (datapack in the world's `datapacks/` folder, or scripts). Duration modifiers
are per-world server config and apply when a recipe is used; JEI shows that effective duration (A5.5, D-40).

## 6a. JEI
JEI (optional) shows the final recipe set of both racks after every reload, in the racks' selection order, with the
effective duration under the arrow and a tooltip that lists the modifiers, the crude source of an inherited recipe and the
environment (biome, rain, fire, daylight) separately. Scripts and datapacks need nothing extra for JEI.

## 7. Verified behaviour
Each item below is checked in `-Ppyrotech.lifecycle=none|crafttweaker|kubejs|both` runs (GameTest
`pyrotech_scripting:scriptingthroughreloads`, fixtures `src/lifecycle/`): inherited and crude-only additions, source
removal with descendants, exclusion without source removal, replacement by id, selection by id, 1.12 drying-rack
removals, rule switched off, stages, biome speeds, script effects gone after reloads with changed or removed scripts,
repeated reloads identical, and the union when both mods are installed.
