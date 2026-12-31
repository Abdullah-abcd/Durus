"""Whole days, from the (invented) YouTube to the branch, and everything that must refuse to publish."""
import base64
import contextlib
import gzip
import hashlib
import io
import json
import os
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path
from unittest import mock

import fake
from fake import CORE, cid, vid
from durus_catalog import __main__ as program
from durus_catalog import collect, publish, sources

CHANNELS = 30
RULES = {"scholar_levels_shown": None, "channel_deny": [], "min_channels": 25, "max_drop": 0.2, "welcome": None}


class Day(unittest.TestCase):
    def setUp(self):
        self.dir = Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, self.dir, True)
        self.tube = fake.YouTube()
        for n in range(CHANNELS):
            self.tube.add_channel(n, 20 + n)
        self.tube.add_channel(0, 12, title=lambda i: f"شرح كتاب التوحيد الدرس {i}")
        self.tube.playlists[cid(1)] = [{"id": "PLbook", "t": "شرح الأصول الثلاثة", "items": [vid(1, i) for i in range(1, 9)]},
                                       {"id": "PLother", "t": "كلمات", "items": [vid(1, 9)]}]
        fake.write_lists(self.dir / "data", CHANNELS)
        self.rules(RULES)
        self.tube.others["extra000001"] = {"id": "extra000001", "t": "مقطع", "d": 300, "p": int(fake.NOW), "c": cid(999)}
        self.compilations([("ok-1", "aqida", [(vid(2, 3), cid(2), 10, 60), ("extra000001", cid(999), 0, 50)])])
        self.pictures = lambda video: "VPFT"[int(video[-1]) % 4]
        for target, value in ((sources.requests, {"get": self.tube.get}), (collect.requests.Session, {"get": lambda s, *a, **k: self.tube.get(*a, **k)}),
                              (collect.images, {"classify": lambda video: self.pictures(video)}), (collect.time, {"sleep": lambda s: None})):
            for name, f in value.items():
                p = mock.patch.object(target, name, f)
                p.start()
                self.addCleanup(p.stop)
        p = mock.patch.dict(os.environ, {"YOUTUBE_API_KEY": "secret-key"})
        p.start()
        self.addCleanup(p.stop)
        self.day = 0

    # -- helpers --
    def rules(self, r):
        (self.dir / "rules.json").write_text(json.dumps(r))

    def compilations(self, items):
        (self.dir / "comp.json").write_text(json.dumps({"version": 1, "items": [
            {"id": i, "subject": s.upper(), "title_fr": "Titre", "keywords": ["mot"],
             "segments": [{"v": v, "channel_id": c, "s": a, "e": b, "label_fr": "x"} for v, c, a, b in parts]} for i, s, parts in items]}))

    def run_program(self, *args):
        date = fake.dt.datetime.fromtimestamp(self.tube.now, fake.dt.timezone.utc).date().isoformat()
        line = ["x", args[0], "--state", self.dir / "state", "--staging", self.dir / "staging", "--published", self.dir / "published", "--data", self.dir / "data",
                "--rules", self.dir / "rules.json", "--compilations", self.dir / "comp.json", "--today", date,
                "--core", CORE, "--certificate", self.dir / "cert.pem", "--keystore", self.dir / "k.p12", *args[1:]]
        out, code = io.StringIO(), 0
        with mock.patch("sys.argv", [str(x) for x in line]), contextlib.redirect_stdout(out):
            try:
                program.main()
            except SystemExit as e:
                code = e.code if isinstance(e.code, int) else 1
        self.assertNotIn("secret-key", out.getvalue())
        return code, out.getvalue()

    def one_day(self, send=True, drop=()):
        """collect + build (+ sign + publish). Returns (exit code, output)."""
        code, said = self.run_program("collect")
        for step in ["build"] + ["sign", "publish"] * send:
            if not code:
                if step == "sign":
                    self.keystore()
                code, more = self.run_program(step, *(drop if step == "build" else drop[:2]))
                said += more
        return code, said

    def next_day(self, days=1):
        self.tube.now += days * 86400

    def manifest(self, where="published"):
        return json.loads((self.dir / where / "manifest.json").read_text())

    def file(self, *keys, where="published"):
        entry = self.manifest(where)["files"]
        for k in keys:
            entry = entry[k]
        return json.loads(gzip.decompress((self.dir / where / entry["path"]).read_bytes()))

    def units(self):
        return json.loads((self.dir / "state/meta.json").read_text())["quota"]["units"]

    def refused(self, result, why):
        self.assertEqual(result[0], 1, result[1])
        self.assertIn(why, result[1])

    # -- a good day --
    def test_first_day_is_complete(self):
        code, said = self.one_day()
        self.assertEqual(code, 0, said)
        m = self.manifest()
        self.assertEqual((m["counts"]["channels"], m["counts"]["scholars"], m["counts"]["compilations"]), (CHANNELS, 3, 1))
        self.assertEqual(m["counts"]["videos"], sum(map(len, self.tube.videos.values())))
        common = self.file("common")
        self.assertEqual({s["book"] for s in common["series"]}, {"tawhid", "thalatha"})
        self.assertEqual([s["items"][0] for s in common["series"] if s["book"] == "tawhid"], [vid(0, 1)])
        self.assertIn(common["welcome"], {vid(0, 1), vid(1, 1)})
        videos = self.file("channel", cid(5))["videos"]
        self.assertEqual([v["p"] for v in videos], sorted((v["p"] for v in videos), reverse=True))
        self.assertTrue(all("c" not in v and v["d"] and v["v"] in "VPFT" for v in videos))
        self.assertEqual(self.file("channel", cid(0))["videos"][0]["tr"], ["fr"])
        self.assertEqual([v["id"] for v in self.file("compilations")["extra_videos"]], ["extra000001"])
        self.assertEqual(self.file("scholars")["scholars"][0]["country"], "SA")
        self.assertNotIn("country", self.file("scholars")["scholars"][1])       # not known: absent
        for entry in [m["files"]["common"], *m["files"]["channel"].values()]:
            data = (self.dir / "published" / entry["path"]).read_bytes()
            self.assertEqual((hashlib.sha256(data).hexdigest(), len(data)), (entry["sha256"], entry["bytes"]))

    def test_same_content_same_files(self):
        self.one_day()
        before = self.manifest()["files"]["channel"]
        self.next_day()
        self.tube.publish(4, 500)
        self.one_day()
        after = self.manifest()
        self.assertEqual({c for c in before if before[c] != after["files"]["channel"][c]}, {cid(4)})
        self.assertEqual(after["version"], 20261225)

    def test_seven_days_are_kept(self):
        for _ in range(9):
            self.assertEqual(self.one_day()[0], 0)
            self.next_day()
            self.tube.publish(4, 500 + _)
        kept = list((self.dir / "published/manifests").glob("*.json"))
        self.assertEqual(len(kept), 7)
        named = {p for k in kept for p in publish._paths(json.loads(k.read_text()))}
        self.assertEqual(named, {p.relative_to(self.dir / "published").as_posix() for p in (self.dir / "published").rglob("*.gz")})

    def test_twice_the_same_day(self):
        self.one_day()
        self.assertEqual(self.one_day()[0], 0)
        self.assertEqual(self.manifest()["version"], 20261225)

    # -- sources --
    def test_news_by_feed_and_quota(self):
        self.one_day()
        self.next_day()
        self.tube.calls.clear()
        self.tube.publish(3, 500, "درس جديد واحد")
        for i in range(501, 521):
            self.tube.publish(6, i)                # more than the 15 of the feed
        n = self.manifest()["counts"]["videos"]
        self.assertEqual(self.one_day()[0], 0)
        self.assertEqual(self.manifest()["counts"]["videos"], n + 21)
        self.assertLess(self.units(), 10)

    def test_no_feed_the_api_tells_the_news(self):
        self.one_day()
        self.next_day()
        self.tube.feed_down = True
        self.tube.publish(3, 500)
        n = self.manifest()["counts"]["videos"]
        self.assertEqual(self.one_day()[0], 0)
        self.assertEqual(self.manifest()["counts"]["videos"], n + 1)
        self.assertLess(self.units(), CHANNELS + 5)

    def test_api_refused_the_feed_is_enough(self):
        self.one_day()
        self.next_day()
        self.tube.api_status = 403
        self.tube.publish(3, 500, "درس من الخلاصة")
        self.tube.calls.clear()
        self.assertEqual(self.one_day()[0], 0)
        self.assertEqual(self.file("channel", cid(3))["videos"][0]["id"], vid(3, 500))
        self.assertLess(sum("googleapis" in u for u, _ in self.tube.calls), 6)   # it stops asking

    def test_everything_down_publishes_nothing(self):
        self.one_day()
        version = self.manifest()["version"]
        self.next_day()
        self.tube.feed_down, self.tube.api_status = True, 500
        code, said = self.one_day()
        self.assertEqual(code, 3, said)
        self.assertEqual(self.manifest()["version"], version)

    def test_first_day_cut_by_the_quota_goes_on_the_next_day(self):
        with mock.patch.object(sources.Quota.__init__, "__defaults__", (30,)):
            total = sum(map(len, self.tube.videos.values()))
            self.assertEqual(self.one_day()[0], 0)             # the feeds already give the newest 15 of the other channels
            self.assertLessEqual(self.units(), 30)
            self.assertLess(self.manifest()["counts"]["videos"], total)
            for _ in range(6):
                self.next_day()
                self.assertEqual(self.one_day()[0], 0)
            self.assertEqual(self.manifest()["counts"]["videos"], total)

    # -- what must refuse --
    def test_channels_vanish(self):
        self.one_day()
        self.next_day()
        lists = json.loads((self.dir / "data/whitelist.json").read_text())
        lists["channels"] = lists["channels"][:23]
        (self.dir / "data/whitelist.json").write_text(json.dumps(lists))
        self.rules({**RULES, "min_channels": 5})
        self.refused(self.one_day(), "channels: 30 → 23")
        self.rules(RULES)
        self.refused(self.one_day(), "too_few: 23 channels")

    def keep(self, n):
        """The owner keeps n channels, of one scholar only."""
        lists = json.loads((self.dir / "data/whitelist.json").read_text())
        lists["channels"] = [c for c in lists["channels"] if c["scholars"] == [fake.SCHOLARS[0]]][:n]
        (self.dir / "data/whitelist.json").write_text(json.dumps(lists))
        people = json.loads((self.dir / "data/scholars.json").read_text())
        (self.dir / "data/scholars.json").write_text(json.dumps(people[:1]))

    def test_a_drop_announced_by_hand(self):
        self.rules({**RULES, "min_channels": 5})
        self.compilations([])
        self.one_day()
        self.next_day()
        self.keep(8)
        result = self.one_day()
        self.refused(result, "channels: 30 → 8")
        self.assertIn("drop_to", result[1])                          # it says what to do
        self.refused(self.one_day(drop=("--drop-to", 9, "--drop-reason", "un seul savant")), "drop to 8 channels, 9 was announced")
        self.assertEqual(self.one_day(drop=("--drop-to", 8))[0], 1)       # no reason
        self.assertEqual(self.manifest()["counts"]["channels"], 30)
        # Signing asks again: the announcement must be there too.
        drop = ("--drop-to", 8, "--drop-reason", "un seul savant")
        self.assertEqual(self.one_day(send=False, drop=drop)[0], 0)
        self.refused(self.run_program("sign"), "not_announced")
        self.assertFalse((self.dir / "staging/manifest.sig").exists())
        code, said = self.one_day(drop=drop)
        self.assertEqual(code, 0, said)
        m = self.manifest()
        self.assertEqual((m["counts"]["channels"], m["drop"]["reason"], m["drop"]["version"], m["before"]["channels"]), (8, "un seul savant", m["version"], 30))
        self.assertEqual(len(m["removed"]), 22)
        self.next_day(40)                                          # the days after are ordinary ones, and still say it
        self.assertEqual(self.one_day()[0], 0)
        after = self.manifest()
        self.assertEqual((after["drop"], after["before"]["channels"], after["removed"]), (m["drop"], 8, []))

    def test_many_channels_really_closed(self):
        self.rules({**RULES, "min_channels": 5})
        self.compilations([])
        self.one_day()
        self.tube.closed.update(cid(n) for n in range(20, 30))
        for _ in range(4):
            self.next_day()
            code, said = self.one_day()
            self.assertEqual((code, self.manifest()["counts"]["channels"]), (0, 30), said)
        self.assertIn("10 channels look closed", said)
        self.next_day()
        code, said = self.one_day(drop=("--drop-to", 20, "--drop-reason", "chaînes supprimées"))
        self.assertEqual((code, self.manifest()["counts"]["channels"]), (0, 20), said)

    def test_one_channel_taken_away_is_said(self):
        self.one_day()
        self.next_day()
        self.rules({**RULES, "channel_deny": [cid(4)]})
        code, said = self.one_day()
        self.assertEqual(code, 0, said)
        self.assertEqual(self.manifest()["removed"], [{"channel": cid(4), "reason": "channel_deny"}])

    def test_a_channel_loses_its_videos(self):
        self.one_day()
        self.next_day(31)
        cut = cid(29)
        self.tube.videos[cut] = self.tube.videos[cut][:20]
        for _ in range(2):                                    # two days of doubt: the old list stays
            self.assertEqual(self.one_day()[0], 0)
            self.assertEqual(self.manifest()["files"]["channel"][cut]["n"], 49)
            self.next_day()
        code, said = self.one_day()                           # third day: believed: the channel is shorter and it is said
        self.assertEqual(code, 0, said)
        self.assertEqual(self.manifest()["files"]["channel"][cut]["n"], 20)
        self.assertEqual([x["channel"] for x in self.manifest()["removed"]], [cut])
        self.next_day(31)
        self.assertEqual(self.one_day()[0], 0)
        self.assertEqual(self.manifest()["files"]["channel"][cut]["n"], 20)
        self.assertEqual(self.manifest()["removed"], [])

    def test_a_closed_channel_leaves_after_three_days(self):
        self.one_day()
        self.tube.closed.add(cid(7))
        for left in (True, True, False, False):
            self.next_day()
            self.assertEqual(self.one_day()[0], 0)
            self.assertEqual(cid(7) in self.manifest()["files"]["channel"], left)
        self.tube.closed.clear()                              # it opens again: it comes back
        self.next_day()
        self.assertEqual(self.one_day()[0], 0)
        self.assertIn(cid(7), self.manifest()["files"]["channel"])

    def test_all_channels_look_closed(self):
        self.one_day()
        self.tube.closed.update(cid(n) for n in range(CHANNELS))
        for _ in range(4):
            self.next_day()
            self.one_day()
            self.assertEqual(self.manifest()["counts"]["channels"], CHANNELS)

    def test_wrong_compilations_are_left_out(self):
        self.compilations([("after-the-end", "aqida", [(vid(2, 3), cid(2), 10, 99999)]), ("nobody", "aqida", [("unknown0001", cid(5), 0, 9)]),
                           ("other-channel", "aqida", [("extra000001", cid(998), 0, 9)]), ("no-subject", "magic", [(vid(2, 3), cid(2), 0, 9)]),
                           ("good", "aqida", [(vid(2, 3), cid(2), 0, 9)])])
        self.assertEqual(self.one_day()[0], 0)
        self.assertEqual([c["id"] for c in self.file("compilations")["compilations"]], ["good"])

    def test_nothing_is_signed_or_published_without_a_yes(self):
        self.assertEqual(self.one_day(), (0, mock.ANY))
        live = self.manifest()
        self.next_day()
        self.assertEqual(self.one_day(send=False)[0], 0)
        path = self.dir / "staging/manifest.json"
        good = path.read_text()
        path.write_text(good.replace('"schema":1', '"schema":1,"new":2', 1))      # a field the phones do not know
        self.refused(self.run_program("sign"), "REFUSED")
        self.assertFalse((self.dir / "staging/manifest.sig").exists())
        path.write_text(good)
        self.assertEqual(self.run_program("sign")[0], 0)
        path.write_text(good + " ")                                               # changed after the signature
        self.refused(self.run_program("publish"), "signature")
        path.write_text(good)
        (self.dir / "staging/manifest.sig").unlink()
        self.refused(self.run_program("publish"), "signature")
        for core, why in (("/bin/true", "exit code 0"), ("/bin/false", "exit code 1"), (self.dir / "absent", "No such file")):
            for step in ("sign", "publish"):                      # no answer is not a yes
                code, said = self.run_program(step, "--core", core)
                self.assertEqual((code, why in said), (2, True), said)
        code, said = self.run_program("sign", "--rules", self.dir / "absent.json")       # wrong command: exit code 2
        self.assertEqual((code, "exit code 2" in said), (2, True), said)
        self.assertEqual(self.manifest(), live)

    def test_a_live_manifest_changed_by_someone(self):
        """Fewer channels written by hand in the branch would hide a drop."""
        self.assertEqual(self.one_day()[0], 0)
        self.next_day()
        path = self.dir / "published/manifest.json"
        path.write_text(path.read_text().replace('"min_app"', ' "min_app"', 1))
        with self.assertRaisesRegex(RuntimeError, "live manifest was not signed"):
            self.one_day()

    # -- signature and branches --
    def keystore(self):
        """One key for the whole test, like the one of the app."""
        if (self.dir / "k.p12").exists():
            return
        p = mock.patch.dict(os.environ, {"DURUS_KEY_PASSWORD": "only-for-the-test"})
        p.start()
        self.addCleanup(p.stop)
        run = lambda *a: subprocess.run(["openssl", *a], check=True, capture_output=True, cwd=self.dir)
        run("req", "-x509", "-newkey", "rsa:2048", "-nodes", "-keyout", "k.pem", "-out", "c.pem", "-days", "2", "-subj", "/CN=test")
        run("pkcs12", "-export", "-inkey", "k.pem", "-in", "c.pem", "-out", "k.p12", "-passout", "env:DURUS_KEY_PASSWORD")

    def test_signature(self):
        self.one_day(send=False)
        with mock.patch.dict(os.environ):
            os.environ.pop("DURUS_KEY_PASSWORD", None)
            with self.assertRaisesRegex(RuntimeError, "missing"):
                self.run_program("sign")
        with self.assertRaisesRegex(RuntimeError, "not signed"):
            self.run_program("publish")
        self.keystore()
        code, said = self.run_program("sign")
        self.assertEqual((code, "signature: valid" in said), (0, True), said)
        self.assertEqual(len(base64.b64decode((self.dir / "staging/manifest.sig").read_bytes())), 256)
        self.assertNotIn("PRIVATE", (self.dir / "cert.pem").read_text())
        self.assertFalse([p for p in (self.dir / "staging").rglob("*") if p.suffix == ".pem"])

    def test_branches(self):
        git = lambda where, *a: subprocess.run(["git", "-C", str(where), "-c", "user.name=t", "-c", "user.email=t@example.org", *a], check=True, capture_output=True, text=True).stdout
        (self.dir / "far").mkdir(), (self.dir / "near").mkdir()
        git(self.dir / "far", "init", "-q", "--bare")
        git(self.dir / "near", "init", "-q")
        git(self.dir / "near", "remote", "add", "origin", str(self.dir / "far"))
        near, a, b = self.dir / "near", self.dir / "a", self.dir / "b"
        self.assertIsNone(publish.pull(near, "catalog", a))
        (a / "ch").mkdir()
        (a / "ch/x.json.gz").write_bytes(b"1")
        first = publish.push(near, "catalog", a, None, "one")
        self.assertEqual(publish.pull(near, "catalog", b), first)
        self.assertEqual((b / "ch/x.json.gz").read_bytes(), b"1")
        (b / "ch/x.json.gz").unlink()
        (b / "y").write_bytes(b"2")
        publish.push(near, "catalog", b, first, "two")
        self.assertEqual(git(self.dir / "far", "rev-list", "--count", "catalog").strip(), "1")       # no history
        self.assertEqual(git(self.dir / "far", "ls-tree", "-r", "--name-only", "catalog").split(), ["y"])
        with self.assertRaises(RuntimeError):
            publish.push(near, "catalog", a, first, "someone else wrote since")
        git(near, "remote", "set-url", "origin", str(self.dir / "nowhere"))
        with self.assertRaises(RuntimeError):                  # a broken network is not "no catalogue yet"
            publish.pull(near, "catalog", b)


class Api(unittest.TestCase):
    def test_reasons(self):
        for reason, kind in (("quotaExceeded", sources.Refused), ("keyInvalid", sources.Refused), ("playlistItemsNotAccessible", sources.Missing)):
            answer = fake.Answer(403, {"error": {"errors": [{"reason": reason}], "message": "secret-key"}})
            with mock.patch.object(sources.requests, "get", lambda *a, **k: answer), self.assertRaises(kind) as e:
                sources.Api(sources.Quota(None, "d"), "secret-key").uploads(cid(1))
            self.assertNotIn("secret-key", str(e.exception))

    def test_a_list_cut_by_youtube_is_not_whole(self):
        page = {"items": [], "pageInfo": {"totalResults": 25000}}
        with mock.patch.object(sources.requests, "get", lambda *a, **k: fake.Answer(200, page)):
            self.assertEqual(sources.Api(sources.Quota(None, "d"), "k").uploads(cid(1)), ([], False))

    def test_durations(self):
        self.assertEqual([sources._iso_duration(x) for x in ("PT1H2M3S", "P1DT1S", "PT45S", "", "P0D")], [3723, 86401, 45, None, 0])


if __name__ == "__main__":
    unittest.main()
