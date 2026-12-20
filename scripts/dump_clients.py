"""Writes data/innertube_clients.json from yt-dlp's own list of YouTube clients.

yt-dlp's maintainers keep these client names/versions working; copying them every few hours lets the
app follow YouTube's changes (for subtitles) without anyone touching the code.
"""
import importlib
import json
import sys

import yt_dlp

clients = None
for name in ("yt_dlp.extractor.youtube._base", "yt_dlp.extractor.youtube"):
    try:
        module = importlib.import_module(name)
    except ImportError:
        continue
    clients = getattr(module, "INNERTUBE_CLIENTS", None)
    if clients:
        break
if not clients:
    sys.exit("INNERTUBE_CLIENTS not found")

PREFERRED = ["android", "ios", "tv", "tv_simply", "mweb", "android_vr", "web_embedded", "web"]
out = []
for key, cfg in clients.items():
    if cfg.get("REQUIRE_AUTH"):
        continue
    client = (cfg.get("INNERTUBE_CONTEXT") or {}).get("client") or {}
    if not client.get("clientName") or not cfg.get("INNERTUBE_CONTEXT_CLIENT_NAME"):
        continue
    pot = [str(x).lower() for x in (cfg.get("PO_TOKEN_REQUIRED_CONTEXTS") or [])]
    out.append({
        "key": key,
        "host": cfg.get("INNERTUBE_HOST") or "www.youtube.com",
        "nameId": cfg["INNERTUBE_CONTEXT_CLIENT_NAME"],
        "client": {k: v for k, v in client.items() if isinstance(v, (str, int, float, bool))},
        "subsPot": any("subs" in p for p in pot),
    })
out.sort(key=lambda c: (c["subsPot"], PREFERRED.index(c["key"]) if c["key"] in PREFERRED else 99))
json.dump({"source": "yt-dlp " + yt_dlp.version.__version__, "clients": out}, sys.stdout, indent=1, ensure_ascii=False)
print()
