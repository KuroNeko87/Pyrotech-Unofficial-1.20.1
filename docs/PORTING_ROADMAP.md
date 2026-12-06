# Porting Roadmap

Every milestone ends with a **milestone audit** (`docs/audits/Mx_AUDIT.md`), as KuroNeko87 requested, before the next milestone begins. The audit:
1. Diffs the milestone's changes (`git diff --stat` from the milestone's start tag) and lists every file added or changed.
2. Re-checks each touched inventory row against the original source: status, implementation location, and any deviation.
3. Confirms that the config, tag, loot and recipe mappings implemented in the milestone match the migration documents, or records the change.
4. Records executed tests and their results from the maintainer's machine. Nothing unexecuted is marked passed.
5. Lists new risks, decisions needed, and anything carried forward.
6. Tags the repo `mX-complete` once KuroNeko87 approves.

Complexity scale: S (≤1 session) · M (2–4) · L (5–10) · XL (10+ sessions). Estimates are relative effort, not calendar time.

| Milestone | Scope | Key inventory IDs | Complexity | Depends on |
|---|---|---|---|---|
| **M0** Research & audit | inventories, matrices, architecture, roadmap | all | done | — |
| **M1** Foundation + Athenaeum integration (revised, D-23) | Gradle project consuming Athenaeum (flat multi-project dev / Maven release), mods.toml (`athenaeum` mandatory), configs from the 787-key inventory, Pyrotech module definitions on Athenaeum `ModuleManager`, registries + flattening for non-device content, tags, datagen, Dropt-replacement GLMs, recipe types/serializers; **run in lock-step with Athenaeum A1–A7**, validating each with a representative device (crude drying rack → A2, chopping block + shelf → A3/A4, stone-kiln inheritance → A5) | ATH-*, D-04, D-21…D-23 | **L** (Pyrotech side; Athenaeum effort tracked in its own roadmap) | D-01, D-02, D-04, D-11, D-A01…D-A05 approved |
| **M2** Primitive survival | rocks + entities, flattening, materials, crude/bone/flint/stone/obsidian/quartz/redstone tools, hammers, tiers, Dropt replacement (114 rules), ignition items, torches, lamp, campfire + 5 effects + marshmallows, chopping block, food/berries/wines, building blocks, worldgen | FEAT-ROCKS…FEAT-WORLDGEN, DRT-*, WG-* | **XL** | M1 |
| **M3** Basic processing | drying (crude/normal), soaking pot, pit kiln, pit burn/active pile/tar, compacting bin, compost/mulch/mulched farmland, worktables, anvils, barrel | FEAT-DRYING…FEAT-BARREL, RCP-* | **XL** | M1, M2 |
| **M4** Storage & fluids | crates, shelves, stashes, wood rack, bags, buckets, tanks, faucets, capabilities, purity-preserving fluid NBT | FEAT-STORAGE, FEAT-BUCKETS, FEAT-TANKS-FAUCETS | **L** | M1 |
| **M5** Advanced processing & metallurgy | stone/brick kiln, oven, sawmill, crucible; bellows/airflow capability; bloomery, wither forge, blooms, slag (D-03), tongs, materials registry (D-12), fuel modifiers | FEAT-STONE-MACHINES, FEAT-BELLOWS-AIRFLOW, FEAT-BLOOMERY, FEAT-ORE-COMPAT | **XL** | M3, M4 |
| **M6** Mechanical + hunting | mechanical hopper, compacting bin, mulch spreader, trip hammer, cogs; hunting module (knives, spears, arrows, carcasses, butcher's block, pelts, tanning rack, leather kits) | FEAT-MECHANICAL, FEAT-HUNTING | **L** | M3, M5 |
| **M7** Data-driven completion | finalize every data registry, inheritance rules as data, reload safety, validation messages, schemas, 11 example datapacks, legacy config converter | DATAPACK_REFERENCE | **L** | M2–M6 |
| **M8** Presentation & docs | rendering parity pass, animations, sounds, particles, 33 advancements, JEI, Jade, TOP, Patchouli book (1,185 files, 5 languages) | FEAT-ADVANCEMENTS, FEAT-GUIDEBOOK, FEAT-JEI, FEAT-INFO-OVERLAYS | **XL** | M7 |
| **M9** Scripting | CraftTweaker (47 classes / 183 methods → managers), KubeJS schemas & bindings, GameStages (D-07), migration docs, script fixtures | CT-*, FEAT-CT, FEAT-GAMESTAGES | **L** | M7 |
| **M10** Survival integrations | Serene Seasons, Tough As Nails, LSO, Thirst Was Taken, Cold Sweat; heat-source data (D-17); purity (D-18) | COMPATIBILITY_MATRIX | **M–L** | M4, M5, M7 |
| **M11** Tech & food integrations | Create (capabilities, adapter D-16, Ponder for 12 devices), Farmer's Delight, cross-mod inheritance rules | COMPATIBILITY_MATRIX | **L** | M6, M7 |
| **M12** Final validation | parity, config, dependency and compatibility audits; performance; multiplayer + dedicated server; exploit suite; regression checklist (185 fixes); docs; reproducible release build | TEST_MATRIX | **L** | all |

Ordering note (from the brief): the data architecture (`lib/data`, recipe codecs, module gating) is built in **M1**. M7 completes and validates it.

Progress (2026-12-05): M3 drying: the crude drying rack is at full feature parity and the drying rack is ported with its remaining gaps assigned to M2, M5, M8 and M12 (KI-18), both delivered through Athenaeum A2–A5 (closed, run 20261205-214528).

## Coordinated schedule with Athenaeum
The step-by-step lock-step plan lives in Athenaeum `docs/ROADMAP.md` §2. Rule: any Athenaeum gap found while porting Pyrotech becomes an Athenaeum release in a coordinated change set (new API: minor release; fix: patch release), never a workaround inside Pyrotech.

**After Athenaeum 1.0.0 (A7.5 transition review, docs/ATHENAEUM_REUSE.md):** Pyrotech depends on `[1.20.1-1.0.0,1.20.1-2.0.0)` and raises the lower bound only when it needs a later Athenaeum release. Every Athenaeum 1.12 class Pyrotech used has a disposition; five gaps remain, each assigned to its first consumer: `LIFOStackHandler` (campfire, M2), `DynamicStackHandler` (compost bin, compacting bin, M3), `LargeDynamicStackHandler` (pit kiln, pit ash, M3), fluid-container zones (`InteractionBucketBase`; soaking pot, barrel, M3) and `LargeDynamicItemLimitedStackHandler` (bags, M4). Each is designed and released in Athenaeum when that device is ported. Pyrotech's progress is no longer gated by Athenaeum milestones: M2 can start except for the campfire, which waits for the first gap release.

## Suggested task breakdown for M1 (revised)
1. Athenaeum A1 + Gradle spike (both projects build, both mods load in `runClient`).
2. Pyrotech Gradle project + mods.toml + configs (all 787 keys, defaults preserved) + module definitions on Athenaeum.
3. Registries, flattening (D-02), tags, datagen for non-device content; Dropt GLMs + loot GameTests.
4. Recipe types + serializers for M3 devices (pure data; no BE yet).
5. Device slices as Athenaeum milestones land (drying rack, chopping block, shelf, kiln inheritance).
6. M1 audit (with Athenaeum A-audits referenced).
