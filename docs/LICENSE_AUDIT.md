# License Audit

Status: **M0 – complete (pending approval of D-01)** · Last updated: 2026-12-03

## 1. Pinned upstream sources

| Project | Repository | Pinned commit | Nearest tag | License |
|---|---|---|---|---|
| Pyrotech | github.com/codetaylor/pyrotech-1.12 | `cf71c26f8df65b456a708e6c75e888afb16165a4` (2025-03-01) | `1.12.2-1.6.19` (latest release; HEAD == tag) | Apache-2.0 (`LICENSE`, © 2018 Jason Taylor) |
| Athenaeum | github.com/codetaylor/athenaeum-1.12 | `7b7ab6a2709daee86711c7a8145614c74c381d54` (2024-08-16) | `1.12.2-1.19.6` (+2 commits) | Apache-2.0 (© 2017 Jason Taylor) |
| Dropt | github.com/codetaylor/dropt-1.12 | `5f2e3e2f0bded661b7952229b3860c22c04413c7` (2024-06-06) | `1.12.2-1.19.4` (+1 commit) | Apache-2.0 (© 2017 Jason Taylor) |

Pyrotech 1.6.19 declares `required-after:athenaeum@[1.12.2-1.19.5,)` and `required-after:dropt@[1.12.2-1.12.0,)`, so the pinned commits satisfy the original dependency ranges.

Unmodified reference copies are stored in `reference/`: zip archives of each tree, with Pyrotech's full git history in `pyrotech-1.12-history.bundle`.

## 2. Findings

### 2.1 Code
- All three projects are **Apache License 2.0**. Porting, modifying and redistributing is permitted provided we:
  1. ship a copy of the Apache-2.0 license (`LICENSE`),
  2. keep the original copyright notices,
  3. state prominently that files were modified (a `NOTICE` file + header comment on derived files),
  4. do not imply endorsement by the original author.
- Apache-2.0 §6 grants **no trademark rights**. "Pyrotech" is the author's project name. Using it to describe the port is normal practice, but the release must be clearly labelled as an **unofficial port** and must not suggest that codetaylor endorses it (see D-01).
- The upstream README asks people not to *request* ports in the issue tracker. That is a contribution guideline, not a license restriction.
- `docs/cla.md` (the Contributor License Agreement) applies only to contributions submitted upstream. It does not apply to forks.

### 2.2 Assets
- Textures, models, sounds, lang files, the guidebook and advancements live in the same repository and **no separate asset license exists**, so they fall under the repository's Apache-2.0 license. Redistribution is allowed with attribution.
- `assets/*.xcf` source art and `assets/slice-*.jar` are build-time tooling. They will not be shipped.

### 2.3 Third-party code embedded in Pyrotech
| Location | Origin noted in source | Action |
|---|---|---|
| `library/util/Util.java` | "Some stuff from" TinkersConstruct `Util.java` @ 25a0394 (MIT) | Do not copy. Reimplement the small helpers natively. If anything is kept, keep the MIT attribution. |
| `library/blockrenderer/BlockRenderer.java`, `Rendering.java` | "Derived from" elytra/BlockRenderer | Dev-only icon renderer for documentation. **Do not port** (not gameplay). |
| `packer/*` | Texture atlas packer (dev tool) | Do not port. |

### 2.4 Integration targets (compile-time APIs only; nothing copied)
| Mod | License | Constraint on us |
|---|---|---|
| JEI | MIT | none |
| The One Probe | MIT | none |
| CraftTweaker | MIT | none |
| Farmer's Delight | MIT (code) | none for API use |
| Create | MIT code / ARR assets | never copy Create assets into Ponder scenes. Use our own assets. |
| KubeJS | LGPL-3.0 | dynamic linking via optional plugin is fine |
| Jade | CC BY-NC-SA 4.0 | API use only, no code copying |
| Patchouli | CC BY-NC-SA 3.0 | API use only, no code copying |
| Cold Sweat | GPL-3.0 | **compile-only API use, isolated compat package, no code copied**. Optional runtime linking is the common practice. Documented as a known consideration. |
| Serene Seasons, Tough As Nails | All rights reserved | API use only. Do not redistribute their jars (they stay out of `libs/` in git). |
| Legendary Survival Overhaul, Thirst Was Taken | Forge MDK-style license header | Prefer datapack integration (no linking) wherever it is enough |

### 2.5 Dependencies shipped in the jar
None planned. Every integration is optional. No jar-in-jar libraries are needed because Athenaeum and Dropt are being internalized or replaced.

## 3. Required artefacts for release
- `LICENSE` (Apache-2.0 full text)
- `NOTICE`: "Pyrotech – unofficial Minecraft 1.20.1 Forge port by KuroNeko87. Based on Pyrotech for 1.12.2 © 2018 Jason Taylor (codetaylor), Apache-2.0. Includes reimplemented functionality originally provided by Athenaeum and Dropt © 2017 Jason Taylor, Apache-2.0. Modified from the originals."
- `mods.toml` credits: `authors="KuroNeko87"`, `credits` from `mod_credits` (original by codetaylor, port by KuroNeko87). AI assistance is noted in the README only (D-20 amendment, 2026-12-06).
