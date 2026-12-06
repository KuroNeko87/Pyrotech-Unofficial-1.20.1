"""Ore Dictionary inventory + proposed 1.20.1 tag mapping, validated against real vanilla 1.20.1 and Forge 47 tag lists."""
import os, re, json, glob
from collections import defaultdict
from jparse import *

OUT = AUDIT_OUT

FORGE = {"forge:" + t.strip() for t in open(f"{DATA}/forge_tags.txt")}
VAN = {"minecraft:" + t.strip().split("/", 1)[1] for t in open(f"{DATA}/vanilla_1.20.1_item_block_tags.txt") if "/" in t}
KNOWN = FORGE | VAN
COMMUNITY = {"forge:" + t.strip() for t in open(f"{DATA}/defined_forge_tags_by_integrations.txt")}
COMMUNITY |= {l.split()[-1] for l in open(f"{DATA}/community_forge_tags.txt")}

keys = defaultdict(lambda: {"registrations": [], "lookups": [], "json_refs": [], "config_refs": []})

# --- registrations: JsonOreDict.generate()
jod = resolve_class("JsonOreDict", None)
src = read(jod)
for m in re.finditer(r"oreDict\.put\(\s*\"(\w+)\"\s*,\s*new\s+String\[\]\s*\{(.*?)\}\s*\)", src, re.S):
    items = []
    for part in re.split(r",\s*\n", m.group(2).strip()):
        part = re.sub(r"\s+", " ", part.strip().rstrip(","))
        if not part:
            continue
        # resolve "pyrotech:" + X.NAME + ":*" and EnumType meta
        pv = re.sub(r"(\w+)\.EnumType\.(\w+)\.getMeta\(\)", lambda mm: f"\"<{mm.group(1)}.{mm.group(2)}>\"", part)
        r = resolve_expr(pv, "JsonOreDict")
        items.append(r or part)
    keys[m.group(1)]["registrations"].append({"items": items, "source": f"{rel(jod)}:{line_of(src, m.start())}",
                                              "mechanism": "core.OreDict-Generated.json (user-overridable via core.OreDict-Custom.json)"})

# --- other registrations & lookups in Java
pats = [
    (r"OreDictHelper\.register\(\s*\"(\w+)\"", "registrations"),
    (r"OreDictionary\.registerOre\(\s*\"(\w+)\"", "registrations"),
    (r"OreDictHelper\.contains(?:Any)?\(\s*\"(\w+)\"", "lookups"),
    (r"OreDictionary\.getOres\(\s*\"(\w+)\"", "lookups"),
    (r"new\s+OreIngredient\(\s*\"(\w+)\"", "lookups"),
    (r"\"ore:(\w+)\"", "lookups"),
    (r"OreDictionary\.doesOreNameExist\(\s*\"(\w+)\"", "lookups"),
]
for p in java_files():
    s = read(p)
    is_cfg = p.endswith("Config.java")
    for pat, kind in pats:
        for m in re.finditer(pat, s):
            k = m.group(1)
            if kind == "registrations" and "JsonOreDict" in p:
                continue
            keys[k]["config_refs" if is_cfg else kind].append(f"{rel(p)}:{line_of(s, m.start())}")
    # dynamic patterns (prefix construction)
    for m in re.finditer(r"\"(ore|nugget|ingot|dust|block|log|plank|slab)\"\s*\+", s):
        keys["<dynamic:" + m.group(1) + "*>"]["lookups"].append(f"{rel(p)}:{line_of(s, m.start())}")
    for m in re.finditer(r"replaceAll\(\s*\"ore\"\s*,\s*\"(\w+)\"", s):
        keys["<dynamic:ore*->" + m.group(1) + "*>"]["lookups"].append(f"{rel(p)}:{line_of(s, m.start())}")

# --- JSON crafting recipes / constants
for f in glob.glob(os.path.join(RES, "assets/pyrotech/**/*.json"), recursive=True):
    s = read(f)
    for m in re.finditer(r"\"ore\"\s*:\s*\"(\w+)\"", s):
        keys[m.group(1)]["json_refs"].append(rel(f).split("assets/pyrotech/")[-1])

