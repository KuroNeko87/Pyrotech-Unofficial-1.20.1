# M0 Audit: Research & Audit Milestone

Date: 2026-12-03 · Audit for KuroNeko87 (approval pending) · Result: **PASS with one correction applied**

## 1. Changes / additions in this milestone
No game code. Added to the project:

| Area | Files |
|---|---|
| `reference/` | `pyrotech-1.12@cf71c26.zip` (working tree) + `pyrotech-1.12-history.bundle` (full git history; `git clone pyrotech-1.12-history.bundle`), `athenaeum-1.12@7b7ab6a.zip`, `dropt-1.12@5f2e3e2.zip` (with `.git`) – all unmodified |
| `audit/` | 29 inventory files (CSV + JSON): registry, metadata variants, config, recipes, crafting JSON, oredict, Dropt, dependency usage, Athenaeum usage, API, CraftTweaker, integrations, integration targets, interactions, event handlers, packets, worldgen, assets, features, regression checklist, summary |
| `audit/tools/` | 12 extraction/generation scripts + `run_all.sh` / `run_all.py` + `data/` (vanilla 1.20.1, Forge 47 and integration tag lists) + `doc_parts/` |
| `docs/` | BRIEF + the 21 persistent documents required by §19 + `audits/M0_AUDIT.md` |
| root | `.gitignore`, `NOTICE` (draft), `LICENSE` (upstream Apache-2.0 text) |

## 2. Requirement coverage (§22 initial assignment)
| # | Requirement | Evidence | Status |
|---|---|---|---|
| 1 | Acquire & pin source | LICENSE_AUDIT §1; `reference/*.zip` | ✅ |
| 2 | Licensing review | LICENSE_AUDIT | ✅ (D-01 pending) |
| 3 | Inspect tree & dependency declarations | DEPENDENCY_AUDIT §1–2 | ✅ |
| 4 | All required inventories (§4.1 table: 12 kinds) | feature, registry, dependency, configuration, recipe, oredict, Dropt, API, integration, asset, worldgen, interaction (+ events, packets, CT, regressions) | ✅ |
| 5 | Every Athenaeum & Dropt usage | `athenaeum_usage.csv` (97 symbols, 1,189 sites), `dropt_inventory.*` (114 rules) | ✅ |
| 6 | Every oredict registration & lookup | `oredict_inventory.*` (75 keys, 329 refs) | ✅ |
| 7 | All configuration options | `config_inventory.*` (787 + 53 runtime + 4 JSON families) | ✅ |
| 8 | All recipe types & properties | `recipe_inventory.*` (24 registries, full property lists via class hierarchy; 312 crafting JSON; 13 custom serializers) | ✅ |
| 9 | All original compat features | `integration_inventory.csv` (63 entries) | ✅ |
| 10 | Modern Forge replacements | ARCHITECTURE, each migration doc | ✅ |
| 11 | Research integration APIs | `integration_targets.json`, COMPATIBILITY_MATRIX | ✅ (TAN against the 1.20.2 source, D-15) |
| 12 | Feature parity & migration matrices | FEATURE_PARITY_MATRIX, CONFIGURATION/ORE_DICTIONARY/DROPT/ATHENAEUM migrations | ✅ |
| 13 | Architecture proposal | ARCHITECTURE | ✅ awaiting approval |
| 14 | Roadmap | PORTING_ROADMAP (with per-milestone audit procedure) | ✅ |

Inventory entry fields required by §4.1 (tracking ID, source location, behaviour, dependencies, proposed equivalent, status, testing, limitations) are present in the feature inventory. Every other inventory has ID, source location, proposed modern equivalent and status. Testing requirements are defined per milestone in TEST_MATRIX rather than per row, to avoid ~2,000 placeholder cells.

## 3. Verification performed
1. **Determinism:** the full pipeline ran three times. All 29 audit files were byte-identical, except `summary.json` key order, which was fixed and re-verified.
2. **Relocatability:** the pipeline ran in a simulated `C:\Modding\Minecraft\Pyrotech` layout (`audit/tools`, `reference/`) and produced byte-identical inventories and docs.
3. **Independent reconciliation:**
   - Config: a plain regex count (778 fields) reconciles exactly with the parser count (787). The parser additionally expands the two nested `BIOME_MODIFIERS` objects (−2 + 11 = +9).
   - Registry: all 129 blockstate files and 166 item-model files were cross-checked. Every file without a registered object is accounted for by variant/model helpers (rock variants, bucket fluid models, `*_brick_only`, spear charging models, marshmallow-on-stick models, `torch_backup`). No registration is missing.
   - Dropt: 45 direct `list.add(rule())` sites = 40 rules + 5 templates. 27 helper invocations = 16 `addRockDrops` (×4) + 10 `addBlockReplace` + 1 internal delegation → 40 + 64 + 10 = 114. This matches the 26 toggle keys in `ModulePluginDroptConfig`.
   - Recipe registries: 24 `RegistryBuilder<>` sites = 24 inventory rows.
4. **Random spot checks against source:** 25/25 config rows (key, default, line) and 25/25 registry rows (class and line) were verified. Rule group `ore_coal` (5 rules) was compared line-by-line with `PluginDropt.java:697-785`.
5. **Defaults of external libraries:** Dropt `Rule` defaults (REPLACE_ALL / REPEAT / count 1) were read from `dropt-1.12/.../rule/data/Rule.java`.

## 4. Defects found by this audit and fixed
| # | Finding | Fix |
|---|---|---|
| A-1 | DROPT_MIGRATION claimed fortune modifiers were unused. `ore_coal` uses `range(min,max,fortune)` and `weight(w,fortune)`. `dropCount`/`dropStrategy` were captured as feature names only. | Extractor now records `drop_count`, `drop_strategy`, `count_per_fortune`, `weight_per_fortune`; design table gained rolls/unique/fortune rows; KI-12 corrected |
| A-2 (during build) | Constant-name collisions (`Half.NAME` in two slab classes) hid `refractory_brick_slab*` | Resolver now prefers `Outer.Inner.FIELD` keys; re-verified |
| A-3 (during build) | Generic class headers (`class X<T extends Y>`) truncated recipe property chains | Class-header parser skips type parameters; full property lists now captured (e.g. kiln: input, output, timeTicks, failureChance, failureItems) |
| A-4 (during build) | Dropt template rules picked up group-local variables | Variable table restricted to pre-group declarations |

## 5. Known limits of the M0 audit
- Static analysis only: runtime recipe counts (loops/inheritance) are not yet measured (KI-05).
- 4 config maps are filled outside static initializers (KI-09).
- 4 proposed tags are unverified conventions (KI-10).
- TAN signatures need re-verification against the 1.20.1 jar (D-15).

## 6. Decisions required before M1
D-01, D-02, D-04, D-05, D-11 block M1. D-03, D-06…D-10 and D-12…D-20 can be decided during their milestones (see DECISION_LOG).
