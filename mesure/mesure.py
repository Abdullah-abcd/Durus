#!/usr/bin/env python3
"""Mesure d'un dépôt, sans modèle. python3 mesure/mesure.py [dossier]

Chaque dossier/<projet>.json déclare :
  {"chiffres":  [{"id", "nom", "cmd", "sens": "monte"|"descend"}],
   "controles": [{"id", "faute", "cmd", "ne_le": "AAAA-MM-JJ"}]}
Le dernier mot d'un chiffre est un nombre. Un contrôle réussit s'il finit sans erreur.
Sort 1 si un contrôle échoue, si un chiffre ne se calcule pas ou s'il n'y a rien à mesurer.
"""
import hashlib, json, math, os, pathlib, subprocess, sys

DELAI = 120


def lancer(cmd, racine):
    try:
        r = subprocess.run(["bash", "-o", "pipefail", "-c", cmd], cwd=racine, capture_output=True, text=True, timeout=DELAI)
    except subprocess.TimeoutExpired:
        return False, "trop long"
    return r.returncode == 0, (r.stdout if r.returncode == 0 else r.stdout + r.stderr).strip()


def verifier(d):
    """Refuse toute fiche qui pourrait paraître verte sans rien mesurer."""
    if set(d) - {"chiffres", "controles"}:
        raise ValueError(f"clés inconnues : {sorted(set(d) - {'chiffres', 'controles'})}")
    chiffres, controles = d.get("chiffres", []), d.get("controles", [])
    if not chiffres and not controles:
        raise ValueError("ni chiffre ni contrôle")
    if any(not str(c["cmd"]).strip() for c in chiffres + controles):
        raise ValueError("commande vide")
    if any(c["sens"] not in ("monte", "descend") for c in chiffres):
        raise ValueError("sens : monte ou descend")
    return chiffres, controles


def empreinte(dossier):
    h = hashlib.sha256()
    for p in sorted(dossier.rglob("*")):
        if p.is_file() and "__pycache__" not in p.parts:
            h.update(p.relative_to(dossier).as_posix().encode() + b"\0" + p.read_bytes() + b"\0")
    return h.hexdigest()[:12]


def mesurer(dossier):
    dossier = pathlib.Path(dossier).resolve()
    racine, projets, echecs = dossier.parent, {}, []
    for fiche in sorted(dossier.glob("*.json")):
        nom = fiche.stem
        try:
            d = json.loads(fiche.read_text(encoding="utf-8"))
            chiffres, controles = verifier(d)
            p = projets[nom] = {"chiffres": {}, "controles": {}}
            for c in chiffres:
                ok, sortie = lancer(c["cmd"], racine)
                try:
                    v = float(sortie.split()[-1])
                    if not ok or not math.isfinite(v):
                        raise ValueError
                except (ValueError, IndexError):
                    v = None
                    echecs.append(f"{nom}/{c['id']} : chiffre non calculé : {sortie[-300:]}")
                p["chiffres"][c["id"]] = {"nom": c["nom"], "valeur": v, "sens": c["sens"]}
            for c in controles:
                ok, sortie = lancer(c["cmd"], racine)
                p["controles"][c["id"]] = ok
                if not ok:
                    echecs.append(f"{nom}/{c['id']} : {c['faute']} : {sortie[-300:]}")
        except (ValueError, KeyError, TypeError, AttributeError) as e:
            echecs.append(f"{nom} : fiche illisible : {e!r}")
    if not projets and not echecs:
        echecs.append("rien à mesurer")
    return {"empreinte": empreinte(dossier), "projets": projets, "echecs": echecs}


def main():
    r = mesurer(sys.argv[1] if len(sys.argv) > 1 else pathlib.Path(__file__).parent)
    texte = json.dumps(r, ensure_ascii=False, indent=1)
    print(texte)
    resume = os.environ.get("GITHUB_STEP_SUMMARY")
    if resume:
        with open(resume, "a", encoding="utf-8") as f:
            f.write("```json\n" + texte + "\n```\n")
    sys.exit(1 if r["echecs"] else 0)


if __name__ == "__main__":
    main()
