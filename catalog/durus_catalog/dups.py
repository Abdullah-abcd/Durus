"""Finds copies of the same recording: same scholar, same length to one second, close titles, same numbers, same sura."""
import collections
import re

from .classify import SURA_NAMES
from .norm import norm

_STOP = set(norm("الشيخ شيخ للشيخ لفضيلة فضيلة العلامة علامة سماحة الدكتور د أ رحمه الله حفظه تعالى بن ابن عبد من في علي عن إلى ما هل "
                 "و أو سورة بصوت القارئ كاملة مكتوبة تلاوة معالي").split())
_ORDINAL = re.compile(r"(?:ال)?(?:اول|ثاني|ثالث|رابع|خامس|سادس|سابع|ثامن|تاسع|عاشر|عشر|عشرون|ثلاثون)$")
_IMAGE_RANK = {"V": 0, "F": 1, "P": 1, "?": 1, None: 1, "T": 2}


def signature(title):
    words = norm(title).split()
    numbers = frozenset(w.lstrip("0") for w in words if w.isdigit()) | frozenset(w for w in words if _ORDINAL.match(w))
    sura = None
    for i, w in enumerate(words[:-1]):
        if w in ("سوره", "surah", "surat", "sourate"):
            sura = words[i + 1]
            if sura == norm("آل") and i + 2 < len(words):
                sura = words[i + 2]
            break
    if sura is None and words and words[0] in SURA_NAMES:
        sura = words[0]
    return frozenset(w for w in words if w not in _STOP and len(w) > 1), numbers, sura


def same(a, b, strict=False):
    """strict = the scholar is not known for sure, so the titles must be almost equal."""
    if a[2] != b[2] and a[2] and b[2]:
        return False
    if a[1] != b[1] and a[1] and b[1] and not (a[1] <= b[1] or b[1] <= a[1]):
        return False
    common, union = len(a[0] & b[0]), len(a[0] | b[0])
    if not union:
        return False
    if strict:
        return common >= 3 and common / union >= 0.8 and a[1] == b[1]
    return (common >= 3 and common / union >= 0.5) or bool(a[2] and a[2] == b[2] and common >= 2)


def rank(video, official):
    """Best copy first: the scholar is seen, then his official channel, then the longest, then the id."""
    return (_IMAGE_RANK.get(video.get("v"), 1), not official, -(video.get("d") or 0), video["id"])


def assign(videos, scholar_of, official_of):
    """Sets video['g'] (id of the best copy) on every member of a group of two or more. Returns the number of groups.

    scholar_of(video) gives a key, or None when the channel mixes scholars and the title does not say which."""
    buckets = collections.defaultdict(list)
    for v in videos:
        if (v.get("d") or 0) < 30:
            continue
        key = scholar_of(v)
        buckets[key or "?" + v["c"], v["d"]].append((v, signature(v["t"]), key is None))
    parent = {}

    def find(x):
        while parent[x] != x:
            parent[x] = parent[parent[x]]
            x = parent[x]
        return x

    by_id = {}
    for (key, length), here in buckets.items():
        near = here + buckets.get((key, length + 1), [])
        if len(near) < 2:
            continue
        for i, (v, sig, unsure) in enumerate(here):
            for w, other, _ in near[i + 1:]:
                if v["id"] != w["id"] and same(sig, other, strict=unsure):
                    for x in (v, w):
                        parent.setdefault(x["id"], x["id"])
                        by_id[x["id"]] = x
                    parent[find(v["id"])] = find(w["id"])
    groups = collections.defaultdict(list)
    for x in list(parent):
        groups[find(x)].append(by_id[x])
    for members in groups.values():
        best = min(members, key=lambda v: rank(v, official_of(v)))
        for v in members:
            v["g"] = best["id"]
    return len(groups)
