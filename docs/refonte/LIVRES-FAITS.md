# Livres d'arabe dans Durus : faits et place prête (T-038, points 28 à 32)

Source : projet Arabe (`/home/user/w-arabe`, lu sans le modifier, dernier commit `c1c7d35`) et QG, le 24/12/2026.

## 1. Ce qui existe aujourd'hui
- Un seul livre : « A Book for Zayd » (كِتَابٌ لِزَيْدٍ). Plan de 16 chapitres × 15 pages, environ 400 mots. **2 chapitres écrits sur 16.**
- Chapitre 1 « أَيْنَ أَبِي؟ » : 15 pages, 66 phrases, 252 mots lus (avec « Zayd a dit »), 33 nouveautés, 12 phrases de rappel.
- Chapitre 2 « مَنْ جَاءَ فِي اللَّيْلِ؟ » : 15 pages, 74 phrases, 395 mots lus, 39 nouveautés.
- Nouveautés : **jamais plus d'une par phrase** ; ch. 1 : 33 phrases avec 1, 33 avec 0 ; ch. 2 : 39 et 35. Au plus 4 par page.
  Une « nouveauté » est un mot **ou** un point de grammaire (ch. 1 : « الـ » et « ـِي » ; ch. 2 : « ـكَ » et « ـَتْ »).
- Images : dessins faits par le code (`scenes.py`, `dessin.py`), JPEG 1400 px de large, 65 à 300 Ko. Ch. 1 : 16 + couverture
  (page 9 en deux images). Aucune tête, aucun visage (les 4 images copiées ont été regardées).
