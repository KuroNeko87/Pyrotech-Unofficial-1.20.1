"""Shared helpers for static analysis of the Pyrotech 1.12.2 source (Java 8)."""
import os, re, json, csv
import javalang

_HERE = os.path.dirname(os.path.abspath(__file__))
# Layout-independent paths (override with env vars). Workspace layout: tools/ + out/audit + reference/
# Project layout (C:\\Modding\\Minecraft\\Pyrotech): audit/tools/ + audit/ + reference/<extracted zips>
_ROOT = os.environ.get("PYRO_ROOT", os.path.abspath(os.path.join(_HERE, "..", "..") if os.path.basename(os.path.dirname(_HERE)) == "audit" else os.path.join(_HERE, "..")))
REF = os.environ.get("PYRO_REF", os.path.join(_ROOT, "reference", "pyrotech-1.12"))
ATH_SRC = os.environ.get("PYRO_ATH", os.path.join(_ROOT, "reference", "athenaeum-1.12", "src", "main", "java"))
AUDIT_OUT = os.environ.get("PYRO_OUT", os.path.join(_ROOT, "audit") if os.path.basename(os.path.dirname(_HERE)) == "audit" else os.path.join(_ROOT, "out", "audit"))
DATA = os.path.join(_HERE, "data")
SRC = os.path.join(REF, "src/main/java")
RES = os.path.join(REF, "src/main/resources")
PKG_ROOT = "com/codetaylor/mc/pyrotech"

_cache = {}


def java_files(root=SRC):
    for d, _, fs in os.walk(root):
        for f in fs:
            if f.endswith(".java"):
                yield os.path.join(d, f)


def rel(path):
    return os.path.relpath(path, REF).replace(os.sep, "/")


def read(path):
    with open(path, encoding="utf-8", errors="replace") as fh:
        return fh.read()


def parse(path):
    if path not in _cache:
        try:
            _cache[path] = javalang.parse.parse(read(path))
        except Exception as e:  # noqa
            _cache[path] = None
    return _cache[path]


def module_of(path):
    r = rel(path)
    m = re.search(r"pyrotech/modules/(tech/[a-z]+|[a-z]+)/", r)
    if m:
        return m.group(1).replace("/", ".")
    m = re.search(r"pyrotech/([a-z]+)/", r)
    return m.group(1) if m else "root"


def line_of(src, idx):
    return src.count("\n", 0, idx) + 1


# ---------------------------------------------------------------------------
# String-constant resolution (NAME = "foo", MOD_ID = "pyrotech", concatenation)
# ---------------------------------------------------------------------------
_CONST = None


def string_constants():
    """Map 'ClassName.FIELD' -> value for static final String constants."""
    global _CONST
    if _CONST is not None:
        return _CONST
    raw = {}
    for p in java_files():
        src = read(p)
        cls_stack = []
        for m in re.finditer(r"(class|interface|enum)\s+(\w+)|static\s+final\s+String\s+(\w+)\s*=\s*([^;]+);", src):
            if m.group(1):
                cls_stack.append(m.group(2))
            elif cls_stack:
                # attribute constant to nearest enclosing class name preceding it (approximation)
                raw.setdefault(f"{cls_stack[-1]}.{m.group(3)}", (m.group(4).strip(), cls_stack[-1]))
                fc = os.path.basename(p)[:-5]
                if cls_stack[-1] != fc:
                    raw[f"{fc}.{cls_stack[-1]}.{m.group(3)}"] = (m.group(4).strip(), cls_stack[-1])
    resolved = {}

    def res(expr, owner, depth=0):
        if depth > 10:
            return None
        parts = [x.strip() for x in re.split(r"\+(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", expr)]
        out = ""
        for part in parts:
            if part.startswith('"') and part.endswith('"'):
                out += part[1:-1]
            else:
                key = part if "." in part else f"{owner}.{part}"
                if key.count(".") >= 2 and ".".join(key.split(".")[-3:]) in raw:
                    key = ".".join(key.split(".")[-3:])
                else:
                    key = ".".join(key.split(".")[-2:])
                if key in resolved:
                    out += resolved[key]
                elif key in raw:
                    v = res(raw[key][0], raw[key][1], depth + 1)
                    if v is None:
                        return None
                    resolved[key] = v
                    out += v
                else:
                    return None
        return out

    for k, (expr, owner) in raw.items():
        v = res(expr, owner)
        if v is not None:
            resolved[k] = v
    _CONST = resolved
    return resolved


def resolve_expr(expr, owner):
    c = string_constants()
    expr = expr.strip()
    if expr.startswith('"') and expr.endswith('"') and expr.count('"') == 2:
        return expr[1:-1]
    out = ""
    for part in [x.strip() for x in expr.split("+")]:
        if part.startswith('"') and part.endswith('"'):
            out += part[1:-1]
        else:
            key = part if "." in part else f"{owner}.{part}"
            k3 = ".".join(key.split(".")[-3:])
            key = k3 if key.count(".") >= 2 and k3 in c else ".".join(key.split(".")[-2:])
            if key in c:
                out += c[key]
            else:
                return None
    return out


def write_csv(path, rows, fields):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", newline="", encoding="utf-8") as fh:
        w = csv.DictWriter(fh, fieldnames=fields, extrasaction="ignore")
        w.writeheader()
        for r in rows:
            w.writerow({k: (json.dumps(v) if isinstance(v, (list, dict)) else v) for k, v in r.items()})


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as fh:
        json.dump(obj, fh, indent=2, ensure_ascii=False)


_BY_NAME = None


def resolve_class(name, from_file, extra_roots=()):
    """Resolve a simple class name to a file using imports / same package of from_file."""
    global _BY_NAME
    if _BY_NAME is None:
        _BY_NAME = {}
        for root in (SRC,) + tuple(extra_roots):
            for d, _, fs in os.walk(root):
                for f in fs:
                    if f.endswith(".java"):
                        _BY_NAME.setdefault(f[:-5], []).append(os.path.join(d, f))
    cands = _BY_NAME.get(name, [])
    if len(cands) <= 1:
        return cands[0] if cands else None
    src = read(from_file) if from_file else ""
    im = re.search(r"import\s+([\w.]+)\." + name + r"\s*;", src)
    if im:
        want = im.group(1).replace(".", "/") + "/" + name + ".java"
        for c in cands:
            if c.endswith(want):
                return c
    if from_file:
        d = os.path.dirname(from_file)
        for c in cands:
            if os.path.dirname(c) == d:
                return c
    return cands[0]
