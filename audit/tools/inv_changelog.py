"""Regression checklist: every 'Fixed' changelog entry upstream, so previously fixed bugs are not reintroduced."""
import re, os
from jparse import *
OUT = AUDIT_OUT
lines = read(os.path.join(REF, "docs/changelog.md")).splitlines()
ver, section, rows = None, None, []
for ln in lines:
    m = re.match(r"^(?:#+\s*|\*\*)([0-9][\w.\-]*)(?:\*\*)?\s*$", ln.strip())
    if m:
        ver, section = m.group(1), None; continue
    s = re.match(r"^\s*\*\s*(?:\*\*)?(Fixed|Added|Changed|Removed|Translators|Deprecated|Updated)\s*:?\s*(?:\*\*)?:?\s*$", ln)
    if s:
        section = s.group(1); continue
    it = re.match(r"^\s{2,}\*\s+(.*)$", ln)
    if it and section == "Fixed" and ver:
        txt = it.group(1).strip()
        iss = re.findall(r"#(\d+)", txt)
        rows.append({"id": f"REG-FIX-{len(rows)+1:03d}", "version": ver, "fix": txt, "issues": iss, "regression_test": "", "status": "not_started"})
write_csv(f"{OUT}/regression_checklist.csv", rows, ["id", "version", "fix", "issues", "regression_test", "status"])
print(len(rows), "fixed entries;", len({i for r in rows for i in r["issues"]}), "distinct issue refs")