# --- ore compat color map (config) keys
cfg = json.load(open(f"{OUT}/config_inventory.json"))
for r in cfg["entries"]:
    for e in r.get("map_entries") or []:
        mm = re.match(r"\"(ore\w+)\"", e)
        if mm:
            keys[mm.group(1)]["config_refs"].append(r["id"])


# --- mapping
def camel_split(k):
    m = re.match(r"([a-z]+)([A-Z]\w*)?$", k)
    return (m.group(1), m.group(2)) if m else (k, None)


def snake(x):
    return re.sub(r"(?<!^)(?=[A-Z])", "_", x).lower() if x else x


PREFIX = {"ore": "forge:ores/", "ingot": "forge:ingots/", "nugget": "forge:nuggets/", "dust": "forge:dusts/",
          "block": "forge:storage_blocks/", "gem": "forge:gems/", "crop": "forge:crops/", "seed": "forge:seeds/",
          "dye": "forge:dyes/", "glass": "forge:glass/", "rod": "forge:rods/", "plate": "forge:plates/",
          "gear": "forge:gears/", "raw": "forge:raw_materials/", "cobblestone": "forge:cobblestone/", "stone": "forge:stone/",
          "sandstone": "forge:sandstone/", "sand": "forge:sand/", "food": "forge:foods/", "tool": "forge:tools/"}
EXPLICIT = {
    "logWood": "minecraft:logs", "plankWood": "minecraft:planks", "slabWood": "minecraft:wooden_slabs",
    "stairWood": "minecraft:wooden_stairs", "stickWood": "forge:rods/wooden", "treeLeaves": "minecraft:leaves",
    "treeSapling": "minecraft:saplings", "cobblestone": "forge:cobblestone", "stone": "forge:stone", "sand": "forge:sand",
    "gravel": "forge:gravel", "string": "forge:string", "leather": "forge:leather", "feather": "forge:feathers",
    "bone": "forge:bones", "gunpowder": "forge:gunpowder", "dirt": "minecraft:dirt", "grass": "<item:minecraft:grass_block>",
    "netherrack": "forge:netherrack", "obsidian": "forge:obsidian", "blockGlass": "forge:glass", "paneGlass": "forge:glass_panes",
    "chest": "forge:chests", "chestWood": "forge:chests/wooden", "slimeball": "forge:slimeballs", "egg": "forge:eggs",
    "cropWheat": "forge:crops/wheat", "dustRedstone": "forge:dusts/redstone", "gemQuartz": "forge:gems/quartz",
    "workbench": "<item:minecraft:crafting_table>", "torch": "<item:minecraft:torch>", "wool": "minecraft:wool",
    "blockWool": "minecraft:wool", "listAllmilk": "forge:milk", "fenceWood": "forge:fences/wooden", "fenceGateWood": "forge:fence_gates/wooden",
    "sugarcane": "<item:minecraft:sugar_cane>", "vine": "<item:minecraft:vine>", "clay": "<item:minecraft:clay_ball>",
    "ingotBrick": "forge:ingots/brick", "ingotBrickNether": "forge:ingots/nether_brick", "blockCharcoal": "pyrotech:storage_blocks/charcoal",
    "charcoal": "minecraft:coals", "coal": "minecraft:coals", "blockCoal": "forge:storage_blocks/coal", "fuelCoke": "forge:coal_coke",
    "blockFuelCoke": "forge:storage_blocks/coal_coke", "straw": "pyrotech:straw", "toolHammer": "pyrotech:tools/hammers",
    "dustWheat": "forge:flour/wheat", "foodDough": "forge:dough/wheat", "dustAsh": "forge:dusts/ash", "rock": "pyrotech:rocks",
    "dustFlint": "forge:dusts/flint", "dustSalt": "forge:dusts/salt", "itemSlag": "pyrotech:slag", "blockLimestone": "forge:stone/limestone",
    "cobblestoneLimestone": "forge:cobblestone/limestone", "stoneLimestone": "forge:stone/limestone", "dustLimestone": "forge:dusts/limestone",
    "cropApple": "<item:minecraft:apple>", "toolShears": "forge:shears", "toolAxe": "minecraft:axes",
    "toolSharp": "pyrotech:tools/sharp", "toolHuntersKnife": "pyrotech:tools/hunters_knives",
    "stoneGranite": "<item:minecraft:granite>", "stoneDiorite": "<item:minecraft:diorite>", "stoneAndesite": "<item:minecraft:andesite>",
    "stoneGranitePolished": "<item:minecraft:polished_granite>", "stoneDioritePolished": "<item:minecraft:polished_diorite>",
    "stoneAndesitePolished": "<item:minecraft:polished_andesite>", "cobblestoneGranite": "pyrotech:cobblestone/granite",
    "cobblestoneDiorite": "pyrotech:cobblestone/diorite", "cobblestoneAndesite": "pyrotech:cobblestone/andesite",
    "blockGlassColorless": "forge:glass/colorless", "dustWheat": "forge:flour/wheat", "foodDough": "forge:dough/wheat",
    "fuelCoke": "forge:coal_coke", "blockFuelCoke": "forge:storage_blocks/coal_coke", "dustFlint": "pyrotech:dusts/flint",
    "stickStone": "pyrotech:rods/stone", "twine": "forge:string (+ pyrotech:twine)", "milk": "forge:milk", "listAllfruit": "forge:fruits", "listAllsugar": "forge:sugar",
}

