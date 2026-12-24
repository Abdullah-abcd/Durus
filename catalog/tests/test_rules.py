"""Titles, books, copies, order of the lessons, pictures: every case found on real titles stays here."""
import csv
import json
import re
import subprocess
import tempfile
import unicodedata
import unittest
from pathlib import Path

from fake import CORE, ROOT          # first: it finds durus_catalog
from durus_catalog import adapters, classify, dups, images, norm, series


def v(i, title, d=600, **more):
    return {"id": i, "c": "UC1", "t": title, "k": "c", "d": d, "v": "?", **more}


def same(a, b, **k):
    return dups.same(dups.signature(a), dups.signature(b), **k)


def lessons(n, title="شرح كتاب التوحيد {}", start=1, book="tawhid"):
    return [v(f"{book}{i:04d}", title.format(i), b=book, n=i) for i in range(start, start + n)]


class Titles(unittest.TestCase):
    def test_lesson_or_recitation(self):
        self.assertEqual(classify.kind("شرح كتاب التوحيد الدرس 3"), "c")
        self.assertEqual(classify.kind("سورة الكهف للقارئ الشيخ ماهر المعيقلي"), "r")

    def test_unknown_stays_empty(self):
        said, _ = classify.facts([("كلمة", "قناة", False)])
        self.assertEqual(said, [{"k": "c", "s": []}])

    def test_books_and_subjects_are_consistent(self):
        ids, subjects = [b["id"] for b in classify.BOOKS], {s["id"] for s in classify.SUBJECTS}
        self.assertEqual(len(ids), len(set(ids)))
        self.assertTrue({b["s"] for b in classify.BOOKS} <= subjects)
        self.assertTrue(all(set(s["near"]) <= subjects - {s["id"]} for s in classify.SUBJECTS))

    def test_same_books_and_subjects_as_core(self):
        folder = ROOT / "core/src/main/kotlin/com/durus/core/catalog"
        if not (folder / "BookDictionary.kt").exists():
            self.skipTest("the dictionary of :core is not in this copy")
        theirs = set(re.findall(r'^\s*book\("([a-z0-9_]+)"', (folder / "BookDictionary.kt").read_text(encoding="utf-8"), re.M))
        self.assertEqual(theirs, {b["id"] for b in classify.BOOKS}, "run catalog/tools/sync_books.py")
        listed = re.search(r"val ids = listOf\((.*?)\)", (folder / "Subjects.kt").read_text(encoding="utf-8"), re.S)[1]
        self.assertEqual(set(re.findall(r'"(\w+)"', listed)), {s["id"] for s in classify.SUBJECTS})

    def test_rules_of_core(self):
        said, rules = classify.facts([("شرح كتاب التوحيد\nالدرس 3", "قناة\tعلمية", False), ("  ", "", False)], str(CORE))
        self.assertEqual((said[0]["b"], said[0]["n"], said[0]["k"]), ("tawhid", 3, "c"))
        self.assertGreaterEqual(rules, 1)

    def test_a_failing_core_is_not_ignored(self):
        with self.assertRaises(classify.CoreFailed):
            classify.facts([("شرح", "", False)], "/bin/false")
        with self.assertRaises(classify.CoreFailed):
            classify.facts([("شرح", "", False)], "/bin/true")

    def test_scholar_ids(self):
        ids = adapters.legacy_ids(p["name"] for p in json.loads((ROOT / "data/scholars.json").read_text(encoding="utf-8")))
        self.assertEqual(len(ids), len(set(ids.values())))
        self.assertTrue(all(re.fullmatch(r"D[0-9a-f]{7}", i) for i in ids.values()))

    def test_a_compilation_keeps_its_titles_and_its_scholars(self):
        source = ROOT / "catalog/sources/compilations-app.json"
        items, (made, used) = json.loads(source.read_text(encoding="utf-8"))["items"], adapters.compilations(source)
        self.assertEqual([c["id"] for c in made], ["arabe-1", "arabe-2", "arabe-3", "arabe-4", "arabe-5", "priere-1", "jeune-1"])
        for item, c in zip(items, made):
            for k in ("title_fr", "title_en", "title_ar", "keywords"):
                self.assertTrue(c[k] and c[k] == item[k], (c["id"], k))
            self.assertEqual((c["title"], c["subject"]), (item["title_fr"], item["subject"].lower()))
            for s, t in zip(item["segments"], c["segments"], strict=True):
                self.assertTrue(s["scholar"] and t["label"] == t["label_fr"])
                self.assertEqual({k: t.get(k) for k in s}, s)
        self.assertEqual(dict(used), {s["v"]: s["channel_id"] for i in items for s in i["segments"]})

    def test_the_app_and_the_server_have_the_same_compilations(self):
        inside = ROOT / "app/src/main/assets/compilations.json"
        if not inside.exists():
            self.skipTest("the app is not in this copy")
        self.assertEqual(json.loads(inside.read_text(encoding="utf-8")), json.loads((ROOT / "catalog/sources/compilations-app.json").read_text(encoding="utf-8")))