- Pages composées : 19 PNG 1240×1762 (0,2 à 2 Mo), `index.html`, `livre.pdf` A5 (3 Mo pour le ch. 1).
- Traduction : **anglais seulement** (phrase entière, et le mot vert). Aucun français (prévu plus tard, tâche T-005 d'Arabe).
- Audio : **aucun**. Aucun fichier son, aucun choix de voix.
- Polices : Scheherazade New, Amiri, EB Garamond, licence SIL OFL 1.1 (fichiers `livre/polices/LICENCE-*.txt`).
- Droits du texte et des dessins : écrits par Claude et dessinés par code ; **aucun fichier de licence** dans le projet.
- Validé par le propriétaire : il a aimé le ch. 2 (D-111) et lu le ch. 1 en entier en voulant la suite (D-112, « Change
  un détail »). Les corrections de D-112 sont faites ; la question D-113 est **encore ouverte** : version actuelle non validée.
- Pas vérifié : professeur d'arabe, vrai débutant, vrai téléphone, impression.

## 2. Format « livre » de Durus (version 1)
Un dossier par livre, utilisable hors ligne une fois téléchargé. UTF-8. Chemins relatifs.
```
zayd/book.json      format, formatVersion, livre{id, version, titre, etat, licence}, voix, mots, chapitres[{n, fichier, sha256, octets}]
zayd/ch01.json      {n, titre{ar,en}, pages:[{n, images[], paire?, phrases:[]}], rappel[ids]}
zayd/img/…webp      WebP 900 px, sous 60 Ko
zayd/son/…          absent au début
```
| Champ d'une phrase | Sens |
|---|---|
| `id` | stable, `zayd.c01.p04.s04` ; jamais réutilisé, même si la phrase est retirée |
| `n` | rang dans la page (ordre de l'histoire) |
| `qui`, `etiquette` | voix (`recit`, `zayd`, `mother`, `old`…) et « قَالَ زَيْدٌ » ; couleur et marque dans `voix` |
| `ar` | les paroles, voyellées, gardées telles quelles (pas de normalisation) |
| `tr` | `{en, fr}` ; `fr: null` = pas de traduction (ne jamais traduire en silence) |
| `nouveau` | `null` ou `{mot, sens{en,fr}, champ: ar\|etiquette, debut, fin}` (positions UTF-16, celles d'Android) |
| `image` | numéro dans `images[]` de la page (0 ou 1) |
| `son`, `sonLent` | facultatifs, `null` au début ; `sonLent` = vraie prise lente, jamais le son ralenti |

- `mots` : id, formes, sens, genre (`mot` ou `grammaire`). `paire` : la bande de grammaire d'une page (grosse lettre + exemples).
- Toucher une phrase : joue `son` ; « lire la page » : enchaîne les `son`. Sans son : **aucun bouton son à l'écran**.
- Règle de lecture : `formatVersion` inconnu = livre refusé, l'ancienne copie reste ; champ inconnu = ignoré.
- Taille estimée d'un chapitre sans son : moins de 1 Mo (17 images ≤ 60 Ko + texte). Non mesurée sur le chapitre entier.

Vrai exemple (chapitre 1, page 4, phrase 4) :
```json
{"id":"zayd.c01.p04.s04","n":4,"qui":"mother","etiquette":"قَالَتِ الْأُمُّ","ar":"«زَيْدُ… أَيْنَ الْمَاءُ؟»",
 "tr":{"en":"The mother said: “Zayd… Where is the water?”","fr":null},
 "nouveau":{"mot":"water","sens":{"en":"the water"},"champ":"ar","debut":16,"fin":24},
 "image":0,"son":null,"sonLent":null}
```
**D'où ça vient** (projet Arabe) : texte, voix et traduction `livre/ch01/histoire.json` ; couleurs `livre/cast.json` ;
quel mot est nouveau : `composer.check()` (`livre/composer.py`, même résultat dans `ch01/controle.csv`, sans la voix séparée) ;
images `livre/ch01/images/pNN.jpg` (refaites par `sh livre/fabriquer.sh livre/ch01`). Les PNG et le PDF ne servent pas à Durus.
Il manque un **script d'export** (petit, à écrire), qui doit aussi garder les `id` d'une version à l'autre.

À demander au projet Arabe : traduction française relue, fichiers son (normal et lent) avec leur licence, `id` stables,
licence et crédit du livre, et dire quelle version est validée.

À tester sur un vrai téléphone : colorer une partie d'un mot sans casser les lettres liées (surtout « لا » : `composer.py`
a un cas spécial `lam`), voyelles non coupées, police Scheherazade New embarquée.

## 3. Une carte reliée à sa phrase et à son image
Champs à ajouter à la carte (rien d'autre) :
```
book_id        "zayd"
phrase_id      "zayd.c01.p04.s04"
mot_id         "water"
ordre          (chapitre, page, n)    // trois entiers, ordre de l'histoire
image          "img/ch01/p04.webp"    // l'image de SA moitié de page
book_version   version au moment de la création
ar, tr, qui    copie du texte : la carte marche même si le livre est supprimé (l'image est alors gardée avec la carte)
```
- Une carte par nouveauté, dans sa première phrase. Guid = `book_id + mot_id` (pas de doublon après une mise à jour).
- Nouvelles cartes : par `ordre`. À même date de retour : garder `ordre` (point 3). Les ratées reviennent plus tôt.
- **À changer dans ARCHITECTURE** : `séance(now)` trie les dues par R croissant et les nouvelles « par rang du lemme » ;
  pour un livre, trier les nouvelles par `ordre`, et les dues par (jour, `ordre`).

## 4. Planche pour la maquette
Dossier `/mnt/project-files/durus-maquette/livre/` : `planche.json` (pages **1, 4 et 9** du chapitre 1, textes exacts,
13 phrases, couleurs) et `ch01-p01.webp`, `ch01-p04.webp`, `ch01-p09a.webp`, `ch01-p09b.webp` (900 px, 19 à 45 Ko).
Page 1 : mots seuls. Page 4 : deux voix, mots nouveaux. Page 9 : deux images, aucune nouveauté.
La planche n'a pas de français ni de son. La maquette doit la marquer « exemple, texte pas encore validé ».

## 5. Estimer le vocabulaire
Ce que le projet Arabe a déjà :
- `docs/essai-500/mots-a-apprendre.csv` : 386 mots parmi les plus fréquents, sens anglais (4 non confirmés).
- `docs/essai-500/lemmes.csv` (2 000), `top-500.csv` ; second tirage de contrôle `docs/essai-500b/`.
- Compté sur 500 livres **classiques** (OpenITI, 78 millions de mots) : pas une liste d'arabe moderne. Lemmes incertains
  (environ 58 % des mots rattachés sans hésiter). Rien au-delà de 2 000 : les paliers 5 000 à 20 000 ne sont **pas prêts**.
- Droits à régler avant de publier la liste dans Durus : OpenITI est en
  [CC BY-NC-SA 4.0](https://zenodo.org/records/17767721) (pas d'usage commercial) ; sens tirés de Wiktionary (CC BY-SA)
  et en partie de Buckwalter (GPL). Effet sur l'appli : non confirmé.

Méthode connue : test **oui / non avec mots pièges**. On montre un mot, on répond « je connais » ou non ; des mots inventés
mesurent la tendance à dire oui ([Meara et Buxton, 1987](https://www.lextutor.ca/rand/meara_buxton.pdf)).
- Arabe : [LexArabic (Alzahrani, 2023)](https://link.springer.com/article/10.3758/s13428-023-02286-z), 60 mots + 30 pièges,
  natifs et apprenants, liste en annexe (droit de réutilisation à demander).
- Arabe : [Arabic-Lex (Milton et Masrai, 2019)](https://cronfa.swan.ac.uk/Record/cronfa31587/Download/31587__17862__2d63b703d547413eb953ae409fc9ab79.pdf),
  100 mots + 20 pièges, essayé sur des **natifs** seulement.
- Ces deux tests ne disent pas lequel de nos livres proposer à un débutant (non vérifié pour les petits niveaux).

Simple à faire dans Durus (proposition maison, **non validée**) : 30 mots tirés des paliers de la liste + 10 mots inventés.
`connu = (oui_vrais − oui_pièges) / (1 − oui_pièges)` (parts entre 0 et 1 ; correction classique du hasard).
Ensuite : livres lus, cartes sues et « compris / pas compris » affinent. Proposer le livre, ne jamais l'imposer.

**Place prête** (prochaine mise à jour) : champ `palier` du livre (400, 5 000, 12 000, 20 000, moderne) et `mot_id` communs
entre livres et cartes. **Plus tard** : le test (il faut des mots pièges arabes vérifiés par un arabophone).
