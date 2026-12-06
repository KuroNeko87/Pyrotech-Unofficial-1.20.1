# Architecture Proposal: Pyrotech for Minecraft 1.20.1 Forge

Status: **M0 proposal, revised 2026-12-03 for a standalone Athenaeum (D-21/D-22)**, awaiting approval (decisions referenced as D-xx live in DECISION_LOG.md)

## 1. Targets

| Item | Value |
|---|---|
| Minecraft | 1.20.1 |
| Forge | 47.x (build against the version used in `C:\Modding\Minecraft` envs; minimum `[47.1,)`) |
| Java | 17 |
| Build | ForgeGradle 6.x, official Mojang mappings (Parchment optional) |
| Mod ID | `pyrotech` (D-01) |
| Root package | `com.kuroneko87.pyrotech` (no reuse of `com.codetaylor.*`, so it is never mistaken for an official build) |
| Mandatory deps | **Forge + Athenaeum** (unofficial 1.20.1 port, sibling project `C:\Modding\Minecraft\Athenaeum`, D-21) |

## 2. Guiding constraints (from the brief)
- Data-driven first: recipes, tags, loot modifiers, worldgen and custom data registries load from datapacks. Java holds behaviour, not content.
- No GUIs for devices. All processing happens in-world through interaction zones, matching the original.
- No mixins or coremods unless a later DECISION_LOG entry justifies one. None are anticipated.
- Optional integrations are isolated: each one loads only when its mod is present, through `ModList.get().isLoaded(id)`, and only from classes that are never referenced outside `compat.<mod>`.
- Logical-side separation: client classes live under `client/` and register through `DistExecutor` or `@Mod.EventBusSubscriber(value = Dist.CLIENT)`.

## 3. Source layout

```
com.kuroneko87.pyrotech
├── Pyrotech.java                       @Mod entry; wires registries, configs, network, compat bootstrap
│   (no lib/ package: generic infrastructure comes from Athenaeum (D-22): interaction/click zones, tile-data sync,
│    observable inventories, packet service, ModuleManager, DataRegistry<T>, recipe codecs + inheritance engine, StageRequirement)
├── recipe/base/                        Pyrotech timed-recipe bases (MachineRecipeBase etc. were Pyrotech classes in 1.12, not Athenaeum)
├── registry/                           DeferredRegisters per kind (Blocks, Items, BlockEntities, Fluids, Effects, Entities, Sounds,
│                                       RecipeTypes, RecipeSerializers, LootModifiers, LootConditions, Features, CreativeTab)
├── config/                             PyrotechCommonConfig, PyrotechServerConfig, PyrotechClientConfig (ForgeConfigSpec)
├── module/                             Pyrotech's 12 module definitions registered with Athenaeum `ModuleManager` (D-04)
├── network/                            Pyrotech channel via Athenaeum `PacketService.create("pyrotech", …)` + Pyrotech messages
├── content/                            gameplay, grouped like the original modules
│   ├── core/  ignition/  bucket/  storage/  tool/  hunting/  worldgen/
│   └── tech/basic/  tech/machine/  tech/refractory/  tech/bloomery/
│       each: block/ blockentity/ item/ recipe/ event/ (and client/ for BERs, models)
├── data/                               Athenaeum DataRegistry<T> instances: materials, wood_families, fuels, fuel_modifiers, cogs,
│                                       heat_sources, environmental_modifiers, harvest_levels, device_restrictions, inheritance_rules
├── loot/                               GLMs (Dropt replacement) + custom loot conditions
├── inheritance/                        Pyrotech inheritance *rules* fed to Athenaeum's engine (RECIPE_ARCHITECTURE §2.4)
├── api/                                public, stable API (see API_REFERENCE): capabilities, events, registries facade
├── compat/                             one package per optional mod, never referenced from outside
│   ├── jei  jade  top  patchouli  ponder  crafttweaker  kubejs
│   └── sereneseasons  toughasnails  legendarysurvivaloverhaul  thirstwastaken  coldsweat  create  farmersdelight  gamestages
└── datagen/                            data generators (models, blockstates, lang, loot, tags, recipes, GLMs, advancements, worldgen)
```

Gradle source sets: `main` (mod), `api` (published separately as a thin jar for third parties), `datagen` run, and `gametest` (Forge GameTests in a `test` namespace, never shipped).

## 4. Core systems

### 4.1 Registration
`DeferredRegister` + `RegistryObject` for everything. **Every registry object is always registered** whatever the module toggles (D-04). Registry-time options such as tool durability and harvest level come from the *common* config, which Forge loads before registry events. Those options are marked "restart required".

### 4.2 Module gating (Athenaeum `ModuleManager`, D-04/D-22)
- `common.toml → [modules] <id> = true|false` (same 12 ids as `modules.cfg`).
- Disabled module effects: items are hidden from the creative tab and JEI (`IIngredientManager.removeIngredientsAtRuntime`); recipes are skipped through Athenaeum's `athenaeum:module_enabled {mod: pyrotech, module: …}` recipe condition (all 203 original conditional recipes already use this concept); its GLMs, worldgen biome modifiers and features are switched off by condition; its event handlers short-circuit; its blocks refuse interaction.
- Registries remain intact, so worlds stay loadable when a module is toggled.

