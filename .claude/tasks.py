#!/usr/bin/env python3
"""Seule porte d'entree de tasks.json. python3 .claude/tasks.py --help"""
import argparse, datetime, json, os, re, sys, tempfile
try: import fcntl
except ImportError: fcntl = None  # Windows
for f in (sys.stdin, sys.stdout, sys.stderr): f.reconfigure(encoding="utf-8")
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FILE = os.path.join(ROOT, "tasks.json")
STATUS = ("todo", "doing", "blocked", "later", "done")

def load():
    if not os.path.exists(FILE):
        return {"tasks": []}
    with open(FILE, encoding="utf-8") as f:
        data = json.load(f)
    seen = set()
    for t in data["tasks"]:
        if not re.fullmatch(r"T-\d{3,}", t["id"]) or t["id"] in seen or t["status"] not in STATUS:
            sys.exit(f"tasks.json invalide: {t}")
        seen.add(t["id"])
    return data

def save(data):
    fd, tmp = tempfile.mkstemp(dir=ROOT)
    with os.fdopen(fd, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=1)
        f.write("\n")
    os.chmod(tmp, 0o644)
    os.replace(tmp, FILE)

def main():
    p = argparse.ArgumentParser(); s = p.add_subparsers(dest="cmd", required=True)
    a = s.add_parser("add"); a.add_argument("title"); a.add_argument("--status", choices=STATUS, default="todo"); a.add_argument("--note", default="")
    u = s.add_parser("set"); u.add_argument("id"); u.add_argument("status", choices=STATUS); u.add_argument("--note"); u.add_argument("--agent")
    l = s.add_parser("list"); l.add_argument("--all", action="store_true"); l.add_argument("--json", action="store_true")
    x = p.parse_args()
    now = datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds")
    with open(os.path.join(ROOT, ".claude", ".tasks.lock"), "w") as lock:
        if fcntl: fcntl.flock(lock, fcntl.LOCK_EX)
        else:
            import msvcrt; lock.seek(0); msvcrt.locking(lock.fileno(), msvcrt.LK_LOCK, 1)
        d = load(); T = d["tasks"]
        if x.cmd == "add":
            if not x.title.strip(): sys.exit("titre vide")
            n = max((int(t["id"][2:]) for t in T), default=0) + 1
            T.append(dict(id=f"T-{n:03d}", title=x.title.strip(), status=x.status, note=x.note, agent="", createdAt=now, updatedAt=now, history=[[now, x.status]]))
            save(d); print(T[-1]["id"])
        elif x.cmd == "set":
            t = next((t for t in T if t["id"] == x.id), None)
            if not t: sys.exit(f"{x.id} inconnue")
            if x.status in ("blocked", "later") and not (x.note or t["note"]): sys.exit("--note obligatoire: pourquoi, et quand reprendre")
            if t["status"] != x.status: t["history"].append([now, x.status])
            t.update(status=x.status, updatedAt=now)
            if x.note is not None: t["note"] = x.note
            if x.agent is not None: t["agent"] = x.agent
            save(d); print(x.id, x.status)
        else:
            R = [t for t in T if x.all or t["status"] != "done"]
            print(json.dumps(R, ensure_ascii=False) if x.json else "\n".join(f'{t["id"]} {t["status"]:8}{t["title"]}' + (f' ({t["note"]})' if t["note"] else "") for t in R) or "aucune tache ouverte")
if __name__ == "__main__": main()
