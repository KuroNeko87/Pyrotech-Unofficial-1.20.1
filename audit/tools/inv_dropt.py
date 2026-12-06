"""Dropt inventory: every rule Pyrotech generates via DroptLoadRulesEvent, decomposed into conditions/drops."""
import os, re
from jparse import *

OUT = AUDIT_OUT
P = resolve_class("PluginDropt", None)
src = read(P)

# variable -> item string (human readable)
var = {}
_first_group = src.find("if (enabled(")
for m in re.finditer(r"String\s+(\w+)\s*=\s*item\(([^;]+)\);", src[:_first_group]):
    args = [a.strip() for a in m.group(1 + 1).split(",")]
    if args[0].startswith('"'):
        mod, name = args[0].strip('"'), args[1].strip('"')
        meta = args[2] if len(args) > 2 else "0"
    else:
        mod, name = "pyrotech", resolve_expr(args[0], "PluginDropt") or args[0]
        meta = args[1] if len(args) > 1 else "0"
    meta = meta.replace("OreDictionary.WILDCARD_VALUE", "*")
    mm = re.match(r"(\w+)\.EnumType\.(\w+)\.getMeta\(\)", meta)
    if mm:
        meta = f"{mm.group(1)}.{mm.group(2)}"
    var[m.group(1)] = f"{mod}:{name}" + ("" if meta in ("0",) else f"[{meta}]")


def balanced(s, i):
    d = 0
    for j in range(i, len(s)):
        if s[j] == "(":
            d += 1
        elif s[j] == ")":
            d -= 1
            if d == 0:
                return j
    return len(s)


def sub_vars(t):
    return re.sub(r"\b(" + "|".join(sorted(var, key=len, reverse=True)) + r")\b", lambda m: var[m.group(1)], t)


# group spans
groups = [(m.start(), m.group(1)) for m in re.finditer(r"if\s*\(\s*enabled\(\"(\w+)\"\)\s*\)", src)]
rules = []
for m in re.finditer(r"list\.add\(\s*rule\(\)", src):
    end = balanced(src, m.start() + len("list.add"))
    body = src[m.start():end + 1]
    grp = [g for s, g in groups if s < m.start()]
    group = grp[-1] if grp else "(ungrouped)"
    pre = src[max(0, m.start() - 600):m.start()]
    cond_explosion_cfg = "REDUCE_EXPLOSION_DROPS" in pre.split("list.add")[-1]
    # comments immediately preceding
    cm = re.findall(r"//\s*(.+)", pre.split(");")[-1])
    blocks = re.search(r"matchBlocks\((.*?)\)\s*\n\s*\.", body, re.S)
    harv = re.search(r"\.matchHarvester\(harvester\(\)(.*?)\)\s*\n\s*\.", body, re.S)
    htype = re.search(r"EnumHarvesterType\.(\w+)", body)
    hand = re.search(r"\.mainHand\(\s*(?:EnumListType\.(\w+)\s*,\s*)?(.*?)\)\s*\n", body, re.S)
    strat = re.search(r"EnumReplaceStrategy\.(\w+)", body)
    drops = []
    for dm in re.finditer(r"drop\(\)", body):
        e = body.find("drop()", dm.end())
        seg = body[dm.start(): e if e != -1 else len(body)]
        seg = seg.split("})")[0]
        it = re.search(r"\.items\((.*?)\}\s*(?:,\s*(range\([^)]*\)))?", seg, re.S)
        wt = re.search(r"weight\((\d+)(?:\s*,\s*(\d+))?\)", seg)
        drops.append({
            "items": sub_vars(re.sub(r"\s+", " ", it.group(1))).replace("new String[]{", "").strip() if it else "(nothing)",
            "range": it.group(2) if it and it.group(2) else "",
            "weight": wt.group(1) if wt else "",
            "weight_per_fortune": wt.group(2) if wt and wt.group(2) else "",
            "count_per_fortune": (re.search(r"range\(\s*\d+\s*,\s*\d+\s*,\s*(\d+)\)", it.group(2)).group(1) if it and it.group(2) and it.group(2).count(",") == 2 else ""),
            "silktouch": "silktouch" in seg.lower(),
            "xp": bool(re.search(r"\.xp\(", seg)),
        })
    feats = sorted(set(re.findall(r"\.(matchSilkTouch|matchFortune|matchDimensions|matchBiomes|matchVerticalRange|matchSpawnDistance|matchGameStages|dropStrategy|dropCount|fortuneModifier|dropsOnly|debug|replaceStrategy|matchDrops|allowSilkTouch|matchHarvester|silktouch)\(", body)))
    dc = re.search(r"\.dropCount\((range\([^)]*\))\)", body)
    ds = re.search(r"EnumDropStrategy\.(\w+)", body)
    rules.append({
        "drop_count": dc.group(1) if dc else "range(1) (Dropt default)",
        "drop_strategy": ds.group(1) if ds else "REPEAT (Dropt default)",
        "id": f"DRT-{len(rules) + 1:03d}",
        "rule_group": group,
        "config_toggle": f"plugin.Dropt.cfg ENABLED_RULES[{group}]",
        "only_when_REDUCE_EXPLOSION_DROPS": cond_explosion_cfg,
        "comment": " / ".join(cm),
        "match_blocks": sub_vars(re.sub(r"\s+", " ", blocks.group(1))).replace("new String[]{", "").replace("}", "").strip() if blocks else "",
        "harvester_type": htype.group(1) if htype else "ANY",
        "main_hand": (hand.group(1) or "") + " " + sub_vars(re.sub(r"\s+", " ", hand.group(2))) if hand else "",
        "replace_strategy": strat.group(1) if strat else "REPLACE_ALL (Dropt default)",
        "drops": drops,
        "features_used": feats,
        "source": f"{rel(P)}:{line_of(src, m.start())}",
        "proposed_modern": "",
        "status": "not_started",
    })