rows = []
for k in sorted(keys):
    d = keys[k]
    if k.startswith("<dynamic"):
        prop, basis = "(dynamic lookup – replace with data-driven material registry + tag templates)", "dynamic"
    elif k in EXPLICIT:
        prop, basis = EXPLICIT[k], "explicit"
    else:
        pre, rest = camel_split(k)
        if pre in PREFIX and rest:
            prop, basis = PREFIX[pre] + snake(rest), "prefix-rule"
        else:
            prop, basis = f"pyrotech:{snake(k)}", "fallback-pyrotech-tag"
    tagname = prop.split(" ")[0]
    if tagname.startswith("<item:"):
        status = "direct item (no tag needed)"
    elif tagname in VAN:
        status = "vanilla 1.20.1 tag"
    elif tagname in FORGE:
        status = "Forge 47 defined tag"
    elif tagname in COMMUNITY:
        status = "community convention (defined/used by Create/FD/other pinned integrations)"
    elif tagname.startswith("forge:ores/") or tagname.startswith("forge:ingots/") or tagname.startswith("forge:nuggets/") or tagname.startswith("forge:storage_blocks/"):
        status = "community convention (material sub-tag; populated by metal mods, not pinned here)"
    elif tagname.startswith("pyrotech:"):
        status = "pyrotech-owned tag (to create)"
    elif basis == "dynamic":
        status = "n/a"
    else:
        status = "UNVERIFIED – needs review"
    exists = status
    rows.append({
        "id": f"ORE-{k}", "oredict_key": k, "proposed_modern": prop, "mapping_basis": basis,
        "tag_status": exists,
        "registered_by_pyrotech": bool(d["registrations"]), "registrations": d["registrations"],
        "lookup_sites": d["lookups"], "json_recipe_refs": sorted(set(d["json_refs"])), "config_refs": d["config_refs"],
        "n_refs": len(d["lookups"]) + len(d["json_refs"]) + len(d["config_refs"]) + len(d["registrations"]),
        "status": "not_started",
    })

write_json(f"{OUT}/oredict_inventory.json", rows)
write_csv(f"{OUT}/oredict_inventory.csv", rows, ["id", "oredict_key", "proposed_modern", "mapping_basis",
                                                  "tag_status", "registered_by_pyrotech", "n_refs",
                                                  "registrations", "lookup_sites", "json_recipe_refs", "config_refs", "status"])
print(len(rows), "oredict keys;", sum(1 for r in rows if r["registered_by_pyrotech"]), "registered by pyrotech;",
      sum(len(r["registrations"]) for r in rows), "registration blocks")
print("refs total:", sum(r["n_refs"] for r in rows))
from collections import Counter
print(Counter(r["mapping_basis"] for r in rows))
print(Counter(r["tag_status"] for r in rows))
print([ (r["oredict_key"],r["proposed_modern"]) for r in rows if "UNVERIFIED" in str(r["tag_status"])])
