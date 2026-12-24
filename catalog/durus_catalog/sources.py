"""Where the raw facts come from. Every source stops at the first refusal of YouTube: nothing here tries to get around one."""
import calendar
import html
import json
import os
import re
import threading
import time
import urllib.parse

import requests

AGENT = "Mozilla/5.0 (compatible; catalog-builder/1.0)"
TIMEOUT = 25


class Refused(Exception):
    """YouTube said no (robot check, 403, 429, quota). The caller stops asking and keeps what it has."""


class Missing(Exception):
    """The channel or list does not exist any more (or has no public video)."""


class Temporary(Exception):
    """Network trouble or a broken answer: try again another day."""


def _epoch(iso):
    return calendar.timegm(time.strptime(iso[:19], "%Y-%m-%dT%H:%M:%S"))


# ---- RSS: the 15 newest videos, free ----
RSS_MAX = 15


def parse_rss(xml):
    out = []
    for entry in xml.split("<entry>")[1:]:
        def one(pattern):
            m = re.search(pattern, entry, re.S)
            return m[1] if m else ""
        vid, date = one(r"<yt:videoId>([\w-]{11})<"), one(r"<published>(.*?)<")
        if not vid or not date:
            continue
        out.append({"id": vid, "t": html.unescape(one(r"<title>(.*?)</title>")).strip(), "p": _epoch(date),
                    "views": int(one(r'views="(\d+)"') or 0)})
    return out


def rss(channel, session=None):
    try:
        r = (session or requests).get("https://www.youtube.com/feeds/videos.xml", params={"channel_id": channel},
                                      timeout=TIMEOUT, headers={"User-Agent": AGENT})
    except requests.RequestException as e:
        raise Temporary(type(e).__name__) from None
    if r.status_code in (403, 429):
        raise Refused(f"rss {r.status_code}")
    if r.status_code == 404:
        raise Missing("rss 404")
    if r.status_code != 200 or "<feed" not in r.text:
        raise Temporary(f"rss {r.status_code}")
    return parse_rss(r.text)


# ---- yt-dlp: flat lists (title and length), no key ----
_REFUSED = re.compile(r"not a bot|HTTP Error 4(?:03|29)|Too Many Requests|rate.?limit|captcha", re.I)
_MISSING = re.compile(r"does not exist|HTTP Error 404|not available|no videos|account .*terminated|does not have a", re.I)
_HIDDEN = {"[Private video]", "[Deleted video]"}


class _Log:
    def __init__(self):
        self.warnings = []

    def debug(self, message):
        pass

    def warning(self, message):
        self.warnings.append(message)

    error = warning


class YtDlp:
    name = "yt-dlp"

    def _flat(self, url, limit=None):
        import yt_dlp
        log = _Log()
        options = {"quiet": True, "extract_flat": True, "logger": log, "socket_timeout": TIMEOUT, "retries": 1, "extractor_retries": 1}
        if limit:
            options["playlistend"] = limit
        try:
            with yt_dlp.YoutubeDL(options) as y:
                found = y.extract_info(url, download=False)
                entries = [e for e in (found or {}).get("entries") or [] if e]
        except yt_dlp.utils.YoutubeDLError as e:
            text = str(e)
            if _REFUSED.search(text):
                raise Refused(text[:160]) from None
            if _MISSING.search(text):
                raise Missing(text[:160]) from None
            raise Temporary(text[:160]) from None
        if any(_REFUSED.search(w) for w in log.warnings):
            raise Refused(log.warnings[0][:160])
        whole = not any("ncomplete" in w or "unable to" in w.lower() for w in log.warnings)
        return entries, (found or {}).get("playlist_count"), whole

    def uploads(self, channel, limit=None, known=None):
        """(videos newest first, True when the list is whole)."""
        entries, count, whole = self._flat("https://www.youtube.com/playlist?list=UU" + channel[2:], limit)
        videos = []
        for e in entries:
            if not e.get("title") or e["title"] in _HIDDEN or e.get("live_status") in ("is_live", "is_upcoming"):
                continue
            v = {"id": e["id"], "t": e["title"].strip()}
            if e.get("duration"):
                v["d"] = int(e["duration"])
            videos.append(v)
        if not limit and count and len(entries) < count * 0.9:
            whole = False
        return videos, whole and not limit

    def playlists(self, channel):
        entries, _, _ = self._flat(f"https://www.youtube.com/channel/{channel}/playlists")
        return [{"id": e["id"], "t": e["title"]} for e in entries if e.get("title") and str(e.get("id", "")).startswith("PL")]

    def playlist_items(self, playlist):
        entries, _, _ = self._flat("https://www.youtube.com/playlist?list=" + playlist)
        return [e["id"] for e in entries if e.get("title") not in _HIDDEN]


# ---- Official API, when YOUTUBE_API_KEY exists (never printed, never written, sent as a header) ----
def _iso_duration(text):
    m = re.fullmatch(r"P(?:(\d+)D)?T?(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?", text or "")
    if not m:
        return None
    d, h, mi, s = (int(x or 0) for x in m.groups())
    return d * 86400 + h * 3600 + mi * 60 + s


class Quota:
    """Units spent today, kept in the state so that several runs share one limit. Google resets it at midnight, Pacific time."""

    def __init__(self, saved, day, limit=9500):
        self.day, self.limit = day, limit
        self.used = saved.get("units", 0) if saved and saved.get("day") == day else 0
        self._lock = threading.Lock()

    def spend(self, units):
        with self._lock:
            if self.used + units > self.limit:
                raise Refused("daily quota limit reached")
            self.used += units

    def saved(self):
        return {"day": self.day, "units": self.used}


