#!/usr/bin/env python3
"""Avant d'écrire sur GitHub (dépôt public) : refuse un détail privé.

  python3 scripts/verif_publication.py texte.md [...]   (description de PR, message de commit)

Aucun nom n'est écrit ici. La ligne « Requested by » est refusée en entier ; pour chercher aussi des mots précis,
les donner hors du dépôt : DURUS_PRIVE="mot1,mot2".
"""
import os, re, sys

REGLES = {
    "lien privé claude.ai": r"claude\.ai/(code/(project|session)|artifact/)",
    "ligne « Requested by » (porte un prénom)": r"Requested by",
    "adresse e-mail": r"[\w.+-]+@(?!anthropic\.com|users\.noreply\.github\.com)[\w-]+\.\w{2,}",
}


def problemes(texte, mots=""):
    r = [nom for nom, motif in REGLES.items() if re.search(motif, texte, re.I)]
    if any(m.strip() and m.strip().lower() in texte.lower() for m in mots.split(",")):
        r.append("mot de DURUS_PRIVE")
    return r


def essai():
    assert problemes("_Requested by **X** · [fil](https://claude.ai/code/project/a)_")
    assert problemes("Claude-Session: https://claude.ai/code/session_1")
    assert problemes("écrire à a.b@exemple.fr")
    assert problemes("bonjour Untel", "untel") == ["mot de DURUS_PRIVE"]
    assert not problemes("Co-Authored-By: C <noreply@anthropic.com>\n[Claude Code](https://claude.com/claude-code)", "")


if __name__ == "__main__":
    if sys.argv[1:] == ["--essai"]:
        essai()
        sys.exit(0)
    if not sys.argv[1:]:
        sys.exit("usage : verif_publication.py fichier [...]")
    mauvais = 0
    for f in sys.argv[1:]:
        for p in problemes(open(f, encoding="utf-8").read(), os.environ.get("DURUS_PRIVE", "")):
            print(f"{f} : {p}")
            mauvais = 1
    sys.exit(mauvais)
