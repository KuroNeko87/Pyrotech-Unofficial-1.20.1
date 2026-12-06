"""Registry inventory: blocks, items, entities, potions, sounds, fluids, tile entities, metadata variants."""
import os, re, glob
from jparse import *

OUT = AUDIT_OUT
ASSETS = os.path.join(RES, "assets/pyrotech")

# class name -> file path index
CLASS_FILE = {}
for p in java_files():
    CLASS_FILE[os.path.basename(p)[:-5]] = p

lang = {}
for line in read(os.path.join(ASSETS, "lang/en_us.lang")).splitlines():
    if "=" in line and not line.startswith("#"):
        k, v = line.split("=", 1)
        lang[k.strip()] = v.strip()


def split_args(s):
    out, depth, cur, instr = [], 0, "", False
    for ch in s:
        if ch == '"':
            instr = not instr
        if not instr and ch in "([{<":
            depth += 1
        if not instr and ch in ")]}>":
            depth -= 1
        if ch == "," and depth == 0 and not instr:
            out.append(cur.strip()); cur = ""
        else:
            cur += ch
    if cur.strip():
        out.append(cur.strip())
    return out


def call_args(src, start):
    depth, j = 0, start
    while j < len(src):
        if src[j] == "(":
            depth += 1
        elif src[j] == ")":
            depth -= 1
            if depth == 0:
                return src[start + 1:j]
        j += 1
    return ""


def resolve_name(expr, owner, local_vars):
    expr = expr.strip()
    rl = re.match(r"new\s+ResourceLocation\(\s*[\w.]+\s*,\s*(.+)\)$", expr)
    if rl:
        expr = rl.group(1)
    if expr in local_vars:
        return local_vars[expr]
    cm = re.match(r"(\w+)\.NAME$", expr)
    if cm and cm.group(1) in CLASS_FILE:
        sm = re.search(r"NAME\s*=\s*\"([\w.]+)\"\s*\+\s*\w+\.class\.getSimpleName\(\)", read(CLASS_FILE[cm.group(1)]))
        if sm:
            return sm.group(1) + cm.group(1)
    m = re.match(r"(\w+)\.getRegistryName\(\)", expr)
    if m and m.group(1) in local_vars:
        return local_vars[m.group(1)]
    v = resolve_expr(expr, owner)
    return v


rows = {}


def add(kind, name, module, cls, src_loc, how, extra=None):
    key = (kind, name)
    r = rows.get(key)
    if r is None:
        r = rows[key] = {"kind": kind, "registry_name": f"pyrotech:{name}" if name else "", "module": module,
                         "java_class": cls or "", "sources": [], "registered_via": set(), **(extra or {})}
    r["sources"].append(src_loc)
    r["registered_via"].add(how)
    if cls and not r["java_class"]:
        r["java_class"] = cls


# 1) Registration calls
reg_re = re.compile(r"registry\.(registerBlockWithItem|registerBlock|registerItem|registerPotion|createEntityEntry|registerFluid|registerSound\w*)\s*\(")
unresolved = []
for p in java_files():
    src = read(p)
    if "registry." not in src:
        continue
    owner = os.path.basename(p)[:-5]
    local_vars = {}
    for lm in re.finditer(r"ResourceLocation\s+(\w+)\s*=\s*new\s+ResourceLocation\(\s*[\w.]+\s*,\s*([\w.]+)\s*\)", src):
        v = resolve_expr(lm.group(2), owner)
        if v:
            local_vars[lm.group(1)] = v
    for m in reg_re.finditer(src):
        args = split_args(call_args(src, m.end() - 1))
        method = m.group(1)
        ln = line_of(src, m.start())
        cand = [a for a in args if a not in ("true", "false")]
        name_expr = cand[-1] if cand else ""
        if method == "createEntityEntry":
            name_expr = args[0]
        name = resolve_name(name_expr, owner, local_vars)
        cls = None
        cm = re.match(r"new\s+([\w.]+)", args[0]) if args else None
        if cm:
            cls = cm.group(1)
        else:
            # variable: look back for its declaration
            vm = re.search(r"(\w+(?:\.\w+)?)\s+" + re.escape(args[0]) + r"\s*=\s*new\s+([\w.]+)", src[:m.start()]) if args else None
            if vm:
                cls = vm.group(2)
        kind = {"registerBlockWithItem": "block+item", "registerBlock": "block", "registerItem": "item",
                "registerPotion": "potion", "createEntityEntry": "entity", "registerFluid": "fluid"}.get(method, "sound")
        if method == "registerBlock" and len(args) == 3:
            kind = "block+item"
        if name is None:
            unresolved.append({"file": rel(p), "line": ln, "call": method, "args": args})
            continue
        if args and re.match(r"^\w+$", args[0]):
            local_vars[args[0]] = name
        # track ResourceLocation locals: ResourceLocation x = new ResourceLocation(MOD, NAME)
        mod = module_of(p)
        if kind == "block+item":
            add("block", name, mod, cls, f"{rel(p)}:{ln}", method)
            add("item", name, mod, None, f"{rel(p)}:{ln}", method + "(item)", {"item_of_block": True})
        else:
            add(kind, name, mod, cls, f"{rel(p)}:{ln}", method)

