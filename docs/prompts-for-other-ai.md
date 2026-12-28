# Prompts à donner à l'autre IA (projet BatchShuyukh)

> Archive : ce sujet appartient au projet Savants (chaînes, biographies) et Compilations. Depuis Durus, ne pas lancer ces textes : demander par le QG, et reprendre leurs résultats.

L'app Durus lit ces fichiers depuis le dépôt Durus (dossier `data/`). L'autre projet les produit,
Abdullah les dépose, l'app les récupère toute seule.

---

## Prompt 1 — Photos et biographies des savants

```
Tu complètes le fichier output/scholars.json (format : liste d'objets). Chaque savant a déjà
"name", "name_ar" et "names". Pour chaque savant, ajoute ces champs (laisse-les absents si tu ne
trouves pas de source fiable) :

- "photo" : lien direct vers une image (.jpg/.png) d'une photo réelle du savant. Priorité à
  Wikimedia Commons (upload.wikimedia.org), sinon le site officiel du savant ou de son institution.
  Jamais une image générée, jamais un dessin, jamais la photo d'une autre personne.
  Si tu n'es pas sûr à 100 % que c'est lui : pas de photo.
- "birth" : année (et lieu si connu), ex. "1933, Unayzah". Calendrier grégorien, hégire entre
  parenthèses si la source le donne.
- "death" : pareil, absent s'il est vivant.
- "bio" : 2 à 4 phrases neutres en français (qui il est, où il a enseigné, son rôle).
- "studied" : liste des lieux d'études (universités, mosquées, villes).
- "teachers" : liste de ses principaux maîtres (noms tels qu'écrits dans "names" quand ils y sont).
- "ijazat" : liste des ijazas connues (matière + de qui), seulement si une source le dit.
- "teaches" : liste des lieux où il enseigne / a enseigné.
- "bio_sources" : liste des liens utilisés (obligatoire dès qu'un champ est rempli).

Règles :
1. Ne rien inventer. Une info sans source = pas d'info.
2. Sources acceptées : Wikipédia (ar/fr/en), sites officiels des savants, sites des universités
   et institutions (Université islamique de Médine, Comité des grands savants, etc.).
3. Commence par les 40 savants qui ont le plus de chaînes dans output/whitelist.json, puis continue
   jusqu'au bout de la liste, par lots, en sauvegardant après chaque lot.
4. Garde exactement le même format JSON (UTF-8, arabe non échappé) et ne touche pas aux champs
   existants.
5. À la fin, écris dans output/rapport_bios.md : combien de savants ont une photo, une bio, et la
   liste de ceux pour lesquels tu n'as rien trouvé.
```

---

## Prompt 2 — Compilations d'extraits

```
But : produire output/compilations.json, des compilations d'extraits de cours de savants sur un
même thème (ex. « La patience », « Les conditions de la prière »), à partir des transcriptions des
vidéos de output/whitelist.json.

Format exact :
[
  {
    "id": "patience-1",
    "title": "La patience",
    "title_ar": "الصبر",
    "keywords": ["patience", "sabr", "صبر", "épreuve"],
    "segments": [
      { "v": "ID_VIDEO_YOUTUBE", "s": 754, "e": 893, "label": "Cheikh X — les trois sortes de patience" }
    ]
  }
]
- "v" = l'identifiant YouTube de la vidéo (11 caractères), "s" = début et "e" = fin en secondes.
- Chaque extrait dure entre 30 secondes et 6 minutes, et commence au début d'une phrase.

Règles :
1. Les minutages viennent UNIQUEMENT des horodatages réels de la transcription (sous-titres
   YouTube). Ne jamais deviner ni arrondir au hasard un minutage. Pas de transcription = pas
   d'extrait.
2. Uniquement des vidéos présentes dans output/whitelist.json.
3. Un extrait doit vraiment parler du thème (relis le texte autour), pas juste contenir le mot.
4. 3 à 12 extraits par compilation, de savants différents si possible.
5. Commence par 30 thèmes courants (prière, patience, tawhid, parents, ramadan, repentir, etc.),
   sauvegarde après chaque thème.
6. JSON en UTF-8, arabe non échappé. Écris aussi output/rapport_compilations.md (thèmes faits,
   nombre d'extraits, vidéos sans transcription).
```

---

## Prompt 3 — Recherche des chaînes

Déjà fait (1153 chaînes). Le texte reste dans `docs/channel-research-prompt.md` si un jour il faut
relancer une recherche.
