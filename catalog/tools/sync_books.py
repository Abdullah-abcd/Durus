"""Copies the dictionary of :core (BookDictionary.kt) into books.json: one list of ids for the phone and the server.

python catalog/tools/sync_books.py [path of BookDictionary.kt]      French and English titles already written are kept."""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
KOTLIN = ROOT / "core/src/main/kotlin/com/durus/core/catalog/BookDictionary.kt"
BOOKS = ROOT / "catalog/durus_catalog/books.json"
_LINE = re.compile(r'^\s*book\("([a-z0-9_]+)", "([^"]+)", "([^"]+)", "([a-z]+)"(.*)\)\s*$', re.M)


def read(path):
    out = []
    for book_id, arabic, latin, subject, rest in _LINE.findall(Path(path).read_text(encoding="utf-8")):
        level = re.search(r"level = (\d)", rest)
        names = re.findall(r'"([^"]+)"', rest)
        out.append({"id": book_id, "ar": arabic, "la": latin, "s": subject, **({"l": int(level[1])} if level else {}),
                    "w": [] if "context = true" in rest else names + ([] if "ordinary = true" in rest else [arabic, latin])})
    return out


def main():
    old = json.loads(BOOKS.read_text(encoding="utf-8"))
    before = {b["id"]: b for b in old}
    new = []
    for b in read(sys.argv[1] if len(sys.argv) > 1 else KOTLIN):
        was = before.get(b["id"], {})
        new.append({**b, **{k: was[k] for k in ("fr", "en") if k in was}, "w": sorted(set(b["w"]) | set(was.get("w", [])))})
    rank = {b["id"]: i for i, b in enumerate(old)}
    new.sort(key=lambda b: (rank.get(b["id"], -1), b["id"]))      # new names are the precise ones: tried first
    BOOKS.write_text("[\n" + ",\n".join(json.dumps(b, ensure_ascii=False, separators=(",", ":")) for b in new) + "\n]\n", encoding="utf-8")
    print(len(new), "books; gone:", sorted(set(before) - {b["id"] for b in new}))


if __name__ == "__main__":
    main()
