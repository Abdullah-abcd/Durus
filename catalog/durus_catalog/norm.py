"""TextNorm.kt of :core, line for line: the phone and the server compare the same words. tests/test_rules.py asks both and compares."""
import re
import unicodedata

_LETTERS = {"ٱ": "ا", "ة": "ه", "ى": "ي", "ی": "ي", "ک": "ك", "ـ": "", "ʿ": "", "ʾ": "", "ʻ": "", "ʼ": "", "œ": "oe", "æ": "ae"}
_ELIDING = "ldjnscmt"
_APOSTROPHES = "'’‘`"
_SPACES = re.compile(r"[ \t\n\x0b\f\r]+")
_NON_WORD = re.compile(r"[\W_]+")
_known = {}         # letter -> its form


def _letter(c):
    """The form of one decomposed character. Like Kotlin, which reads 16 bits at a time, leaves alone those beyond U+FFFF."""
    if c > "\uffff":
        return c
    category = unicodedata.category(c)
    if category in ("Mn", "Me", "Cf"):          # vowels, accents, invisible direction marks
        return ""
    if category == "Nd":
        return str(unicodedata.digit(c))
    return _LETTERS.get(c, c)


def _is_letter(c):
    return c.isalpha() and c <= "\uffff"


def _splits_word(s, i):
    """"l'islam" is two words, "Qur'an" is one."""
    if i == 0 or i == len(s) - 1 or not _is_letter(s[i - 1]) or not _is_letter(s[i + 1]):
        return True
    start = i
    while start > 0 and _is_letter(s[start - 1]):
        start -= 1
    before = s[start:i]
    return len(before) == 1 and before in _ELIDING or before.endswith("qu")


def fold(text):
    """Lower case, one form for each letter and digit, no vowels nor accents. Punctuation stays."""
    text = unicodedata.normalize("NFKD", text.replace("\ufdfa", " ").replace("\ufdfb", " ").lower())
    out = []
    for i, c in enumerate(text):
        if c in _APOSTROPHES:
            if _splits_word(text, i):
                out.append(" ")
            continue
        form = _known.get(c)
        if form is None:
            form = _known[c] = _letter(c)
        out.append(form)
    return _SPACES.sub(" ", "".join(out)).strip()


def norm(text):
    """fold() with only letters, digits and single spaces."""
    return _NON_WORD.sub(" ", fold(text)).strip()


def phrase_regex(phrases):
    """Matches whole words, allowing the Arabic one-letter prefixes (and, with, for...)."""
    alternatives = []
    for p in phrases:
        n = re.escape(norm(p)).replace(r"\ ", " ")
        alternatives.append(n)
        if n.startswith("ال"):
            alternatives.append("ل" + n[1:])       # ل + ال is written لل
    alternatives.sort(key=len, reverse=True)
    return re.compile(r"(?:^| )[وف]?[بكل]?(?:" + "|".join(alternatives) + r")(?= |$)")
