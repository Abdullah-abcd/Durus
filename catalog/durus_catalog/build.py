"""State -> files of section 5.2, in a staging folder. Reads no network."""
import collections
import datetime as dt
import hashlib
import json
from pathlib import Path

from . import MIN_APP, SCHEMA, adapters, classify, collect, dups, series
from .state import dump, pack, write

RECENT_DAYS = 30
COMMON_TARGET = 1800 * 1024      # the validator refuses 2 MB
PICKS = 12
KEEP_REMOVED_DAYS = 30
SHRUNK = "closed, or many videos deleted on YouTube"
CLOSED_DAYS = collect.SHRINK_DAYS
_IMAGE_ORDER = {"V": 0, "F": 1, "P": 1, "?": 2, "T": 3}
FIELDS = ("id", "c", "t", "tf", "d", "p", "k", "v", "b", "n", "s", "l", "g", "tr", "h", "r")


def _video(raw, channel, langs, said, rules):
    """One raw video and what its title says -> one catalogue video (without its duplicate group)."""
    v = {"id": raw["id"], "c": channel["channel_id"], "t": raw["t"], "v": raw.get("v", "?"), "r": rules, **said}
    for key in ("d", "p", "h"):
        if raw.get(key) is not None:
            v[key] = raw[key]
    if langs:
        v["tr"] = langs
    return v


def _finish(v):
    """Subject of the book first (it may come from the playlist), level of the book. Unknown = no field."""
    own = [classify.BOOK_BY_ID[v["b"]]["s"]] if v.get("b") else []
    v["s"] = list(dict.fromkeys(own + v["s"]))[:3]
    if not v["s"]:
        del v["s"]
    if v.get("n") and not v.get("b"):
        del v["n"]                      # the number of a lesson means something only inside a book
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


def _compilations(items, extra, by_id, removed, warn):
    """Keeps a compilation only when every piece is known; a wrong one is left out, it never blocks the day."""
    kept, extras = [], {}
    for c in items:
        problem = None
        for s in c["segments"]:
            v = by_id.get(s["v"]) or extra.get(s["v"])
            if not v or not v.get("t") or v["c"] in removed:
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
                extras[s["v"]] = {k: x[k] for k in ("id", "c", "t", "d", "p", "h") if k in x}
    return kept, list(extras.values())


