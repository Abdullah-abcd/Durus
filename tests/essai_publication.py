#!/usr/bin/env python3
"""Garde-fous de la publication, sans reseau : python3 tests/essai_publication.py
Lit les workflows, puis joue les scripts de release.yml dans un depot jetable, avec un faux `gh`."""
import json, os, pathlib, subprocess, tempfile, unittest
import yaml
ICI = pathlib.Path(__file__).resolve().parent.parent
WF = {p.name: yaml.safe_load(p.read_text()) for p in (ICI / ".github/workflows").glob("*.yml")}
REL = WF["release.yml"]; JOBS = REL["jobs"]
script = lambda job: JOBS[job]["steps"][-1]["run"]

class Regles(unittest.TestCase):
    def test_un_seul_fichier_publie(self):
        for nom, w in WF.items():
            for job, j in w["jobs"].items():
                t = json.dumps(j)
                publie = any(m in t for m in ("gh release create", "gh release edit", "gh release upload", "action-gh-release", "create-release"))
                self.assertEqual(publie, nom == "release.yml" and job in ("publier-essai", "publier-famille"), f"{nom} {job}")
    def test_jamais_sur_un_envoi(self):  # yaml lit la cle « on » comme True
        self.assertEqual(set(REL[True]), {"workflow_dispatch", "schedule"})
    def test_famille_a_la_main_seulement(self):
        c = JOBS["publier-famille"]["if"]
        self.assertEqual(c, "github.ref == 'refs/heads/main' && github.event_name == 'workflow_dispatch' && inputs.canal == 'famille'")
        self.assertIn("github.ref == 'refs/heads/main' &&", JOBS["preparer"]["if"])
    def test_essai_attend_tous_les_essais(self):
        j = JOBS["publier-essai"]
        self.assertNotIn("if", j)  # sans « if », un essai rate ou saute arrete tout
        appels = {n for n, x in JOBS.items() if "uses" in x}
        self.assertTrue(appels | {"compiler"} <= set(j["needs"]))
        for n in j["needs"]: self.assertNotIn("always()", str(JOBS[n].get("if", ""))); self.assertNotIn("continue-on-error", JOBS[n])
        self.assertIn("--prerelease --latest=false", script("publier-essai"))

