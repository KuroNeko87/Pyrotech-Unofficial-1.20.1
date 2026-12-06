# Decision Log

Format: **ID · Status · Date**, then context, options, recommendation and gameplay impact.
Status values: `PROPOSED` (awaiting approval) · `APPROVED` · `REJECTED` · `SUPERSEDED`.
Work that does not depend on a pending decision continues in the meantime (§20 of the brief).

---

### D-01 · PROPOSED · 2026-12-03 · Mod identity
- **Context:** Apache-2.0 allows the port. It grants no trademark rights to the name "Pyrotech". No official 1.20 port exists (the author ran a campaign for one; nothing has been published).
- **Recommendation:** keep mod ID `pyrotech` and the original registry names, which gives modpack and script familiarity. Display name **"Pyrotech (Unofficial Port)"**. Author: KuroNeko87, crediting codetaylor as the original author (LICENSE_AUDIT §3). Java package `com.kuroneko87.pyrotech`.
- **Risk:** if an official port ever ships, the IDs collide. That is acceptable, and arguably desirable for script compatibility.

### D-02 · PROPOSED · Registry flattening scheme
- **Context:** 83 metadata variants (55 `pyrotech:material:N`, 12 rocks, 4 cobblestones, 4 campfire, 5 pit-kiln and 3 drying-rack state variants).
- **Recommendation:** each `material` variant becomes `pyrotech:<variant>` (e.g. `pyrotech:flint_shard`, `pyrotech:twine`). Rocks become `pyrotech:rock_<type>` (the enum name already includes the `rock_` prefix). Cobblestones become `pyrotech:cobblestone_<type>`. Block-state variants (campfire, kiln pit, drying rack) stay **block-state properties**, not new IDs. Slab doubles disappear (`SlabBlock`). Every mapping is listed in FEATURE_PARITY_MATRIX and in a `legacy_ids.json` used by the config/script migration tool.
- **Impact:** scripts and configs that use `pyrotech:material:N` need the migration table, which is generated automatically.

