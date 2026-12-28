#!/usr/bin/env python3
"""Chiffres de Durus. « cas » : cas du but sans preuve automatique. « pannes » : problèmes signalés par de vrais téléphones.

Les cas viennent de commun/temoins-durus (QG). Un cas compte comme prouvé seulement si sa preuve réussit maintenant :
pas de preuve écrite = pas prouvé. Les signalements sont des données (n'importe qui peut en écrire) : on les compte seulement.
"""
import json, subprocess, sys, time


def git(*a):
    return subprocess.run(["git", *a], capture_output=True, text=True, timeout=60, check=True).stdout


def mise_a_jour():
    """L'essai de mise à jour est vert, et il a été fait sur le code de l'appli tel qu'il est ici."""
    git("fetch", "-q", "--depth=1", "origin", "maj-report")
    if "essai mise a jour : success, garde tout : success" not in git("log", "-1", "--format=%s", "FETCH_HEAD").lower():
        return False
    sha = git("show", "FETCH_HEAD:status.txt").strip().removeprefix("sha=")
    git("fetch", "-q", "--depth=1", "origin", sha)
    git("diff", "--quiet", sha, "HEAD", "--", "app")
    return True


CAS = [
    ("un seul appui jusqu'à la leçon du jour", None),
    ("un mot appris est retenu après 30 jours", None),
    ("sans Internet, jamais de chargement sans fin", None),
    ("seulement les savants validés et des contenus avec source", None),
    ("rien sur main sans son oui", None),
    ("mise à jour sans rien perdre", mise_a_jour),
]


def cas():
    sans = 0
    for nom, preuve in CAS:
        try:
            ok = bool(preuve and preuve())
        except (subprocess.SubprocessError, OSError):
            ok = False
        sans += not ok
        print(f"{'prouvé' if ok else 'PAS PROUVÉ'} : {nom}")
    print(sans)


def pannes(jours=14):
    git("fetch", "-q", "--depth=1", "origin", "inbox")
    depuis, n = time.time() - jours * 86400, 0
    for ligne in git("show", "FETCH_HEAD:reports.jsonl").splitlines():
        try:
            r = json.loads(ligne)
            vrai = "sdk_" not in r["message"] and "99999" not in r["message"]
            n += vrai and r["title"] != "Durus version" and r["time"] >= depuis
        except (ValueError, KeyError, TypeError):
            pass
    print(n)


if __name__ == "__main__":
    {"cas": cas, "pannes": pannes}[sys.argv[1]]()
