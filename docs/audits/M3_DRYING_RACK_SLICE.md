# M3 slice: crude drying rack (first Pyrotech device on Athenaeum A2)

Date: 2026-12-04. Status: **implemented and cloud-checked; GameTests pending on the maintainer's machine; NOT feature-complete**
(player interaction needs Athenaeum A3, rendering needs A4). Athenaeum side: Athenaeum `docs/audits/A2_2_REPORT.md`.
Reference: pyrotech-1.12 @ cf71c26 (`TileDryingRackCrude`, `TileDryingRackBase`, `TileEntityDataWorkerBase`,
`BlockDryingRack`, `CrudeDryingRackRecipe`, `CrudeDryingRackRecipesAdd`, `ModuleTechBasicConfig`).

## 1. Compilation status
| Check | Where | Result |
|---|---|---|
| javac `--release 17 -Xlint:all` main + gametest against Athenaeum A2.2 | cloud | 0 errors, 0 warnings |
| DryingSpeedHarness (bootstrapped vanilla) | cloud | 20/20 PASS |
| PyrotechModulesHarness | cloud | 4/4 PASS |
| Only Athenaeum `api.*` used (no `internal`) | cloud (grep) | yes |
| ForgeGradle build + `verifyReleaseJar` (no gametest content), 16 GameTests (V6), restart run (V6R) | The maintainer's machine, run 20261204-122657 | **PASS**: All 16 required tests passed; `[restart] VERIFIED` |

## 2. Behaviour parity
| 1.12 behaviour | Port | Test |
|---|---|---|
| Block registration, hardness 0.5, resistance 5, wood sound, axe, flammability 150 | `pyrotech:crude_drying_rack` (own id, D-26), same values | GT `rackRegisteredWithBlockEntityAndLootDrop` |
| Hitbox per facing (16×5×5 px at the top of the cell) | `VoxelShape` per facing, outline + collision | manual (§3) |
| Placement: face the clicked block; top/bottom → player facing; copy an adjacent crude rack's facing | `getStateForPlacement` | GT `rackPlacementFacingRules` |
| 1 input + 1 output slot, limit 1 each | `FilteredItemHandler` (input, recipe filter) + `ObservableItemHandler` | GT `rackInputFilterAndLimit` |
| Insertion rule (`getInsertionIndex`) | `insertionIndex(slot, held)` (A3 will call it) | GT `rackInsertionIndexRules` |
| Recipes: Ingredient → ItemStack, `dryTimeTicks`; device duration modifier | `pyrotech:crude_drying` + serializer; `durationTicks()` | GT `rackDefaultRecipesFromDatapack` |
| The 5 default recipes (ore dict → tags) | datapack JSON with module condition | same |
| Timer per slot with fractional carry; negative speed (direct rain) rewinds, clamped | `serverTick` (same arithmetic) | GT `rackDriesInputIntoResult`, harness |
| Speed every 20 ticks, first tick immediate; full 1.12 environment rule | `DryingSpeed` (D-28) | harness 20 checks; GT `rackFireSourceBonus` |
| Persistence: inputs, outputs, `dryTimeTotal`, `dryTimeRemaining`, speed | Athenaeum synced entries + int arrays | GT `rackSaveLoadMidProgress`, `rackRealChunkUnloadReload`, restart (V6R) |
| Client sync: inputs, outputs, speed, progress (≤ every 20 ticks) | `SyncedItemHandler`, `SyncedFloat(…, 20)` | GT `rackUpdateTagCarriesSyncedState` (+ Athenaeum client checks) |
| Breaking drops the rack and its contents | loot table + `ItemHandlers.dropContents` | GT `rackBreakDropsRackAndContents` |
| No item capability (no automation) | read-only unsided view only (D-27) | GT `rackHasNoAutomation` (hoppers above and below) |
| Module `tech.basic` off: hidden, recipes off, behaviour off | tab filter, recipe conditions, ticker idle, no capability | GT `rackModuleDisabledFreezesAndHides` |
| Config: SPEED_MODIFIER, BASE_RECIPE_DURATION_MODIFIER, 11 conditional modifiers | server TOML, 1.12 keys and defaults | review (keys/defaults copied from `ModuleTechBasicConfig`) |
| Biome speeds (CraftTweaker-only map) | `BIOME_SPEEDS` config list (D-28) | harness parsing checks |
| Latent item loss (truncated results, vanished recipe) | fixed (D-27) | GT `rackResultIsNeverTruncated`, `rackKeepsInputWhoseRecipeDisappeared` |

