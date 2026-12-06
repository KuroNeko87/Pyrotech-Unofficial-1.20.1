"""Recipe inventory: every custom recipe registry/type with its properties, defaults, inheritance and scripting hooks."""
import os, re, json, glob
from collections import Counter
from jparse import *

OUT = AUDIT_OUT
CLASS_FILE = {os.path.basename(p)[:-5]: p for p in java_files()}
ATH = ATH_SRC
for d, _, fs in os.walk(ATH):
    for f in fs:
        if f.endswith(".java"):
            CLASS_FILE.setdefault(f[:-5], os.path.join(d, f))


def fields_and_super(cls, from_file):
    """Walk class hierarchy collecting non-static instance fields."""
    out, chain, seen = [], [], set()
    path = resolve_class(cls, from_file, (ATH,))
    while cls and path and cls not in seen:
        seen.add(cls)
        src = read(path)
        chain.append(cls + ("" if "pyrotech-1.12" in path else " [athenaeum]"))
        hm = re.search(r"class\s+" + cls + r"\b([^{]*)\{", src, re.S)
        head = hm.group(1) if hm else ""
        # drop generic parameter list of the class itself
        if head.lstrip().startswith("<"):
            d, i = 0, 0
            for i, ch in enumerate(head):
                d += ch == "<"
                d -= ch == ">"
                if d == 0 and ch == ">":
                    break
            head = head[i + 1:]
        m = re.search(r"extends\s+([\w.]+)", head)
        body = src
        for fm in re.finditer(r"^\s*(?:private|protected|public)\s+(?!static)(?:final\s+)?([\w.<>\[\], ?]+?)\s+(\w+)\s*(?:=[^;]*)?;", body, re.M):
            out.append({"type": fm.group(1).strip(), "name": fm.group(2), "declared_in": cls})
        nxt = m.group(1).split(".")[-1] if m else None
        path = resolve_class(nxt, path, (ATH,)) if nxt else None
        cls = nxt
    return out, chain


rows = []
for p in java_files():
    src = read(p)
    for m in re.finditer(r"new\s+RegistryBuilder<(\w+)>\(\)\s*\.setName\(new\s+ResourceLocation\([^,]+,\s*\"(\w+)\"\)\)", src):
        rcls, regname = m.group(1), m.group(2)
        fields, chain = fields_and_super(rcls, p)
        rpath = resolve_class(rcls, p)
        # default recipes
        adds = [f for n, f in CLASS_FILE.items() if "/init/" in f and "pyrotech-1.12" in f and re.search(r"new\s+" + rcls + r"(?:Builder)?\s*\(", read(f))]
        n_default, inherit = 0, []
        for a in adds:
            sa = read(a)
            n_default += len(re.findall(r"new\s+" + rcls + r"(?:Builder)?\s*\(", sa))
        for n, f in CLASS_FILE.items():
            if "pyrotech-1.12" not in f:
                continue
            sa = read(f)
            if not re.search(r"\b" + rcls + r"\b", sa):
                continue
            for im in re.finditer(r"static\s+[\w<>]+\s+(\w*(?:[Ii]nherit|BloomAnvil|SawmillRecipeWood|FromOre|Compat)\w*)\s*\(", sa):
                inherit.append(f"{n}.{im.group(1)}")
        inherit = sorted(set(inherit))
        # crafttweaker
        zen = []
        for q in java_files():
            s = read(q)
            if "@ZenClass" in s and re.search(r"\b" + rcls + r"\b", s):
                zc = re.search(r"@ZenClass\(\s*\"([^\"]+)\"", s)
                zen.append({"zen_class": zc.group(1) if zc else "?", "methods": re.findall(r"@ZenMethod\s+(?:@\w+\s+)*public\s+(?:static\s+)?[\w<>\[\]]+\s+(\w+)\(", s),
                            "file": rel(q)})
        # jei
        jei = [rel(q) for q in java_files() if "/jei/" in q and re.search(r"\b" + rcls + r"\b", read(q))]
        rows.append({
            "id": f"RCP-{regname.upper()}",
            "registry": f"pyrotech:{regname}",
            "module": module_of(p),
            "recipe_class": rcls,
            "class_chain": chain,
            "properties": [f"{f['name']}:{f['type']}" for f in fields],
            "default_recipe_registrations": n_default,
            "defaults_source": [rel(a) for a in adds],
            "inheritance_hooks": inherit,
            "crafttweaker": zen,
            "jei_files": len(jei),
            "source": f"{rel(rpath) if rpath else '?'}",
            "registry_source": f"{rel(p)}:{line_of(src, m.start())}",
            "status": "not_started",
        })

# Vanilla crafting JSON recipes shipped
vjson = []
for f in glob.glob(os.path.join(RES, "assets/pyrotech/recipes/**/*.json"), recursive=True):
    try:
        j = json.load(open(f, encoding="utf-8"))
    except Exception as e:
        vjson.append({"file": rel(f), "type": "PARSE_ERROR"}); continue
    s = json.dumps(j)
    if not isinstance(j, dict):
        vjson.append({"file": rel(f).split("recipes/")[-1], "type": "(meta file)"}); continue
    conds = [c.get("type") for c in j.get("conditions", []) if isinstance(c, dict)]
    vjson.append({"file": rel(f).split("recipes/")[-1], "type": j.get("type"), "conditions": conds,
                  "uses_oredict": '"forge:ore_dict"' in s or '"ore:' in s or "\"type\": \"forge:ore" in s,
                  "uses_meta": '"data"' in s})

write_json(f"{OUT}/recipe_inventory.json", {"recipe_types": rows, "crafting_json": vjson})
write_csv(f"{OUT}/recipe_inventory.csv", rows, ["id", "registry", "module", "recipe_class", "class_chain", "properties",
                                                 "default_recipe_registrations", "inheritance_hooks", "crafttweaker",
                                                 "jei_files", "source", "registry_source", "status"])
write_csv(f"{OUT}/crafting_json_inventory.csv", vjson, ["file", "type", "conditions", "uses_oredict", "uses_meta"])
print(len(rows), "recipe types;", sum(r["default_recipe_registrations"] for r in rows), "default registrations (static count)")
for r in rows:
    print(f"  {r['registry']:42} defaults={r['default_recipe_registrations']:3} props={len(r['properties']):2} ct={len(r['crafttweaker'])} inherit={r['inheritance_hooks']}")
print(len(vjson), "crafting JSON;", Counter(v["type"] for v in vjson))
print("conditions:", Counter(c for v in vjson for c in v.get("conditions") or []))
print("oredict:", sum(1 for v in vjson if v.get("uses_oredict")), "meta:", sum(1 for v in vjson if v.get("uses_meta")))