### D-03 · PROPOSED · Dynamically registered slag / ore-compat content
- **Context:** 1.12 registered one slag item plus one slag-pile block **per detected ore** at startup from JSON. 1.20.1 registries are frozen before datapacks load.
- **Options:** (a) one generic `pyrotech:slag` / `pyrotech:pile_slag` / `pyrotech:bloom` carrying a `material` NBT tag, coloured through tint from the material data registry, fully datapack-reloadable; (b) a startup-time `config/pyrotech/materials.json` read during registration that produces real per-metal items (not reloadable, needs restart); (c) both.
- **Recommendation:** (a). It needs no restart, works with any modded metal through datapacks, and JEI shows variants through subtype interpretation. Option (b) could be added later if per-item IDs are ever needed (e.g. for other mods' recipes).
- **Impact:** slag item IDs change from `pyrotech:slag_<ore>` to `pyrotech:slag{material:...}`. The migration table covers scripts.

### D-04 · PROPOSED · Module disabling
- **Recommendation:** registry objects are always registered. A disabled module hides its items and switches off its recipes, loot, worldgen and behaviour (ARCHITECTURE §4.2). This matches §8 of the brief.

### D-05 · SUPERSEDED by D-21 (2026-12-03) · Athenaeum
- ~~Recommendation: do not port it. Internalize narrow replacements under `pyrotech.lib`.~~ the maintainer's architectural revision replaced this with a standalone Athenaeum port.

### D-06 · PROPOSED · Dropt replacement & harvest-level mapping
- **Recommendation:** GLMs plus custom conditions (DROPT_MIGRATION), with legacy harvest levels mapped onto `TierSortingRegistry` through the data file `harvest_levels.json`. Defaults: 0 = wood/crude, 1 = stone/bone/flint, 2 = iron, 3 = diamond, 4 = netherite/obsidian.

### D-07 · APPROVED (KuroNeko87, 2026-12-05, with Athenaeum A5_PLAN) · GameStages
- **Context:** the original gates 13 devices plus bellows and worktable recipes by stage, configured through CraftTweaker. GameStages has a Forge 1.20.1 build (15.0.2).
- **Recommendation:** keep it as an optional `compat.gamestages` (small, parity-preserving). Restrictions become a data registry `device_restrictions` (`{device, stages[]}`) that any stage provider can satisfy through a tiny `StageProvider` interface. GameStages is the first provider; others (e.g. AStages) can be added later.
- **A5 (2026-12-05, proposed for approval with Athenaeum A5_PLAN):** made concrete. Requirements keyed by device id (`pyrotech:crude_drying_rack`) in `data/<ns>/athenaeum/stage_requirements/`, plus the 1.12 `setGameStages` CraftTweaker call; none ship by default (1.12 default). Without GameStages every player may interact (1.12 behaviour); the server decides.

### D-08 · PROPOSED · Patreon module
- **Context:** it downloads a supporter list from the network and shows cosmetic hothead/hotfoot effects for the original author's patrons.
- **Recommendation:** **remove** it. It has no gameplay effect, makes network calls, and the patrons belong to the original project. This would be a documented deviation.

### D-09 · PROPOSED · Hunting module scope
- **Context:** the brief's checklist does not mention it, but it is a full original module (58 items, carcasses, spears, tanning, 46 config keys).
- **Recommendation:** in scope for parity, scheduled in M6 alongside mechanical systems.

### D-10 · INFO · Artisan Worktables / Waila / Thermal Expansion
- No code references to Artisan Worktables were found. The only mention is a changelog entry about the Artisan Worktables API, so there is nothing to port. Waila becomes Jade. `after:thermalexpansion` was only a load-order hint, so no Thermal integration exists to port.

### D-11 · PROPOSED · Build/test loop
- **Context:** the cloud workspace cannot reach Forge or mod Maven repositories.
- **Recommendation:** source is written into `C:\Modding\Minecraft\Pyrotech`. KuroNeko87 runs `gradlew build`, `runGameTestServer` and `runClient` and shares `logs/latest.log` plus the GameTest report. A milestone is never marked verified without those results.
- *Update 2026-12-04 (same as Athenaeum D-A11):* the cloud workspace also runs a javac pre-check against the maintainer's cached Forge 47.3.0 jars, plus plain-Java harnesses; these are reported separately and never replace the steps above. Toolchain fixed at Forge 47.3.0, Gradle 8.8, JDK 17 at `C:/Modding/Minecraft/jdk`.

### D-12 · PROPOSED · Raw ores in metallurgy
- **Recommendation:** materials declare optional forms (`ore`, `raw`, `raw_block`, `dust`, `crushed`). Bloomery recipes are generated for each present form, with yields configured per form. By default raw ore gives the same bloom yield as the ore block, which preserves 1.12 balance because a raw ore drop replaces the ore item.

### D-13 · PROPOSED · Recipe type IDs
- **Recommendation:** use clean IDs (`pyrotech:pit_kiln` instead of `pyrotech:kiln_pit_recipe`) with a mapping table in RECIPE_ARCHITECTURE. The original IDs belonged to Forge registries, not to recipe JSON, so nothing external relies on them.

### D-14 · PROPOSED · Configuration format & migration
- **Recommendation:** Forge TOML (common/server/client). A Python converter for legacy `.cfg` and JSON files ships in `tools/`. No in-game auto-conversion.

### D-15 · INFO · Tough As Nails API source
- The 1.20.1 source (9.2.0.171) is not on GitHub. The TAN-1.20.2-9.1.x branch was used for research, and signatures must be re-verified against the jar `ToughAsNails-forge-1.20.1-9.2.0.171.jar`. **Action for KuroNeko87:** place that jar (and GlitchCore for 1.20.1) in `libs/` locally. It stays out of git because its license is All Rights Reserved.

### D-16 · PROPOSED · Create integration boundaries
- **Recommendation:** (1) Capabilities give funnels, arms, pipes and so on automatically. (2) Kinetics come from an optional **"Pyrotech Mechanical Adapter"** block registered only when Create is loaded. It converts shaft rotation into Pyrotech cog-equivalent power for the adjacent mechanical device, with configurable stress, minimum and maximum RPM, and a progression gate (off by default until a configurable advancement is earned). (3) Automation policy config per device: `allow_insert`, `allow_extract`, `allow_auto_hammer` (default: same faces as the original hopper/bin rules). (4) No automatic cross-mod recipe inheritance; explicit and configurable only.

### D-17 · PROPOSED · Survival-mod heat model
- **Recommendation:** a single `pyrotech:heat_sources` data registry (block, required state such as `lit=true`, intensity, range) is the source of truth. Each survival-mod compat translates it for its mod: Cold Sweat `BlockTemp`, TAN `IProximityBlockModifier`, LSO temperature-block JSON (generated), FD `heat_sources` tag when lit. Effects are never applied twice because Pyrotech applies none itself; it only feeds each mod's own system.

### D-18 · PROPOSED · Water purity & primitive containers
- **Recommendation:** buckets, tanks and faucets preserve `FluidStack` NBT, so Thirst Was Taken purity and LSO hydration tags travel with the water. No Pyrotech container upgrades purity. The soaking pot and barrel do not purify unless a recipe explicitly outputs purified water. Boiling (if Thirst defines it) only works through that mod's mechanics.

### D-19 · PROPOSED · Serene Seasons & mulched farmland
- **Recommendation:** extra growth ticks from mulched farmland call `BlockState#randomTick`, so Serene Seasons' fertility mixin still applies. Infertile crops never benefit. Optional seasonal drying modifiers are added to `environmental_modifiers`, configurable and off by default.

### D-20 · PROPOSED · Credits and AI disclosure
*Amended (KuroNeko87, 2026-12-06):* AI assistance is mentioned in one short README line only; removed from NOTICE and `mod_credits`; no AI co-author trailers in commits (Athenaeum D-A61).
- **Recommendation:** credit KuroNeko87 as the port author and codetaylor as the original author, and disclose AI assistance, as done for the MFR, Metallurgy and JJ Coin ports.

---

### D-21 · APPROVED (the maintainer's architectural revision, 2026-12-03) · Athenaeum as a standalone mandatory dependency
- Athenaeum is modernized as a separate project (`C:\Modding\Minecraft\Athenaeum`), independently built, versioned and released, and consumed by Pyrotech as a **mandatory** library (mods.toml `mandatory=true`, version range locked to Athenaeum's major version).
- Athenaeum never depends on Pyrotech. Pyrotech-specific gameplay never goes into Athenaeum.
- Dev linkage: guarded flat multi-project with a composite-build spike; release builds use the published artifact (Athenaeum `docs/GRADLE_STRATEGY.md`, D-A03).
- **Unchanged:** Dropt is still replaced by native loot tables, GLMs and datapacks (D-06). All parity, configurability, scripting, compatibility and testing requirements remain in effect.

### D-22 · PROPOSED · Responsibility split between Athenaeum and Pyrotech
| Moves to Athenaeum (generic) | Stays in Pyrotech (gameplay-specific) |
|---|---|
| interaction/click-zone framework + BER helpers | every device's zones, rules and renderers |
| tile-data sync, observable inventories/tanks, packet service | Pyrotech's packets (particles, effects, marshmallow, no-hunger) on its own channel |
| `IModule`/`ModuleManager` + `athenaeum:module_enabled` conditions | Pyrotech's 12 modules and their config keys |
| `DataRegistry<T>` framework | Pyrotech data types (materials, fuels, wood families, cogs, heat sources, …) |
| recipe codecs + inheritance engine | Pyrotech recipe types/serializers and its inheritance rule *data* |
| `StageRequirement` + GameStages adapter | device restriction data |
| JEI helper bases | Pyrotech JEI categories |
| — | Dropt-replacement GLMs and loot conditions (Pyrotech-owned; Athenaeum doesn't need them) |

### D-23 · PROPOSED · Pyrotech M1 redefined
Old M1 ("Foundation" incl. internal `lib/`) becomes **M1 "Foundation + Athenaeum integration"**, run in lock-step with Athenaeum A1–A7 (Athenaeum `docs/ROADMAP.md` §2). Pyrotech work that does not depend on unfinished Athenaeum features (registries for non-device content, configs, tags, datagen, Dropt GLMs, worldgen, recipe types/serializers) proceeds in parallel. Representative devices (crude drying rack → A2, chopping block and shelf → A3/A4, stone-kiln inheritance → A5) validate each Athenaeum milestone as it lands.

### D-24 · APPROVED (KuroNeko87, 2026-12-04) · Module ids on Athenaeum's ModuleManager
- **Original behaviour:** `config/pyrotech/modules.cfg` held 12 booleans: `module.bucket`, `module.hunting`, `module.ignition`, `module.storage`, `module.tech.basic`, `module.tech.bloomery`, `module.tech.machine`, `module.tech.refractory`, `module.tool`, `module.world_gen`, `plugin.dropt` and `plugin.patchouli`. A disabled module was never registered at all. Modules had no hard dependencies on each other: cross-module content checked `isModuleEnabled` where it was used.
- **Replacement (scaffold built):** `PyrotechModules` registers 12 `ModuleSpec`s on Athenaeum's `ModuleManager`. The ids are the 1.12 ids without the `module.` prefix, with one rename: `plugin.dropt` → **`drops`**, since Dropt is replaced by Pyrotech's own loot tables and GLMs (D-06). The config file is `config/pyrotech/modules.toml`. The keys use `_` for `.`, for example `tech_basic` and `plugin_patchouli`. There are no hard dependencies, as in 1.12. Disabling hides content instead of unregistering it (D-04).
- **Impact:** pack makers re-set their toggles once. CONFIGURATION_MIGRATION gains a 1:1 key table (below in that doc).
- **Approval:** approved 2026-12-04 (the hide-not-unregister semantics remain tied to D-04).

### D-25 · INFO · 2026-12-04 · Dev classpath for the sibling Athenaeum
- **Observed (the maintainer's first Gradle run):** `implementation project(':athenaeum')` put Athenaeum's reobfuscated jar on Pyrotech's dev runtime classpath twice. Forge saw three `athenaeum` candidates and chose the source folders by tie-break.
- **Change:** `compileOnly project(':athenaeum')` + `runtimeOnly files(project(':athenaeum').sourceSets.main.output)`. Release and artifact builds (`-Dpyrotech.useMavenAthenaeum=true`) are unaffected.
- **Also added:** `verifyReleaseJar` (part of `build`). It checks that the Pyrotech jar bundles no Athenaeum or test classes, that `mods.toml` is expanded, and that `athenaeum` is a mandatory dependency.
- **Verification:** Athenaeum `tools/verify/verify-a1.ps1`, checks V5, V6 and V9.

### D-26 · APPROVED (KuroNeko87, 2026-12-04) · 2026-12-04 · Crude drying rack gets its own block id (refines D-02)
- **Original:** one block `pyrotech:drying_rack` with `variant=crude|normal|stacked` and meta items 0/1.
- **Obstacle:** in 1.20.1 every placeable variant needs its own item. Two `BlockItem`s for one block break `Block#asItem` (pick-block, `minecraft:block` loot, JEI). Crude and normal racks also differ in block entity, shape, slots, recipes and config.
- **Decision:**
  - `pyrotech:crude_drying_rack` (block + item + block entity), with `facing` as a block-state property;
  - the normal rack stays `pyrotech:drying_rack`, and `stacked` remains its visual state, as D-02 intended;
  - the legacy id table maps `pyrotech:drying_rack:0` → `pyrotech:crude_drying_rack`.
- **Impact:** scripts and configs naming the crude rack by meta use the migration table. Behaviour is unchanged.
- **Approval:** approved by KuroNeko87 on 2026-12-04.

### D-27 · APPROVED (KuroNeko87, 2026-12-04) · 2026-12-04 · Crude drying rack: no automation; item-loss fixes
- **Original:** `TileDryingRackBase` exposes no item capability, so hoppers and pipes cannot touch either rack. ARCHITECTURE §4.10 already says devices keep "the side rules from the original".
- **Decision:** no face exposes a capability. The earlier A2_PLAN line "input from the top, output from below" is withdrawn: it would have added automation the original never had and bypassed the click-zone rules. Only a **read-only unsided** view (Athenaeum D-A21) is exposed, for display mods (Jade/TOP providers later); it cannot change anything. GameTest `rackHasNoAutomation` covers both.
- **Fixes of latent 1.12 item loss (deviations, no balance change):**
  1. a result count above 1 was truncated by the 1-item output slot, and is now placed whole;
  2. an input whose recipe had disappeared (removed by a reload) was deleted on completion, and now moves to the output unchanged;
  3. an unexpectedly occupied output now drops the result instead of losing it;
  4. per-slot timer arrays of the wrong length no longer break loading.
- **Approval:** approved by KuroNeko87 on 2026-12-04.

### D-28 · APPROVED (KuroNeko87, 2026-12-04) · 2026-12-04 · Drying-rack environment rules on 1.20.1
- **Mapping of the 1.12 checks** (pure rule in `DryingSpeed`, cloud-tested against hand-computed 1.12 values):

  | 1.12 check | 1.20.1 equivalent |
  |---|---|
  | `canRain` | precipitation at the rack is `RAIN` |
  | `isHighHumidity` (rainfall > 0.85) | climate `downfall` > 0.85 |
  | `isNether` | `minecraft:the_nether` |
  | BiomeDictionary HOT/DRY/COLD/WET | `#forge:is_hot/is_dry/is_cold/is_wet` |
  | `isRainingAt(up)`, `canSeeSky(up)`, world time window (3000, 9000), 20-tick speed check, float fire-bonus accumulation | unchanged |
- **Fire sources:**
  - 1.12 counted `Blocks.FIRE` plus `isFireSource(world, pos, null)`, which was false for netherrack/magma because the side was null.
  - Forge 1.20.1's `isFireSource` ignores the side and returns true for every `infiniburn` block, so calling it would make netherrack count.
  - Replacement: the block tag `#pyrotech:drying_rack_fire_sources`, defaulting to `#minecraft:fire` (fire and soul fire). Soul fire is the one addition: it is fire in every modern sense. Packs can tune the tag.
- **Explicit biome speeds:** 1.12 filled them from CraftTweaker only. They are now the `BIOME_SPEEDS` list in the server config (`"<biome>=<speed>"`); a CraftTweaker/KubeJS hook can feed the same map in M9.
- **GameStages restriction** (`STAGES_DRYING_RACK_CRUDE`): deferred to D-07.
- **Approval:** approved by KuroNeko87 on 2026-12-04.

### D-29 · INFO · 2026-12-04 · GameTest source set
GameTests and their fixtures (`data/pyrotech/structures/empty.nbt`, two fast `pyrotech:gametest/*` recipes) live in the `gametest` source set. It joins the `pyrotech` mod in dev runs only; the release jar is built from `main`, and `verifyReleaseJar` rejects any `/gametest/` or structure entry. Module disabling is tested through a package-private override in `PyrotechModules`, reached only from the gametest source set (`GameTestAccess`).

### D-30 · APPROVED · 2026-12-04 · Creative mode does not consume inserted items or damage tools
- **Original:** `InteractionItemStack` shrank the held stack on every insertion, also in creative mode.
- **Decision:** follow the vanilla convention: in creative (`Abilities#instabuild`) the held stack is not reduced on insertion, and tool interactions apply no durability damage. Device inventories, processing and sync behave exactly as in survival.
- **Scope:** a Pyrotech choice. Athenaeum's interactions take a creative policy per consumer (A3_PLAN §8 R10); every Pyrotech device sets it to this convention.
- **Survival:** unchanged from 1.12.
- **Alternative:** strict 1.12 parity (one setting).
- **Gameplay impact:** creative only; survival is unchanged.
- **Approval:** approved by KuroNeko87 on 2026-12-04.

### D-31 · APPROVED · 2026-12-05 · Crude rack progress particles: consistent position on EAST
- **Original:** `TileDryingRackCrude#displayProgressParticles` places the particle at x 0.825 − 0.125 = 0.70 for EAST, while NORTH, SOUTH and WEST use the rotation of (0.5, 0.4, 0.25), which gives 0.75 for EAST.
- **Proposal:** use the rotated position (0.75) for every facing, computed by Athenaeum's `ZoneSpace` like the zone and the item. Visual only (5 % of a block).
- **Alternative:** keep 0.70 on EAST.
- **Approval:** approved by KuroNeko87 on 2026-12-05 as a documented visual bug fix (Athenaeum A4_PLAN §7).

### D-32 · APPROVED · 2026-12-05 · Client config file
- **Original:** `ModuleCoreConfig.CLIENT.SHOW_RECIPE_PROGRESSION_PARTICLES` (default true).
- **Proposal:** `config/pyrotech-client.toml`, key `core.show_recipe_progression_particles`, default true; more client options join it as devices arrive. Recorded in CONFIGURATION_MIGRATION when implemented.
- **Approval:** approved by KuroNeko87 on 2026-12-05 (Athenaeum A4_PLAN §7).
- **Implemented:** 2026-12-05 (A4.4): `PyrotechClientConfig`; recorded in CONFIGURATION_MIGRATION (core, CLIENT).

### D-33 · APPROVED · 2026-12-05 · Crude drying rack script surface
- **Original:** `mods.pyrotech.CrudeDryingRack`: `addRecipe(name, output, input, dryTimeTicks, [inherited])`, `removeRecipes(output)`, `removeAllRecipes()`, `setGameStages(stages)`, `setBiomeSpeed(speed, biome|biomes)`.
- **Proposal:** the same typed methods on CraftTweaker 14. Recipe methods build the JSON the serializer reads; the generic `<recipetype:pyrotech:crude_drying>` manager adds `remove`, `removeByName`, `removeByRegex`. `setGameStages` writes the Athenaeum requirement overlay. `setBiomeSpeed` is a per-reload overlay on `BIOME_SPEEDS` (1.12 mutated the config map; the overlay is reset on `/reload`).
- **Approval:** approved by KuroNeko87 on 2026-12-05 (Athenaeum A5_PLAN §7, §9).

### D-34 · APPROVED · 2026-12-05 · Port the drying rack in A5
- **Context:** the inheritance engine needs a real consumer. The 1.12 pair crude drying rack → drying rack is the smallest one and sits on the existing `DryingRackBlockEntityBase` (multi-slot already).
- **Proposal:** port `pyrotech:drying_rack` (4 slots, 1.12 config: speed 1.35, `USE_AS_LADDER`, duration modifier, `INHERIT_CRUDE_DRYING_RACK_RECIPES`, `INHERITED_CRUDE_DRYING_RACK_RECIPE_DURATION_MODIFIER`) with A3 zones, A4 rendering, stages and JEI.
- **Alternative:** defer the engine to the pit kiln / stone kiln pair.
- **Approval:** approved by KuroNeko87 on 2026-12-05 (Athenaeum A5_PLAN §7, §9).

### D-35 · APPROVED · 2026-12-05 · Per-recipe `inherit` flag
- **Context:** 1.12 inherited every built-in recipe, but script-added recipes only when `inherited` was true.
- **Proposal:** recipe JSON field `"inherit"` (default true). The 1.12-style script `addRecipe` writes `false` unless `inherited` is true, so old scripts behave as before.
- **Approval:** approved by KuroNeko87 on 2026-12-05 (Athenaeum A5_PLAN §7, §9).

### D-36 · APPROVED (KuroNeko87, 2026-12-05) · Block items on the rack keep the 1.12 scale
Block items render as a 3/4-block cube on the drying racks, exactly as 1.12 (scale 0.75, display context NONE). Kept for fidelity after the A4 manual session.

### D-37 · APPROVED (KuroNeko87, 2026-12-05) · Inheritance options: switch in COMMON config, durations applied at use
- **Finding:** the first data load of a world happens before Forge loads SERVER configs (`serverconfig/`), so a rule that reads a SERVER value while recipes load fails on that load (Athenaeum reports the rule as FAILED and derives nothing).
- **Decision:** `INHERIT_CRUDE_DRYING_RACK_RECIPES` moves to the new COMMON file `config/pyrotech-common.toml` (same section and key; CONFIGURATION_MIGRATION rule 8); it applies on the next data load (`/reload`). Per-world control stays available through the data switch `data/<ns>/athenaeum/recipe_inheritance/crude_drying_rack_to_drying_rack.json`.
- **Decision:** `INHERITED_CRUDE_DRYING_RACK_RECIPE_DURATION_MODIFIER` and both `BASE_RECIPE_DURATION_MODIFIER`s stay in the server config. An inherited `DryingRecipe` keeps the crude recipe's written time and applies the 1.12 formula `max(1, (int) ((int) (crudeTicks × max(0, inherited)) × base))` with `crudeTicks = max(1, (int) (time × crudeBase))` when used. Same numbers as 1.12; changes apply without a reload.
- **Alternative:** keep the switch in the server config and accept that it is ignored on the first load of every world (rejected: silent misbehaviour).

- **Clarifications (KuroNeko87):** `pyrotech-common.toml` is installation-wide, not per world (documented in CONFIGURATION_MIGRATION rule 8 and docs/SCRIPTING.md §6); per-world control goes through the data switch. JEI must eventually show effective durations including the server config modifiers (Athenaeum A5_PLAN, A5.5).

### D-38 · APPROVED (KuroNeko87, 2026-12-05) · Drying rack recipes follow the final crude recipe set
- **1.12:** inheritance ran once at registry time; CraftTweaker actions ran later, so a crude recipe removed by script stayed in the drying rack, while `DryingRack.removeRecipes(output)` also removed inherited copies.
- **Port:** inheritance runs after datapacks, KubeJS and CraftTweaker on every load (Athenaeum D-A45), so a crude recipe removed or changed by any of them is removed or changed in the drying rack too. To keep a crude-only recipe, add it with `"inherit": false`; to drop an inherited one, `exclude` its source or derived id. The 1.12 `removeRecipes(output)` on the drying rack keeps removing inherited copies (A5.4, through the rule's filter).
- **Ids:** the 1.12 scheme `<source ns>:crude_drying_rack/<source path>`. The port's crude recipes live in `recipes/crude_drying/`, so their inherited ids are `pyrotech:crude_drying_rack/crude_drying/<name>` (1.12: `pyrotech:crude_drying_rack/<name>`); scripts that named 1.12 inherited ids need the folder segment.
- **Overlaps:** when an explicit drying recipe and an inherited one take the same input, the lowest recipe id wins (Athenaeum D-A47); by full id text (A5.4 correction): inherited ids `pyrotech:crude_drying_rack/...` sort before `pyrotech:drying/...`, and other namespaces by their name (`crafttweaker:` before `pyrotech:`). Exclude the inherited one to let the explicit recipe win.
- **Clarifications (KuroNeko87):** the id changes are documented with old → new examples in docs/RECIPE_ID_MIGRATION.md. Replacement by identical id and selection among different ids are documented separately (docs/SCRIPTING.md §5). Lowest-id selection stays; exclusions resolve overlaps; recipe priorities are deferred until a consumer needs them (Athenaeum D-A47).

### D-39 · IMPLEMENTED, accepted with A5.4 (KuroNeko87, 2026-12-05) · Script surface of the drying racks
- `mods.pyrotech.CrudeDryingRack` and `mods.pyrotech.DryingRack` keep the 1.12 methods, names and arguments: `addRecipe(name, output, input, dryTimeTicks, [inherited=false])`, `removeRecipes(output)`, `removeAllRecipes()`, `setGameStages(stages)`, `setBiomeSpeed(speed, biome | biomes[])`; `mods.pyrotech.Stages.and / or / not`. `<recipetype:pyrotech:crude_drying>` and `<recipetype:pyrotech:drying>` are custom managers with CraftTweaker's generic methods plus a typed `addRecipe`.
- Typed `addRecipe` builds the datapack JSON and reads it with the recipe serializer (same validation). Script recipe ids are `crafttweaker:<name>`, as 1.12.
- `DryingRack.removeRecipes` / `removeAllRecipes` keep 1.12's effect on inherited recipes: recorded for the load (`DryingRackScriptRemovals`) and applied by the inheritance rule's filter.
- `setBiomeSpeed` moves from a CraftTweaker-only static map to a data registry `pyrotech:biome_speeds` (`data/<ns>/pyrotech/biome_speeds/<device>.json`), so datapacks and KubeJS can set it too; precedence script > datapack > config `BIOME_SPEEDS`.
- KubeJS: no plugin; recipes through `event.custom` (the `inherit` field included), data through `ServerEvents.highPriorityData`.
- Parity, not literal compatibility: ZenCode syntax; stage arrays hold names or requirements (mix with `StageRequirement.stage`).

### D-40 · APPROVED (KuroNeko87, 2026-12-05; implemented A5.5) · JEI categories of the drying racks
- **Owner:** Pyrotech (`integration.jei`): `PyrotechJeiPlugin`, one shared category class `DryingRackCategory` for both racks (1.12 had two identical classes), and the JEI-free `DryingRackJeiView` that computes what is displayed. No Athenaeum JEI abstraction (Athenaeum D-A44: only when a second consumer needs one).
- **Optional:** JEI is compile-only. Only the plugin and the category refer to the JEI API, and only JEI's `@JeiPlugin` scan loads them; `tools/harness/JeiBoundaryHarness` checks the compiled classes. Runs without JEI (every GameTest run) load nothing from JEI.
- **Recipe set:** the client's synced recipe manager, i.e. the server's final state (datapacks, KubeJS, CraftTweaker, derived recipes). JEI rebuilds after every reload, so removed, excluded and replaced recipes disappear and new ones appear. Recipes are listed in the racks' selection order (Athenaeum `RecipeIds.ORDER`), so the first one shown for an input is the one the rack uses.
- **Durations:** each recipe's own `durationTicks()`, the call the rack makes when an item goes on it: the written or inherited time with the SERVER config duration modifiers (crude base; inherited and drying base for inherited recipes; D-37). SERVER configs reach clients with the login sync, and the label is computed when drawn, so a config change shows without a reload. Format as 1.12 (`ticksToHMS`, mm:ss).
- **Environment kept apart:** the label is the duration at speed 1, as 1.12 showed it. A tooltip over the arrow and label (new in 1.20.1) lists the duration in ticks, the recipe time, each applied duration modifier, the inheritance source of an inherited recipe, a line saying that actual time is the duration divided by the rack's speed (biome, rain, nearby fire, daylight), and the time at the neutral speed `BASE_DERIVED × SPEED_MODIFIER` (for example 1.35 for the drying rack). Colours: duration white, its computation grey, the environment lines grey italic (dark grey was hard to read on JEI's tooltip, screenshot review of run 20261205-201655).
- **Module `tech.basic` off (D-04):** no categories, recipes or catalysts, and the racks are removed from JEI's ingredient list, even if data or scripts add rack recipes.
- **Catalysts:** each rack for its own category, as 1.12.
- **No recipe transfer:** the racks have no menu; items go on with a right click (A3). JEI's transfer button therefore does not appear, which is correct for in-world devices.
- **1.12 presentation kept:** `textures/gui/jei9.png` (82 × 26 background, the 24 × 17 arrow animated over 200 ticks from the left), slot positions, the title key `gui.pyrotech.jei.category.drying.rack` ("Drying") for both racks as in 1.12, dark grey mm:ss under the arrow, the recipe id handed to JEI (`getRegistryName`), which JEI 15 uses for its own recipe-id and mod lines in the output tooltip (1.12 Pyrotech added those lines itself; not checked on screen). The texture is restored from the pinned upstream archive on the maintainer's machine (`tools/restore-upstream-textures.ps1`, KI-16), never sent through the cloud transfer.
- **Verification:** GameTests `JeiViewGameTests` (V6: durations against an independent formula and against a real rack's timer, with non-default modifiers; sources; tooltip lines; order) and the automatic JEI client check (`-Ppyrotech.jei=true`, verify step `pyrotech-jei`, 4 scenarios: identities, order, input and output slots as laid out by JEI, durations, sources, tooltips, catalysts, transfer, through config change, scripts, a test datapack, module off/on and reloads; 4 screenshots per scenario).
