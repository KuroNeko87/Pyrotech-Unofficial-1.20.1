"""Dependency usage, Athenaeum usage, public API/capability, integration-feature and CraftTweaker inventories."""
import os, re, glob
from collections import defaultdict, Counter
from jparse import *

OUT = AUDIT_OUT
ATH = ATH_SRC
API_SRC = os.path.join(REF, "src/api/java")

DEP_OF = [
    ("com.codetaylor.mc.athenaeum", "Athenaeum"), ("com.codetaylor.mc.dropt", "Dropt"),
    ("mezz.jei", "JEI"), ("mcjty.theoneprobe", "The One Probe"), ("mcp.mobius.waila", "Waila/HWYLA"),
    ("crafttweaker", "CraftTweaker"), ("stanhebben.zenscript", "CraftTweaker (ZenScript)"),
    ("vazkii.patchouli", "Patchouli"), ("net.darkhax.gamestages", "GameStages"), ("net.darkhax.bookshelf", "Bookshelf (GameStages dep)"),
    ("gnu.trove", "Trove (bundled via Forge)"), ("com.codetaylor.mc.artisanworktables", "Artisan Worktables"),
]

# ---------------- dependency usage (per import) ----------------
usage = defaultdict(lambda: defaultdict(list))
for p in list(java_files()) + list(java_files(API_SRC)):
    src = read(p)
    for m in re.finditer(r"^import\s+(?:static\s+)?([\w.]+);", src, re.M):
        imp = m.group(1)
        for pre, dep in DEP_OF:
            if imp.startswith(pre):
                usage[dep][imp].append(rel(p))
                break
dep_rows = []
for dep, imps in usage.items():
    for imp, files in sorted(imps.items()):
        dep_rows.append({"id": f"DEP-{dep.split()[0].upper()}-{len(dep_rows) + 1:04d}", "dependency": dep, "symbol": imp,
                         "package": re.sub(r"\.[A-Z]\w*(\.\w+)*$", "", imp), "n_files": len(files), "files": sorted(set(files))})

# Athenaeum subsystem classification
ATH_CAT = [
    ("interaction", "Interaction framework (in-world click zones, bounds, quantity indicators, hit-to-craft)", "Internal narrowly-scoped interaction layer: VoxelShape zones + ray-trace hit mapping, client BER overlay; no library"),
    ("network.tile", "Tile data sync (dirty-tracked data fields, auto client sync)", "Internal TileDataService equivalent over BlockEntity#getUpdateTag/ClientboundBlockEntityDataPacket + SimpleChannel for partial updates"),
    ("network", "Packet service", "Forge SimpleChannel (NetworkRegistry.newSimpleChannel)"),
    ("spi.packet", "Packet base classes", "Forge SimpleChannel message records"),
    ("inventory", "Observable item/fluid stack handlers", "Forge ItemStackHandler/FluidTank subclasses with onContentsChanged callbacks"),
    ("registry", "Registry helper & strategies", "DeferredRegister + RegistryObject"),
    ("module", "Module system (enable/disable, lifecycle routing)", "Internal lightweight module manager; Forge config-gated features + conditional recipes/loot"),
    ("recipe", "Recipe helpers (CompoundIngredient, single item/fluid output interfaces, fluid ingredient)", "Vanilla CompoundIngredient / Recipe#getResultItem; Athenaeum recipe module (FluidIngredient codec)"),
    ("parser.recipe.item", "Item string parser domain:path:meta", "ResourceLocation + Ingredient/TagKey JSON codecs"),
    ("integration.gamestages", "GameStages restriction helper (Stages)", "Optional gamestages/KubeJS-stages compat module (decision required)"),
    ("integration.crafttweaker", "MTLib helpers for CT actions", "CraftTweaker 1.20.1 native action API (IRuntimeAction / recipe managers)"),
    ("tools", "ZenDoc annotations (CraftTweaker documentation export)", "CraftTweaker 14 native @Document/@ZenCodeType documentation; remove ZenDoc"),
    ("reference", "Reference constants", "Internal constants"),
    ("gui", "GUI helpers (tooltips/overlays)", "GuiGraphics / client utilities"),
    ("util", "General utilities (StackHelper, BlockHelper, OreDictHelper, Properties, ModelRegistrationHelper, ...)", "Per-utility: native helpers (ItemHandlerHelper, Containers, BlockState props, tags); ModelRegistration → JSON/datagen"),
    ("spi", "Base classes (TileEntityBase, BlockBase, ...)", "Internal base classes over BlockEntity/Block"),
    ("client", "Client render helpers", "BlockEntityRenderer utilities"),
]
ath_rows = []
for r in dep_rows:
    if r["dependency"] != "Athenaeum":
        continue
    sub = r["package"].replace("com.codetaylor.mc.athenaeum.", "")
    cat = next(((d, rep) for k, d, rep in ATH_CAT if sub == k or sub.startswith(k + ".")), ("Other", "Review"))
    ath_rows.append({"id": f"ATH-{len(ath_rows) + 1:03d}", "athenaeum_symbol": r["symbol"], "subsystem": cat[0],
                     "proposed_replacement": cat[1], "n_files": r["n_files"], "files": r["files"], "status": "not_started"})

