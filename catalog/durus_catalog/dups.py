"""Finds copies of the same recording: same scholar, same length to one second, close titles, same numbers, same sura."""
import collections
import re

from .classify import SURA_NAMES
from .norm import fold, norm

_STOP = set(norm("الشيخ شيخ للشيخ لفضيلة فضيلة العلامة علامة سماحة الدكتور د أ رحمه الله حفظه تعالى بن ابن عبد من في علي عن إلى ما هل "
                 "و أو سورة بصوت القارئ كاملة مكتوبة تلاوة معالي").split())
_ORDINAL = re.compile(r"(?:ال)?(?:اول|ثاني|ثالث|رابع|خامس|سادس|سابع|ثامن|تاسع|عاشر|عشر|عشرون|ثلاثون)$")
USUAL = 0.15            # a word in more than this share of the titles of a scholar
_IMAGE_RANK = {"V": 0, "F": 1, "P": 1, "?": 1, None: 1, "T": 2}


_LESSON_OF = re.compile(r"(?<![\d/.-])(\d{1,4}) ?[-–/] ?(\d{1,4})(?![\d/.-])")      # "41-42": lesson 41 of 42
_LATIN_ARTICLES = {"al", "an", "ar", "as", "ash", "ad", "adh", "at", "ath", "az", "el"}


def signature(title):
    """(words that say something, numbers, sura)."""
    words = norm(title).split()
    counted = _LESSON_OF.sub(lambda m: m[1] if int(m[1]) <= int(m[2]) else m[0], fold(title))
    numbers = frozenset(x.lstrip("0") for x in re.findall(r"\d+", counted)) | frozenset(w for w in words if _ORDINAL.match(w))
    sura = None
    for marks, skipped in ((("سوره",), {norm("آل")}), (("surah", "surat", "sourate"), _LATIN_ARTICLES)):
        for i, w in enumerate(words[:-1]):
            if w in marks and sura is None:
                rest = [x for x in words[i + 1:i + 3] if x not in skipped]
                sura = rest[0] if rest else None
    if sura is None and words and words[0] in SURA_NAMES:
        sura = words[0]
    return frozenset(w for w in words if w not in _STOP and len(w) > 1), numbers, sura


def same(a, b, strict=False, usual=frozenset()):
    """Two titles of recordings of the same length. `usual`: words found everywhere in this scholar's titles, they prove nothing.
    strict = the scholar is not known for sure, so the titles must be almost equal.

    A false pair hides a lesson, a missed one only shows a copy: when each title says something the other does not
    ("... of zakat 34", "... of prayer 34"), they are two lessons."""
    if a[2] != b[2] and a[2] and b[2]:
        return False
    if a[1] != b[1] and a[1] and b[1] and not (a[1] <= b[1] or b[1] <= a[1]):
        return False
    common, union = len(a[0] & b[0]), len(a[0] | b[0])
    if not union:
        return False
    if strict:
        return common >= 3 and common / union >= 0.8 and a[1] == b[1]
    x, y = a[0] - usual, b[0] - usual
    if x - y and y - x and len(x & y) / len(x | y) < 0.8:
        return False
    if a[0] == b[0]:
        return a[1] == b[1] or common >= 3
    return (common >= 3 and common / union >= 0.5 and bool(x & y)) or bool(a[2] and a[2] == b[2] and common >= 2)


def rank(video, official):
    """Best copy first: the scholar is seen, then his official channel, then the longest, then the id."""
    return (_IMAGE_RANK.get(video.get("v"), 1), not official, -(video.get("d") or 0), video["id"])


def family(name):
    """Last word of an Arabic name without its article: "صالح بن فوزان الفوزان" -> "فوزان"."""
    words = norm(name).split()
    return words[-1].removeprefix("ال") if words else ""


def assign(videos, scholar_of, official_of, names=()):
    """Sets video['g'] (id of the best copy) on every member of a group of two or more. Returns the number of groups.

    scholar_of(video) gives a key, or None when the channel mixes scholars and the title does not say which.
    names: Arabic names of all the scholars. Two titles that name different ones are never the same recording."""
    families = {f for f in map(family, names) if len(f) > 3}

    def named(sig):
        return {w.removeprefix("ال") for w in sig[0]} & families
    buckets, words, titles = collections.defaultdict(list), collections.defaultdict(collections.Counter), collections.Counter()
    for v in videos:
        if (v.get("d") or 0) < 30:
            continue
        scholar = scholar_of(v)
        key, sig = scholar or "?" + v["c"], signature(v["t"])
        buckets[key, v["d"]].append((v, sig, scholar is None))
        words[key].update(sig[0])
        titles[key] += 1
    usual = {k: frozenset(w for w, n in c.items() if titles[k] >= 20 and n > USUAL * titles[k]) for k, c in words.items()}
    parent = {}

    def find(x):
        while parent[x] != x:
            parent[x] = parent[parent[x]]
            x = parent[x]
        return x

    def alike(v, w):
        a, b = signatures[v["id"]], signatures[w["id"]]
        if v.get("b") and w.get("b") and v["b"] != w["b"] or a[3] and b[3] and not a[3] & b[3]:
            return False
        return same(a, b, *context[v["id"]])

    by_id, signatures, context = {}, {}, {}
    for (key, length), here in buckets.items():
        near = here + buckets.get((key, length + 1), [])
        if len(near) < 2:
            continue
        for v, sig, unsure in near:
            signatures[v["id"]], context[v["id"]] = (*sig, named(sig)), (unsure, usual[key])
        for i, (v, _, _) in enumerate(here):
            for w, _, _ in near[i + 1:]:
                if v["id"] != w["id"] and alike(v, w):
                    for x in (v, w):
                        parent.setdefault(x["id"], x["id"])
                        by_id[x["id"]] = x
                    parent[find(v["id"])] = find(w["id"])
    groups = collections.defaultdict(list)
    for x in list(parent):
        groups[find(x)].append(by_id[x])
    count = 0
    for members in groups.values():
        members.sort(key=lambda v: rank(v, official_of(v)))
        clusters = []                       # A = B and B = C do not make A = C (a title without its number looks like all the others)
        for v in members:
            home = next((c for c in clusters if all(alike(v, w) for w in c)), None)
            home.append(v) if home else clusters.append([v])
        for cluster in clusters:
            if len(cluster) > 1:
                count += 1
                for v in cluster:
                    v["g"] = cluster[0]["id"]
    return count
