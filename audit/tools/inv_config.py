"""Configuration inventory: every @Config field in every ModuleXConfig class."""
import os, re, glob
import javalang
from jparse import *

OUT = AUDIT_OUT


def initializer(src, start_idx):
    """Return text from the '=' after start_idx to the terminating ';' at depth 0."""
    i = src.find("=", start_idx)
    semi = src.find(";", start_idx)
    if i == -1 or (semi != -1 and semi < i):
        return None
    depth, j, instr = 0, i + 1, False
    while j < len(src):
        ch = src[j]
        if ch == '"' and src[j - 1] != "\\":
            instr = not instr
        elif not instr:
            if ch in "({[":
                depth += 1
            elif ch in ")}]":
                depth -= 1
            elif ch == ";" and depth == 0:
                return re.sub(r"\s+", " ", src[i + 1:j]).strip()
        j += 1
    return None


def ann_value(ann, src):
    if ann.element is None:
        return None
    return re.sub(r"\s+", " ", src_slice_ann(ann, src))


def src_slice_ann(ann, src):
    # crude: re-render annotation args
    def lit(e):
        if e is None:
            return "(no bounds)"
        if isinstance(e, javalang.tree.Literal):
            return e.value
        if isinstance(e, javalang.tree.ElementValuePair):
            return f"{e.name}={lit(e.value)}"
        if isinstance(e, javalang.tree.ElementArrayValue):
            return "[" + ", ".join(lit(x) for x in e.values) + "]"
        if isinstance(e, javalang.tree.BinaryOperation):
            return f"{lit(e.operandl)} {e.operator} {lit(e.operandr)}"
        if isinstance(e, javalang.tree.MemberReference):
            return (e.qualifier + "." if e.qualifier else "") + e.member
        if isinstance(e, javalang.tree.MethodInvocation):
            return (e.qualifier + "." if e.qualifier else "") + e.member + "(...)"
        if isinstance(e, list):
            return ", ".join(lit(x) for x in e)
        return type(e).__name__
    return lit(ann.element)


def comment_text(ann):
    vals = []

    def walk(e):
        if isinstance(e, javalang.tree.Literal) and e.value.startswith('"'):
            vals.append(e.value[1:-1])
        elif isinstance(e, javalang.tree.BinaryOperation):
            l, r = [], []
            walk(e.operandl)
            walk(e.operandr) if isinstance(e.operandr, javalang.tree.Literal) and e.operandr.value.startswith('"') else vals.append("<" + src_slice_ann(type("A", (), {"element": e.operandr})(), "") + ">")
        elif isinstance(e, javalang.tree.ElementArrayValue):
            for v in e.values:
                walk(v)
        elif isinstance(e, list):
            for v in e:
                walk(v)
        elif isinstance(e, javalang.tree.ElementValuePair):
            walk(e.value)
    walk(ann.element)
    return " ".join(v for v in vals).strip()


def type_str(t):
    if t is None:
        return "?"
    s = t.name
    if getattr(t, "arguments", None):
        s += "<" + ",".join(type_str(a.type) if a.type else "?" for a in t.arguments) + ">"
    if t.dimensions:
        s += "[]" * len(t.dimensions)
    return s


rows = []
ignored = []
for path in sorted(glob.glob(os.path.join(SRC, PKG_ROOT, "modules/**/Module*Config.java"), recursive=True)) + [os.path.join(SRC, PKG_ROOT, "ModPyrotechConfig.java")]:
    src = read(path)
    lines = src.split("\n")
    tree = parse(path)
    module = module_of(path)
    top = [t for t in tree.types][0]
    cfg_ann = [a for a in top.annotations if a.name.endswith("Config")]
    file_name = None
    if cfg_ann:
        m = re.search(r'name\s*=\s*([^)]+)\)', src)
        file_name = resolve_expr(m.group(1).replace('"/"', '"/"'), top.name) if m else None
    nested = {c.name: c for c in top.body if isinstance(c, javalang.tree.ClassDeclaration)}

    def line_index(line):
        return sum(len(l) + 1 for l in lines[:line - 1])

    def emit(cls, category, prefix_owner):
        for f in cls.fields:
            for d in f.declarators:
                anns = {a.name.split(".")[-1]: a for a in f.annotations}
                ln = f.position.line if f.position else d.position.line if d.position else 0
                init = initializer(src, line_index(ln) + lines[ln - 1].find(d.name)) if ln else None
                t = type_str(f.type)
                if "Ignore" in anns:
                    ignored.append({"module": module, "category": category, "key": d.name, "type": t,
                                    "source": f"{rel(path)}:{ln}"})
                    continue
                if t in nested:
                    emit(nested[t], d.name, t)
                    continue
                rng = {}
                for rn in ("RangeInt", "RangeDouble"):
                    if rn in anns:
                        rng[rn] = src_slice_ann(anns[rn], src)
                cmt = comment_text(anns["Comment"]) if "Comment" in anns else ""
                rows.append({
                    "id": f"CFG-{module.upper().replace('.', '-')}-{(category + '.' if category else '')}{d.name}",
                    "module": module,
                    "config_file": f"config/{file_name}.cfg" if file_name else "",
                    "category": category or "general",
                    "key": d.name,
                    "type": t,
                    "default": init,
                    "range": "; ".join(f"{k}({v})" for k, v in rng.items()),
                    "requires_restart": "RequiresMcRestart" in anns or "RequiresWorldRestart" in anns,
                    "comment": cmt,
                    "source": f"{rel(path)}:{ln}",
                })

    emit(top, "", top.name)

# Expand Map defaults populated by static blocks or double-brace initializers.
import collections
for r in rows:
    if r["type"].startswith("Map<"):
        src = read(os.path.join(REF, r["source"].split(":")[0]))
        entries = re.findall(r"\b" + r["key"] + r"\.put\(\s*([^;]+?)\);", src)
        if r["default"] and "{{" in r["default"]:
            entries += re.findall(r"put\(\s*([^;]+?)\);", r["default"])
        r["map_entries"] = [re.sub(r"\s+", " ", e) for e in entries]
        r["default"] = (r["default"] or "") + f"  [+{len(entries)} entries]"
write_csv(f"{OUT}/config_inventory.csv", rows,
          ["id", "module", "config_file", "category", "key", "type", "default", "range", "requires_restart", "comment", "source", "map_entries"])
write_json(f"{OUT}/config_inventory.json", {"entries": rows, "runtime_ignored_fields": ignored})
print(len(rows), "config entries;", len(ignored), "@Config.Ignore runtime fields")
from collections import Counter
print(Counter(r["module"] for r in rows))
print(Counter(r["type"] for r in rows).most_common(12))