class Words(unittest.TestCase):
    def test_same_words_as_core(self):
        """300 real titles, then every letter of Unicode 3.2 inside a word (Java and Python know different newer ones)."""
        with open(ROOT / "docs/refonte/echantillon.csv", encoding="utf-8", newline="") as f:
            texts = [row["titre"] for row in csv.DictReader(f)]
        self.assertEqual(len(texts), 300)
        texts += [f"ب{chr(c)}ت" for c in range(32, 0x1FFFF) if unicodedata.ucd_3_2_0.category(chr(c)) not in ("Cc", "Zl", "Zp", "Cn", "Cs")]
        texts += ["روائـــع الـــدروس", "l'islam", "qu’Allah", "Qur'an", "'", "ـ", "", "  ا  ", "درس ٢٣ ۱۲", "é'a"]
        texts = [" ".join(t.splitlines()) for t in texts]
        with tempfile.TemporaryDirectory() as folder:
            (Path(folder) / "t").write_text("".join(t + "\n" for t in texts), encoding="utf-8")
            done = subprocess.run([CORE, "norm", Path(folder) / "t"], capture_output=True, check=True)
        self.assertEqual(done.stdout.decode("utf-8").split("\n")[:-1], [f"{norm.fold(t)}\t{norm.norm(t)}" for t in texts])

    def test_a_stretched_word_stays_whole(self):
        self.assertEqual(norm.norm("روائـــع الـــدروس"), "روايع الدروس")


class Copies(unittest.TestCase):
    def test_same_recording(self):
        self.assertTrue(same("حكم حج الصبي || فضيلة الشيخ العلامة محمد #ابن_عثيمين", "حكم حج الصبي || فضيلة الشيخ محمد ابن عثيمين"))
        self.assertTrue(same("سورة النازعات للشيخ أحمد الحذيفي", "سورة النازعات من صلاة العشاء للشيخ أحمد الحذيفي"))

    def test_two_lessons_that_look_alike(self):
        for a, b in [("شرح كتاب الزكاة من زاد المستقنع للشيخ ابن عثيمين 34", "شرح كتاب الصلاة من زاد المستقنع للشيخ ابن عثيمين 34"),
                     ("المسائل الماردينية 41-42 الشيخ عرفات المحمدي", "المسائل الماردينية 42-42 الشيخ عرفات المحمدي"),
                     ("Al Sudais - Surat An-Nasr | السديس - سورة النصر", "Al Sudais - Surat An-Nas | السديس - سورة الناس"),
                     ("(إنا أعتدنا للظالمين نارا) تلاوة من الليلة 20 للشيخ محمد اللحيدان", "( ويسألونك عن الروح) تلاوة من الليلة 20 للشيخ محمد اللحيدان"),
                     ("شرح المقدمة الآجرومية درس رقم 9 للعلامة ابن عثيمين", "شرح المقدمة الآجرومية درس رقم 18للعلامة ابن عثيمين")]:
            self.assertFalse(same(a, b), (a, b))

    def test_other_scholar_or_book(self):
        videos = [v("a", "شرح كتاب التوحيد درس 52 للعلامة صالح الفوزان", b="tawhid"), v("b", "شرح كتاب التوحيد درس 52 للعلامة محمد العثيمين", b="tawhid"),
                  v("c", "شرح كتاب التوحيد درس 52 للعلامة محمد العثيمين", b="wasitiyya")]
        self.assertEqual(dups.assign(videos, lambda x: "S1", lambda x: False, ["صالح بن فوزان الفوزان", "محمد بن صالح العثيمين"]), 0)
        self.assertEqual(dups.assign([dict(videos[0]), {**videos[0], "id": "z", "c": "UC2"}], lambda x: {"UC1": "S1", "UC2": "S2"}[x["c"]], lambda x: False), 0)

    def test_no_chain(self):
        videos = [v("a", "باب بيان الإيمان في صحيح مسلم 2"), v("b", "باب بيان الإيمان في صحيح مسلم"), v("c", "باب بيان الإيمان في صحيح مسلم 3")]
        dups.assign(videos, lambda x: "S1", lambda x: False)
        self.assertNotEqual(videos[0].get("g", "a"), videos[2].get("g", "c"))

    def test_best_copy(self):
        videos = [v("a", "حكم صيام يوم السبت منفردا", v="T"), v("b", "حكم صيام يوم السبت منفردا", v="V"), v("c", "حكم صيام يوم السبت منفردا", d=601, v="T")]
        self.assertEqual(dups.assign(videos, lambda x: "S1", lambda x: False), 1)
        self.assertEqual({x["g"] for x in videos}, {"b"})