## 3. Manual checks for KuroNeko87 (after the GameTests pass)
Now part of `A2_MULTIPLAYER_CHECK.md` (M1–M5, run together with the multiplayer checks); the list below is kept for reference.
In `runClient` (Pyrotech), creative mode:
1. The Pyrotech tab shows the crude drying rack, straw, plant fibers, dried plant fibers and pulp, with their textures.
2. Place racks against each side of a block: the rack hangs against the clicked block. Place one against another rack: it copies the facing. Placing from the top uses your facing.
3. The outline and collision box match the model.
4. Break with and without an axe (the axe is faster); the rack drops itself.
5. Straw and dried plant fibers burn in a furnace (50 / 15 ticks).

These are not in TEST_MATRIX as passed until run.

## 4. Dependencies on unfinished Athenaeum work (no temporary implementations)
| Dependency | Needed for | Status in this slice |
|---|---|---|
| **A3 click-zone framework** (`InteractionItemStack` successor) | Putting items on the rack and taking them off (right-click, scroll insert/extract), highlight, server re-trace | **Done (A3.5, 2026-12-05):** `use()` forwards to `Interactions.use`; the block entity declares one zone (the rack box, all sides) with an `ItemSlotInteraction` over `[input, output]`, the 1.12 `insertionIndex`, `CreativePolicy.KEEP` (D-30) and `canInteract` = module enabled. Right click, sneak + scroll, outline and server validation come from Athenaeum. GameTests: `CrudeDryingRackInteractionGameTests` (3) |
| **A4 rendering** (`Transform`, BER helpers) | Showing the item on the rack (1.12 transform: offset (0.5, 0.5, 0.15), scale 0.75, rotated by facing) | **Implemented (A4.4):** `CrudeDryingRackBlockEntity.DISPLAY` through Athenaeum's `InteractableRenderer`; `RackRenderHarness` |
| **A4 particles** (`ParticleHelper.spawnProgressParticlesClient`) | Client progress particles every 40 ticks when speed > 0 and an input is present (client config `SHOW_RECIPE_PROGRESSION_PARTICLES`) | **Implemented (A4.4):** `clientTick` + `ProgressParticles`; `pyrotech-client.toml` (D-32); EAST corrected (D-31) |
| JEI / Patchouli / Jade / TOP (M8 compat) | Recipe category, book pages, overlay | Not implemented |
| CraftTweaker / KubeJS (M9) | Script recipes (they already work through the datapack serializer), the biome speed hook | Serializer ready; hook pending |
| GameStages (D-07) | `STAGES_DRYING_RACK_CRUDE` | Pending D-07 |

**Completion (A3_PLAN §8 R11):** *core gameplay complete* once A4 is in and the single post-A4 manual session has checked the following against 1.12; *full feature parity* only after A5 adds GameStages gating (D-07):
- physical interactions (insert, extract, scroll);
- rendering (item transform per facing);
- particles;
- gameplay end to end with a player.

## 5. Materials added with the slice
Straw, plant fibers, dried plant fibers and pulp (needed by the default recipes and the rack's crafting recipe) are registered as plain items with their 1.12 textures and names. Straw and dried plant fibers are fuels (server config `core.FUEL`, 1.12 defaults 50/15). Their own sources (grass drops, pulp from the soaking pot, ...) arrive with their devices; until then they are obtainable in creative only.

**Status 2026-12-05:** A4 closed; the manual session and re-check passed (Athenaeum audits/A4_MANUAL_SESSION.md). The crude drying rack is **core gameplay complete**. Block items show as a 3/4-block cube, as in 1.12 (kept). Full feature parity waits for A5 (GameStages, D-07).

## 6. Full feature parity (A5 closing audit, 2026-12-05)
The crude drying rack is at **full feature parity** with 1.12 Pyrotech, confirmed by the Athenaeum A5 full regression run
20261205-214528 (no failures). The functionality table and the evidence for each row are in Athenaeum `docs/audits/A5_AUDIT.md` §5:
the slice above (§2), interaction (A3), rendering and particles (A4), GameStages gating (A5.2), inheritance into the drying
rack (A5.3), the 1.12 CraftTweaker surface and KubeJS (A5.4), and the JEI category (A5.5). The WAILA/TOP provider, the
Patchouli entries and non-English translations are project-wide presentation features of M8 (FEAT-INFO-OVERLAYS,
FEAT-GUIDEBOOK), recorded for both racks in KNOWN_ISSUES KI-18.

