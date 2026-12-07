# Project Status

**Athenaeum 1.0.0 (2026-12-06):** Pyrotech depends on Athenaeum `[1.20.1-1.0.0,1.20.1-2.0.0)`; built and smoke-tested against the 1.20.1-1.0.0 release artifacts on clean production servers (Athenaeum run 20261206-211133). Next: M2 per PORTING_ROADMAP; the five Athenaeum gaps follow their first consumers (docs/ATHENAEUM_REUSE.md).

**Last verified state (2026-12-04 10:45):** the M1 scaffold is fully verified on the maintainer's machine, together with Athenaeum A1 (Athenaeum run 20261204-103338: sibling and published-jar builds, dev runtime, dedicated server, client). Recipe inheritance ordering is verified (KI-02 resolved). Next: Athenaeum A2, with the crude drying rack as Pyrotech's first consumer (Athenaeum A2_PLAN §3), then M1a content.

| Milestone | Status | Audit |
|---|---|---|
| M0 Research & audit | ✅ complete | docs/audits/M0_AUDIT.md |
| M1 Foundation + Athenaeum integration | 🟡 scaffold ✅ verified (V5–V9); then M1a content | docs/audits/M1_SCAFFOLD_AUDIT.md (+ §6 addendum) |
| M3 slice: crude drying rack on Athenaeum A2 | ✅ D-26–D-28 approved; 16/16 GameTests + restart pass (run 20261204-143226); textures restored (KI-16), manual + multiplayer checks done (docs/audits/A2_MULTIPLAYER_CHECK.md); **not feature-complete** (A3 interaction, A4 rendering). Rack interactions wired through Athenaeum A3 (verified; A3 closed 2026-12-05, full regression run 20261205-003310 18/18 PASS); rendering (A4.4, 2026-12-05): rack item, ghost, quantity text and progress particles implemented and cloud-checked (RackRenderHarness 15/15; D-31, D-32 approved and implemented); confirmed in the A4 manual session (2026-12-05). **Core gameplay complete** (A4 closed and accepted 2026-12-05; block items keep the 1.12 scale, D-36); full parity after A5: gating, script surface, JEI, inheritance into the drying rack (Athenaeum A5_PLAN.md proposed; D-07, D-33–D-35). D-30 approved. ✅ **Full feature parity reached** (A5 closed 2026-12-05, run 20261205-214528; Athenaeum audits/A5_AUDIT.md §5) | docs/audits/M3_DRYING_RACK_SLICE.md |
| A5.3: drying rack + recipe inheritance | ✅ verified (runs 20261205-164333, -171351; V6 28/28): `pyrotech:drying_rack` (4 slots, ladder, gating, A3/A4), rule crude → drying on Athenaeum's engine (D-34, D-35, D-37, D-38); 8 GameTests. Parity gaps: KI-18 | docs/TEST_MATRIX.md |
| A5.4: scripting (CraftTweaker, KubeJS, datapacks) | ✅ code complete, device-verified: 1.12 CraftTweaker surface for both racks (D-39), KubeJS without a plugin, biome speed data, docs/SCRIPTING.md + RECIPE_ID_MIGRATION.md; scripting walkthrough in 4 scenarios; device-verified (run 20261205-183649: all steps PASS); accepted 2026-12-05 | docs/TEST_MATRIX.md |
| A5.5: JEI categories (crude and drying racks) | ✅ code complete: Pyrotech-owned plugin and category (D-40), 1.12 layout and texture, effective durations with SERVER modifiers, environment in the tooltip, module visibility, no transfer; `JeiViewGameTests`, automatic JEI client check (4 scenarios, screenshots); device-verified (runs 20261205-201655, -202844); accepted 2026-12-05, D-40 approved | docs/TEST_MATRIX.md |
| A5.6: closing audit | ✅ complete (Athenaeum full regression 20261205-214528, no failures): **crude drying rack at full feature parity**; drying rack gaps with milestones in KI-18 | Athenaeum docs/audits/A5_AUDIT.md |
| Athenaeum A6 (API validation, tests, servers) | ✅ closed 2026-12-06: scripted ladder check (P-ladder, KI-18 item 8), dedicated server with every optional mod (V7A); every Pyrotech check of the full regression 20261206-031727 passes | Athenaeum docs/audits/A6_AUDIT.md |
| M2–M12 | not started | — |

## What exists
- `reference/`: unmodified upstream archives (Pyrotech, Athenaeum, Dropt) with git history.
- `audit/` and `docs/`: the M0 inventories and project documents.
- **Gradle project:**
  - `settings.gradle` includes `../Athenaeum` as `:athenaeum`;
  - `build.gradle` has the `checkToolchain` task, runs that load both mods, and the mavenLocal fallback;
  - `gradle.properties` holds the same toolchain values as Athenaeum.
- **Source:** `src/main` contains `com.kuroneko87.pyrotech.Pyrotech` (@Mod `pyrotech`) and `PyrotechModules` (12 modules on Athenaeum's `ModuleManager`, D-24). Athenaeum is declared mandatory in `mods.toml`.
- **Tools:** `tools/harness/PyrotechModulesHarness` (4/4 pass, cloud) and `tools/write_empty_structure.py` (GameTest templates).

## First content (2026-12-04)
- **Crude drying rack** (`pyrotech:crude_drying_rack`):
  - block, block entity, `pyrotech:crude_drying` recipe type + serializer;
  - the 5 default recipes and its crafting recipe as datapack JSON with module conditions;
  - server config (1.12 keys and defaults);
  - drying logic, persistence, sync, read-only unsided capability, module gating.
- **Core materials:** straw, plant fibers, dried plant fibers and pulp (D-02 flattened ids); straw and dried fibers burn as fuel (server config).
- **Creative tab:** `pyrotech:main`.
- **Gradle:** `gametest` source set (D-29) with 16 GameTests.

## Not yet
- **Crude drying rack:**
  - JEI/Patchouli/Jade, CraftTweaker/KubeJS biome-speed hooks, GameStages (D-07).
- **Other content:** M1a (configs, registries for all non-device content, datagen, tags, GLMs, worldgen).

## Next actions
1. KuroNeko87 runs Athenaeum A1_AUDIT §5 (S1–S12) and pastes the results.
2. KuroNeko87 reviews the PROPOSED decisions:
   - Pyrotech D-01, D-02 and D-04 (D-24 approved);
   - Athenaeum D-A04 and D-A06 to D-A14.
3. M1a: configs from the 787-key inventory, registries for all non-device content, flattening, datagen, tags, Dropt-replacement GLMs and worldgen (PORTING_ROADMAP).
4. KuroNeko87 places `ToughAsNails-forge-1.20.1-9.2.0.171.jar` (and its GlitchCore jar) in `libs/` before M10 (D-15).

## Headline numbers (from `audit/summary.json`)

| Item | Count |
|---|---|
| Java files | 961 (+5 API) |
| Lines | 108,637 |
| Resources | 2,744 |
| Blocks / items / block-entity types | 107 / 290 / 70 |
| Config entries | 787 |
| Recipe registries | 24 |
| Dropt rules | 114 |
| Athenaeum symbols / import sites | 97 / 1,189 |
| CraftTweaker methods | 183 |
| Upstream fixes to guard | 185 |
