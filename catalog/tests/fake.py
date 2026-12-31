"""An invented YouTube (channels, feeds, API) and invented lists of the app: no test touches the network."""
import datetime as dt
import json
import os
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "catalog"))       # the tests run from any folder: every test file imports this one first
CORE = ROOT / os.environ.get("CORE", "core/build/install/core/bin/core")
if not CORE.exists():
    raise SystemExit(f"{CORE} is missing: run gradle :core:installDist")
os.environ["JAVA_OPTS"] = "-XX:TieredStopAtLevel=1 -XX:+UseSerialGC"        # started hundreds of times: quick start first

NOW = dt.datetime(2026, 12, 24, 3, 23, tzinfo=dt.timezone.utc).timestamp()
SCHOLARS = ["Savant Un", "Savant Deux", "Savant Trois"]
ARABIC = ["عالم الأول", "عالم الثاني", "عالم الثالث"]


def cid(n):
    return f"UC{n:022d}"


def vid(channel, n):
    return f"v{channel:04d}{n:06d}"


class Answer:
    def __init__(self, status, body):
        self.status_code, self._body = status, body
        self.text = body if isinstance(body, str) else json.dumps(body)

    def json(self):
        return json.loads(self.text)


class YouTube:
    """`get` replaces requests.get. videos: {channel id: [newest first]}; playlists: {channel id: [{"id", "t", "items"}]}."""

    def __init__(self):
        self.now, self.videos, self.playlists, self.calls = NOW, {}, {}, []
        self.feed_down, self.api_status, self.closed, self.others = False, 200, set(), {}

    def add_channel(self, n, count, title=lambda i: f"كلمة رقم {i}", seconds=lambda i: 600 + i, every_days=10):
        self.videos[cid(n)] = [self._video(vid(n, i), title(i), seconds(i), self.now - (count - i) * every_days * 86400 - 3600, cid(n))
                               for i in range(count, 0, -1)]

    def _video(self, i, title, seconds, at, channel):
        return {"id": i, "t": title, "d": seconds, "p": int(at), "c": channel}

    def publish(self, n, i, title="درس جديد", seconds=900):
        self.videos[cid(n)].insert(0, self._video(vid(n, i), title, seconds, self.now - 60, cid(n)))

    @staticmethod
    def _date(t):
        return dt.datetime.fromtimestamp(t, dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")

    def get(self, url, params=None, headers=None, timeout=None):
        params = params or {}
        self.calls.append((url, params))
        assert not {"key", "apiKey"} & set(params), "the key never goes in an address"
        assert "Durus" not in str(headers) and "durus" not in str(headers)
        if "feeds/videos.xml" in url:
            return self._feed(params["channel_id"])
        if "/oembed" in url:
            return Answer(404, "")
        what = url.rsplit("/", 1)[1]
        if self.api_status != 200:
            return Answer(self.api_status, {"error": {"errors": [{"reason": "quotaExceeded"}], "message": "secret-key"}})
        return getattr(self, "_" + what)(params)

    def _feed(self, channel):
        if self.feed_down:
            return Answer(500, "")
        if channel in self.closed or channel not in self.videos:
            return Answer(404, "")
        entries = "".join(f"<entry><yt:videoId>{v['id']}</yt:videoId><title>{v['t']}</title><published>{self._date(v['p'])}</published>"
                          f'<media:statistics views="12"/></entry>' for v in self.videos[channel][:15])
        return Answer(200, f"<feed>{entries}</feed>")

    @staticmethod
    def _page(rows, params, make):
        at, size = int(params.get("pageToken", 0)), int(params.get("maxResults", 5))
        page = {"items": [make(x) for x in rows[at:at + size]], "pageInfo": {"totalResults": len(rows)}}
        if at + size < len(rows):
            page["nextPageToken"] = str(at + size)
        return Answer(200, page)

    def _playlistItems(self, params):
        listed = params["playlistId"]
        if listed.startswith("UU"):
            channel = "UC" + listed[2:]
            if channel in self.closed:
                return Answer(404, {"error": {"errors": [{"reason": "playlistNotFound"}]}})
            rows = self.videos[channel]
        else:
            every = self._all()
            rows = [every[i] for p in self.playlists.values() for x in p if x["id"] == listed for i in x["items"]]
        return self._page(rows, params, lambda v: {"snippet": {"title": v["t"]}, "contentDetails": {"videoId": v["id"], "videoPublishedAt": self._date(v["p"])}})

    def _playlists(self, params):
        return self._page(self.playlists.get(params["channelId"], []), params,
                          lambda p: {"id": p["id"], "snippet": {"title": p["t"]}, "contentDetails": {"itemCount": len(p["items"])}})

    def _all(self):
        if len(getattr(self, "_index", ())) != sum(map(len, self.videos.values())) + len(self.others):
            self._index = {v["id"]: v for x in self.videos.values() for v in x} | self.others
        return self._index

    def _videos(self, params):
        wanted = params["id"].split(",")
        every = self._all()
        rows = [every[i] for i in wanted if i in every]
        return Answer(200, {"items": [{"id": v["id"], "snippet": {"title": v["t"], "publishedAt": self._date(v["p"]), "channelId": v["c"], "liveBroadcastContent": "none"},
                                       "contentDetails": {"duration": f"PT{v['d']}S", "caption": "false"}} for v in rows]})


def write_lists(folder, channels):
    """whitelist.json, scholars.json, scholar_meta.json, innertube_clients.json in the shape of data/."""
    folder = Path(folder)
    folder.mkdir(parents=True, exist_ok=True)
    out = []
    for n in range(channels):
        who = SCHOLARS[n % 3]
        out.append({"channel_id": cid(n), "name": f"قناة {n}", "official": n < 3, "scholars": [who], "dedicated_to": who, "category": None,
                    "subtitle_languages": ["ar", "fr"] if n == 0 else [], "avatar": "https://example.org/a.jpg", "video_count": 1})
    (folder / "whitelist.json").write_text(json.dumps({"channels": out}, ensure_ascii=False))
    (folder / "scholars.json").write_text(json.dumps([{"name": a, "name_ar": b, "names": [a, b]} for a, b in zip(SCHOLARS, ARABIC)], ensure_ascii=False))
    (folder / "scholar_meta.json").write_text(json.dumps({"country": {SCHOLARS[0]: "SA"}}))
    (folder / "innertube_clients.json").write_text(json.dumps({"clients": [{"name": "WEB", "version": "1"}]}))
