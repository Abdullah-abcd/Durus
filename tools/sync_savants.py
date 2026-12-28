#!/usr/bin/env python3
"""Copy the published BatchShuyukh lists into data/, then check nothing withdrawn is left.

    python3 -I tools/sync_savants.py <BatchShuyukh>/output           # copy + check
    python3 -I tools/sync_savants.py <BatchShuyukh>/output --check   # check only

Scope: output/whitelist.json only (tier 100). whitelist_95_99.json and whitelist_filtree.json are not
copied: the app shows every video of a channel and ignores hidden_videos / hide_speakers.
Kept from Durus: country and order of the scholars (scholar_meta.json).
"""
import json
import re
import sys
from pathlib import Path

DATA = Path(__file__).resolve().parent.parent / "data"
CHANNEL_KEYS = ["channel_id", "url", "name", "official", "scholars", "dedicated_to", "category",
                "created_at", "subtitle_languages", "active", "video_count", "avatar"]
# Withdrawn by the owner; some are not in scholars_attente.json.
WITHDRAWN = ["'Abd al-'Azîz At-Tarîfî", "Abou Ishâq Al-Houwaynî"]
WITHDRAWN_WORDS = ["الطريفي", "الحويني", "العريفي", "الددو", "tarifi", "tarîfî", "houwayni", "houwaynî",
                   "huwayni", "al-arifi", "al-'arîfî", "dadaw", "dedew"]
COUNTRY = {"Arabie saoudite": "SA", "Yémen": "YE", "Koweït": "KW", "Jordanie": "SHAM", "Syrie": "SHAM",
           "Égypte": "EG", "Algérie": "DZ", "Maroc": "MA", "Irak": "IQ", "Inde": "IN", "Pakistan": "IN"}


def load(path):
    return json.loads(path.read_text(encoding="utf-8"))


def save(path, value, **kw):
    path.write_text(json.dumps(value, ensure_ascii=False, **kw), encoding="utf-8")


def country(s):
    found = re.search(r"est un savant musulman \(([^)]+)\)", s.get("bio") or "")
    if found and found.group(1) in COUNTRY:
        return COUNTRY[found.group(1)]
    return "SA" if s.get("council") == "Conseil des grands oulémas" else "OTHER"


def banned_names(out):
    shown = {s["name"] for s in load(out / "scholars.json")}
    waiting = {s["name"] for s in load(out / "scholars_attente.json")}
    return (waiting | set(WITHDRAWN)) - shown


def sync(out):
    published = load(out / "scholars.json")
    names = [s["name"] for s in published]
    banned = banned_names(out)

    channels = []
    for c in load(out / "whitelist.json"):
        row = {k: c.get(k) for k in CHANNEL_KEYS}
        row["scholars"] = [n for n in c.get("scholars") or [] if n not in banned]
        for k in ("dedicated_to", "category"):
            if not row[k]:
                del row[k]
        channels.append(row)
    old = load(DATA / "whitelist.json")
    if channels != old["channels"]:
        save(DATA / "whitelist.json", {"version": old["version"] + 1, "source": old["source"],
                                       "channels": channels}, separators=(",", ":"))

    save(DATA / "scholars.json", [{k: s[k] for k in ("name", "name_ar", "names") if s.get(k)}
                                  for s in published], separators=(",", ":"))

    meta = load(DATA / "scholar_meta.json")
    rank = [n for n in meta["rank"] if n in names]
    rank += [n for n in names if n not in rank]
    countries = {s["name"]: meta["country"].get(s["name"]) or country(s) for s in published}
    for n in names:
        if n not in meta["country"]:
            print("new scholar:", n, countries[n])
    save(DATA / "scholar_meta.json", {"country": countries, "rank": rank}, indent=0)


def check(out):
    errors = []
    banned = banned_names(out)
    allowed = {c["channel_id"] for c in load(out / "whitelist.json")}
    channels = load(DATA / "whitelist.json")["channels"]
    scholars = load(DATA / "scholars.json")
    meta = load(DATA / "scholar_meta.json")
    names = [s["name"] for s in scholars]

    errors += [f"removed channel still listed: {c['name']}" for c in channels if c["channel_id"] not in allowed]
    for c in channels:
        hit = banned & set(c.get("scholars", []) + [c.get("dedicated_to")])
        errors += [f"withdrawn scholar {n} on channel {c['name']}" for n in hit]
        errors += [f"unknown scholar {n} on channel {c['name']}" for n in c.get("scholars", []) if n not in names]
    for where, found in (("scholars.json", names), ("meta country", meta["country"]), ("meta rank", meta["rank"])):
        errors += [f"withdrawn scholar in {where}: {n}" for n in banned & set(found)]
    if not (set(names) == set(meta["rank"]) == set(meta["country"]) and len(names) == len(meta["rank"])):
        errors.append("scholars.json and scholar_meta.json do not list the same scholars")
    texts = [c["name"] + " " + c.get("dedicated_to", "") for c in channels]
    texts += [" ".join([s["name"], s.get("name_ar", ""), *s["names"]]) for s in scholars]
    errors += [f"withdrawn name in: {t}" for t in texts if any(w in t.lower() for w in WITHDRAWN_WORDS)]

    for e in errors:
        print("FAIL", e)
    print(f"{len(channels)} channels, {len(names)} scholars, {len(banned)} withdrawn/waiting, {len(errors)} errors")
    return not errors


if __name__ == "__main__":
    folder = Path(sys.argv[1])
    if "--check" not in sys.argv:
        sync(folder)
    sys.exit(0 if check(folder) else 1)
