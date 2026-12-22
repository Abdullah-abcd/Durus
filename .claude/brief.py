#!/usr/bin/env python3
"""Resume de docs/STATE.md : vision, decisions, plan, et les 3 dernieres versions. --all v25 : une section precise."""
import os, re, sys
sys.stdout.reconfigure(encoding="utf-8")
p = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "docs", "STATE.md")
parts = re.split(r"(?m)^(?=## )", open(p, encoding="utf-8").read())
ver = [s for s in parts if re.match(r"## (Done in )?v\d", s)]
if len(sys.argv) > 1:
    q = sys.argv[-1]; print("".join(s for s in parts if q in s.split("\n", 1)[0]) or f"aucune section '{q}'")
else:
    print("".join(s for s in parts if s not in ver and not s.startswith("## Status")) + "".join(ver[-3:]))
    print(f"[{len(ver) - 3} versions plus anciennes masquees : grep -n mot docs/STATE.md, ou .claude/brief.py v25]")
