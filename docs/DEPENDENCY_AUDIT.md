# Dependency Audit & Migration Matrix

Status: **M0 – complete**. Machine-readable files: `audit/dependency_usage.csv` (symbol-level, with every importing file), `audit/athenaeum_usage.csv`, `audit/integration_inventory.csv`, `audit/integration_targets.json`.

## 1. Original dependency declaration (`Reference.DEPENDENCIES`)
`required-after:dropt; required-after:athenaeum; after:patchouli; after:crafttweaker; after:jei; after:gamestages; after:thermalexpansion; after:theoneprobe; after:waila`

Build-time (`project.gradle`): Athenaeum and Dropt as sibling Gradle projects, HWYLA 1.8.26-B41, TheOneProbe 1.12-1.4.28-17, Patchouli 1.0-20.108, plus CraftTweaker/JEI/GameStages from libs.

## 2. Usage totals (import sites)

| Dependency | Distinct symbols | Import sites | Type |
|---|---|---|---|
| Athenaeum | 97 | 1,189 | required library |
| JEI | 25 | 175 | optional |
| The One Probe | 9 | 145 | optional |
| CraftTweaker (+ ZenScript annotations) | 17 | 249 | optional |
| Waila/HWYLA | 5 | 76 | optional |
| Patchouli | 12 | 54 | optional (book given at start by config) |
| Dropt | 3 | 3 | required (rules in one class) |
| GameStages (+ Bookshelf) | 3 | 3 (+ Athenaeum `Stages` helper used in 61 sites) | optional |
| Trove (gnu.trove, via Forge 1.12) | 2 | 2 | transitive |
| Artisan Worktables, Thermal Expansion | 0 | 0 | none (load-order hint only) |

## 3. Migration matrix

| Original dependency | Original functionality | Source refs | Proposed replacement | Required work | Parity risks | Testing strategy |
|---|---|---|---|---|---|---|
| **Athenaeum** | registration, module system, interaction framework, tile data sync, observable inventories, packets, recipe bases, item-string parser, tool helpers, `EnumMaterial` tool materials, JSON config initializer, GameStages helper, MTLib helpers | 379 files (see ATHENAEUM_MIGRATION) | **Standalone Athenaeum 1.20.1 port (mandatory dependency, D-21)** + native Forge where Athenaeum classifies 'Replace with native' | Very high, tracked in the Athenaeum project (A1–A7, ≈23–33 sessions) | Interaction feel (zones, highlights, quantity indicators); sync edge cases | GameTests per device; side-by-side visual comparison with the 1.12 client |
| **Dropt** | 114 rules / 26 groups: tool-gated, harvest-level-gated and explosion-gated drops; block replacement | `PluginDropt.java` | GLMs + 5 custom loot conditions, datapack-overridable | Medium | Harvest-level semantics; weighted-empty selection | Loot GameTests per group, using a tool-tier matrix |
| **Patchouli** | Guidebook, 26 processors, book on first join | `plugin/patchouli` (33 files) + 1,185 resource files | Patchouli 1.20.1 | High (content volume, image references) | Missing recipe pages if processors aren't rewritten | Open every entry; recipe-page resolution test |
| **CraftTweaker** | 47 Zen classes / 183 methods | `*/plugin/crafttweaker` | CT 14 recipe managers + data-registry managers | High | Method parity | Script fixture per method |
| **JEI** | Categories for all devices | 8 plugin dirs | JEI 15 plugin | Medium | Fuel/heat/airflow info display | Visual + `/jei` lookups |
| **Waila/HWYLA** | Progress, contents, fuel tooltips | 12 files | Jade 11 plugin | Medium | Server-side data | Visual |
| **TOP** | Same as Waila | 8 dirs | TOP 10 (InterModComms) | Medium | — | Visual |
| **GameStages** | Device and worktable restrictions | `plugin/gamestages` + Athenaeum `Stages` | Optional compat (D-07) | Low | — | Stage on/off test |

## 4. New optional integrations (not in original)
KubeJS, Create (+Ponder), Farmer's Delight, Serene Seasons, Tough As Nails, Legendary Survival Overhaul, Thirst Was Taken, Cold Sweat. Pinned versions, licenses and integration points: `audit/integration_targets.json`, summarized in COMPATIBILITY_MATRIX.md.

## 5. Pinned versions (verify against Maven on the build machine in M1)
| Mod | Pin | Source commit inspected |
|---|---|---|
| JEI | 15.x for 1.20.1 (spec 15.75.0) | `1.20.1` branch |
| Jade | 11.13.3 | `1.20-forge` d7a9e1d |
| The One Probe | 1.20.1-10.0.5 | `1.20` 2941fb3 |
| Patchouli | 1.20.1-86 | `1.20.1` 1a3eb97 |
| CraftTweaker | 14.0.x | `1.20.1` f632019 |
| KubeJS | 2001.6.5 | `2001` ba14254 |
| Create | 6.0.8 (Ponder 1.0.91, Flywheel 1.0.6) | `mc1.20.1/dev` 5881242 |
| Farmer's Delight | 1.3.4 (1.20.1) | `1.20` e854d56 |
| Serene Seasons | 1.20.1 line (GlitchCore 0.0.1.1) | `1.20.1` 61df18c |
| Tough As Nails | 9.2.0.171 jar (source: TAN-1.20.2-9.1.x) | see D-15 |
| Legendary Survival Overhaul | 2.4.7 | `1.20.1` 165960e |
| Thirst Was Taken | 1.20.1-1.3.15 | `1.20.1` 3f280b1 |
| Cold Sweat | 2.4.5 | `1.20.1-FG` 2ceddae |

Note: the JEI repository's `1.20` branch is actually Minecraft 1.20.6. The `1.20.1` branch is the correct one.


## 6. Revision 2026-12-03
Athenaeum moved from 'internalize' to 'standalone mandatory dependency' (D-21). Its own audit (`C:\Modding\Minecraft\Athenaeum\docs`) supersedes the Athenaeum rows here for classification and delivery. A0 also corrected two M0 labels: the `tools` package is ZenDoc (CraftTweaker documentation annotations), not tool helpers, and the `recipe` package holds ingredient/output helpers, not timed-recipe bases.
