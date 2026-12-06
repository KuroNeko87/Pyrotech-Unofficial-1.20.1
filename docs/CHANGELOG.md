# Changelog

## [Unreleased]
### Publication preparation (2026-12-06)
- README added (status, requirements, credits, licence). Published files name only KuroNeko87 and the upstream author; private development notes are kept out of the repository.
- `org.gradle.java.home` removed from gradle.properties (machine-specific): Gradle uses `JAVA_HOME` or the user's own Gradle properties.

### Athenaeum release candidate (2026-12-06; Athenaeum A7.2)
- Depends on Athenaeum `1.20.1-1.0.0-rc.1` (`athenaeum_version_range=[1.20.1-1.0.0-rc.1,1.20.1-2.0.0)` during A7; `[1.20.1-1.0.0,1.20.1-2.0.0)` at the Athenaeum release).
- LICENSE now holds the full Apache License 2.0 text (it held only the boilerplate notice; attribution stays in NOTICE).

### Athenaeum A6 closed (2026-12-06)
- Every Pyrotech step of Athenaeum's full regression 20261206-031727 passes (V5–V9, V13, V14, V7A, P-*, J-*, P-ladder). No Pyrotech code changed in A6.6.

### Ladder and dedicated-server checks (2026-12-06; Athenaeum A6.3, device-verified: P-ladder run 20261205-235618, V7A run 20261206-002027)
- Scripted ladder check (KI-18 item 8): `-Ppyrotech.scripted=server|client` runs a dedicated test server and a scripted client (`gametest/scripted`); the client climbs a column of four drying racks with real movement input, holds with sneak and slides down; the server confirms the height it accepted and that no fall damage was taken (Athenaeum verify step `pyrotech-scripted`, P-ladder).
- `-Ppyrotech.gamestages=true` (with `-Ppyrotech.lifecycle`) adds GameStages and Bookshelf at runtime only, for one dedicated server with every optional mod at once (verify V7A).
### A5 closed (2026-12-05; Athenaeum full regression 20261205-214528)
- The crude drying rack is at **full feature parity** with 1.12 Pyrotech (Athenaeum audits/A5_AUDIT.md §5).
- The drying rack's remaining gaps are listed with their milestones (KNOWN_ISSUES KI-18).
- The release jar check also rejects every A5 test fixture and any bundled optional dependency.
### JEI (2026-12-05; Athenaeum A5.5, device-verified, run 20261205-201655)
- JEI (optional): categories for the crude drying rack and the drying rack with the 1.12 layout (background, animated arrow, mm:ss time), each rack as catalyst, recipes in the order the racks choose them.
- Times include the server's duration modifiers (and the inherited-recipe modifier); a tooltip over the arrow explains the time, names the crude recipe an inherited recipe came from, and gives the time at neutral speed (biome, rain, fire and daylight change the actual time).
- With module `tech.basic` off, JEI shows neither the racks nor their recipes.
### Scripting (2026-12-05; Athenaeum A5.4, device-verified, run 20261205-183649)
- CraftTweaker (optional): `mods.pyrotech.CrudeDryingRack` and `mods.pyrotech.DryingRack` with the 1.12 methods (`addRecipe` with `inherited`, `removeRecipes`, `removeAllRecipes`, `setGameStages`, `setBiomeSpeed`), `mods.pyrotech.Stages`, and `<recipetype:pyrotech:crude_drying>` / `<recipetype:pyrotech:drying>` managers. Inheritance control through `mods.athenaeum.RecipeInheritance`.
- KubeJS (optional, no plugin): `event.custom` recipes with `inherit`, switches, stage requirements and biome speeds through high-priority data.
- Biome speeds can now come from datapacks: `data/<ns>/pyrotech/biome_speeds/<device>.json`.
- Docs: SCRIPTING.md (datapack, KubeJS and CraftTweaker examples; overlap resolution), RECIPE_ID_MIGRATION.md (1.12 → port ids).
### Drying rack and recipe inheritance (2026-12-05; Athenaeum A5.3, verified in runs 20261205-164333 and -171351)
- New block `pyrotech:drying_rack` (1.12 normal drying rack): four independent slots, click the shelf from above, sneak + scroll, items shown on the shelf, progress particles, `stacked` legs when racks are stacked, climbable column (`USE_AS_LADDER`, `CLIMB_SPEED`), stage requirement `pyrotech:drying_rack`. Crafting: sticks, string, a ladder (1.12 pattern).
- Its recipes (`pyrotech:drying`) are the crude rack's, inherited on Athenaeum's engine after datapacks and scripts (ids `pyrotech:crude_drying_rack/<crude id path>`); a crude recipe with `"inherit": false` stays crude-only.
- Config: `DRYING_RACK` in `pyrotech-server.toml` (1.12 keys and defaults: speed 1.35, duration modifiers, ladder, conditional modifiers, biome speeds); `INHERIT_CRUDE_DRYING_RACK_RECIPES` in the new `pyrotech-common.toml` (D-37). Per-world switch: `data/<ns>/athenaeum/recipe_inheritance/crude_drying_rack_to_drying_rack.json`.
- Crude drying recipes accept `"inherit"` (default true, D-35).
### Crude drying rack stage gating (2026-12-05; Athenaeum A5.2, verified in runs 20261205-153137 and -154226)
- With GameStages installed, the rack can be gated by a stage requirement `pyrotech:crude_drying_rack` (datapack `data/<ns>/athenaeum/stage_requirements/crude_drying_rack.json`; the 1.12 script call follows in A5.4). None ships by default; without GameStages nothing changes (1.12). The server decides every click and scroll.

