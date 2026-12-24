"""Section 5.3: refuses a bad catalogue before anyone sees it. Reads the files from disk, exactly as a phone would.

CatalogValidator of :core has the last word in the workflow. This one runs first and is stricter on the shape (unknown field, empty channel)."""
import gzip
import hashlib
import json
import re
from pathlib import Path

VIDEO_ID, CHANNEL_ID = re.compile(r"[\w-]{11}", re.A), re.compile(r"UC[\w-]{22}", re.A)
SCHOLAR_ID, SLUG = re.compile(r"S\d{3,6}", re.A), re.compile(r"[a-z0-9][a-z0-9_-]{0,63}")
KEEP = 0.9                  # videos and scholars, compared to the day before
MAX_COMMON, MAX_FILE = 2 * 1024 * 1024, 5 * 1024 * 1024
MAX_PLAIN = 60 * 1024 * 1024
STR, INT, BOOL, LIST, DICT = str, int, bool, list, dict
NUL = type(None)
# name -> (types, required)
VIDEO = {"id": (STR, 1), "c": (STR, 0), "t": (STR, 1), "tf": (STR, 0), "d": (INT, 0), "p": (INT, 0), "k": (STR, 0), "v": (STR, 0), "b": (STR, 0),
         "n": (INT, 0), "s": (LIST, 0), "l": (INT, 0), "g": (STR, 0), "tr": (LIST, 0), "h": (INT, 0), "r": (INT, 0)}
SHAPES = {
    "manifest": {"schema": (INT, 1), "version": (INT, 1), "generated_at": (STR, 1), "min_app": (INT, 1), "rules": (INT, 1), "counts": (DICT, 1),
                 "files": (DICT, 1), "removed": (LIST, 1)},
    "file": {"path": (STR, 1), "sha256": (STR, 1), "bytes": (INT, 1), "n": (INT, 0)},
    "common": {"schema": (INT, 1), "subjects": (LIST, 1), "channels": (LIST, 1), "series": (LIST, 1), "picks": (DICT, 1), "welcome": (STR, 0),
               "videos": (LIST, 1)},
    "subject": {"id": (STR, 1), "fr": (STR, 1), "en": (STR, 1), "ar": (STR, 1), "near": (LIST, 1)},
    "channel": {"id": (STR, 1), "name": (STR, 1), "name_tr": (STR, 0), "avatar": (STR, 0), "official": (BOOL, 1), "scholar": (STR, 0),
                "scholars": (LIST, 1), "category": ((STR, NUL), 0), "langs": (LIST, 1), "n": (INT, 1)},
    "series": {"id": (STR, 1), "book": (STR, 1), "channel": (STR, 1), "scholar": (STR, 0), "playlist": (STR, 0), "title": (STR, 1), "items": (LIST, 1)},
    "ch": {"schema": (INT, 1), "channel": (STR, 1), "videos": (LIST, 1)},
    "scholars": {"schema": (INT, 1), "levels_shown": ((LIST, NUL), 1), "scholars": (LIST, 1)},
    "scholar": {"id": (STR, 1), "name_fr": (STR, 1), "name_en": (STR, 0), "name_ar": (STR, 0), "birth": (INT, 0), "death": (INT, 0),
                "country": (STR, 0), "level": (STR, 0), "photo": (DICT, 0), "specialties": (LIST, 0), "teachers": (LIST, 0), "channels": (LIST, 1)},
    "s": {"schema": (INT, 1), "id": (STR, 1), "bio": (DICT, 1), "proofs": (LIST, 1)},
    "books": {"schema": (INT, 1), "books": (LIST, 1)},
    "book": {"id": (STR, 1), "title_ar": (STR, 1), "title_fr": (STR, 1), "title_en": (STR, 1), "author": (STR, 0), "subject": (STR, 1),
             "level": (INT, 0), "isbn": (STR, 0), "links": (LIST, 0)},
    "compilations": {"schema": (INT, 1), "compilations": (LIST, 1), "extra_videos": (LIST, 1)},
    "compilation": {"id": (STR, 1), "title": (STR, 1), "subject": (STR, 1), "keywords": (LIST, 0), "segments": (LIST, 1)},
    "segment": {"v": (STR, 1), "s": (INT, 1), "e": (INT, 1), "label": (STR, 0)},
    "engine": {"schema": (INT, 1), "clients": (LIST, 1), "order": (LIST, 1), "flags": (DICT, 1)},
    "video": VIDEO,
}
FILES = {"common", "scholars", "books", "compilations", "words", "engine", "updates", "scholar", "channel"}
REQUIRED = ("common", "scholars", "books", "compilations", "channel")


