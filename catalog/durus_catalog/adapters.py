"""Turns the files of other projects into the shapes of section 5.2. A missing fact stays missing."""
import hashlib
import json
from pathlib import Path


def _read(path):
    return json.loads(Path(path).read_text(encoding="utf-8"))


def _drop_empty(d):
    return {k: v for k, v in d.items() if v not in (None, "", [], {})}


# ---- scholars ----
SCHOLAR_FIELDS = ("id", "name_fr", "name_en", "name_ar", "birth", "death", "country", "level", "photo", "specialties", "teachers", "channels")


def legacy_ids(names):
    """Stable ids for today's data/scholars.json, made from the name: "D" and 7 hexadecimal digits, never the S001... of BatchShuyukh."""
    out = {name: "D" + hashlib.sha256(name.encode()).hexdigest()[:7] for name in names}
    if len(set(out.values())) != len(out):
        raise ValueError("two scholars have the same id")
    return out


def scholars_legacy(data_dir, channels):
    """data/scholars.json + data/scholar_meta.json. Returns (scholars, details, name -> id)."""
    people = _read(Path(data_dir) / "scholars.json")
    meta_file = Path(data_dir) / "scholar_meta.json"
    country = _read(meta_file).get("country", {}) if meta_file.exists() else {}
    ids = legacy_ids(p["name"] for p in people)
    out = []
    for p in people:
        latin = [n for n in p.get("names", []) if n != p["name"] and n.isascii() or "'" in n and n != p["name"]]
        mine = [c["channel_id"] for c in channels if p["name"] in c.get("scholars", [])]
        out.append(_drop_empty({"id": ids[p["name"]], "name_fr": p["name"], "name_en": latin[0] if latin else None,
                                "name_ar": p.get("name_ar"), "country": country.get(p["name"]), "channels": mine}))
    return out, {}, ids


def scholars_batchshuyukh(app_dir, channels):
    """scholars/app/index.json (same shape as section 5.2) + one S001.json per scholar."""
    app_dir = Path(app_dir)
    known = {c["channel_id"] for c in channels}
    out, details, ids = [], {}, {}
    for p in _read(app_dir / "index.json")["scholars"]:
        s = _drop_empty({k: p.get(k) for k in SCHOLAR_FIELDS})
        s["channels"] = [c for c in s.get("channels", []) if c in known]
        if not (s.get("photo") or {}).get("licence"):
            s.pop("photo", None)
        out.append(_drop_empty(s))
        for name in (s.get("name_fr"), s.get("name_en"), s.get("name_ar"), *p.get("names", [])):
            if name:
                ids.setdefault(name, s["id"])
        one = app_dir / f"{s['id']}.json"
        if one.exists():
            d = _read(one)
            details[s["id"]] = {"schema": 1, "id": s["id"], "bio": d.get("bio", {}), "proofs": d.get("proofs", [])}
    everyone = {s["id"] for s in out}
    for s in out:
        if "teachers" in s:
            s["teachers"] = [t for t in s["teachers"] if t in everyone]
            if not s["teachers"]:
                del s["teachers"]
    return out, details, ids


def scholars(data_dir, app_dir, channels):
    if app_dir and (Path(app_dir) / "index.json").exists():
        return scholars_batchshuyukh(app_dir, channels)
    return scholars_legacy(data_dir, channels)


# ---- channels ----
def channels(data_dir, rules, levels=None):
    """The white list, minus channel_deny. `levels` (channel id -> set of levels) is needed only when a level filter is set."""
    deny = set(rules.get("channel_deny") or [])
    wanted = rules.get("scholar_levels_shown")
    kept = []
    for c in _read(Path(data_dir) / "whitelist.json")["channels"]:
        if c["channel_id"] in deny:
            continue
        if wanted is not None and not (levels or {}).get(c["channel_id"], set()) & set(wanted):
            continue
        kept.append(c)
    return kept


# ---- compilations ----
def compilations(path):
    """compilations-app.json -> (compilations, [(video, channel id)])."""
    if not path or not Path(path).exists():
        return [], []
    out, used = [], {}
    for item in _read(path)["items"]:
        segments = []
        for s in item["segments"]:
            segments.append(_drop_empty({"v": s["v"], "s": s["s"], "e": s["e"], "label": s.get("label_fr"),
                                         **{k: s.get(k) for k in ("label_fr", "channel_id", "scholar", "checked")}}) | {"s": s["s"]})
            used[s["v"]] = s["channel_id"]
        out.append(_drop_empty({"id": item["id"], "title": item["title_fr"], **{k: item.get(k) for k in ("title_fr", "title_en", "title_ar")}, "subject": item["subject"].lower(),
                                "keywords": item.get("keywords", []), "segments": segments}))
    return out, sorted(used.items())
