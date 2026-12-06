"""Cross-platform runner (Windows-friendly) equivalent to run_all.sh. Requires: python 3.9+, pip install javalang"""
import subprocess, sys, os
here = os.path.dirname(os.path.abspath(__file__))
for s in ["inv_config.py", "inv_registry.py", "inv_recipes.py", "inv_oredict.py", "inv_dropt.py", "inv_deps_api_compat.py",
          "inv_misc.py", "inv_features.py", "inv_changelog.py", "gen_docs.py", "summary.py"]:
    print("==", s, flush=True)
    subprocess.run([sys.executable, os.path.join(here, s)], cwd=here, check=True)
