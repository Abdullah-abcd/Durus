#!/usr/bin/env python3
"""Refuse un agent sans tache 'doing', et toute edition directe de tasks.json."""
import json, os, re, sys
for f in (sys.stdin, sys.stdout, sys.stderr): f.reconfigure(encoding="utf-8")
ev = json.load(sys.stdin); tool = ev.get("tool_name", ""); i = ev.get("tool_input", {})
root = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
path = os.path.join(root, "tasks.json")
def no(m): print(m, file=sys.stderr); sys.exit(2)
if tool in ("Edit", "Write"):
    if os.path.realpath(os.path.join(ev.get("cwd", root), i.get("file_path", ""))) == os.path.realpath(path):
        no("tasks.json ne se modifie que par: python3 .claude/tasks.py add|set")
elif tool == "SendMessage":
    if i.get("to") != "main":
        no("Un agent fait une seule tache puis il est ferme. Lance un nouvel agent avec le modele voulu.")
elif tool in ("Agent", "Task"):
    model = i.get("model") or ""
    if "fable" in model.lower() and "MODELE CHER:" not in i.get("prompt", ""):
        no("Le modele le plus cher sert a reflechir (architecture, idee neuve, decision qui touche beaucoup de choses), jamais a implementer, tester, corriger ni chercher. Si c'est le cas, ajoute au prompt une ligne 'MODELE CHER: <raison>' et annonce-le avec \U0001F7E3. Sinon un modele moins cher.")
    ids = set(re.findall(r"\bT-\d{3,}\b", i.get("description", "") + " " + i.get("prompt", "")))
    try: doing = {t["id"] for t in json.load(open(path, encoding="utf-8"))["tasks"] if t["status"] == "doing"}
    except (OSError, ValueError, KeyError): doing = set()
    if not ids & doing:
        no("Agent refuse: inscris la tache (tasks.py add), passe-la en doing (tasks.py set T-xxx doing), puis cite T-xxx dans le prompt.")
    if not model and i.get("subagent_type") != "fork":
        print(json.dumps({"hookSpecificOutput": {"hookEventName": "PreToolUse", "updatedInput": {**i, "model": "sonnet"}}}))
