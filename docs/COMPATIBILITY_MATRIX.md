# Compatibility Matrix

Status: **M0 – research complete, nothing implemented**. Each integration is optional and toggled by `common.toml → [compat] <mod>.enabled` (default `true`). All of them are overridable by datapack.

## 1. Integration plan

| Mod (mod ID) | Milestone | Mechanism (verified in pinned source) | What Pyrotech provides | Guard rails |
|---|---|---|---|---|
| JEI (`jei`) | M8 | `@JeiPlugin IModPlugin` | Categories for all 20+ RecipeTypes, catalysts, info for fuels/heat/airflow/tools | Never required |
| Jade (`jade`) | M8 | `@WailaPlugin`, `IBlockComponentProvider` + `IServerDataProvider` | Progress, contents, fluids, fuel, temperature, airflow, missing requirements | Independent of TOP |
| The One Probe (`theoneprobe`) | M8 | IMC `getTheOneProbe` → `IProbeInfoProvider` | Same info as Jade | Independent of Jade |
| Patchouli (`patchouli`) | M8 | book.json in data + resource-pack contents; `IComponentProcessor` | Full ported guidebook | Core works without it |
| CraftTweaker (`crafttweaker`) | M9 | `IRecipeManager`, `IRecipeHandler`, `IRuntimeAction` | All recipe types + data registries | Same serializers as datapacks |
| KubeJS (`kubejs`) | M9 | `KubeJSPlugin.registerRecipeSchemas`, bindings | Schemas for every type, `Pyrotech` binding for data registries | Same serializers |
| Ponder (via Create) | M11 | `net.createmod.ponder` PonderPlugin | Scenes for 12 devices | Only when Create present |
| Serene Seasons (`sereneseasons`) | M10 | Crop fertility tags, `SeasonHelper`, mixin on `BlockStateBase#randomTick` | Pyrotech crops (berries, freckleberry, strange tuber) in seasonal tags; mulched farmland respects fertility; optional seasonal drying modifier | Mulched farmland must call `BlockState#randomTick` (D-19) |
| Tough As Nails (`toughasnails`) | M10 | Block tags `toughasnails:heating_blocks`/`cooling_blocks`, `TemperatureHelper.registerProximityBlockModifier`, thirst `WaterType` | Lit campfires/torches/machines heat (state-aware); clay/wood bucket water typed by source | Unlit gives no heat (D-17) |
| Legendary Survival Overhaul (`legendarysurvivaloverhaul`) | M10 | Datapack JSON `legendarysurvivaloverhaul/temperature/blocks` with `properties` (e.g. `lit:true`); thirst blocks/consumables; hydration NBT tag | Generated JSON for every heat source (with state) and for drinkable Pyrotech fluids | Container transfers preserve the hydration tag (D-18) |
| Thirst Was Taken (`thirst`) | M10 | `WaterPurity.addContainer`, `getPurity/addPurity` on ItemStack **and FluidStack** | Buckets, tanks and faucets preserve purity; primitive buckets registered as purity containers | No implicit purification |
| Cold Sweat (`cold_sweat`) | M10 | `BlockTempRegisterEvent` → `BlockTemp` with `isValid(state)` (like `FurnaceBlockTemp`) | Heat from every Pyrotech heat source, only while active, intensity/range from `heat_sources` data | Compile-only API; GPL code never copied |
| Create (`create`) | M11 | Forge capabilities; Ponder; KineticBlockEntity for adapter block | Funnel/chute/arm/pipe support via capabilities; optional Mechanical Adapter (D-16); automation policy config | Progression gate; no blanket recipe inheritance |
| Farmer's Delight (`farmersdelight`) | M11 | `farmersdelight:cutting` (CuttingBoardRecipe), `forge:tools/knives`, `farmersdelight:heat_sources`, `forge:crops/*`, straw | FD foods usable in campfire/drying/soaking via tags; selected cutting-board recipes → chopping block (explicit rule list); lit Pyrotech heat sources added to FD `heat_sources` *(state-check caveat: FD's tag is state-agnostic, so investigate in M11)*; mulched farmland vs rich soil interplay | Every rule configurable; loop checks |
| GameStages (`gamestages`) | M9 | GameStages API 15.0.2 | Device restrictions (D-07) | Optional |

## 2. Survival-mod coexistence

| Combination | Expected | Notes |
|---|---|---|
| Serene Seasons + Cold Sweat | Supported | Independent systems |
| Serene Seasons + Tough As Nails | Supported | Same authors (Glitchfiend); TAN uses SS seasons natively |
| Serene Seasons + LSO | Supported | LSO ships its own SS integration (`common/integration/sereneseasons`) |
| Cold Sweat + Thirst Was Taken | Supported | Temperature and thirst are separate mods |
| Tough As Nails + Cold Sweat / LSO | **Upstream-incompatible temperature systems** (two temperature mechanics at once) | Pyrotech feeds each mod independently and never doubles its own effect; the conflict is documented, not solved |
| TAN thirst + Thirst Was Taken / LSO thirst | **Upstream overlap** (several thirst bars) | Document; Pyrotech's purity handling is per-mod and preserves every mod's NBT |

Pyrotech never applies temperature or hydration effects itself. It only describes its blocks and items to each survival mod (D-17), so double application from Pyrotech's side is impossible by construction.

## 3. Test configurations (see TEST_MATRIX)
Alone · each mod individually · CT · KubeJS · CT+KubeJS · JEI · Jade+TOP · SS+CS · SS+TAN · SS+LSO · CS+Thirst · Create+FD · all mutually compatible mods together. Each configuration runs on both an integrated and a dedicated server.