# --- expand helper-generated rules (addRockDrops / addBlockReplace) ---
helper_start = src.find("private void addBlockReplace")
templates = [r for r in rules if int(r["source"].rsplit(":", 1)[1]) >= line_of(src, helper_start)]
rules = [r for r in rules if r not in templates]
tmpl_block_replace = templates[0]
tmpl_rock = templates[1:]  # explosion, non-player, crude pickaxe, pickaxe>=2


def itm(expr, local):
    expr = expr.strip()
    if expr in local:
        return local[expr]
    if expr in var:
        return var[expr]
    m = re.match(r"item\((.*)\)$", expr)
    if not m:
        return expr
    a = [x.strip() for x in m.group(1).split(",")]
    if a[0].startswith('"'):
        mod, name, meta = a[0].strip('"'), a[1].strip('"'), (a[2] if len(a) > 2 else "0")
    else:
        mod, name, meta = "pyrotech", resolve_expr(a[0], "PluginDropt") or a[0], (a[1] if len(a) > 1 else "0")
    meta = meta.replace("OreDictionary.WILDCARD_VALUE", "*")
    mm = re.match(r"(\w+)\.(?:EnumType|DirtType)\.(\w+)\.get(?:Meta|Metadata)\(\)", meta)
    if mm:
        meta = f"{mm.group(1)}.{mm.group(2)}"
    return f"{mod}:{name}" + ("" if meta == "0" else f"[{meta}]")


for gm in re.finditer(r"if\s*\(\s*enabled\(\"(\w+)\"\)\s*\)\s*\{(.*?)\n    \}", src, re.S):
    g, body = gm.group(1), gm.group(2)
    if "list.add" in body:
        continue
    local = {}
    for lm in re.finditer(r"String\s+(\w+)\s*=\s*(item\([^;]+\));", body):
        local[lm.group(1)] = itm(lm.group(2), local)
    for cm in re.finditer(r"this\.(addRockDrops|addBlockReplace)\(([^;]+)\);", body):
        args = [a.strip() for a in cm.group(2).split(",")][:-1]
        vals = [itm(a, local) for a in args]
        ln = line_of(src, gm.start() + cm.start())
        if cm.group(1) == "addBlockReplace":
            match, repl = vals
            new = [dict(tmpl_block_replace, match_blocks=match,
                        drops=[{"items": repl, "range": "", "weight": "1", "weight_per_fortune": "", "count_per_fortune": "", "silktouch": "EXCLUDED", "xp": False}],
                        comment="block replace (silk touch excluded): breaking yields the replacement block")]
        else:
            match, rock = vals[0], vals[1]
            repl = vals[2] if len(vals) > 2 else None
            new = []
            for t in tmpl_rock:
                d = []
                for dd in t["drops"]:
                    dd = dict(dd)
                    if dd["items"] == "rock":
                        dd["items"] = rock
                    if dd["items"] == "replaceBlock":
                        dd["items"] = repl or "(nothing)"
                    d.append(dd)
                mh = t["main_hand"]
                if "pickaxe;2;-1" in mh:
                    d = [d[0], {"items": repl or "(nothing)", "range": "", "weight": "1 (default)", "weight_per_fortune": "", "count_per_fortune": "", "silktouch": False, "xp": False}]
                if "ItemCrudePickaxe" in mh:
                    mh = "WHITELIST pyrotech:crude_pickaxe[*]"
                new.append(dict(t, match_blocks=match, drops=d, main_hand=mh))
        for n in new:
            n = dict(n)
            n["rule_group"] = g
            n["config_toggle"] = f"plugin.Dropt.cfg ENABLED_RULES[{g}]"
            n["source"] = f"{rel(P)}:{ln} (via {cm.group(1)} template {n['source'].rsplit(':', 1)[1]})"
            rules.append(n)

