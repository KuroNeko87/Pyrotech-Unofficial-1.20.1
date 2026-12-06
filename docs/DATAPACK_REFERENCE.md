# Datapack Reference

Status: **M0 – formats proposed; schemas and examples are written as each type is implemented (completed in M7).** Each section gets a JSON schema (`schemas/*.schema.json`), field table, defaults, validation rules and a working example pack under `examples/datapacks/`.

## 1. Standard Minecraft/Forge data used
| Path | Use |
|---|---|
| `data/pyrotech/recipes/**` | all device recipes (RECIPE_ARCHITECTURE) + crafting |
| `data/*/tags/{items,blocks,fluids}/**` | material/tool/fuel membership (ORE_DICTIONARY_MIGRATION) |
| `data/pyrotech/loot_modifiers/**` + `data/forge/loot_modifiers/global_loot_modifiers.json` | Dropt replacement |
| `data/pyrotech/loot_tables/**` | block drops |
| `data/pyrotech/advancements/**` | progression |
| `data/pyrotech/worldgen/{configured_feature,placed_feature}/**`, `data/pyrotech/forge/biome_modifier/**` | world generation |

## 1a. Implemented so far
- A5.4: drying recipe types (`pyrotech:crude_drying`, `pyrotech:drying`, field `inherit`), the inheritance switch, stage requirements and biome speeds (`data/<ns>/pyrotech/biome_speeds/<device>.json`) with examples: docs/SCRIPTING.md §1, §4, §5; id changes: docs/RECIPE_ID_MIGRATION.md.
- **Recipe type `pyrotech:crude_drying`:** `{"type": "pyrotech:crude_drying", "ingredient": <ingredient>, "result": <item stack>, "time": <ticks>, "inherit": <bool, default true>}`.
  - `time` is the 1.12 `dryTimeTicks` at speed 1.
  - The rack multiplies it by `BASE_RECIPE_DURATION_MODIFIER` (minimum 1 tick).
  - Defaults are in `data/pyrotech/recipes/crude_drying/`, conditioned on `athenaeum:module_enabled {mod: pyrotech, module: tech.basic}`.
- **Block tag `pyrotech:drying_rack_fire_sources`:** blocks counted as fire sources by drying racks (default `#minecraft:fire`, D-28).

## 2. Pyrotech data registries (`data/<namespace>/pyrotech/<type>/<id>.json`)
| Type | Purpose | Replaces |
|---|---|---|
| `materials` | metal forms (ore/raw/dust/nugget/ingot/block tags), slag colour, bloom yields per form, processing time, devices | `core.compat.Ore-*.json`, `OREDICT_COLOR_MAP`, slag JSON |
| `wood_families` | log/planks/slab/stripped relations for chopping & sawmill | `core.compat.Wood-*.json` |
| `fuels` | burn time per device + device whitelist/blacklist | campfire/bloomery fuel lists, special fuel maps |
| `fuel_modifiers` | burn-time multipliers (e.g. living tar ×3/×6) | `SPECIAL_FUEL_BURN_TIME_MODIFIERS` |
| `heat_sources` | block + state → intensity/range (feeds survival compat) | new (D-17) |
| `environmental_modifiers` | drying/processing speed by rain, biome, nearby fire, season | drying-rack config values |
| `cogs` | cog item → speed/power, damage type | `COGS` maps, `EnumCogDamageType` |
| `harvest_levels` | legacy level ↔ Tier mapping | Dropt `tool;min;max` |
| `inheritance` | recipe derivation rules | `registerInherited*` hooks |
| `device_restrictions` | stage gating per device | GameStages `Stages` |

Planned semantics (M0): same ID in a higher-priority pack replaces; `"disabled": true` removes; `pyrotech/<type>_removals.json` (a list) removes from any namespace; invalid entries are logged with file, ID, field and value, then skipped. Reload: all types reload with `/reload` except values documented as restart-only.

**Implemented semantics (A5, Athenaeum `DataRegistry`, supersede the plan where they differ):** the top-most pack's file for an id replaces the lower ones as a whole; `{"disabled": true}` disables the entry; a malformed entry is **kept** as malformed with an error naming registry, pack, file, id and value, and each consumer decides what that means (progression data such as stage requirements fails closed, an inheritance switch switches its rule off); script overrides apply on top, in script order; everything is rebuilt on `/reload`. `_removals.json` lists are not implemented. Implemented so far: `athenaeum/stage_requirements` (replaces the planned `device_restrictions`), `athenaeum/recipe_inheritance` (switches for code-registered rules; the planned data-defined `inheritance` rules remain M7), `pyrotech/biome_speeds` (the first piece of the planned `environmental_modifiers`).

## 3. Planned example datapacks (brief §7.5)
new drying recipe · custom worktable recipe · new bloomery metal · custom slag · modded wood family · new fuel · harvesting behaviour change · replace a default recipe · disable a default compatibility rule · custom tool · environmental processing change.
