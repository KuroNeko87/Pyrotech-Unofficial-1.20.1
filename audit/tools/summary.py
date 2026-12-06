"""Writes audit/summary.json – headline counts used in PROJECT_STATUS / M0 summary."""
import json, csv, os
from collections import Counter
_HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.dirname(_HERE) if os.path.basename(os.path.dirname(_HERE)) == "audit" else os.path.join(_HERE, "..", "out", "audit")
def rows(f): return list(csv.DictReader(open(os.path.join(A, f), encoding="utf-8")))
def J(f): return json.load(open(os.path.join(A, f), encoding="utf-8"))
reg = J("registry_inventory.json"); d = J("deps_api_compat.json"); m = J("misc_inventories.json"); dr = J("dropt_inventory.json")
s = {"registry": dict(Counter(r["kind"] for r in reg["entries"])), "metadata_variants": len(reg["metadata_variants"]),
     "config_entries": len(rows("config_inventory.csv")), "config_runtime_fields": len(J("config_inventory.json")["runtime_ignored_fields"]),
     "recipe_registries": len(rows("recipe_inventory.csv")), "crafting_json": len(rows("crafting_json_inventory.csv")),
     "custom_crafting_serializers": sorted({r["type"] for r in rows("crafting_json_inventory.csv") if r["type"].startswith("pyrotech:")}),
     "oredict_keys": len(rows("oredict_inventory.csv")), "oredict_refs": sum(int(r["n_refs"]) for r in rows("oredict_inventory.csv")),
     "dropt_rules": len(dr["rules"]), "dropt_groups": len({r["rule_group"] for r in dr["rules"]}),
     "dependency_symbols": dict(Counter(r["dependency"] for r in d["dependency_usage"])),
     "dependency_import_sites": {k: sum(r["n_files"] for r in d["dependency_usage"] if r["dependency"] == k) for k in sorted({r["dependency"] for r in d["dependency_usage"]})},
     "athenaeum_symbols": len(d["athenaeum_usage"]), "api_entries": len(d["api"]), "crafttweaker_methods": len(d["crafttweaker"]),
     "crafttweaker_classes": len({z["zen_class"] for z in d["crafttweaker"]}), "integration_feature_entries": len(d["integrations"]),
     **{k: len(m[k]) for k in ("interactions", "events", "packets", "worldgen")},
     "assets": len(rows("asset_inventory.csv")), "features": len(J("feature_inventory.json")), "upstream_fixes": len(rows("regression_checklist.csv"))}
json.dump(s, open(os.path.join(A, "summary.json"), "w"), indent=1)
print(json.dumps(s))
