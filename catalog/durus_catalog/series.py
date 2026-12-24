"""Finds the lessons of one book, in order, inside one channel: playlists first, else the numbers written in the titles."""
import collections
import re

from .classify import BOOK_BY_ID, lesson_no
from .dups import rank, signature
from .norm import norm

MIN_LESSONS = 5
MIN_FILLED = 0.6        # share of lesson numbers found
MAX_CLASH = 0.1         # share of numbers claimed by two different lessons: above it, two series are mixed


def _numbered(videos):
    """[(number, video)] -> list of ids with None for the holes, or None when it does not look like one series."""
    by_no = collections.defaultdict(list)
    for v in videos:
        if v.get("n"):
            by_no[v["n"]].append(v)
    if len(by_no) < MIN_LESSONS or len(by_no) < max(by_no) * MIN_FILLED:
        return None
    clashes = sum(len({v.get("g") or v["id"] for v in same}) > 1 for same in by_no.values())
    if clashes > len(by_no) * MAX_CLASH:
        return None
    return [min(by_no[i], key=lambda v: rank(v, True))["id"] if i in by_no else None for i in range(1, max(by_no) + 1)]


def _family(title):
    """The start of the title without its numbers: tells two explanations of the same book apart."""
    words, numbers, _ = norm(title).split(), signature(title)[1], None
    return " ".join([w for w in words if not re.search(r"\d", w) and w not in numbers][:5])


def _from_playlist(playlist, mine):
    videos = [mine[i] for i in dict.fromkeys(playlist["items"]) if i in mine]
    if len(videos) < MIN_LESSONS:
        return None
    numbers = [v.get("n") or lesson_no(v["t"]) for v in videos]
    known = [n for n in numbers if n]
    if len(known) >= 0.8 * len(videos):
        items = _numbered([{**v, "n": n} for v, n in zip(videos, numbers)])
        if items and sum(i is not None for i in items) >= 0.8 * len(videos):
            return items
    falls = sum(b < a for a, b in zip(known, known[1:]))
    if len(known) >= MIN_LESSONS and falls > 0.8 * (len(known) - 1):
        videos.reverse()                                          # list stored newest first
    return [v["id"] for v in videos]


def tag_from_playlists(videos, playlists):
    """A lesson without a book in its title takes the one of its playlist ("b" of the playlist). Returns the ids changed."""
    mine, changed = {v["id"]: v for v in videos}, []
    for p in playlists or []:
        b = p.get("b")
        for i in p["items"] if b else []:
            v = mine.get(i)
            if v and v["k"] == "c" and not v.get("b"):
                v["b"] = b
                n = lesson_no(v["t"])
                if n:
                    v["n"] = n
                changed.append(i)
    return changed


def find(channel, scholar, videos, playlists):
    """All series of one channel, in the shape of section 5.2."""
    mine, by_book, found = {v["id"]: v for v in videos}, collections.defaultdict(list), collections.defaultdict(list)
    for v in videos:
        if v.get("b"):
            by_book[v["b"]].append(v)
    for p in playlists or []:
        b = p.get("b")
        items = _from_playlist(p, mine) if b else None
        if items:
            found[b].append({"playlist": p["id"], "title": p["t"], "items": items})
    for b, lessons in by_book.items():
        whole = _numbered(lessons)
        parts = [whole] if whole else []
        if not whole:
            families = collections.defaultdict(list)
            for v in lessons:
                families[_family(v["t"])].append(v)
            parts = [x for x in (_numbered(f) for f in families.values()) if x]
        found[b] += [{"title": BOOK_BY_ID[b]["ar"], "items": items} for items in parts]
    out = []
    for b, candidates in sorted(found.items()):
        candidates.sort(key=lambda s: (-sum(i is not None for i in s["items"]), "playlist" not in s))
        kept, taken = [], set()
        for s in candidates:
            ids = {i for i in s["items"] if i}
            if len(ids & taken) > 0.3 * len(ids):
                continue
            taken |= ids
            kept.append(s)
        for i, s in enumerate(kept):
            one = {"id": f"{channel}:{b}" + (f":{i + 1}" if i else ""), "book": b, "channel": channel}
            if scholar:
                one["scholar"] = scholar
            out.append({**one, **s})
    return out