class Scripts(unittest.TestCase):
    def setUp(self):
        self.t = pathlib.Path(tempfile.mkdtemp()); self.d = self.t / "w"
        subprocess.run(["git", "init", "-q", "--bare", self.t / "o.git"], check=True)
        subprocess.run(["git", "init", "-q", "-b", "main", self.d], check=True)
        self.git("remote", "add", "origin", str(self.t / "o.git"))
        self.git("config", "user.name", "t"); self.git("config", "user.email", "t@t")
        for tag, base in (("v1", 5), ("v2", 6), ("v3", 6)):
            for f, c in (("app/src/main/java/com/durus/app/data/db/Database.kt", f"const val VERSION = {base}"),
                         ("code.txt", tag), (".github/workflows/a.yml", tag)):
                p = self.d / f; p.parent.mkdir(parents=True, exist_ok=True); p.write_text(c + "\n")
            self.git("add", "-A"); self.git("commit", "-qm", tag); self.git("tag", tag)
    def git(self, *a): return subprocess.run(["git", *a], cwd=self.d, check=True, capture_output=True, text=True).stdout.strip()
    def joue(self, job, **env):
        out = self.t / "out"; out.write_text("")
        r = subprocess.run(["bash", "-e", "-c", script(job)], cwd=self.d, capture_output=True, text=True,
            env={**os.environ, "GITHUB_OUTPUT": str(out), "GITHUB_STEP_SUMMARY": os.devnull, "GITHUB_RUN_NUMBER": "5", "GH_REPO": "o/r", **env})
        return r, dict(l.split("=", 1) for l in out.read_text().splitlines())
    def test_essai_de_main(self):
        r, o = self.joue("preparer", GITHUB_EVENT_NAME="workflow_dispatch", DEPUIS="")
        self.assertEqual((r.returncode, o["code"], o["sha"]), (0, "1005", self.git("rev-parse", "HEAD")), r.stderr)
    def test_retour(self):
        r, o = self.joue("preparer", GITHUB_EVENT_NAME="workflow_dispatch", DEPUIS="v2")
        self.assertEqual(r.returncode, 0, r.stderr)
        self.assertEqual(self.git("show", o["sha"] + ":code.txt"), "v2")
        self.assertEqual(self.git("show", o["sha"] + ":.github/workflows/a.yml"), "v3")
        self.assertEqual(self.git("rev-parse", o["sha"] + "^"), self.git("rev-parse", "main"))
        self.assertIn(o["sha"], self.git("ls-remote", "origin", "refs/heads/retour/1005"))
    def test_retour_refuse(self):
        for v in ("v1", "inconnu", "--all"):  # v1 : base plus ancienne
            r, o = self.joue("preparer", GITHUB_EVENT_NAME="workflow_dispatch", DEPUIS=v)
            self.assertNotEqual(r.returncode, 0, v); self.assertNotIn("sha", o)
    def famille(self, version, bon=True, **rel):
        b = self.t / "bin"; b.mkdir(exist_ok=True); code = version.lstrip("v")
        rel = {"prerelease": True, "draft": False, "author": {"login": "github-actions[bot]"}, **rel}
        (b / "gh").write_text(f"""#!/bin/bash
case "$*" in *releases/tags/*) echo '{json.dumps(rel)}';; *releases/latest*) echo v87;;
*download*) echo apk > durus-1.0.{code}.apk; sha256sum durus-1.0.{code}.apk > durus-1.0.{code}.apk.sha256; {'true' if bon else f'echo autre > durus-1.0.{code}.apk'};;
*) echo "GH $*";; esac
"""); (b / "gh").chmod(0o755)
        r, _ = self.joue("publier-famille", VERSION=version, PATH=f"{b}:{os.environ['PATH']}")
        return r.returncode == 0 and f"GH release edit v{code} --prerelease=false --latest" in r.stdout
    def test_nouveautes_une_seule_fois(self):
        b = self.t / "bin"; b.mkdir(exist_ok=True); apk = self.d / "apk"; apk.mkdir(); (apk / "durus-1.0.1005.apk").write_text("a\n")
        sha = subprocess.run(["sha256sum", "durus-1.0.1005.apk"], cwd=apk, capture_output=True, text=True).stdout.split()[0]
        news = self.d / "source/docs/nouveautes.txt"; news.parent.mkdir(parents=True); news.write_text("[fr]\n- Le Coran\n")
        def notes(deja):
            (b / "famille.txt").write_text(deja); (b / "gh").write_text(f"#!/bin/bash\ncase \"$*\" in *releases/latest*tag_name*) echo v87;; *releases/latest*) cat {b}/famille.txt;; *) printf '%s\\n' \"$@\";; esac\n"); (b / "gh").chmod(0o755)
            r, _ = self.joue("publier-essai", CODE="1005", SHA="x", SHA256=sha, MOTEUR="", R8="", PATH=f"{b}:{os.environ['PATH']}")
            self.assertEqual(r.returncode, 0, r.stderr); return r.stdout
        self.assertIn("reussi.\n\n[fr]\n- Le Coran\n", notes("Automatic build."))
        self.assertNotIn("Le Coran", notes("Version d'essai.\r\n\r\n[fr]\r\n- Le Coran"))

    def test_famille(self):
        self.assertTrue(self.famille("1002")); self.assertTrue(self.famille("v1002"))
        self.assertFalse(self.famille("")); self.assertFalse(self.famille("80"))  # vide ; plus ancienne
        self.assertFalse(self.famille("1002", prerelease=False)); self.assertFalse(self.famille("1002", draft=True))
        self.assertFalse(self.famille("1002", author={"login": "x"})); self.assertFalse(self.famille("1002", bon=False))
    def test_r8_jamais_pour_la_famille(self):
        self.assertFalse(self.famille("1002", name="Durus 1.0.1002 (essai R8)")); self.assertTrue(self.famille("1002", name="Durus 1.0.1002 (essai)"))
        self.assertFalse(REL[True]["workflow_dispatch"]["inputs"]["r8"]["default"]); self.assertIn("(essai$R8)", script("publier-essai"))

if __name__ == "__main__": unittest.main()