### 4.3 Interaction framework (provided by Athenaeum A3/A4; Pyrotech defines zones per device)
Athenaeum `docs/ARCHITECTURE.md` §4.6 is authoritative for the framework. Pyrotech-side summary:
- `InteractionZone`: a block-local `AABB` (rotated by `Direction`), a predicate on the held stack and side, a handler (insert/extract/use-tool/bucket/extinguish), and the client-side highlight and quantity text.
- Server authority: `Block#use` / `Block#attack` dispatch on `BlockHitResult#getLocation()`, so no client packet is needed for right-click. The original's left-click "hit" interactions (hammering, chopping) use `Block#attack` plus `PlayerInteractEvent.LeftClickBlock` with a server-side hit-zone resolve.
- Rendering: `RenderHighlightEvent.Block` draws the zone outline, and the BER draws contents and quantity indicators. Behaviour and visuals follow the original 1:1 and are checked against the 1.12 client during M3 (screenshots in TEST_MATRIX).

### 4.4 Block-entity state & sync (Athenaeum tile-data service, A2)
Pyrotech BEs extend Athenaeum's synced BE base, which declares typed `SyncedField`s (ints, floats, stacks, fluid stacks). Dirty fields are sent in `getUpdateTag` / `ClientboundBlockEntityDataPacket`. Every field is saved to NBT, so the complete operational state persists through chunk unload and restart. The current recipe is stored **by recipe ID plus a snapshot of its inputs**, so a recipe removed by `/reload` fails safely: inputs return to their slots and nothing is lost or duplicated.

### 4.5 Data registries (Athenaeum `DataRegistry<T>` framework; Pyrotech owns the types)
- A reloadable `SimpleJsonResourceReloadListener` per type: `data/<ns>/pyrotech/<type>/<id>.json`.
- Semantics: a higher-priority pack replaces the same ID; the `"replace": true|false` field merges list fields; `"disabled": true` removes an entry; a `pyrotech:<type>_removals` list file removes IDs from any namespace.
- Each entry is validated with a codec. Errors name the file, entry ID, field and value, and the entry is skipped rather than crashing.
- Server→client sync uses a login + reload packet carrying only the types clients need (rendering colours, tooltips, JEI).
- CraftTweaker and KubeJS write into the same registry through `DataRegistry#applyScriptedChanges` during the reload event, in this order: datapack → KubeJS → CraftTweaker (documented in KUBEJS_REFERENCE, verified in M9).

### 4.6 Recipes
See RECIPE_ARCHITECTURE.md. All custom processing uses `Recipe<Container>` + `RecipeSerializer` with codec-style JSON, which serves datapacks, CraftTweaker and KubeJS through the same serializer.

### 4.7 Loot (Dropt replacement)
See DROPT_MIGRATION.md. It uses GLMs plus custom loot conditions (`pyrotech:harvester`, `pyrotech:tool_tier`, `pyrotech:empty_hand`, `pyrotech:config_enabled`, `pyrotech:module_enabled`).

### 4.8 Materials & slag (D-03, D-12)
`data/<ns>/pyrotech/materials/<metal>.json` holds the material's forms (`ore`, `raw`, `dust`, `nugget`, `ingot`, `block` as tags), slag colour, bloom yield, processing temperature/time, and which devices accept it. The generic `pyrotech:slag`, `pyrotech:bloom` and `pyrotech:pile_slag` carry the material in NBT and are tinted by the material colour. Bloomery and wither-forge recipes for materials are generated **at recipe-load time** by the inheritance engine from the material registry, so they appear in JEI and can be removed by script.

### 4.9 Networking
One channel `pyrotech:main` (protocol `1`) created through Athenaeum's packet service. Its messages replace the 17 original packets (particles, effects sync, focused capability, marshmallow timestamp, no-hunger indicator, interaction feedback) and add data-registry sync.

### 4.10 Capabilities & API
Pyrotech BEs expose `ForgeCapabilities.ITEM_HANDLER` / `FLUID_HANDLER` with the side rules from the original, so automation (Create, hoppers) works natively and stays configurable per device (automation policy config, D-16). Pyrotech's own capabilities are `pyrotech:airflow_consumer` (public, from the original API) and the player `focused` state.

## 5. Compatibility bootstrap
`compat/CompatManager` holds a table of `{modId, configKey, bootstrapClassName}`. It is evaluated in `FMLCommonSetupEvent` (and the client equivalent), loads each bootstrap through `Class.forName` only when the mod is loaded **and** `compat.<mod>.enabled=true`. Datapack compat content (LSO temperature JSON, Farmer's Delight cutting recipes, Cold Sweat config, Serene Seasons tags) sits under `data/pyrotech/...` with a `forge:mod_loaded` condition, or in tag files using `"required": false` entries, so missing mods never break loading.

## 6. Threading, performance
- No per-tick allocations in BE tickers. Recipe lookup is cached per BE (last recipe plus an input hash) and invalidated on `RecipesUpdatedEvent` / `TagsUpdatedEvent` / data reload.
- No global registry scans at runtime. Wood and ore discovery runs once per reload and is cached.
- Tickers run only on the server unless client animation needs them (a separate client ticker).

## 7. Testing architecture
Forge GameTests (`gametest` source set) run with `runGameTestServer` and cover recipes, interactions, persistence (save/load round-trip), loot modifiers, capability I/O and reload safety. Manual test scripts in TEST_MATRIX cover rendering and integration mods. See TEST_MATRIX.md.

## 8. Build & development environment (D-11, D-21)
Pyrotech consumes Athenaeum through a guarded flat multi-project during development (`../Athenaeum` included when present) and through the published artifact for release builds. See Athenaeum `docs/GRADLE_STRATEGY.md`.
The audit sandbox cannot reach Forge/mod Maven repositories, so **compilation, runClient, runServer and GameTests run on the developer machine** (`C:\Modding\Minecraft\Pyrotech`). Source is authored in the cloud workspace and written into that folder. The developer runs `gradlew build runGameTestServer` and shares the logs. Each milestone's "compile + test" gate depends on that loop.
