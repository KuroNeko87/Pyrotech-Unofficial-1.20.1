# Public API Reference

Status: **M0 – original API inventoried; modern API proposed (implemented in M7 alongside data registries)**. Inventory: `audit/api_inventory.csv`.

## 1. Original public API (1.12.2, `src/api`, `@API(owner="pyrotech", apiVersion="2")`)
| Symbol | Purpose |
|---|---|
| `PyrotechAPI.registerHammer(Item, int harvestLevel)` | Third-party hammers for worktable, anvil and compacting |
| `IAirflowConsumerCapability.consumeAirflow(float, boolean simulate)` | Capability that bellows push into (combustion machines, bloomery) |
| Internal capabilities | `CapabilityFocused` (player), `CapabilitySpear` (entity) |
| Posted events | 2 (see `api_inventory.csv`) |
| CraftTweaker | the de facto modpack API (CRAFTTWEAKER_REFERENCE) |

## 2. Proposed 1.20.1 API (`com.kuroneko87.pyrotech.api`, also a separate `-api` jar)
| Extension point | Form | Preferred alternative for packs |
|---|---|---|
| Hammers | tag `pyrotech:tools/hammers` + `ToolAction pyrotech:hammer`; tier from item Tier | Tag only |
| Airflow | `Capability<IAirflowConsumer>` `pyrotech:airflow_consumer`; `IAirflowProducer` helper | — |
| Heat sources | `HeatSourceRegistry` read access + `heat_sources` data | Datapack |
| Fuels / fuel modifiers | data registries; `PyrotechFuels#getBurnTime(stack, device)` | Datapack |
| Materials | `MaterialRegistry` read access; `MaterialDefinition` record | Datapack |
| Mechanical devices | `ICogProvider` capability for cog-driven devices; cog data registry | Datapack |
| Device interactions | `DeviceInteractionEvent` (cancellable, server) | — |
| Environmental modifiers | `EnvironmentalModifierEvent` for drying/processing speed | Datapack |
| Recipe inspection | the `PyrotechRecipeTypes` constants; standard `RecipeManager` | — |
| Item/fluid handling | standard Forge capabilities on every BE | — |

Stability promise: only `api.*` is public. Everything else may change between versions.