### Recipe infrastructure (2026-12-05; Athenaeum A5.1, verified in Athenaeum run 20261205-142013)
- The crude drying recipe serializer reports errors with the recipe id, the field and the value (Athenaeum `RecipeJson`).
- Recipe search for the racks uses Athenaeum's indexed `RecipeLookup`; when several recipes match one item, the lowest recipe id wins.

### Crude drying rack rendering and particles (2026-12-05; verified in the A4 manual session; rack core gameplay complete)
- The rack shows its item (1.12 transform: (0.5, 0.5, 0.15), scale 0.75, turned with the block), the 1.12 ghost of a held recipe item or the stored item, and the stack size while sneaking, all through Athenaeum's generic renderer (one registration line, `PyrotechClientSetup`).
- Progress particles (green, one every 40 ticks while drying with an input), client-side from synced state. EAST-facing racks now place them like the other facings (D-31; 1.12 had a typo).
- New client config `config/pyrotech-client.toml`: `core.show_recipe_progression_particles` (default true, D-32).
- Harness `RackRenderHarness`: 15 checks against the 1.12 values.

### Crude drying rack interactions (2026-12-05; verified, run 20261205-002820)
- The rack can be used: right click with a recipe item hangs it (input), with any other item it hangs in the output, with an empty hand takes the item; sneak + scroll moves one item. Built entirely on Athenaeum's interaction framework (A3); no rack-specific click code.
- Creative players keep their held stack (D-30). No interaction while the `tech.basic` module is disabled.
- 3 GameTests for the rack's own rules (zone under 4 facings, routing and removal, scroll, creative, module gating, timer start, no block placed against it).

### Crude drying rack slice (2026-12-04; cloud-checked, in-game verification pending)
- `pyrotech:crude_drying_rack` block, block entity, and the `pyrotech:crude_drying` recipe type. The 5 original recipes and the rack's crafting recipe are in the datapack.
- Server config `pyrotech-server.toml`: `tech_basic.CRUDE_DRYING_RACK` (1.12 keys and defaults, plus `BIOME_SPEEDS`) and `core.FUEL` entries for straw and dried plant fibers.
- Items: straw, plant fibers, dried plant fibers, pulp; creative tab.
- Tags: `#pyrotech:drying_rack_fire_sources`, `#minecraft:mineable/axe`.
- `gametest` source set with 16 GameTests; `verifyReleaseJar` rejects GameTest content.
- Not yet usable by players: interaction (A3) and rendering (A4) pending.


### M0 – Research & audit (2026-12-03)
- Pinned upstream: Pyrotech `1.12.2-1.6.19` (cf71c26), Athenaeum `1.12.2-1.19.6+2` (7b7ab6a), Dropt `1.12.2-1.19.4+1` (5f2e3e2), all Apache-2.0.
- Generated machine-readable inventories (`audit/`): registry, configuration, recipes, ore dictionary, Dropt, dependencies, Athenaeum, API, CraftTweaker, integrations, interactions, events, packets, world generation, assets, features, upstream-fix regression checklist.
- Researched 13 integration targets at pinned commits (`audit/integration_targets.json`).
- Wrote the architecture proposal, migration matrices, roadmap and decision log (20 decisions, most awaiting approval).
- No gameplay code written yet.

### Architectural revision (2026-12-03)
- Athenaeum becomes a standalone 1.20.1 library project (`C:\Modding\Minecraft\Athenaeum`) and a mandatory Pyrotech dependency (D-21; D-05 superseded). Responsibility split D-22, M1 redefined D-23.
- ARCHITECTURE, PORTING_ROADMAP, PROJECT_STATUS, DEPENDENCY_AUDIT, KNOWN_ISSUES updated. ATHENAEUM_MIGRATION regenerated with corrected subsystem labels (ZenDoc, recipe helpers).

### M1 scaffold, Athenaeum A1 spike (2026-12-04; code compiles, awaiting Gradle run)
- Gradle project with Forge 47.3.0, Gradle 8.8 and JDK 17:
  - `settings.gradle` includes `../Athenaeum` as `:athenaeum` (Athenaeum GRADLE_STRATEGY Option B);
  - `-Dpyrotech.useMavenAthenaeum=true` switches the build to the published artifact;
  - the `checkToolchain` task guards the shared toolchain values.
- `mods.toml` declares Athenaeum Unofficial as a mandatory dependency.
- `Pyrotech` @Mod entry and `PyrotechModules`: 12 modules on Athenaeum's `ModuleManager`, written to `config/pyrotech/modules.toml` (D-24).
- `tools/harness/PyrotechModulesHarness` (4/4 checks pass in the cloud workspace).

### A1 review round (2026-12-04)
- D-24 approved.
- Dev classpath fix: Athenaeum class folders instead of its reobfuscated jar (D-25).
- `verifyReleaseJar` added to `build`.
- Verification of the scaffold runs through Athenaeum's `tools/verify/verify-a1.ps1`.