class Series(unittest.TestCase):
    def test_numbers(self):
        videos = [x for x in lessons(10) if x["n"] != 4]
        one, = series.find("UC1", "S1", videos[::-1], [])
        self.assertEqual((len(one["items"]), one["items"][3], one["items"][0], one["id"], one["scholar"]), (10, None, "tawhid0001", "UC1:tawhid", "S1"))

    def test_too_few_or_too_many_holes(self):
        self.assertEqual(series.find("UC1", None, lessons(4), []), [])
        self.assertEqual(series.find("UC1", None, lessons(5, start=30), []), [])

    def test_two_explanations_of_one_book(self):
        mixed = lessons(6) + [{**x, "id": "z" + x["id"], "t": f"مجالس مسجد قباء في كتاب التوحيد {x['n']}"} for x in lessons(6)]
        found = series.find("UC1", None, mixed, [])
        self.assertEqual([len(s["items"]) for s in found], [6, 6])
        self.assertEqual(len({s["id"] for s in found}), 2)

    def playlist(self, titles, order=None):
        videos = [v(f"p{i:03d}", t) for i, t in enumerate(titles)]
        listed = [{"id": "PL1", "t": "شرح", "b": "arbain", "items": [videos[i]["id"] for i in order or range(len(titles))]}]
        series.tag_from_playlists(videos, listed)
        one, = series.find("UC1", None, videos, listed)
        return one["items"]

    def test_playlist_stored_backwards(self):
        items = self.playlist([f"الحديث {i} شرح الأربعين" for i in range(39, 0, -1)])
        self.assertEqual((items[0], items[-1]), ("p038", "p000"))

    def test_playlist_nearly_in_order(self):
        items = self.playlist([f"{i:02d} باب من الكتاب" for i in range(1, 11)], [0, 1, 3, 2, 4, 5, 6, 7, 8, 9])
        self.assertEqual(items, [f"p{i:03d}" for i in range(10)])

    def test_playlist_without_numbers_keeps_its_order(self):
        order = [3, 1, 4, 0, 2]
        self.assertEqual(self.playlist([f"باب {x}" for x in "ابجده"], order), [f"p{i:03d}" for i in order])

    def test_questions_and_extracts_are_not_lessons(self):
        for t in ("فتاوى الدروس - نواقض الإسلام", "فوائد شرح كتاب اقتضاء الصراط المستقيم"):
            self.assertFalse(classify.is_course(t), t)
        self.assertTrue(classify.is_course("شرح كتاب التوحيد"))
        self.assertTrue(classify.is_course("شرح كتاب مجموع الفوائد"))


class Pictures(unittest.TestCase):
    def test_decision(self):
        self.assertEqual(images.decide([.02, .02, 0], 40, [20, 20, 20]), "V")
        self.assertEqual(images.decide([.02, .02, .02], 3, [9, 9, 9]), "P")
        self.assertEqual(images.decide([0, .02, 0], 0, [20, 1, 20]), "T")
        self.assertEqual(images.decide([0, .04, 0], 60, [90, 70, 60], 1), "V")          # seen once, between credits
        self.assertEqual(images.decide([.038, 0, 0], 60, [132, 7, 133], 1), "F")        # a photo, then a drawing
        self.assertEqual(images.decide([.005, .005, 0], 39, [37, 3, 36], 1), "V")       # seen from afar
        self.assertEqual(images.decide([.005, .005, 0], 39, [37, 30, 36], 9), "F")      # a crowd
        self.assertEqual(images.decide([.005, .005, .005], 2, [9, 9, 9], 1), "F")       # a small photo under moving words
        self.assertEqual(images.decide([0, 0, 0], 0, [20, 9, 20]), "F")

    def test_model_runs_here(self):
        try:
            import numpy as np
            import cv2  # noqa: F401
        except ImportError:
            self.skipTest("opencv is not installed")
        flat = np.full((360, 480, 3), 120, np.uint8)
        self.assertEqual(images.decide(*images.measure([flat] * 3)), "T")
        noise = [np.random.default_rng(i).integers(0, 255, (360, 480, 3), np.uint8) for i in range(3)]
        self.assertEqual(images.decide(*images.measure(noise)), "F")


if __name__ == "__main__":
    unittest.main()
