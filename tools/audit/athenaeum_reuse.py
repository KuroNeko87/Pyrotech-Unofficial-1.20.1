"""Pyrotech A7.5 (Athenaeum transition review): which Athenaeum 1.20.1 components each 1.12 device reuses, and its gaps.

Reads the Pyrotech 1.12.2 sources (imports of com.codetaylor.mc.athenaeum.*) and Athenaeum's audit/ath_status.csv
(one disposition per 1.12 Athenaeum class) and prints the device table of docs/ATHENAEUM_REUSE.md.
Usage: python3 athenaeum_reuse.py <pyrotech-1.12 src dir> <Athenaeum audit/ath_status.csv>
"""
import collections
import csv
import os
import re
import sys

SRC, STATUS = sys.argv[1], sys.argv[2]
ST = {(r["package"], r["class"]): r for r in csv.DictReader(open(STATUS, encoding="utf-8"))}

# Pyrotech milestone per 1.12 module (docs/PORTING_ROADMAP.md); device-level exceptions below.
MODULE_MS = {"core": "M2", "tool": "M2", "ignition": "M2", "worldgen": "M2", "tech/basic": "M3", "tech/refractory": "M3",
             "storage": "M4", "bucket": "M4", "tech/bloomery": "M5", "tech/machine": "M5", "hunting": "M6"}
DEVICE_MS = {"Campfire": "M2", "ChoppingBlock": "M2", "Igniter": "M2", "LampOil": "M2", "Torch": "M2",
             "CompactingBin": "M3", "DryingRackCrude": "M3 (ported)", "DryingRack": "M3 (ported)",
             "MechanicalBellows": "M6", "MechanicalCompactingBin": "M6", "MechanicalHopper": "M6", "MechanicalMulchSpreader": "M6",
             "TripHammer": "M6", "Cog": "M6", "TanningRack": "M6", "Bellows": "M5"}


# Public Athenaeum 1.0.0 type names (api/athenaeum-1.0.0.api plus the experimental types).
ATH_TYPES = set("""BlockEntitySync CapabilityLayout CombinedItemHandler DataEntry DataRegistry DataReloads DisplayTransform FilteredItemHandler FluidAccess IIntegrationPlugin IModule IRecipePostProcessor ISyncedData ISyncedDataHost InheritanceReport InheritanceRule InheritanceSwitch IntegrationContext IntegrationLoader Interactable InteractableRenderer Interaction InteractionContext InteractionEvent InteractionLayout InteractionType InteractionZone Interactions ItemAccess ItemFilter ItemHandlers ItemSlotInteraction LargeItemHandler LargeStacks ManagedCapabilities ModuleConditions ModuleManager ModuleSpec ObservableFluidTank ObservableItemHandler PartialBlocks ProgressParticles RecipeIds RecipeInheritance RecipeJson RecipeLookup RecipePostProcessContext RecipePostProcessors RegistryBundle RelativeSide ScriptAction StageProvider StageRequirement Stages SyncedBlockEntity SyncedBoolean SyncedDataBase SyncedDataSet SyncedEnum SyncedFloat SyncedFluidTank SyncedInt SyncedItemHandler SyncedItemStack SyncedString Transform ZenRecipeInheritance ZenStageRequirement ZenStageRequirements ZoneHit ZoneRenderer ZoneRenderers ZoneSpace""".split())
EXPERIMENTAL = {"SyncedFluidTank", "FluidAccess", "ObservableFluidTank", "LargeItemHandler", "LargeStacks", "ZoneRenderer",
                "ZoneRenderers", "BlockEntitySync"}


def api_types(rep):
    """Athenaeum API types named in a disposition's replacement text (experimental ones marked with *)."""
    found = [t for t in re.findall(r"[A-Z][A-Za-z]+", rep) if t in ATH_TYPES]
    return {t + ("*" if t in EXPERIMENTAL else "") for t in found}


def family(name):
    """Material variants share their base device (StoneKiln, BrickKiln -> Kiln; AnvilGranite -> Anvil)."""
    name = re.sub(r"^(Stone|Brick)(?=[A-Z])", "", name)
    return re.sub(r"(?<=[a-z])(Stone|Brick|Granite|IronPlated|Obsidian|Durable|Simple|Large|Small|Top|Worker)$", "", name) or name


devices = collections.defaultdict(lambda: collections.defaultdict(set))
for root, _, files in os.walk(SRC):
    for fn in files:
        if not fn.endswith(".java"):
            continue
        path = os.path.join(root, fn).replace("\\", "/")
        m = re.search(r"modules/(.+?)/(tile|block)/", path)
        if not m:
            continue
        name = family(re.sub(r"Base$", "", re.sub(r"^(Tile|Block|ItemBlock)", "", fn[:-5])))
        text = open(path, encoding="utf-8", errors="ignore").read()
        for pkg, cls in re.findall(r"import (?:static )?com\.codetaylor\.mc\.athenaeum\.([\w.]+)\.([A-Z]\w*)", text):
            r = ST.get((pkg, cls))
            status = r["status"] if r else "unknown"
            devices[(m.group(1), name)][status].add((cls, r["replacement"] if r else ""))

print("| Milestone | Module | Device (family) | Athenaeum 1.0.0 reused | 1.12 classes replaced by vanilla/Forge or kept in Pyrotech | Gaps |")
print("|---|---|---|---|---|---|")
rows = []
for (module, name), by in devices.items():
    ms = DEVICE_MS.get(name, MODULE_MS.get(module, "?"))
    reused = sorted(set().union(*[api_types(rep) for st in ("done", "replaced") for _, rep in by.get(st, ())] or [set()]))
    native = len(by.get("replaced_native", ())) + len(by.get("consumer", ()))
    gaps = sorted(cls for cls, _ in by.get("gap", ()))
    unknown = sorted(cls for cls, _ in by.get("unknown", ()))
    if unknown:
        gaps += ["UNDISPOSITIONED " + c for c in unknown]
    rows.append((ms, module, name, ", ".join(reused), str(native), ", ".join(gaps)))
for row in sorted(rows):
    print("| " + " | ".join(row) + " |")
