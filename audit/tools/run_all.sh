#!/bin/sh
# Regenerates every M0 audit inventory from the pinned reference sources.
set -e
cd "$(dirname "$0")"

for s in inv_config.py inv_registry.py inv_recipes.py inv_oredict.py inv_dropt.py inv_deps_api_compat.py inv_misc.py; do
  echo "== $s"; python3 "$s"
done
python3 inv_features.py; python3 inv_changelog.py
python3 gen_docs.py
python3 summary.py