# Athenaeum also supplies the config/JSON system (JsonInitializer) and models: record source sizes
ath_size = sum(1 for _ in java_files(ATH))

# ---------------- public API / capabilities / IMC ----------------
api = []
for p in java_files(API_SRC):
    s = read(p)
    for m in re.finditer(r"public\s+(?:static\s+)?(?:default\s+)?[\w<>\[\]]+\s+(\w+)\s*\(([^)]*)\)", s):
        api.append({"kind": "public API method", "symbol": f"{os.path.basename(p)[:-5]}.{m.group(1)}({m.group(2).strip()})", "source": rel(p)})
    if "interface" in s and "Capability" in s:
        api.append({"kind": "capability interface", "symbol": os.path.basename(p)[:-5], "source": rel(p)})
for p in java_files():
    s = read(p)
    for m in re.finditer(r"@CapabilityInject\(\s*(\w+)\.class", s):
        api.append({"kind": "capability (inject)", "symbol": m.group(1), "source": f"{rel(p)}:{line_of(s, m.start())}"})
    for m in re.finditer(r"CapabilityManager\.INSTANCE\.register\(\s*(\w+)\.class", s):
        api.append({"kind": "capability (register)", "symbol": m.group(1), "source": f"{rel(p)}:{line_of(s, m.start())}"})
    for m in re.finditer(r"FMLInterModComms|IMCEvent|IMCMessage", s):
        api.append({"kind": "IMC", "symbol": m.group(0), "source": f"{rel(p)}:{line_of(s, m.start())}"})
    for m in re.finditer(r"MinecraftForge\.EVENT_BUS\.post\(\s*new\s+(\w+)", s):
        api.append({"kind": "posted event (extension point)", "symbol": m.group(1), "source": f"{rel(p)}:{line_of(s, m.start())}"})
    for m in re.finditer(r"PyrotechAPI\.\w+|API_INTERNAL\.(\w+)", s):
        api.append({"kind": "API consumer", "symbol": m.group(0), "source": f"{rel(p)}:{line_of(s, m.start())}"})
# dedupe
seen = set(); api2 = []
for a in api:
    k = (a["kind"], a["symbol"])
    if k not in seen:
        seen.add(k); api2.append(a)
api = [dict(a, id=f"API-{i + 1:03d}", status="not_started") for i, a in enumerate(api2)]

# ---------------- CraftTweaker ZenScript surface ----------------
zen = []
for p in java_files():
    s = read(p)
    if "@ZenClass" not in s:
        continue
    zc = re.search(r"@ZenClass\(\s*\"([^\"]+)\"", s)
    cls = zc.group(1) if zc else os.path.basename(p)[:-5]
    for m in re.finditer(r"@ZenMethod\s*(?:@\w+(?:\([^)]*\))?\s*)*public\s+(static\s+)?([\w<>\[\]]+)\s+(\w+)\s*\(([^)]*)\)", s, re.S):
        params = re.sub(r"\s+", " ", m.group(4)).strip()
        params = re.sub(r"@Optional(\([^)]*\))?\s*", "[opt] ", params)
        zen.append({"id": f"CT-{len(zen) + 1:03d}", "zen_class": cls, "method": m.group(3), "static": bool(m.group(1)),
                    "returns": m.group(2), "params": params, "module": module_of(p), "source": f"{rel(p)}:{line_of(s, m.start())}",
                    "status": "not_started"})

