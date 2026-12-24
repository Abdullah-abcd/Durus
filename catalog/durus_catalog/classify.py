"""Reads a title: lesson or recitation, book, lesson number, subjects.

The rules that count are those of :core (TitleClassifier.kt), the same as on the phone: `facts(rows, core=...)` asks its program.
The Python rules below only serve to choose the playlists to read, and to rehearse on a machine without Java."""
import json
import os
import re
import subprocess
import tempfile
from pathlib import Path

from . import RULES
from .norm import fold, norm, phrase_regex

_HERE = Path(__file__).parent
BOOKS = json.loads((_HERE / "books.json").read_text(encoding="utf-8"))      # order = priority
SUBJECTS = json.loads((_HERE / "subjects.json").read_text(encoding="utf-8"))
BOOK_BY_ID = {b["id"]: b for b in BOOKS}
_BOOK_RE = [(b["id"], phrase_regex(b["w"])) for b in BOOKS if b["w"]]
_ANY_BOOK_RE = phrase_regex([w for b in BOOKS for w in b["w"]])
_SUBJECT_RE = [(s["id"], phrase_regex(s["w"])) for s in SUBJECTS if s["w"]]

# ---- lesson or recitation ----
_SURAS = ("الفاتحة البقرة عمران النساء المائدة الأنعام الأعراف الأنفال التوبة يونس هود يوسف الرعد إبراهيم الحجر النحل "
          "الإسراء الكهف مريم طه الأنبياء الحج المؤمنون النور الفرقان الشعراء النمل القصص العنكبوت الروم لقمان السجدة "
          "الأحزاب سبأ فاطر يس الصافات ص الزمر غافر فصلت الشورى الزخرف الدخان الجاثية الأحقاف محمد الفتح الحجرات ق "
          "الذاريات الطور النجم القمر الرحمن الواقعة الحديد المجادلة الحشر الممتحنة الصف الجمعة المنافقون التغابن الطلاق "
          "التحريم الملك القلم الحاقة المعارج نوح الجن المزمل المدثر القيامة الإنسان المرسلات النبأ النازعات عبس التكوير "
          "الانفطار المطففين الانشقاق البروج الطارق الأعلى الغاشية الفجر البلد الشمس الليل الضحى الشرح التين العلق القدر "
          "البينة الزلزلة العاديات القارعة التكاثر العصر الهمزة الفيل قريش الماعون الكوثر الكافرون النصر المسد الإخلاص الفلق الناس")
SURA_NAMES = {norm(s) for s in _SURAS.split()}
_RECITE_STRONG = re.compile(
    r"تلاوه|تلاوات|تلاوت|ترتيل|مرتل|مجود|ما ?تيسر|المصحف|ختمه |ختم القران|القاري |عشاييه|عشاييات|فجريه|فجريات|تراويحيه|"
    r"تهجديه|ليالي رمضان المباركه|recitation|recites|reciting|taraweeh|tarawih|tahajjud|quran recit|beautiful quran|quran mp3|"
    r"soothing|ارح سمعك|ارح قلبك|تلاوه خاشعه|دعاء (?:ال)?قنوت|دعاء ختم|مقطع من سوره|حالات واتس|كرومات")
_RECITE_PRAYER = re.compile(
    r"^(?:من )?(?:صلاه )?(?:ال)?(?:فجر|مغرب|عشاء|تراويح|تهجد|قيام|القيام)(?: |$)|صلاه (?:ال)?(?:تراويح|تهجد|قيام|القيام|الكسوف|الاستسقاء)|"
    r"صلاه (?:ال)?(?:فجر|مغرب|عشاء|جمعه|عيد) .*(?:\d{4}|الحرم|المسجد)|"
    r"صلاتي |(?:fajr|maghrib|isha|makkah|madinah|taraweeh) (?:salah|prayer)|^\d* ?صلاه (?:ال)?(?:فجر|مغرب|عشاء)")
_SURA = re.compile(r"(?:^| )(?:سوره|سورتي|سورتا|سور|surah|surat|sourate|sura) ")
_LESSON = re.compile(
    r"(?:^| )(?:ال)?(?:شرح|درس|دروس|محاضره|محاضرات|خطبه|خطب|خطبتا|فتوي|فتاوي|تفسير|حكم|احكام|سوال|اسيله|هل|معني|حديث|باب|تعليق|"
    r"فوايد|فايده|لقاء|برنامج|كلمه|موعظه|تاملات|تدبر|تجويد|قراءه في|شروط|فضل|حلقه|مجلس|دوره|لماذا|كيف|متي|نصيحه|اسباب|وقفات|قصه|"
    r"لطايف|فضايل|يفسر|بيان|مقدمه|"
    r"explanation|lesson|lecture|cours|ruling|tafsir|tafseer|khutbah|khutba|explication|q a|question|advice|why|how)(?: |$)")