def build(state, channels, people, details, ids, compilations, staging, clock, rules, previous=None, engine=None, core=None, drop_to=None, reason=None):
    """Writes every file and manifest.json into `staging`. Returns (manifest, notes).
    drop_to, reason: a big drop that the owner wants. The figures written are the real ones: the validator compares them with drop_to."""
    staging, notes = Path(staging), []
    langs_of = {c["channel_id"]: sorted(set(c.get("subtitle_languages") or []) - {"ar"}) for c in channels}
    official = {c["channel_id"] for c in channels if c.get("official")}
    everything, playlists, closed = {}, {}, _closed(state, len(channels), drop_to is not None, notes.append)
    raws, rows, seen = {}, [], set()
    for c in channels:
        raws[c["channel_id"]] = here = []
        if c["channel_id"] in closed:
            notes.append(f"channel closed on YouTube, left out: {c['channel_id']}")
            continue
        record = state.channel(c["channel_id"])
        for raw in record["videos"]:
            if raw["id"] not in seen and raw["t"].strip():
                seen.add(raw["id"])
                here.append(raw)
        playlists[c["channel_id"]] = [dict(p) for p in record.get("playlists", [])]
        rows += [(x["t"], c["name"], bool(c.get("category"))) for x in here + playlists[c["channel_id"]]]
    said, rules_version = classify.facts(rows, core)
    said = iter(said)
    for c in channels:
        videos = [_video(raw, c, langs_of[c["channel_id"]], next(said), rules_version) for raw in raws[c["channel_id"]]]
        for p in playlists.get(c["channel_id"], []):
            b = next(said).get("b")
            p["b"] = b if classify.is_course(p["t"]) else None
        if not videos:
            notes.append(f"channel without video, left out: {c['channel_id']}")
            continue
        series.tag_from_playlists(videos, playlists[c["channel_id"]])
        for v in videos:
            _finish(v)
        everything[c["channel_id"]] = _by_date(videos)
    present = [c for c in channels if c["channel_id"] in everything]
    flat = [v for videos in everything.values() for v in videos]
    by_id = {v["id"]: v for v in flat}
    scholar_of = _scholar_finder(present, ids, people)
    groups = dups.assign(flat, scholar_of, lambda v: v["c"] in official, [p["name_ar"] for p in people if p.get("name_ar")])

    all_series = []
    for c in present:
        mine = [ids[n] for n in c.get("scholars", []) if n in ids]
        main = ids.get(c.get("dedicated_to")) or (mine[0] if len(mine) == 1 else None)
        all_series += series.find(c["channel_id"], main, everything[c["channel_id"]], playlists[c["channel_id"]])

    now = clock.now()
    picks = _picks(flat, official)
    welcome = _welcome(rules.get("welcome"), all_series, by_id)
    wanted = {i for found in picks.values() for i in found} | {s["items"][0] for s in all_series if s["items"][0]} | {welcome}

    def recent(days):
        found = [v for v in flat if v.get("p", 0) >= now - days * 86400 or v["id"] in wanted]
        return [ordered(v) for v in sorted(found, key=lambda v: (-v.get("p", 0), v["id"]))]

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
              "channels": [], "series": all_series, "picks": picks, "videos": []}
    if welcome:
        common["welcome"] = welcome
    known_people = {p["id"] for p in people}
    for c in present:
        mine = [ids[n] for n in c.get("scholars", []) if n in ids]
        main = ids.get(c.get("dedicated_to")) or (mine[0] if len(mine) == 1 else None)
        one = {"id": c["channel_id"], "name": c["name"], "avatar": c.get("avatar"), "official": bool(c.get("official")), "scholar": main,
               "scholars": mine, "category": c.get("category"), "langs": langs_of[c["channel_id"]], "n": len(everything[c["channel_id"]])}
        common["channels"].append({k: v for k, v in one.items() if v is not None})
    for days in (RECENT_DAYS, 14, 7, 0):          # too heavy for a phone: fewer days, the channels' own files have the rest
        common["videos"] = recent(days)
        if len(pack(common)) <= COMMON_TARGET:
            break
    if days != RECENT_DAYS:
        notes.append(f"common holds only {days} days of news")
    files["common"] = put("common", common)
    here = set(everything)
    people = [{**p, "channels": [x for x in p.get("channels", []) if x in here]} for p in people]
    files["scholars"] = put("scholars", {"schema": SCHEMA, "levels_shown": rules.get("scholar_levels_shown"), "scholars": people})
    files["books"] = put("books", {"schema": SCHEMA, "books": [
        {"id": b["id"], "title_ar": b["ar"], "title_fr": b.get("fr", b["la"]), "title_en": b.get("en", b["la"]), "subject": b["s"],
         **({"level": b["l"]} if b.get("l") else {})} for b in classify.BOOKS]})
    gone = _removed(state, channels, everything, previous, rules, clock.date().date())
    kept, extras = _compilations(compilations, state.extra, by_id, {x["channel"] for x in gone} - set(everything), notes.append)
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
    manifest = {"schema": SCHEMA, "version": version, "generated_at": today.strftime("%Y-%m-%dT%H:%M:%SZ"), "min_app": MIN_APP, "rules": rules_version,
                "counts": {"channels": len(everything), "videos": len(flat), "scholars": len(people), "series": len(all_series),
                           "compilations": len(kept), "lemmas": 0},
                "files": files, "removed": gone}
    if previous:
        manifest["before"] = _figures(previous)
        if previous.get("drop"):
            manifest["drop"] = previous["drop"]
    if drop_to is not None:
        manifest["drop"] = {**_figures(manifest), "reason": reason}
    write(staging / "manifest.json", dump(manifest))
    notes.append(f"duplicate groups: {groups}")
    return manifest, notes


def _figures(manifest):
    return {"version": manifest["version"], **{k: manifest["counts"][k] for k in ("channels", "videos", "scholars")}}


def _closed(state, total, announced, warn):
    """Notes the channels that closed or lost more than 20 % of their videos (seen on 3 days): the phone accepts it only when the manifest
    names them in `removed`. Returns those that are closed; the others stay published, shorter."""
    log = state.meta.setdefault("removed", {})
    lost = state.meta.pop("shrunk", {})
    if len(lost) > max(3, total // 20) and not announced:
        warn(f"{len(lost)} channels look closed or much shorter at once: taken for a fault, they stay. If it is true, announce a drop.")
        lost = {}                       # so many at once is a fault of the source, not a cleaning by the channels
    for channel, when in lost.items():
        log[channel] = {"reason": SHRUNK, "day": when}
    return {c for c, x in log.items() if x["reason"] == SHRUNK and len(state.channel(c).get("missing", [])) >= CLOSED_DAYS}


def _removed(state, channels, everything, previous, rules, today):
    """Channels that are no longer there, and why: said for 30 days so that a phone that slept also accepts it.
    Only what the list or the rules took away is written here; a channel that vanished by accident is not, and the validator refuses."""
    log, listed, day = state.meta.setdefault("removed", {}), {c["channel_id"] for c in channels}, today.isoformat()
    for channel in (previous or {}).get("files", {}).get("channel", {}):
        if channel not in listed and channel not in log:
            why = "channel_deny" if channel in (rules.get("channel_deny") or []) else "no longer in the list"
            log[channel] = {"reason": why, "day": day}
    limit = (today - dt.timedelta(days=KEEP_REMOVED_DAYS)).isoformat()
    for channel in [c for c, x in log.items() if x["day"] < limit or c in everything and x["reason"] != SHRUNK]:
        del log[channel]
    return [{"channel": c, "reason": x["reason"]} for c, x in sorted(log.items())]


def engine_file(data_dir):
    path = Path(data_dir) / "innertube_clients.json"
    if not path.exists():
        return None
    return {"schema": SCHEMA, "clients": json.loads(path.read_text(encoding="utf-8"))["clients"], "order": ["web", "web_embedded"],
            "flags": {"embed_first": False, "preload": True, "max_height": 720}}