class Bad(Exception):
    pass


def _check(ok, message):
    if not ok:
        raise Bad(message)


def _shape(value, name, where):
    shape = SHAPES[name]
    _check(isinstance(value, dict), f"{where}: not an object")
    extra = set(value) - set(shape)
    _check(not extra, f"{where}: unknown field {sorted(extra)[:3]}")
    for key, (types, required) in shape.items():
        if key not in value:
            _check(not required, f"{where}: {key} missing")
            continue
        x = value[key]
        _check(isinstance(x, types) and not (types is INT and isinstance(x, bool)), f"{where}: wrong type for {key}")


def _read(folder, name, entry, limit=MAX_FILE):
    _shape(entry, "file", name)
    path = entry["path"]
    _check(re.fullmatch(r"(?:ch/|s/)?[\w-]+\.[0-9a-f]{8}\.json\.gz", path, re.A), f"{name}: bad path {path}")
    file = Path(folder) / path
    _check(file.exists(), f"{name}: file missing {path}")
    data = file.read_bytes()
    digest = hashlib.sha256(data).hexdigest()
    _check(len(data) == entry["bytes"] and digest == entry["sha256"] and digest[:8] == path.split(".")[-3], f"{name}: wrong fingerprint {path}")
    _check(len(data) <= limit, f"{name}: too big ({len(data)} bytes)")
    try:
        with gzip.open(file) as f:
            plain = f.read(MAX_PLAIN + 1)
        _check(len(plain) <= MAX_PLAIN, f"{name}: too big once open")
        return json.loads(plain)
    except (OSError, ValueError, EOFError):
        raise Bad(f"{name}: unreadable {path}") from None


def _video(v, where, books, subjects, with_channel):
    _shape(v, "video", where)
    _check(VIDEO_ID.fullmatch(v["id"]), f"{where}: bad video id {v['id']!r}")
    _check(("c" in v) == with_channel, f"{where}: channel field")
    _check(v["t"].strip(), f"{where}: empty title {v['id']}")
    _check(v.get("d", 1) > 0 and v.get("p", 1) > 0 and v.get("n", 1) > 0, f"{where}: bad number {v['id']}")
    _check(v.get("k", "c") in ("c", "r", "p") and v.get("v", "?") in ("V", "F", "P", "T", "?"), f"{where}: bad class {v['id']}")
    _check(v.get("h", 0) in (0, 1) and v.get("l", 1) in (1, 2, 3), f"{where}: bad value {v['id']}")
    _check("b" not in v or v["b"] in books, f"{where}: unknown book {v.get('b')}")
    _check(set(v.get("s", [])) <= subjects, f"{where}: unknown subject in {v['id']}")
    _check("g" not in v or VIDEO_ID.fullmatch(v["g"]), f"{where}: bad group {v['id']}")