_QUESTION = re.compile(r"^(?:س |السوال |سوال )?(?:ما |ماذا |هل |كيف |لماذا |متي |من هو |ايهما |ما حكم |حكم |نصيحه |كلام |اهميه |فضل )")


def kind(title, imam_channel=False):
    """'r' = recitation, 'c' = lesson or talk. Lessons win when a title carries both signs."""
    n = " " + norm(title) + " "
    bare = n.strip()
    lesson = bool(_LESSON.search(n)) or bool(_ANY_BOOK_RE.search(n))
    if re.search(r"(?:^| )خطبه|khutbah?", n):
        return "c"
    if _RECITE_STRONG.search(bare):
        return "c" if re.search(r"(?:^| )(?:شرح|تفسير|حكم|فتوي|هل|الدرس|درس|محاضره|tafsir)(?: |$)", n) else "r"
    if lesson:
        return "c"
    if _RECITE_PRAYER.search(bare) or _SURA.search(n):
        return "r"
    words = re.sub(r"\d+", " ", bare).split()
    if words and words[0] in SURA_NAMES and (imam_channel or len(words) <= 2):
        return "r"
    if imam_channel and re.search(r"(?:^| )(?:ايه|ايات|الايات|ادعيه|دعاء|الحرم المكي|المسجد الحرام|المسجد النبوي|quran)(?: |$)", n):
        return "r"
    return "c"


# ---- book ----
def book(title):
    """The book a lesson explains, or None. A question that only mentions a book is not a lesson of it."""
    n = " " + norm(title) + " "
    if not _ANY_BOOK_RE.search(n):
        return None
    if _QUESTION.search(n.strip()) and not re.search(r"(?:^| )(?:ال)?(?:شرح|درس|مجلس|الحلقه)(?: |$)", n):
        return None
    for book_id, rx in _BOOK_RE:
        if rx.search(n):
            return book_id
    return None


_EXTRACTS = re.compile(r"(?:^| )(?:ال)?(?:فتاوي|فتوي|فوايد|فايده|اسيله|سوالات|اجوبه|مقاطع|مقتطفات|درر|قواعد وفوايد|fatwas?|fatawa|questions|benefits|clips|shorts)(?: |$)")


def is_course(playlist_title):
    """False for a playlist of questions or extracts about a book: they are not its lessons, one after the other."""
    return not _EXTRACTS.search(_ANY_BOOK_RE.sub(" ", " " + norm(playlist_title) + " "))


# ---- lesson number ----
_UNITS = {"اول": 1, "اولي": 1, "حادي": 1, "حاديه": 1, "ثاني": 2, "ثانيه": 2, "ثالث": 3, "ثالثه": 3, "رابع": 4, "رابعه": 4,
          "خامس": 5, "خامسه": 5, "سادس": 6, "سادسه": 6, "سابع": 7, "سابعه": 7, "ثامن": 8, "ثامنه": 8, "تاسع": 9, "تاسعه": 9,
          "عاشر": 10, "عاشره": 10}
_TENS = {"عشرون": 20, "عشرين": 20, "ثلاثون": 30, "ثلاثين": 30, "اربعون": 40, "اربعين": 40, "خمسون": 50, "خمسين": 50,
         "ستون": 60, "ستين": 60, "سبعون": 70, "سبعين": 70, "ثمانون": 80, "ثمانين": 80, "تسعون": 90, "تسعين": 90}
_HUNDRED = {"مايه", "ماءه", "المايه", "الماءه"}
_LESSON_WORD = re.compile(
    r"(?:^|[^\w])(?:ال)?(?:درس|محاضره|حلقه|مجلس|شريط|لقاء|جلسه|الدرس|lesson|part|class|episode|lecture|cours|dars|partie|ep)\b"
    r"[\s:#._\-–—()\[\]]*(?:رقم)?[\s:#._\-–—()\[\]]*(\d{1,4})(?![\d/])")
_PART_WORD = re.compile(r"(?:^|[^\w])(?:ال)?(?:جزء|قسم|مقطع)[\s:#._\-–—()\[\]]*(\d{1,3})(?![\d/])")
_DATES = re.compile(r"\d{1,4}\s*[/\-.]\s*\d{1,2}\s*[/\-.]\s*\d{1,4}|\b1[34]\d\d\s*(?:هـ|ه|h)?\b|\b(?:19|20)\d\d\b|\d{1,2}:\d\d(?::\d\d)?")
_NOT_LESSON = re.compile(r"(?:حديث|الحديث|الاحاديث|احاديث|ايه|الايه|الايات|صفحه|ص|hadith|الي|من|سوال|السوال)\s*(?:رقم)?\s*[:(\[]?\s*\d+(?:\s*[-–]\s*\d+)?")
_MAX_LESSON = 1299


