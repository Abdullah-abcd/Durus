"""State -> files of section 5.2, in a staging folder. Reads no network."""
import collections
import datetime as dt
import hashlib
import json
from pathlib import Path

from . import MIN_APP, RULES, SCHEMA, adapters, classify, dups, series
from .state import dump, pack, write

RECENT_DAYS = 30
PICKS = 12
KEEP_REMOVED_DAYS = 30
_IMAGE_ORDER = {"V": 0, "F": 1, "P": 1, "?": 2, "T": 3}
FIELDS = ("id", "c", "t", "tf", "d", "p", "k", "v", "b", "n", "s", "l", "g", "tr", "h", "r")


def _facts(raw, channel, langs):
    """One raw video -> one catalogue video (without its duplicate group)."""
    v = {"id": raw["id"], "c": channel["channel_id"], "t": raw["t"], "k": classify.kind(raw["t"], bool(channel.get("category"))),
         "v": raw.get("v", "?"), "r": RULES}
    for key in ("d", "p", "h"):
        if raw.get(key) is not None:
            v[key] = raw[key]
    if langs:
        v["tr"] = langs
    if v["k"] == "c":
        b = classify.book(raw["t"])
        if b:
            v["b"] = b
            n = classify.lesson_no(raw["t"])
            if n:
                v["n"] = n
    return v


def _finish(v):
    if v["k"] == "c":
        s = classify.subjects(v["t"], v.get("b"))
        if s:
            v["s"] = s
    level = classify.BOOK_BY_ID.get(v.get("b"), {}).get("l")
    if level:
        v["l"] = level


def _by_date(videos):
    """Newest first. The list order is already right; exact dates only correct the places of the videos that have one."""
    places = [i for i, v in enumerate(videos) if v.get("p")]
    dated = sorted((videos[i] for i in places), key=lambda v: -v["p"])
    out = list(videos)
    for i, v in zip(places, dated):
        out[i] = v
    return out


def _scholar_finder(channels, ids, people):
    """scholar_of(video): the channel's only scholar, else the one named in the title, else None (not sure)."""
    names = {}
    for p in people:
        names[p["id"]] = [classify.norm(p[k]) for k in ("name_ar",) if p.get(k)]
    sure, several = {}, {}
    for c in channels:
        mine = [ids[n] for n in c.get("scholars", []) if n in ids]
        main = ids.get(c.get("dedicated_to"))
        if len(mine) == 1 or (main and len(set(mine) | {main}) == 1):
            sure[c["channel_id"]] = main or mine[0]
        else:
            several[c["channel_id"]] = mine

    def of(v):
        if v["c"] in sure:
            return sure[v["c"]]
        title = f" {classify.norm(v['t'])} "
        named = {s for s in several.get(v["c"], []) for n in names.get(s, []) if f" {n} " in title}
        return named.pop() if len(named) == 1 else None
    return of


def _picks(videos, official):
    out = {}
    by_subject = collections.defaultdict(list)
    for v in videos:
        if v["k"] == "c" and v["v"] in ("V", "F", "P") and 180 <= v.get("d", 0) <= 3600:
            for s in v.get("s", [])[:2]:
                by_subject[s].append(v)
    for s in classify.SUBJECTS:
        found, groups, per_channel = [], set(), collections.Counter()
        for v in sorted(by_subject[s["id"]], key=lambda v: (_IMAGE_ORDER[v["v"]], v["c"] not in official, -v.get("p", 0), v["id"])):
            group = v.get("g", v["id"])
            if group in groups or per_channel[v["c"]] >= 2:
                continue
            groups.add(group)
            per_channel[v["c"]] += 1
            found.append(v["id"])
            if len(found) == PICKS:
                break
        if found:
            out[s["id"]] = found
    return out


def _welcome(chosen, all_series, by_id):
    if chosen in by_id:
        return chosen
    order = ["thalatha", "qawaid", "arbain", "tawhid"]
    best = None
    for s in all_series:
        first = by_id.get(s["items"][0]) if s["items"][0] else None
        if first and s["book"] in order:
            key = (_IMAGE_ORDER[first["v"]], order.index(s["book"]), s["id"])
            if best is None or key < best[0]:
                best = (key, first["id"])
    return best and best[1]