class Api:
    name = "api"
    ROOT = "https://www.googleapis.com/youtube/v3/"

    def __init__(self, quota, key=None):
        self._key = key or os.environ["YOUTUBE_API_KEY"]
        self.quota = quota

    def _get(self, what, **params):
        self.quota.spend(1)
        try:
            r = requests.get(self.ROOT + what, params=params, headers={"X-goog-api-key": self._key}, timeout=TIMEOUT)
        except requests.RequestException as e:
            raise Temporary(type(e).__name__) from None
        if r.status_code in (400, 401, 403, 429):
            reason = self._reason(r)
            if reason in self._ONE_CHANNEL:
                raise Missing(f"api {r.status_code} {reason}")
            raise Refused(f"api {r.status_code} {reason}")
        if r.status_code == 404:
            raise Missing("api 404")
        if r.status_code != 200:
            raise Temporary(f"api {r.status_code}")
        return r.json()

    _ONE_CHANNEL = {"playlistItemsNotAccessible", "channelClosed", "channelSuspended", "playlistForbidden", "channelForbidden"}

    @staticmethod
    def _reason(r):
        """The short code of an API error; never its text, which could quote the request."""
        try:
            return re.sub(r"\W", "", r.json()["error"]["errors"][0]["reason"])[:40]
        except (ValueError, KeyError, IndexError, TypeError):
            return ""

    def _pages(self, what, limit=None, **params):
        token, n = None, 0
        while True:
            page = self._get(what, maxResults=50, **params, **({"pageToken": token} if token else {}))
            yield from page.get("items", [])
            n += len(page.get("items", []))
            token = page.get("nextPageToken")
            if not token or (limit and n >= limit):
                return

    def uploads(self, channel, limit=None, known=None):
        """`known`: ids already in the state. The reading stops at the page that holds one of them."""
        videos, token, n, total = [], None, 0, 0
        while True:
            page = self._get("playlistItems", part="snippet,contentDetails", playlistId="UU" + channel[2:],
                             maxResults=min(50, limit or 50), **({"pageToken": token} if token else {}))
            items, total = page.get("items", []), (page.get("pageInfo") or {}).get("totalResults", 0)
            n += len(items)
            for item in items:
                title, date = item["snippet"]["title"], item["contentDetails"].get("videoPublishedAt")
                if title in ("Private video", "Deleted video") or not date:
                    continue
                videos.append({"id": item["contentDetails"]["videoId"], "t": title.strip(), "p": _epoch(date)})
            token = page.get("nextPageToken")
            if known and any(x["contentDetails"]["videoId"] in known for x in items):
                return videos, False
            if not token or (limit and n >= limit):
                return videos, not limit and n >= total * 0.9      # YouTube gives at most 20 000 videos of a channel

    def lookup(self, ids):
        """Facts of a few videos known by their id only, with the channel YouTube gives them."""
        out = {}
        for i in range(0, len(ids), 50):
            for x in self._get("videos", part="contentDetails,snippet", id=",".join(ids[i:i + 50])).get("items", []):
                v = {"id": x["id"], "t": x["snippet"]["title"].strip(), "p": _epoch(x["snippet"]["publishedAt"]),
                     "c": x["snippet"]["channelId"], "h": int(x["contentDetails"].get("caption") == "true")}
                d = _iso_duration(x["contentDetails"].get("duration"))
                out[x["id"]] = {**v, **({"d": d} if d else {})}
        return out

    def details(self, videos):
        """Adds length and human subtitles; drops lives that have not ended. 1 unit for 50 videos."""
        gone = set()
        for i in range(0, len(videos), 50):
            lot = videos[i:i + 50]
            found = {x["id"]: x for x in self._get("videos", part="contentDetails,snippet",
                                                   id=",".join(v["id"] for v in lot)).get("items", [])}
            for v in lot:
                x = found.get(v["id"])
                if not x or x["snippet"].get("liveBroadcastContent", "none") != "none":
                    gone.add(v["id"])
                    continue
                d = _iso_duration(x["contentDetails"].get("duration"))
                if d:
                    v["d"] = d
                v["h"] = int(x["contentDetails"].get("caption") == "true")
        return [v for v in videos if v["id"] not in gone]

    def playlists(self, channel):
        return [{"id": x["id"], "t": x["snippet"]["title"], "n": x["contentDetails"]["itemCount"]}
                for x in self._pages("playlists", part="snippet,contentDetails", channelId=channel)]

    def playlist_items(self, playlist):
        return [x["contentDetails"]["videoId"] for x in self._pages("playlistItems", part="contentDetails", playlistId=playlist)]


def oembed(video):
    """Public title of one video (used only for compilation videos outside the white list)."""
    url = "https://www.youtube.com/oembed?" + urllib.parse.urlencode(
        {"url": "https://www.youtube.com/watch?v=" + video, "format": "json"})
    try:
        r = requests.get(url, timeout=TIMEOUT, headers={"User-Agent": AGENT})
    except requests.RequestException as e:
        raise Temporary(type(e).__name__) from None
    if r.status_code == 429:
        raise Refused("oembed 429")
    if r.status_code != 200:
        raise Missing(f"oembed {r.status_code}")
    return json.loads(r.text)["title"].strip()