# ---------------- Integration features ----------------
integ = []
plugin_dirs = defaultdict(list)
for p in java_files():
    m = re.search(r"/plugin/(\w+)/", rel(p))
    if m:
        plugin_dirs[(module_of(p), m.group(1))].append(rel(p))
TARGET = {"jei": "JEI 1.20.1 (mezz.jei 15.x) – IModPlugin", "top": "The One Probe 1.20 – IProbeInfoProvider",
          "waila": "Jade 11.x (successor) – IWailaPlugin/IBlockComponentProvider", "crafttweaker": "CraftTweaker 14.x (1.20.1) native ZenCode API",
          "patchouli": "Patchouli 1.20.1-8x – book JSON + IComponentProcessor", "dropt": "Removed – replaced by GLMs/loot conditions (see DROPT_MIGRATION)",
          "gamestages": "GameStages has a 1.20.1 port (decision: keep optional / replace with KubeJS stages)", "patreon": "Remove (Patreon cosmetic effects – decision)"}
for (mod, plug), files in sorted(plugin_dirs.items()):
    integ.append({"id": f"INT-{mod.upper().replace('.', '-')}-{plug.upper()}", "module": mod, "integration": plug,
                  "n_files": len(files), "files": files, "modern_target": TARGET.get(plug, "Review"), "status": "not_started"})
# library-level plugin helpers
for p in java_files():
    r = rel(p)
    if "/library/" in r and re.search(r"/(waila|crafttweaker|patreon)/", r):
        integ.append({"id": f"INT-LIB-{os.path.basename(p)[:-5]}", "module": "library", "integration": re.search(r"/(waila|crafttweaker|patreon)/", r).group(1),
                      "n_files": 1, "files": [r], "modern_target": "shared helper", "status": "not_started"})
# soft-dependency checks
for p in java_files():
    s = read(p)
    for m in re.finditer(r"Loader\.isModLoaded\(\"(\w+)\"\)", s):
        integ.append({"id": f"INT-CHECK-{len(integ)}", "module": module_of(p), "integration": m.group(1), "n_files": 1,
                      "files": [f"{rel(p)}:{line_of(s, m.start())}"], "modern_target": "ModList.get().isLoaded(...) guard + isolated compat class",
                      "status": "not_started"})

write_csv(f"{OUT}/dependency_usage.csv", dep_rows, ["id", "dependency", "symbol", "package", "n_files", "files"])
write_csv(f"{OUT}/athenaeum_usage.csv", ath_rows, ["id", "athenaeum_symbol", "subsystem", "proposed_replacement", "n_files", "files", "status"])
write_csv(f"{OUT}/api_inventory.csv", api, ["id", "kind", "symbol", "source", "status"])
write_csv(f"{OUT}/crafttweaker_inventory.csv", zen, ["id", "zen_class", "method", "static", "returns", "params", "module", "source", "status"])
write_csv(f"{OUT}/integration_inventory.csv", integ, ["id", "module", "integration", "n_files", "modern_target", "files", "status"])
write_json(f"{OUT}/deps_api_compat.json", {"dependency_usage": dep_rows, "athenaeum_usage": ath_rows, "athenaeum_java_files": ath_size,
                                            "api": api, "crafttweaker": zen, "integrations": integ})
print("dependency symbols:", Counter(r["dependency"] for r in dep_rows))
print("dependency file-usages:", {d: sum(r["n_files"] for r in dep_rows if r["dependency"] == d) for d in usage})
print("athenaeum symbols:", len(ath_rows), Counter(r["subsystem"] for r in ath_rows).most_common())
print("api entries:", len(api), Counter(a["kind"] for a in api))
print("zen methods:", len(zen), "classes:", len(set(z["zen_class"] for z in zen)))
print("integrations:", Counter(i["integration"] for i in integ))