def _compilations(items, extra, by_id, warn):
    """Keeps a compilation only when every piece is known; a wrong one is left out, it never blocks the day."""
    kept, extras = [], {}
    for c in items:
        problem = None
        for s in c["segments"]:
            v = by_id.get(s["v"]) or extra.get(s["v"])
            if not v:
                problem = f"video {s['v']} unknown"
            elif not s["s"] < s["e"] <= v.get("d", s["e"]):
                problem = f"piece {s['v']} {s['s']}-{s['e']} outside the video ({v.get('d')} s)"
        if c.get("subject") not in {s["id"] for s in classify.SUBJECTS}:
            problem = f"subject {c.get('subject')} unknown"
        if problem:
            warn(f"compilation {c['id']} left out: {problem}")
            continue
        kept.append(c)
        for s in c["segments"]:
            if s["v"] not in by_id:
                x = extra[s["v"]]
                extras[s["v"]] = {k: x[k] for k in FIELDS if k in x and k in ("id", "c", "t", "d", "p")} | {"r": RULES}
    return kept, list(extras.values())


def build(state, channels, people, details, ids, compilations, staging, clock, rules, previous=None, engine=None):
    """Writes every file and manifest.json into `staging`. Returns (manifest, notes)."""
    staging, notes = Path(staging), []
    langs_of = {c["channel_id"]: sorted(set(c.get("subtitle_languages") or []) - {"ar"}) for c in channels}
    official = {c["channel_id"] for c in channels if c.get("official")}
    everything, playlists, seen = {}, {}, set()
    for c in channels:
        record = state.channel(c["channel_id"])
        videos = []
        for raw in record["videos"]:
            if raw["id"] not in seen and raw["t"]:
                seen.add(raw["id"])
                videos.append(_facts(raw, c, langs_of[c["channel_id"]]))
        if not videos:
            notes.append(f"channel without video, left out: {c['channel_id']}")
            continue
        playlists[c["channel_id"]] = record.get("playlists", [])
        series.tag_from_playlists(videos, playlists[c["channel_id"]])
        for v in videos:
            _finish(v)
        everything[c["channel_id"]] = _by_date(videos)
    present = [c for c in channels if c["channel_id"] in everything]
    flat = [v for videos in everything.values() for v in videos]
    by_id = {v["id"]: v for v in flat}
    scholar_of = _scholar_finder(present, ids, people)
    groups = dups.assign(flat, scholar_of, lambda v: v["c"] in official)

    all_series = []
    for c in present:
        mine = [ids[n] for n in c.get("scholars", []) if n in ids]
        main = ids.get(c.get("dedicated_to")) or (mine[0] if len(mine) == 1 else None)
        all_series += series.find(c["channel_id"], main, everything[c["channel_id"]], playlists[c["channel_id"]])

    now = clock.now()
    picks = _picks(flat, official)
    welcome = _welcome(rules.get("welcome"), all_series, by_id)
    wanted = {i for found in picks.values() for i in found} | {s["items"][0] for s in all_series if s["items"][0]} | {welcome}
    recent = [v for v in flat if v.get("p", 0) >= now - RECENT_DAYS * 86400 or v["id"] in wanted]
    recent.sort(key=lambda v: (-v.get("p", 0), v["id"]))

    def ordered(v, without=()):
        return {k: v[k] for k in FIELDS if k in v and k not in without}

    files = {}

    def put(path, value):
        data = pack(value)
        digest = hashlib.sha256(data).hexdigest()
        full = f"{path}.{digest[:8]}.json.gz"
        write(staging / full, data)
        return {"path": full, "sha256": digest, "bytes": len(data)}

    common = {"schema": SCHEMA,
              "subjects": [{k: s[k] for k in ("id", "fr", "en", "ar", "near")} for s in classify.SUBJECTS],
              "channels": [], "series": all_series, "picks": picks, "videos": [ordered(v) for v in recent]}
    if welcome:
        common["welcome"] = welcome
    known_people = {p["id"] for p in people}
    for c in present:
        mine = [ids[n] for n in c.get("scholars", []) if n in ids]
        main = ids.get(c.get("dedicated_to")) or (mine[0] if len(mine) == 1 else None)
        one = {"id": c["channel_id"], "name": c["name"], "avatar": c.get("avatar"), "official": bool(c.get("official")), "scholar": main,
               "scholars": mine, "category": c.get("category"), "langs": langs_of[c["channel_id"]], "n": len(everything[c["channel_id"]])}
        common["channels"].append({k: v for k, v in one.items() if v is not None})
    files["common"] = put("common", common)
    here = set(everything)
    people = [{**p, "channels": [x for x in p.get("channels", []) if x in here]} for p in people]
    files["scholars"] = put("scholars", {"schema": SCHEMA, "levels_shown": rules.get("scholar_levels_shown"), "scholars": people})
    files["books"] = put("books", {"schema": SCHEMA, "books": [
        {"id": b["id"], "title_ar": b["ar"], "title_fr": b.get("fr", b["la"]), "title_en": b.get("en", b["la"]), "subject": b["s"],
         **({"level": b["l"]} if b.get("l") else {})} for b in classify.BOOKS]})
    kept, extras = _compilations(compilations, state.extra, by_id, notes.append)
    files["compilations"] = put("compilations", {"schema": SCHEMA, "compilations": kept, "extra_videos": extras})
    if engine:
        files["engine"] = put("engine", engine)
    files["scholar"] = {i: put(f"s/{i}", d) for i, d in sorted(details.items()) if i in known_people}
    files["channel"] = {}
    for channel, videos in sorted(everything.items()):
        files["channel"][channel] = {**put(f"ch/{channel}", {"schema": SCHEMA, "channel": channel, "videos": [ordered(v, ("c",)) for v in videos]}),
                                     "n": len(videos)}

    today = clock.date()
    version = max(int(today.strftime("%Y%m%d")), (previous or {}).get("version", 0) + 1)
    manifest = {"schema": SCHEMA, "version": version, "generated_at": today.strftime("%Y-%m-%dT%H:%M:%SZ"), "min_app": MIN_APP, "rules": RULES,
                "counts": {"channels": len(everything), "videos": len(flat), "scholars": len(people), "series": len(all_series),
                           "compilations": len(kept), "lemmas": 0},
                "files": files, "removed": _removed(state, channels, everything, previous, rules, today.date())}
    write(staging / "manifest.json", dump(manifest))
    notes.append(f"duplicate groups: {groups}")
    return manifest, notes


