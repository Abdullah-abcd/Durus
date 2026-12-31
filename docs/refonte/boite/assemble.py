#!/usr/bin/env python3
"""Fabrique <dossier>/styles.js : moteur-debut + pieces.js (réglées, réutilisées) + les paysages du dossier + moteur-fin.
Usage : python3 boite/assemble.py paysages1   (un paysage = un bloc « const X = scene(...) » dans <dossier>/scenes.js)"""
import pathlib, sys
ici = pathlib.Path(__file__).parent
d = ici.parent / sys.argv[1]
lire = lambda p: p.read_text()
(d / 'styles.js').write_text(''.join(map(lire, [ici / 'moteur-debut.js', ici / 'pieces.js', d / 'scenes.js', d / 'fin.js'])))