def validate(folder, rules, previous=None):
    """Raises Bad with the reason. Returns the counts when everything is right. `previous` is the live manifest, if any."""
    folder = Path(folder)
    try:
        m = json.loads((folder / "manifest.json").read_text(encoding="utf-8"))
    except (OSError, ValueError):
        raise Bad("manifest unreadable") from None
    _shape(m, "manifest", "manifest")
    _check(m["schema"] == 1, "unknown schema")
    _check(re.fullmatch(r"20\d{6}", str(m["version"])), "bad version")
    _check(set(m["files"]) <= FILES, "manifest: unknown file")
    for name in REQUIRED:
        _check(name in m["files"], f"manifest: {name} missing")
    removed = {r.get("channel") for r in m["removed"]}
    _check(not removed & set(m["files"]["channel"]), "a removed channel is still published")

    books_file = _read(folder, "books", m["files"]["books"])
    _shape(books_file, "books", "books")
    common = _read(folder, "common", m["files"]["common"], MAX_COMMON)
    _shape(common, "common", "common")
    for s in common["subjects"]:
        _shape(s, "subject", "subject")
    subjects = {s["id"] for s in common["subjects"]}
    _check(subjects and all(set(s["near"]) <= subjects for s in common["subjects"]), "subjects: unknown neighbour")
    for b in books_file["books"]:
        _shape(b, "book", "book")
        _check(SLUG.fullmatch(b["id"]) and b.get("level", 1) in (1, 2, 3), f"book {b['id']}: bad id or level")
        _check(b["subject"] in subjects, f"book {b['id']}: unknown subject")
    books = {b["id"] for b in books_file["books"]}
    _check(len(books) == len(books_file["books"]) and len(subjects) == len(common["subjects"]), "book or subject twice")
    _check(all(SLUG.fullmatch(s) for s in subjects), "bad subject id")

    scholars_file = _read(folder, "scholars", m["files"]["scholars"])
    _shape(scholars_file, "scholars", "scholars")
    scholars, channels = {s.get("id") for s in scholars_file["scholars"]}, {c.get("id") for c in common["channels"]}
    _check(len(scholars) == len(scholars_file["scholars"]) and scholars, "scholars: empty or repeated")
    for s in scholars_file["scholars"]:
        _shape(s, "scholar", f"scholar {s.get('id')}")
        _check(SCHOLAR_ID.fullmatch(s["id"]), f"bad scholar id {s['id']!r}")
        _check(s.get("photo", {}).get("url", "https://").startswith("https://"), f"scholar {s['id']}: photo address")
        _check(rules.get("scholar_levels_shown") is None or s.get("level") in rules["scholar_levels_shown"], f"scholar {s['id']}: level not shown")
        _check(set(s["channels"]) <= channels, f"scholar {s['id']}: unknown channel")
        _check(set(s.get("teachers", [])) <= scholars, f"scholar {s['id']}: unknown teacher")
    for b in books_file["books"]:
        _check("author" not in b or b["author"] in scholars, f"book {b['id']}: unknown author")

    listed = m["files"]["channel"]
    _check(len(channels) == len(common["channels"]) and channels == set(listed), "channels: the two lists differ")
    _check(len(channels) >= rules["min_channels"], f"too few channels: {len(channels)}")
    for c in common["channels"]:
        _shape(c, "channel", f"channel {c.get('id')}")
        _check(CHANNEL_ID.fullmatch(c["id"]) and c["name"].strip(), f"bad channel {c['id']!r}")
        _check(c.get("avatar", "https://").startswith("https://"), f"channel {c['id']}: picture address")
        _check(set(c["scholars"]) <= scholars and c.get("scholar", next(iter(scholars))) in scholars, f"channel {c['id']}: unknown scholar")
        _check(c["n"] == listed[c["id"]].get("n"), f"channel {c['id']}: wrong count")
    denied = set(rules.get("channel_deny") or []) & channels
    _check(not denied, f"denied channel present: {sorted(denied)}")

    where = {}
    lengths = {}
    groups = set()
    for channel, entry in listed.items():
        f = _read(folder, f"channel {channel}", entry)
        _shape(f, "ch", channel)
        _check(f["channel"] == channel and len(f["videos"]) == entry.get("n") and f["videos"], f"channel {channel}: wrong or empty content")
        for v in f["videos"]:
            _video(v, channel, books, subjects, False)
            _check(v["id"] not in where, f"video twice: {v['id']}")
            where[v["id"]] = channel
            lengths[v["id"]] = v.get("d")
            if "g" in v:
                groups.add(v["g"])
    _check(where, "no video at all")
    _check(groups <= set(where), "duplicate group without its best copy")
    for v in common["videos"]:
        _video(v, "common", books, subjects, True)
        _check(where.get(v["id"]) == v["c"], f"common: video {v['id']} is not in its channel")
    _check(common.get("welcome", next(iter(where))) in where, "welcome lesson unknown")
    for subject, found in common["picks"].items():
        _check(subject in subjects and all(i in where for i in found), f"picks {subject}: unknown video")
    _check(len({s.get("id") for s in common["series"]}) == len(common["series"]), "series twice")
    for s in common["series"]:
        _shape(s, "series", f"series {s.get('id')}")
        _check(s["book"] in books and s["channel"] in channels and s.get("scholar", next(iter(scholars))) in scholars, f"series {s['id']}: unknown reference")
        _check(re.fullmatch(re.escape(f"{s['channel']}:{s['book']}") + r"(:.+)?", s["id"]), f"bad series id {s['id']!r}")
        lessons = [i for i in s["items"] if i]
        _check(len(set(lessons)) == len(lessons), f"series {s['id']}: the same video twice")
        _check(any(s["items"]) and all(i is None or where.get(i) == s["channel"] for i in s["items"]), f"series {s['id']}: unknown video")

    comp = _read(folder, "compilations", m["files"]["compilations"])
    _shape(comp, "compilations", "compilations")
    extra = {}
    for v in comp["extra_videos"]:
        _video(v, "extra_videos", books, subjects, True)
        _check(v["id"] not in where, f"extra video already in the list: {v['id']}")
        extra[v["id"]] = v.get("d")
    _check(not {v["c"] for v in comp["extra_videos"]} & removed, "extra video of a removed channel")
    _check({s.get("v") for c in comp["compilations"] for s in c["segments"]} >= set(extra), "extra video in no compilation")
    _check(len({c.get("id") for c in comp["compilations"]}) == len(comp["compilations"]) and len(extra) == len(comp["extra_videos"]), "compilation twice")
    for c in comp["compilations"]:
        _shape(c, "compilation", f"compilation {c.get('id')}")
        _check(SLUG.fullmatch(c["id"]), f"bad compilation id {c['id']!r}")
        _check(c["subject"] in subjects and c["segments"], f"compilation {c['id']}: subject or pieces")
        for s in c["segments"]:
            _shape(s, "segment", f"compilation {c['id']}")
            _check(s["v"] in where or s["v"] in extra, f"compilation {c['id']}: unknown video {s['v']}")
            end = lengths.get(s["v"]) or extra.get(s["v"]) or s["e"]
            _check(0 <= s["s"] < s["e"] <= end, f"compilation {c['id']}: piece outside the video {s['v']}")
    if "engine" in m["files"]:
        engine = _read(folder, "engine", m["files"]["engine"])
        _shape(engine, "engine", "engine")
        _check(engine["clients"], "engine: no client")
    for one in ("words", "updates"):
        if one in m["files"]:
            _read(folder, one, m["files"][one])
    for scholar, entry in m["files"].get("scholar", {}).items():
        f = _read(folder, f"scholar {scholar}", entry)
        _shape(f, "s", scholar)
        _check(scholar in scholars and f["id"] == scholar, f"scholar {scholar}: unknown")

    counts = {"channels": len(channels), "videos": len(where), "scholars": len(scholars), "series": len(common["series"]),
              "compilations": len(comp["compilations"])}
    _check(all(m["counts"].get(k) == v for k, v in counts.items()), "counts do not match the content")
    if previous:
        _against(m, previous, removed, 1 - rules["max_drop"])
    return counts


def _against(m, previous, removed, keep):
    old, new = previous["counts"], m["counts"]
    _check(m["version"] > previous["version"], f"version {m['version']} is not newer than {previous['version']}")
    _check(new["channels"] >= old["channels"] * keep, f"channels fell from {old['channels']} to {new['channels']}")
    _check(new["videos"] >= old["videos"] * KEEP, f"videos fell from {old['videos']} to {new['videos']}")
    _check(new["scholars"] >= old["scholars"] * KEEP, f"scholars fell from {old['scholars']} to {new['scholars']}")
    for channel, entry in previous["files"]["channel"].items():
        if channel in removed:
            continue
        now = m["files"]["channel"].get(channel)
        _check(now, f"channel {channel} disappeared without a reason")
        _check(now["n"] >= entry["n"] * keep, f"channel {channel} fell from {entry['n']} to {now['n']} videos")