for i, r in enumerate(rules):
    r["id"] = f"DRT-{i + 1:03d}"

# classify modern replacement
for r in rules:
    if "ItemCrudePickaxe" in r["main_hand"]:
        r["main_hand"] = "WHITELIST pyrotech:crude_pickaxe[*]"
    r["main_hand"] = r["main_hand"].replace("new String[]{", "").replace("}", "").replace('"', "").strip()
    if r["main_hand"] and not r["main_hand"].startswith(("WHITELIST", "BLACKLIST")):
        r["main_hand"] = "WHITELIST " + r["main_hand"]  # Dropt default list type
    r["semantics_note"] = ("BLACKLIST tool;min;max = rule applies when the held item is NOT a <tool> with harvest level in [min,max]; "
                           "i.e. weaker tools / non-tools") if "BLACKLIST" in r["main_hand"] else ""
    mh, hb = r["main_hand"], r["harvester_type"]
    if hb == "EXPLOSION":
        r["proposed_modern"] = "GLM with explosion condition (minecraft:survives_explosion inverse / custom pyrotech:explosion_source) gated by server config reduce_explosion_drops"
    elif "EMPTY" in mh:
        r["proposed_modern"] = "GLM + custom condition pyrotech:empty_main_hand (or match_tool absent item)"
    elif ";" in mh:
        r["proposed_modern"] = "GLM + custom condition pyrotech:tool_action_tier (tool type via ToolAction / tag, harvest tier range via data-driven tier ordering)"
    else:
        r["proposed_modern"] = "Global Loot Modifier (weighted_add / replace) with block-tag condition"
    if r["replace_strategy"].startswith("REPLACE_ALL"):
        r["proposed_modern"] += "; replaces original drops"

write_json(f"{OUT}/dropt_inventory.json", {"item_variables": var, "rules": rules, "templates": templates,
            "rule_toggle_keys": re.findall(r"\"(\w+)\",?\n", read(resolve_class("ModulePluginDroptConfig", None)).split("String[] rules")[1].split("};")[0])})
write_csv(f"{OUT}/dropt_inventory.csv", rules, ["id", "rule_group", "config_toggle", "only_when_REDUCE_EXPLOSION_DROPS", "comment",
                                                "match_blocks", "harvester_type", "main_hand", "replace_strategy", "drop_count", "drop_strategy", "drops",
                                                "features_used", "semantics_note", "proposed_modern", "source", "status"])
from collections import Counter
print("conditional on REDUCE_EXPLOSION_DROPS:", sum(1 for r in rules if r["harvester_type"] == "EXPLOSION"))
print("rules using fortune:", sum(1 for r in rules if any(d.get("weight_per_fortune") or d.get("count_per_fortune") for d in r["drops"])))
print("drop strategies:", Counter(r["drop_strategy"] for r in rules), "drop counts:", Counter(r["drop_count"] for r in rules))
print(len(rules), "rules;", len(set(r["rule_group"] for r in rules)), "groups")
print(Counter(r["rule_group"] for r in rules))
print(Counter(r["harvester_type"] for r in rules), Counter(r["replace_strategy"] for r in rules))
print(Counter(f for r in rules for f in r["features_used"]))
