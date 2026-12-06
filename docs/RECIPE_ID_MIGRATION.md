# Recipe id migration (1.12 → 1.20.1 port)

Recipe ids matter to scripts and datapacks that remove, replace or exclude recipes by id. This file lists the ids of
ported devices; it grows device by device.

## Rules
1. **Datapack recipes** live in a folder per recipe type: `pyrotech:<type folder>/<1.12 name>` (crude rack:
   `pyrotech:crude_drying/<name>`). 1.12 registered them at `pyrotech:<name>` in the device's own registry.
2. **Inherited recipes** keep the 1.12 scheme `<source ns>:<parent>/<source path>` (D-38). Because rule 1 put the source
   in a folder, the folder appears in the inherited id.
3. **CraftTweaker recipes** keep 1.12's `crafttweaker:<name>`; their inherited copies are exactly 1.12's
   (`crafttweaker:crude_drying_rack/<name>`).
4. Ids are lower-case; 1.12 names already were.

## Crude drying rack (`pyrotech:crude_drying`)
| 1.12 id | Port id |
|---|---|
| `pyrotech:straw` | `pyrotech:crude_drying/straw` |
| `pyrotech:plant_fibers_dried` | `pyrotech:crude_drying/plant_fibers_dried` |
| `pyrotech:plant_fibers_dried_from_sapling` | `pyrotech:crude_drying/plant_fibers_dried_from_sapling` |
| `pyrotech:sponge` | `pyrotech:crude_drying/sponge` |
| `pyrotech:paper` | `pyrotech:crude_drying/paper` |
| `crafttweaker:<name>` (script) | `crafttweaker:<name>` (unchanged) |

## Drying rack (`pyrotech:drying`, inherited from the crude rack)
| 1.12 id | Port id |
|---|---|
| `pyrotech:crude_drying_rack/straw` | `pyrotech:crude_drying_rack/crude_drying/straw` |
| `pyrotech:crude_drying_rack/plant_fibers_dried` | `pyrotech:crude_drying_rack/crude_drying/plant_fibers_dried` |
| `pyrotech:crude_drying_rack/plant_fibers_dried_from_sapling` | `pyrotech:crude_drying_rack/crude_drying/plant_fibers_dried_from_sapling` |
| `pyrotech:crude_drying_rack/sponge` | `pyrotech:crude_drying_rack/crude_drying/sponge` |
| `pyrotech:crude_drying_rack/paper` | `pyrotech:crude_drying_rack/crude_drying/paper` |
| `crafttweaker:crude_drying_rack/<name>` | `crafttweaker:crude_drying_rack/<name>` (unchanged) |

## Behaviour differences that affect ids (D-38)
- A crude recipe removed or changed by a script or datapack is removed or changed in the drying rack too (1.12 kept the
  drying copy of a crude recipe removed by CraftTweaker). To keep a recipe in the crude rack only, add it with
  `"inherit": false` (CraftTweaker: `addRecipe(..., false)`, the default).
- **Replacement by identical id:** a recipe whose id equals an inherited id replaces the inherited recipe.
- **Selection between different ids:** when several drying recipes match one input, the lowest id wins
  as the full id text `namespace:path` (`crafttweaker:...` before `pyrotech:...`; `pyrotech:crude_drying_rack/...` before
  `pyrotech:drying/...`). Exclude the inherited one to let another win; see `SCRIPTING.md` §5 and Athenaeum
  `docs/API_CONTRACTS.md` §2.1. 1.12 used registry order.

## Migrating a 1.12 script line
| 1.12 | Port |
|---|---|
| `mods.pyrotech.DryingRack.removeRecipes(<minecraft:paper>)` | unchanged (also removes the inherited copy) |
| a datapack or script removal of `pyrotech:crude_drying_rack/paper` by id | exclude `pyrotech:crude_drying_rack/crude_drying/paper` (removal by id cannot see inherited recipes) |
| `recipes.remove`-style removal of the crude `pyrotech:paper` to drop it from both racks | `CrudeDryingRack.removeRecipes(<item:minecraft:paper>)` or remove `pyrotech:crude_drying/paper` |
