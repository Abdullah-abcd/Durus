#!/usr/bin/env python3
"""A lancer avant de compiler pour un essai : l'appli d'essai n'ecrit rien dans la vraie boite des signalements.

Change seulement la copie du code sur la machine de test. Sans cela les telephones virtuels y deposaient leurs
rapports, et les vrais problemes de la famille s'y noyaient. Echoue si l'adresse a change de place.
"""
import pathlib, sys

f = pathlib.Path("app/src/main/java/com/durus/app/core/Telemetry.kt")
vraie, muette = "https://ntfy.sh/$TOPIC", "https://127.0.0.1:9/ntfy.sh/$TOPIC"
texte = f.read_text(encoding="utf-8")
if texte.count(vraie) != 1:
    sys.exit(f"sans_rapports : adresse introuvable dans {f}, les essais ecriraient dans la vraie boite")
f.write_text(texte.replace(vraie, muette), encoding="utf-8")