def _removed(state, channels, everything, previous, rules, today):
    """Channels taken away or honestly shorter, said for 30 days so that a phone that slept also accepts it."""
    log, listed, day = state.meta.setdefault("removed", {}), {c["channel_id"] for c in channels}, today.isoformat()
    for channel in (previous or {}).get("files", {}).get("channel", {}):
        if channel not in listed and channel not in log:
            why = "channel_deny" if channel in (rules.get("channel_deny") or []) else "no longer in the list"
            log[channel] = {"reason": why, "day": day}
    for channel, when in state.meta.pop("shrunk", {}).items():
        log[channel] = {"reason": "videos deleted on YouTube", "day": when}
    limit = (today - dt.timedelta(days=KEEP_REMOVED_DAYS)).isoformat()
    for channel in [c for c, x in log.items() if x["day"] < limit or (c in everything and x["reason"] != "videos deleted on YouTube")]:
        del log[channel]
    return [{"channel": c, "reason": x["reason"]} for c, x in sorted(log.items())]


def engine_file(data_dir):
    path = Path(data_dir) / "innertube_clients.json"
    if not path.exists():
        return None
    return {"schema": SCHEMA, "clients": json.loads(path.read_text(encoding="utf-8"))["clients"], "order": ["web", "web_embedded"],
            "flags": {"embed_first": False, "preload": True, "max_height": 720}}