def _ordinal(words, i):
    """Reads an Arabic ordinal at words[i:]. Returns its value or None."""
    def bare(w):
        return w[2:] if w.startswith("ال") else w

    if i >= len(words):
        return None
    w = bare(words[i])
    nxt = words[i + 1] if i + 1 < len(words) else ""
    if w in _UNITS:
        value = _UNITS[w]
        if nxt in ("عشر", "عشره"):
            value, j = value + 10, i + 2
        elif nxt.startswith("و") and bare(nxt[1:]) in _TENS:
            value, j = value + _TENS[bare(nxt[1:])], i + 2
        else:
            j = i + 1
    elif words[i].startswith("ال") and w in _TENS:
        value, j = _TENS[w], i + 1
    elif words[i] in _HUNDRED:
        return 100
    else:
        return None
    rest = " ".join(words[j:j + 2])
    if re.match(r"(?:بعد|و) ?(?:المايه|الماءه)|والمايه", rest):
        value += 100
    return value


def lesson_no(title):
    """The lesson number written in the title, or None when it is missing or ambiguous."""
    f = fold(title)
    f = _DATES.sub(" ", f)
    m = _LESSON_WORD.search(f)
    if m and 0 < int(m[1]) <= _MAX_LESSON:
        return int(m[1])
    words = norm(f).split()
    for i, w in enumerate(words):
        if re.fullmatch(r"(?:ال)?(?:درس|محاضره|حلقه|مجلس|شريط|لقاء)", w):
            value = _ordinal(words, i + 1)
            if value:
                return value
    f = _NOT_LESSON.sub(" ", f)
    m = re.match(r"\s*[\[(#]?\s*(\d{1,4})\s*[\])\-–—_/.:|ـ]", f)
    if m and 0 < int(m[1]) <= _MAX_LESSON:
        return int(m[1])
    found = [int(x) for x in re.findall(r"(?<![\d/])\d{1,4}(?![\d/])", f)]
    found = [x for x in found if 0 < x <= _MAX_LESSON]
    if len(found) == 1:
        return found[0]
    m = _PART_WORD.search(f)
    if m and 0 < int(m[1]) and not found[1:]:
        return int(m[1])
    return None


# ---- subjects ----
def subjects(title, book_id=None):
    """At most three subjects: the book's own first, then the words of the title."""
    n = " " + norm(title) + " "
    out = []
    if book_id:
        out.append(BOOK_BY_ID[book_id]["s"])
        n = _ANY_BOOK_RE.sub(" ", n)      # "Kitab at-Tawhid" already said its subject
    hits = []
    for subject_id, rx in _SUBJECT_RE:
        m = rx.search(n)
        if m and subject_id not in out:
            hits.append((subject_id in _BROAD, -len(m[0].split()), m.start(), subject_id))
    out += [h[3] for h in sorted(hits)]
    return out[:3]


_BROAD = {"fiqh", "hadith", "reminders"}   # listed after the precise subject (a ruling on prayer is first about prayer)


# ---- many titles at once ----
class CoreFailed(Exception):
    pass


def facts(rows, core=None):
    """rows: [(title, channel name, channel of imams?)] -> ([{"k", "b", "n", "s"}], version of the rules)."""
    if core:
        return _facts_core(rows, core)
    out = []
    for title, _, imam in rows:
        k = kind(title, imam)
        b = book(title) if k == "c" else None
        n = lesson_no(title) if b else None
        out.append({"k": k, **({"b": b} if b else {}), **({"n": n} if n else {}),
                    "s": subjects(title, b) if k == "c" else ["recitation"]})
    return out, RULES


def _facts_core(rows, core):
    """`core classify <file> --json` of :core. Its answers come in the order of the lines."""
    with tempfile.TemporaryDirectory() as folder:
        path = Path(folder) / "titles.tsv"
        path.write_text("".join(f"{_line(t)}\t{_line(c)}\n" for t, c, _ in rows), encoding="utf-8")
        done = subprocess.run([os.path.abspath(core), "classify", str(path), "--json"], capture_output=True)
    if done.returncode:
        raise CoreFailed(f"core classify failed ({done.returncode}): {(done.stdout + done.stderr).decode(errors='replace')[-300:]}")
    lines = [json.loads(x) for x in done.stdout.decode("utf-8").split("\n") if x.startswith("{")]
    if len(lines) != len(rows) or any(x["t"] != _line(t) for x, (t, _, _) in zip(lines, rows)):
        raise CoreFailed(f"core classify answered {len(lines)} lines for {len(rows)} titles")
    known = {s["id"] for s in SUBJECTS}
    out = []
    for x in lines:
        b = x.get("b") if x.get("b") in BOOK_BY_ID else None
        if x.get("b") and not b:
            raise CoreFailed(f"book {x['b']} is not in books.json: run catalog/tools/sync_books.py")
        out.append({"k": x["k"], **({"b": b} if b else {}), **({"n": x["n"]} if x.get("n") else {}), "s": [s for s in x["s"] if s in known]})
    return out, lines[0]["r"] if lines else RULES


def _line(text):
    """One title on one line, whatever separators it holds."""
    return " ".join((text or "").split()).strip() or "-"
