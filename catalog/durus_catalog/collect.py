"""Daily collection: news by RSS, lists, playlists of books, picture classes. Works in lots and stops cleanly when time is over."""
import collections
import concurrent.futures as cf
import datetime as dt
import os
import threading
import time
import zoneinfo

import requests

from . import IMAGE_RULES, classify, images, sources

RELIST_DAYS = 30          # a whole list again, to notice deleted videos and new titles
PLAYLIST_DAYS = 30
HEAD = 45                 # length of the short list read when RSS shows something new
SHRINK_DAYS = 3           # a list that lost more than 20 %, or a closed channel, must say so on 3 different days before we believe it
IMAGE_TRIES = 3
NEWS_MAX = 500            # longest list read to find the last video already known
# Units of the official API on a normal day, once every list was read a first time (they are given 10 000 a day, we need < 500)
RELIST_UNITS = 330        # whole lists read again until here, news included
ONE_BIG_UNITS = 480       # ... or a single very long list, so that the longest channels also get their turn
DAY_UNITS = 480           # playlists read again until here


class Clock:
    """Real time by default; tests and rehearsals give another day."""

    def __init__(self, today=None):
        self._shift = 0
        if today:
            wanted = dt.datetime.combine(dt.date.fromisoformat(today), dt.datetime.now(dt.timezone.utc).time(), dt.timezone.utc)
            self._shift = wanted.timestamp() - time.time()

    def now(self):
        return int(time.time() + self._shift)

    def date(self):
        return dt.datetime.fromtimestamp(self.now(), dt.timezone.utc)

    def quota_day(self):
        return dt.datetime.fromtimestamp(self.now(), zoneinfo.ZoneInfo("America/Los_Angeles")).date().isoformat()


class Report(dict):
    _lock = threading.Lock()

    def add(self, key, n=1):
        with self._lock:
            self[key] = self.get(key, 0) + n

    def note(self, key, text):
        self.setdefault(key, [])
        if len(self[key]) < 40:
            self[key].append(text)


# ---- merging (pure) ----
_KEPT = ("p", "h", "d", "v", "vr", "vt", "vday")


def merge_whole(record, fresh, day, max_drop=0.2):
    """Replaces the list with a complete one. Returns 'ok', 'doubt' (too many videos gone, kept for now) or 'shrunk' (believed)."""
    old = {v["id"]: v for v in record["videos"]}
    result = "ok"
    if len(old) >= 5 and len({v["id"] for v in fresh}) < len(old) * (1 - max_drop):
        days = sorted(set(record.get("shrink", [])) | {day})
        if len(days) < SHRINK_DAYS:
            merge_head(record, fresh)
            record["shrink"] = days
            return "doubt"
        result = "shrunk"
    record.pop("shrink", None)
    seen, merged = set(), []
    for v in fresh:
        if v["id"] in seen:
            continue
        seen.add(v["id"])
        merged.append({**{k: old[v["id"]][k] for k in _KEPT if k in old.get(v["id"], {})}, **v})
    record["videos"] = merged
    return result


def merge_head(record, fresh):
    """Adds the new videos on top and refreshes those already known. Nothing is removed. Returns how many are new."""
    old = {v["id"]: v for v in record["videos"]}
    new, seen = [], set()
    for v in fresh:
        if v["id"] in old:
            old[v["id"]].update(v)
        elif v["id"] not in seen:
            seen.add(v["id"])
            new.append(dict(v))
    record["videos"] = new + record["videos"]
    return len(new)


def whole_cost(record):
    """Units to read a whole list again: 1 for 50 videos, and a few for the videos not known yet."""
    return len(record["videos"]) // 50 + 3


def apply_rss(record, entries, allow_new):
    """Exact dates and titles. When no list could be read, also adds the published videos themselves (length unknown)."""
    known = {v["id"]: v for v in record["videos"]}
    new = []
    for e in entries:
        if e["id"] in known:
            known[e["id"]]["p"] = e["p"]
            if e["t"]:
                known[e["id"]]["t"] = e["t"]
        elif allow_new and e["t"] and e["views"] > 0:      # an announced live has no view yet
            new.append({"id": e["id"], "t": e["t"], "p": e["p"]})
    record["videos"] = new + record["videos"]
    return len(new)


WHOLE = ("first", "again")      # reasons that need the complete list


