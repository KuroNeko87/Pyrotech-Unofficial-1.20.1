"""Interaction, world generation, asset and tile-entity behaviour inventories."""
import os, re, glob, json
from collections import Counter, defaultdict
from jparse import *

OUT = AUDIT_OUT
ASSETS = os.path.join(RES, "assets/pyrotech")

# ---------------- interactions ----------------
inter = []
for p in java_files():
    s = read(p)
    owner = os.path.basename(p)[:-5]
    # tile/block-entity interactions (Athenaeum interaction framework)
    for m in re.finditer(r"class\s+(\w+)\s*(?:<[^>]*>)?\s+extends\s+(Interaction\w+)(?:<[^>]*>)?", s):
        start = m.end()
        nxt = re.search(r"\n  (?:private|public|protected)?\s*(?:static\s+)?(?:abstract\s+)?class\s", s[start:])
        body = s[start: start + (nxt.start() if nxt else len(s) - start)]
        tools = sorted(set(re.findall(r"\"(axe|pickaxe|shovel|hoe|sword|shears|hammer|toolHammer|toolHuntersKnife|toolShears)\"", body)
                           + re.findall(r"(ItemTongs\w*|ItemHammer\w*|IGNITER|Items\.FLINT_AND_STEEL|Items\.\w+|ToolHelper\.\w+|isHammer|isShovel|isAxe|isKnife|isTongs)", body)))
        sneak = "isSneaking" in body
        dmg = bool(re.search(r"damageItem|TOOL_DAMAGE|setItemDamage", body))
        inter.append({"id": f"INTR-{len(inter) + 1:03d}", "owner": owner, "module": module_of(p), "interaction_class": m.group(1),
                      "framework_base": m.group(2), "tool_refs": tools, "sneak_variant": sneak, "damages_tool": dmg,
                      "consumes_hunger": "addExhaustion" in body or "EXHAUSTION" in body,
                      "source": f"{rel(p)}:{line_of(s, m.start())}", "proposed_modern": "pyrotech internal InteractionZone (VoxelShape + hit-vector) dispatched from Block#use/attack", "status": "not_started"})
    # direct block/item physical hooks
    for hook in ("onBlockActivated", "onBlockClicked", "onEntityWalk", "onEntityCollidedWithBlock", "onFallenUpon", "onItemUse",
                 "onItemRightClick", "onItemUseFinish", "onLeftClickEntity", "hitEntity", "onBlockDestroyedBy", "onPlayerStoppedUsing",
                 "itemInteractionForEntity", "randomTick", "updateTick", "onEntityItemUpdate", "onUpdate"):
        for m in re.finditer(r"public\s+[\w<>]+\s+" + hook + r"\s*\(", s):
            if owner.startswith(("Block", "Item", "Entity")):
                inter.append({"id": f"INTR-{len(inter) + 1:03d}", "owner": owner, "module": module_of(p), "interaction_class": hook,
                              "framework_base": "vanilla override", "tool_refs": [], "sneak_variant": "isSneaking" in s, "damages_tool": "damageItem" in s,
                              "consumes_hunger": "addExhaustion" in s, "source": f"{rel(p)}:{line_of(s, m.start())}",
                              "proposed_modern": "1.20.1 equivalent override (use/attack/stepOn/fallOn/useOn/inventoryTick/randomTick/tick)", "status": "not_started"})

# ---------------- events handlers ----------------
events = []
for p in java_files():
    s = read(p)
    for m in re.finditer(r"@SubscribeEvent[^\n]*\n\s*public\s+(?:static\s+)?void\s+(\w+)\s*\(\s*([\w.]+)", s):
        events.append({"id": f"EVT-{len(events) + 1:03d}", "handler": f"{os.path.basename(p)[:-5]}.{m.group(1)}", "event": m.group(2),
                       "module": module_of(p), "source": f"{rel(p)}:{line_of(s, m.start())}", "status": "not_started"})

# ---------------- network packets ----------------
packets = []
for p in java_files():
    s = read(p)
    for m in re.finditer(r"registerMessage\(\s*(\w+)\.class", s):
        packets.append({"id": f"PKT-{len(packets) + 1:03d}", "packet": m.group(1), "module": module_of(p), "source": f"{rel(p)}:{line_of(s, m.start())}"})
    for m in re.finditer(r"registry\.register\(\s*(\w+Packet\w*|SC\w+|CS\w+)\.class", s):
        packets.append({"id": f"PKT-{len(packets) + 1:03d}", "packet": m.group(1), "module": module_of(p), "source": f"{rel(p)}:{line_of(s, m.start())}"})

