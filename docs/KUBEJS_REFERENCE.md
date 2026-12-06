# KubeJS Reference

Status: **A5.4 – drying racks implemented without a plugin; see docs/SCRIPTING.md §3** (examples, verified in `-Ppyrotech.lifecycle` runs). Target: KubeJS 2001.6.x (Forge 1.20.1). The plan below predates A5: a plugin is added only if a demonstrated limitation requires it (Athenaeum A5_PLAN R5).

## Plan (M0; superseded where A5 decided otherwise)
A5 outcome: no plugin and no recipe schemas so far; recipes go through `event.custom` (the datapack JSON) and data through `ServerEvents.highPriorityData` (SCRIPTING.md §3). The order is datapacks → KubeJS → CraftTweaker → Athenaeum post-processing (inheritance), verified in Athenaeum's lifecycle runs (D-A14); with both mods the result is the union, not last-writer-wins. The items below stay the M9 plan for other devices, to be reconsidered against that outcome.

- `compat/kubejs/PyrotechKubeJSPlugin extends KubeJSPlugin`, declared in `kubejs.plugins.txt` (loaded only when KubeJS is present).
- `registerRecipeSchemas(RegisterRecipeSchemasEvent)`: one `RecipeSchema` per Pyrotech serializer (see RECIPE_ARCHITECTURE §2.1). Example target syntax:
  ```js
  ServerEvents.recipes(e => {
    e.recipes.pyrotech.drying('minecraft:leather', 'minecraft:rotten_flesh').time(2400)
    e.recipes.pyrotech.bloomery('pyrotech:bloom', '#forge:raw_materials/tin').burnTime(21600).slag('kubejs:tin').bloomYield(12, 15)
    e.remove({ type: 'pyrotech:campfire', output: 'minecraft:baked_potato' })
  })
  ```
- Binding `Pyrotech` for data registries (`Pyrotech.materials`, `.fuels`, `.woodFamilies`, `.inheritance`) changed in a `PyrotechEvents.data(e => …)` server event fired during data reload.
- Startup: none needed (no runtime registry creation, D-03).
- Ordering with CraftTweaker (to be verified in M9): datapack JSON → KubeJS `ServerEvents.recipes` → CraftTweaker recipe actions → Pyrotech inheritance → sync. Conflicting edits resolve last-writer-wins in that order, and both changes are logged by `/pyrotech debug recipes`.
- An example script for every recipe type ships in `examples/kubejs/`.