def need(record, entries, now):
    """Why a channel must be asked today: 'first', 'news' (more new videos than RSS shows), 'head' (a few), 'again' (old list) or None."""
    if not record.get("listed_at"):
        return "first"
    known = {v["id"] for v in record["videos"] if v.get("d")}
    new = [e for e in entries or [] if e["id"] not in known and e["views"] > 0]
    if new and len(new) == len(entries) >= sources.RSS_MAX:
        return "news"
    if new:
        return "head"
    return "again" if now - record["listed_at"] > RELIST_DAYS * 86400 else None


# ---- the day's work ----
class Collector:
    def __init__(self, state, channels, clock, minutes=240, image_lot=20000, relist_lot=None, log=print, lister=None):
        self.state, self.channels, self.clock, self.log = state, channels, clock, log
        self.start, self.minutes, self.image_lot = time.monotonic(), minutes, image_lot
        self.relist_lot = relist_lot or max(10, 2 * len(channels) // RELIST_DAYS)
        self.report = Report()
        self.stop_lists = threading.Event()
        self.quota = None
        if lister:
            self.lister = lister
        elif os.environ.get("YOUTUBE_API_KEY"):
            self.quota = sources.Quota(state.meta.get("quota"), clock.quota_day())
            self.lister = sources.Api(self.quota)
        else:
            self.lister = sources.YtDlp()
        self.report["lists_from"] = self.lister.name

    def left(self, share):
        """Seconds left before `share` of the whole time is used."""
        return self.minutes * 60 * share - (time.monotonic() - self.start)

    def _refused(self, what, error):
        if not self.stop_lists.is_set():
            self.stop_lists.set()
            self.report.note("refused", f"{what}: {error}")
            self.log(f"refused by {what}, no more request today: {error}")

    def run(self):
        self.answered = set()
        for step in (self.news, self.playlists, self.pictures):
            t = time.monotonic()
            step()
            self.report[f"seconds_{step.__name__}"] = round(time.monotonic() - t, 1)
            if self.quota:
                self.state.meta["quota"] = self.quota.saved()
            self.state.save()
        self.report["answered"] = len(self.answered)
        self.report["healthy"] = len(self.answered) >= len(self.channels) / 2      # else nothing new was seen: nothing is published
        if self.quota:
            self.report["units"] = self.quota.used
        return self.report

    # -- news and lists --
    def _rss_all(self):
        out, stop, http = {}, threading.Event(), requests.Session()
        http.mount("https://", requests.adapters.HTTPAdapter(pool_maxsize=8))

        def one(channel):
            for attempt in range(2):
                if stop.is_set():
                    return channel, None, "skipped"
                try:
                    return channel, sources.rss(channel, http), None
                except sources.Refused as e:
                    stop.set()
                    self.report.note("refused", f"rss: {e}")
                    return channel, None, "refused"
                except sources.Missing:
                    return channel, None, "missing"
                except sources.Temporary as e:
                    error = str(e)
                    time.sleep(1 + attempt)
            return channel, None, error

        with cf.ThreadPoolExecutor(8) as pool:
            for channel, entries, error in pool.map(one, [c["channel_id"] for c in self.channels]):
                out[channel] = entries
                if error:
                    self.report.add("rss_failed")
                    self.report.note("rss_errors", f"{channel}: {error}")
                else:
                    self.report.add("rss_ok")
        return out

    def _list(self, channel, entries, why):
        wanted = "whole" if why in WHOLE else why
        record, now, day = self.state.channel(channel), self.clock.now(), self.clock.date().date().isoformat()
        listed = False
        if wanted and not self.stop_lists.is_set() and self.left(0.6) > 0:
            try:
                limit = {"whole": None, "news": NEWS_MAX}.get(wanted, HEAD)
                fresh, whole = self.lister.uploads(channel, limit, None if wanted == "whole" else {v["id"] for v in record["videos"]})
                if hasattr(self.lister, "details"):
                    known = {v["id"] for v in record["videos"] if v.get("d")}
                    asked = [v for v in fresh if v["id"] not in known]
                    good = {v["id"] for v in self.lister.details(asked)}
                    fresh = [v for v in fresh if v["id"] in known or v["id"] in good]
                listed = True
                record.pop("missing", None)
                self.report.add(f"lists_{wanted}")
                if wanted == "whole" and whole:
                    result = merge_whole(record, fresh, day)
                    if result != "doubt":
                        record["listed_at"] = now
                    if result == "shrunk":
                        self.state.meta.setdefault("shrunk", {})[channel] = day
                    if result != "ok":
                        self.report.note("lists_" + result, channel)
                else:
                    self.report.add("videos_new", merge_head(record, fresh))
                    if wanted == "whole":
                        self.report.note("lists_cut", channel)
                        record["listed_at"] = now       # cut by YouTube: ask again in RELIST_DAYS, not every day
            except sources.Refused as e:
                self._refused(self.lister.name, e)
            except sources.Missing as e:
                self.report.note("missing", f"{channel}: {e}")
                self.answered.add(channel)
                record["missing"] = sorted(set(record.get("missing", [])) | {day})[-SHRINK_DAYS:]
                if len(record["missing"]) == SHRINK_DAYS:              # closed for good: its dead videos leave the catalogue
                    self.state.meta.setdefault("shrunk", {})[channel] = day
            except sources.Temporary as e:
                self.report.note("list_errors", f"{channel}: {e}")
        elif wanted:
            self.report.add("lists_waiting")
        if listed or entries is not None:
            self.answered.add(channel)
        if entries:
            if day not in record.get("missing", []):
                record.pop("missing", None)            # its feed answers: the channel is open again
            self.report.add("videos_rss_only", apply_rss(record, entries, allow_new=not listed))
        if record["videos"] or listed:
            self.state.save_channel(record)

    def news(self):
        feeds = self._rss_all()
        jobs, now = collections.defaultdict(list), self.clock.now()
        for c in self.channels:
            channel = c["channel_id"]
            record = self.state.channel(channel)
            why = need(record, feeds.get(channel), now)
            if self.quota and feeds.get(channel) is None and why in (None, "again"):
                why = "head"                                   # no RSS answer today: the API tells the news, for 1 unit
            jobs[why].append((record.get("listed_at") or 0, channel, why))
        again, later = self._relist(sorted(jobs["again"]), 2 * len(jobs["head"]) + 12 * len(jobs["news"]))
        self.report["lists_later"] = len(later)
        order = jobs["head"] + jobs["news"] + jobs["first"] + again
        order += [(0, channel, None) for _, channel, _ in jobs[None] + later]
        with cf.ThreadPoolExecutor(4) as pool:
            for _ in pool.map(lambda j: self._list(j[1], feeds.get(j[1]), j[2]), order):
                pass

    def _relist(self, again, news_units):
        """Oldest lists first. Returns (those of today, those of another day)."""
        if not self.quota:
            return again[:self.relist_lot], again[self.relist_lot:]
        units, today, later = self.quota.used + news_units, [], []
        for job in again:
            cost = whole_cost(self.state.channel(job[1]))
            if units + cost <= (RELIST_UNITS if today else ONE_BIG_UNITS):
                units += cost
                today.append(job)
            else:
                later.append(job)
        return today, later

    # -- playlists that explain a book --
    def playlists(self):
        now = self.clock.now()

        def one(channel):
            if self.stop_lists.is_set() or self.left(0.7) <= 0:
                return
            record = self.state.channel(channel)
            if not record["videos"] or now - record.get("playlists_at", 0) < PLAYLIST_DAYS * 86400:
                return
            if self.quota and record.get("playlists_at") and self.quota.used >= DAY_UNITS - 20:
                return self.report.add("playlists_later")
            try:
                found, old = [], {p["id"]: p for p in record.get("playlists", [])}
                for p in self.lister.playlists(channel):
                    if classify.book(p["t"]) and classify.is_course(p["t"]):
                        same = "n" in p and old.get(p["id"], {}).get("n") == p["n"]        # nothing added: not read again
                        found.append({**p, "items": old[p["id"]]["items"] if same else self.lister.playlist_items(p["id"])})
                record["playlists"], record["playlists_at"] = found, now
                self.report.add("playlists", len(found))
            except sources.Refused as e:
                return self._refused(self.lister.name, e)
            except sources.Missing:
                record["playlists_at"] = now
            except sources.Temporary as e:
                self.report.note("list_errors", f"{channel} playlists: {e}")
                return
            self.state.save_channel(record)

        with cf.ThreadPoolExecutor(4) as pool:
            list(pool.map(one, [c["channel_id"] for c in self.channels]))

    # -- picture classes: newest of every channel first --
    def pictures(self):
        day, waiting, records = self.clock.date().date().isoformat(), [], {}
        for c in self.channels:
            record = self.state.channel(c["channel_id"])
            for i, v in enumerate(record["videos"]):
                if v.get("vr") == IMAGE_RULES or (v.get("vt", 0) >= IMAGE_TRIES) or v.get("vday") == day:
                    continue
                waiting.append((i, c["channel_id"], v["id"]))
        waiting.sort()
        todo, stop = waiting[:self.image_lot], threading.Event()
        self.report["images_waiting"] = len(waiting)

        def one(job):
            _, channel, video = job
            if stop.is_set() or self.left(0.95) <= 0:
                return job, None, False
            for _ in range(2):
                try:
                    return job, images.classify(video), True
                except images.Refused as e:
                    if not stop.is_set():
                        stop.set()
                        self.report.note("refused", str(e))
                    return job, None, False
                except requests.RequestException:
                    time.sleep(1)
            return job, None, False

        lot = 2000
        for at in range(0, len(todo), lot):          # saved lot by lot
            found = {}
            with cf.ThreadPoolExecutor(12) as pool:
                for (_, channel, video), value, asked in pool.map(one, todo[at:at + lot]):
                    if asked:
                        found.setdefault(channel, {})[video] = value
            for channel, values in found.items():
                record = self.state.channel(channel)
                for v in record["videos"]:
                    if v["id"] in values:
                        if values[v["id"]]:
                            v["v"], v["vr"] = values[v["id"]], IMAGE_RULES
                            v.pop("vt", None)
                            v.pop("vday", None)
                            self.report.add("images_done")
                        else:
                            v["vt"], v["vday"] = v.get("vt", 0) + 1, day
                            self.report.add("images_absent")
                self.state.save_channel(record)
            if stop.is_set() or self.left(0.95) <= 0:
                break
        self.report["images_left"] = len(waiting) - self.report.get("images_done", 0)

    # -- videos used by compilations but outside the white list --
    def extras(self, used):
        allowed = {c["channel_id"] for c in self.channels}
        have = {}
        wanted = {}
        for video, channel in used:
            if channel in allowed:
                if channel not in have:
                    have[channel] = {v["id"] for v in self.state.channel(channel)["videos"]}
                if video in have[channel]:
                    continue
            if not self.state.extra.get(video, {}).get("d"):
                wanted.setdefault(channel, []).append(video)
        if hasattr(self.lister, "lookup") and wanted and not self.stop_lists.is_set():      # official API: 1 unit for 50 videos
            asked = {video: channel for channel, videos in wanted.items() for video in videos}
            try:
                for video, facts in self.lister.lookup(sorted(asked)).items():
                    if facts["c"] == asked[video]:
                        self.state.extra[video] = facts
                    else:
                        self.report.note("extra_wrong_channel", video)
                        self.state.extra.pop(video, None)
            except sources.Refused as e:
                self._refused(self.lister.name, e)
            except (sources.Missing, sources.Temporary) as e:
                self.report.note("list_errors", f"extra: {e}")
            if self.quota:
                self.state.meta["quota"] = self.quota.saved()
                self.report["units"] = self.quota.used
            wanted = {}
        for channel, videos in wanted.items():
            found = {}
            if not self.stop_lists.is_set() and self.left(0.98) > 0:
                try:
                    listed, _ = self.lister.uploads(channel)
                    found = {v["id"]: v for v in listed if v["id"] in videos}
                    if found and hasattr(self.lister, "details"):
                        self.lister.details(list(found.values()))
                except sources.Refused as e:
                    self._refused(self.lister.name, e)
                except (sources.Missing, sources.Temporary) as e:
                    self.report.note("list_errors", f"extra {channel}: {e}")
            for video in videos:
                facts = found.get(video)
                if not facts and video not in self.state.extra:
                    try:
                        facts = {"id": video, "t": sources.oembed(video)}
                    except (sources.Refused, sources.Missing, sources.Temporary) as e:
                        self.report.note("extra_missing", f"{video}: {e}")
                if facts:
                    self.state.extra[video] = {**self.state.extra.get(video, {}), **facts, "c": channel}
        self.state.save()
