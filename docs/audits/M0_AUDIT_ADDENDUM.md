# M0 Audit Addendum: Architectural Revision (2026-12-03)

Trigger: The maintainer's "Architectural Revision: Standalone Athenaeum Port" brief (Athenaeum `docs/BRIEF.md`).

## Changes to Pyrotech documents
| Document | Change |
|---|---|
| DECISION_LOG | D-05 superseded; D-21 (standalone Athenaeum, approved by brief), D-22 (responsibility split), D-23 (M1 redefined) added |
| ARCHITECTURE | Mandatory deps now Forge + Athenaeum; `lib/` package removed; §4.2–4.5, 4.9 and §8 point to Athenaeum |
| PORTING_ROADMAP | M1 → "Foundation + Athenaeum integration", lock-step with A1–A7; revised M1 task list |
| RECIPE_ARCHITECTURE | Inheritance engine provided by Athenaeum; Pyrotech supplies rule data |
| ATHENAEUM_MIGRATION (generated) | Header points to the Athenaeum project as authoritative; subsystem labels corrected |
| DEPENDENCY_AUDIT, KNOWN_ISSUES (KI-02/03 cross-referenced, KI-13 added), PROJECT_STATUS, CHANGELOG | updated |

## Corrections to M0 found during Athenaeum A0
1. Athenaeum `tools` package = **ZenDoc CraftTweaker documentation annotations** (85 Pyrotech import sites), not "tool type helpers". Modern target: CraftTweaker 14 native documentation annotations.
2. Athenaeum `recipe` package = CompoundIngredient / single-output interfaces / fluid ingredient, not "timed recipe bases". The timed-recipe bases (`MachineRecipeBase`, …) are Pyrotech's own classes.
3. "97 distinct classes" in ATHENAEUM_MIGRATION is 97 *symbols* = 96 classes (`ModelRegistrationHelper` imported twice).

All inventories were regenerated after the corrections. The pipeline is still deterministic and every audit CSV is unchanged apart from the Athenaeum subsystem labels in `athenaeum_usage.csv` and `deps_api_compat.json`, and the doc text.

## Unchanged
The Dropt replacement design (D-06); all parity, configurability, scripting, compatibility and testing requirements.