# 2) ObjectHolder declarations
holder_field = re.compile(r"@GameRegistry\.ObjectHolder\(([^)]+)\)\s*public\s+static\s+(?:final\s+)?(?!class)([\w.<>]+)\s+(\w+)")
for p in glob.glob(os.path.join(SRC, PKG_ROOT, "**/*.java"), recursive=True):
    src = read(p)
    if "ObjectHolder" not in src:
        continue
    owner = os.path.basename(p)[:-5]
    for m in holder_field.finditer(src):
        ln = line_of(src, m.start())
        # find enclosing holder class name
        before = src[:m.start()]
        encl = re.findall(r"public\s+static\s+class\s+(\w+)", before)
        holder = encl[-1] if encl else owner
        expr = m.group(1)
        name = resolve_expr(expr, owner)
        if name is None:
            unresolved.append({"file": rel(p), "line": ln, "call": "ObjectHolder", "args": [expr]})
            continue
        if ":" in name or m.group(2) == "class":
            continue  # holders pointing at other mods (e.g. minecraft:)
        kind = {"Blocks": "block", "Items": "item", "Potions": "potion", "Sounds": "sound", "Fluids": "fluid",
                "Entities": "entity"}.get(holder, holder.lower())
        key = (kind, name)
        if key in rows:
            rows[key]["object_holder"] = f"{owner}.{holder}.{m.group(3)}"
        else:
            add(kind, name, module_of(p), m.group(2), f"{rel(p)}:{ln}", "ObjectHolder-only")
            rows[key]["object_holder"] = f"{owner}.{holder}.{m.group(3)}"

# 2b) Fluids (Athenaeum createFluid)
for p in java_files():
    src = read(p)
    for m in re.finditer(r"createFluid\(\s*\"(\w+)\"", src):
        add("fluid", m.group(1), module_of(p), "", f"{rel(p)}:{line_of(src, m.start())}", "athenaeum.createFluid")

# 3) Tile entities
for p in java_files():
    src = read(p)
    for m in re.finditer(r"registerTileEntities\s*\(", src):
        args = split_args(call_args(src, m.end() - 1))
        if not args or args[0] != "registry":
            continue
        for a in args[1:]:
            c = a.replace(".class", "").strip()
            add("tile_entity", re.sub(r"(?<!^)(?=[A-Z])", "_", c.replace("Tile", "", 1)).lower(), module_of(p), c,
                f"{rel(p)}:{line_of(src, m.start())}", "registerTileEntities")

# 4) Sounds from sounds.json
import json
for k in json.load(open(os.path.join(ASSETS, "sounds.json"))):
    add("sound", k, "core", "", "src/main/resources/assets/pyrotech/sounds.json", "sounds.json")

# 5) Metadata variant enums (flattening candidates)
variants = []
for cls in ["ItemMaterial", "ItemRock", "BlockRock", "BlockCobblestone", "BlockCampfire", "BlockKilnPit", "BlockDryingRack",
            "BlockStrawBed"]:
    p = CLASS_FILE.get(cls)
    if not p:
        continue
    src = read(p)
    em = re.search(r"enum\s+EnumType[^{]*\{(.*?);", src, re.S)
    if not em:
        continue
    for c in re.finditer(r"([A-Z_0-9]+)\s*\(\s*(\d+)\s*,\s*([^,)]+)", em.group(1)):
        vname = resolve_expr(c.group(3), cls)
        variants.append({"owner_class": cls, "constant": c.group(1), "meta": int(c.group(2)), "variant": vname or c.group(3),
                         "source": f"{rel(p)}:{line_of(src, em.start() + c.start())}"})

# Cross-reference assets
bs = {f[:-5] for f in os.listdir(os.path.join(ASSETS, "blockstates"))}
im = {f[:-5] for f in os.listdir(os.path.join(ASSETS, "models/item"))}
out = []
for (kind, name), r in sorted(rows.items(), key=lambda x: (x[0][0], x[0][1])):
    r["registered_via"] = sorted(r["registered_via"])
    if kind == "block":
        r["blockstate_json"] = name in bs
    if kind == "item":
        r["item_model_json"] = name in im
    tk = ("tile" if kind == "block" else "item") + ".pyrotech." + name.replace("_", ".") + ".name"
    r["en_us_name"] = lang.get(tk, "")
    out.append(r)

for i, r in enumerate(out):
    r["id"] = f"REG-{r['kind'].upper().replace('_', '')}-{i + 1:04d}"
    r["status"] = "not_started"

write_json(f"{OUT}/registry_inventory.json", {"entries": out, "metadata_variants": variants, "unresolved": unresolved})
write_csv(f"{OUT}/registry_inventory.csv", out,
          ["id", "kind", "registry_name", "module", "java_class", "object_holder", "registered_via", "blockstate_json",
           "item_model_json", "en_us_name", "sources", "status"])
write_csv(f"{OUT}/metadata_variants.csv", variants, ["owner_class", "constant", "meta", "variant", "source"])
from collections import Counter
print(Counter(r["kind"] for r in out))
print("variants:", Counter(v["owner_class"] for v in variants))
print("unresolved:", len(unresolved))
for u in unresolved[:40]:
    print("  ", u["file"].split("pyrotech/")[-1], u["line"], u["call"], u["args"][-1][:80])
