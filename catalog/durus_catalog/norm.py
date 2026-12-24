"""Same normalisation as TextNorm.kt, so the phone and the server compare the same words."""
import re
import unicodedata

_LETTERS = str.maketrans({"أ": "ا", "إ": "ا", "آ": "ا", "ٱ": "ا", "ة": "ه", "ى": "ي", "ؤ": "و", "ئ": "ي", "ـ": " "})
_DIGITS = str.maketrans("٠١٢٣٤٥٦٧٨٩۰۱۲۳۴۵۶۷۸۹", "01234567890123456789")
_NON_WORD = re.compile(r"[\W_]+")


def fold(text):
    """Lower case, no accents or vowels, one form per Arabic letter, western digits. Keeps punctuation."""
    text = "".join(c for c in unicodedata.normalize("NFD", text.lower()) if unicodedata.category(c) != "Mn")
    return text.translate(_LETTERS).translate(_DIGITS)


def norm(text):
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
