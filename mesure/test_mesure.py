import json, pathlib, tempfile, unittest

import mesure


def essai(fiche):
    with tempfile.TemporaryDirectory() as d:
        dossier = pathlib.Path(d, "mesure")
        dossier.mkdir()
        if fiche is not None:
            (dossier / "p.json").write_text(fiche if isinstance(fiche, str) else json.dumps(fiche))
        return mesure.mesurer(dossier)


def chiffre(cmd):
    return {"chiffres": [{"id": "c", "nom": "n", "cmd": cmd, "sens": "monte"}]}


class Mesure(unittest.TestCase):
    def test_reussite(self):
        r = essai(dict(chiffre("echo total 7"), controles=[{"id": "k", "faute": "f", "cmd": "true"}]))
        self.assertEqual(r["echecs"], [])
        self.assertEqual(r["projets"]["p"]["chiffres"]["c"]["valeur"], 7)
        self.assertTrue(r["projets"]["p"]["controles"]["k"])

    def test_tout_ce_qui_doit_echouer(self):
        for fiche in (None, "pas du json", {}, "[1]", chiffre("echo rien"), chiffre("true"), chiffre("echo nan"),
                      chiffre("echo 5; exit 1"), {"controles": [{"id": "k", "faute": "f", "cmd": "false"}]},
                      {"chiffres": [{"id": "c"}]}, chiffre("cat absent | wc -c"), chiffre(" "),
                      {"controles": [{"id": "k", "faute": "f", "cmd": "false | cat"}]},
                      dict(chiffre("echo 1"), controle=[]),
                      {"chiffres": [{"id": "c", "nom": "n", "cmd": "echo 1", "sens": "banane"}]}):
            with self.subTest(fiche=fiche):
                self.assertTrue(essai(fiche)["echecs"])

    def test_empreinte_change_avec_la_mesure(self):
        self.assertNotEqual(essai(chiffre("echo 1"))["empreinte"], essai(chiffre("echo 2"))["empreinte"])


if __name__ == "__main__":
    unittest.main()