# ---------------- worldgen ----------------
cfg = json.load(open(f"{OUT}/config_inventory.json"))["entries"]
wg = defaultdict(list)
for r in cfg:
    if r["module"] == "worldgen":
        wg[r["category"]].append(f"{r['key']}={r['default']}")
feat_files = {os.path.basename(p)[:-5]: rel(p) for p in java_files() if "/worldgen/feature/" in rel(p) and "/spi/" not in rel(p)}
world = []
for cat, keys in wg.items():
    guess = "WorldGen" + "".join(w.capitalize() for w in cat.split("_"))
    match = next((f for n, f in feat_files.items() if n.lower().replace("ore", "") == guess.lower().replace("ore", "")), "")
    placement = "ore vein (OreFeature)" if any("VEIN" in k for k in keys) else ("surface scatter (custom Feature)" if "ROCK" in cat else
                "vegetation patch (RandomPatch/custom)" if any(x in cat for x in ("BUSH", "PLANT")) else "custom")
    world.append({"id": f"WG-{cat}", "feature": cat, "java": match, "config_keys": keys, "placement": placement,
                  "proposed_modern": "ConfiguredFeature + PlacedFeature JSON (datapack) + Forge biome modifier; dimension lists → biome tags/modifiers; config ENABLED → biome modifier condition or common config gate",
                  "status": "not_started"})
for n, f in feat_files.items():
    if not any(w["java"] == f for w in world):
        world.append({"id": f"WG-{n}", "feature": n, "java": f, "config_keys": [], "placement": "see source", "proposed_modern": "review", "status": "not_started"})

# ---------------- assets ----------------
assets = []
for f in glob.glob(os.path.join(ASSETS, "**/*"), recursive=True):
    if os.path.isdir(f):
        continue
    r = os.path.relpath(f, ASSETS).replace(os.sep, "/")
    top = r.split("/")[0]
    kind = {"textures": "texture", "models": "model", "blockstates": "blockstate", "sounds": "sound", "lang": "lang",
            "advancements": "advancement", "patchouli_books": "guidebook", "loot_tables": "loot_table", "recipes": "recipe"}.get(top, top)
    sub = r.split("/")[1] if "/" in r else ""
    assets.append({"path": r, "kind": kind, "subdir": sub, "ext": os.path.splitext(r)[1], "bytes": os.path.getsize(f)})
# modern migration notes per kind
NOTE = {"texture": "copy; rename dirs textures/blocks→block, textures/items→item; .mcmeta animations ok",
        "model": "update parent refs (block/ → minecraft:block/), 'layer0' unchanged; multipart/forge-variant blockstates need rewrite",
        "blockstate": "rewrite: forge_marker variants format unsupported in 1.20.1 → vanilla variants/multipart (datagen)",
        "lang": ".lang → en_us.json with new translation keys (block.pyrotech.x / item.pyrotech.x)",
        "advancement": "move to data/pyrotech/advancements; update criteria/triggers & item ids (flattened)",
        "guidebook": "Patchouli 1.20: book.json in data/, entries/categories in assets/ (resource-pack mode); update item ids & templates",
        "loot_table": "move to data/pyrotech/loot_tables; update functions/conditions",
        "recipe": "move to data/pyrotech/recipes; flatten ids, ore_dict → tag, conditions → forge:mod_loaded / pyrotech:module_enabled",
        "sound": "copy .ogg; sounds.json unchanged format"}
for a in assets:
    a["migration"] = NOTE.get(a["kind"], "review")

write_csv(f"{OUT}/interaction_inventory.csv", inter, ["id", "owner", "module", "interaction_class", "framework_base", "tool_refs",
                                                       "sneak_variant", "damages_tool", "consumes_hunger", "proposed_modern", "source", "status"])
write_csv(f"{OUT}/event_handler_inventory.csv", events, ["id", "handler", "event", "module", "source", "status"])
write_csv(f"{OUT}/packet_inventory.csv", packets, ["id", "packet", "module", "source"])
write_csv(f"{OUT}/worldgen_inventory.csv", world, ["id", "feature", "java", "placement", "config_keys", "proposed_modern", "status"])
write_csv(f"{OUT}/asset_inventory.csv", assets, ["path", "kind", "subdir", "ext", "bytes", "migration"])
write_json(f"{OUT}/misc_inventories.json", {"interactions": inter, "events": events, "packets": packets, "worldgen": world})
print("interactions:", len(inter), Counter(i["framework_base"] for i in inter).most_common(8))
print("events:", len(events), Counter(e["event"].split(".")[-1] for e in events).most_common(10))
print("packets:", len(packets))
print("worldgen:", len(world), [w["feature"] for w in world])
print("assets:", len(assets), Counter(a["kind"] for a in assets))
