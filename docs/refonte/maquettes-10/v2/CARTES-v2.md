# T-045 — 6 cartes finalistes (sombre, 360×640)

Rien n'est codé ni rendu : px à vérifier avec la vraie police arabe. Textes : ceux des vraies cartes, aucun inventé.

## Squelette commun (c'est lui qui tue l'air « Anki »)
- **Couleurs** : fond #0E1113, surface #171C1F, trait #262D32, blanc #EEF1F2, gris traduction #8B959C, gris faible #5F6A72, vert #5CC48D, vert en fond #16281F.
- **Trois tailles, pas plus** : mot arabe 44 vert · phrase arabe 22 blanc (interligne 38, mot visé en vert) · tout le français 14 gris (interligne 20). Étiquettes 11, majuscules espacées.
- **Places fixes** (x centré, marges 20) : barre 3 px y 16 + « 7/20 » 11 à droite · image y 44 · mot y ≈ 150-220 · sa traduction juste dessous · **36 de vide** · phrase y ≈ 285-360 · sa traduction dessous · note y 452-540 · boutons y 564-620.
- **Dos → devant** : le devant est le dos sans les 2 traductions ni la note. Leurs places restent vides, donc rien ne bouge, ni les yeux. Au retour : fondu 150 ms, aucun glissement.
- **Boutons** : dos = « À revoir » (154×56, contour, gris) + « Je sais » (154×56, vert, texte sombre), rayon 16. Devant = un seul « Voir » 320×56 contour, même place. Rien d'autre en bas.
- **Image** : modeste, jamais plus de 104 de haut. Pas d'image : sa place reste vide, le reste ne remonte pas.
- **Sans note** : sa place reste vide (pas de boîte vide, pas de décalage).
- **Phrase de 3 lignes** : 22 → 20 ; la place est prévue. Au-delà : note sur 1 ligne, s'ouvre au toucher.
- **Son** : toucher le mot = mot ; toucher la phrase = phrase. Pas d'icône.

## Les 6 cartes (dos d'abord)

### A. Deux blocs (vient du 3) — pour les mots
- **Dos** : portrait rond 64 (y 48-112). Bloc 1 surface 320×128, rayon 20 (y 124-252) : mot 44 (y 136-200), traduction (y 212-232). Bloc 2 320×168 (y 272-440) : phrase (y 292-368), trait 24×1 (y 380), traduction 2 lignes (y 392-432). Note sans boîte (y 456-540) : « NOTE » 11 vert, texte 13 gris, 3 lignes.
- **Devant** : mêmes blocs, mêmes tailles ; à la place de chaque traduction, un tiret 24×2 gris faible. Pas de note.

### B. Carré (vient du 4) — les yeux restent au centre
- **Dos** : un carré surface 320×320, rayon 24 (y 116-436). Portrait rond 64 à cheval sur son bord haut (y 84-148, anneau 3 px couleur du fond). Dedans : mot (y 160-224), traduction (y 230-250), trait 32×1 (y 270), phrase (y 288-364), traduction (y 374-414). Note sous le carré (y 452-540), sans boîte.
- **Devant** : même carré ; mot et phrase seuls, le trait reste.

### C. Rideau (vient du 6) — la réponse est derrière un voile
- **Dos** : image bandeau 320×96, rayon 16 (y 44-140). Aucune boîte : mot (y 156-220), traduction (y 226-246), phrase (y 282-358), traduction (y 368-408). Note = petit panneau surface 320×100, rayon haut 20, poignée 32×4 (y 440-540) : seul élément qui monte, il ne couvre rien.
- **Devant** : à la place de chaque traduction, un voile (pastille surface 120×20, puis 200×20). Au toucher, les voiles s'ouvrent sur place. Idée du rideau gardée, mais mot et phrase ne bougent plus.

### D. Tuiles utiles (vient du 9) — seulement ce qui sert
- **Dos** (écart 12) : tuile image 96×96, rayon 20 (y 44-140) · tuile mot 320×120 (y 152-272) : mot + traduction · tuile phrase 320×156 (y 284-440) : phrase + traduction · tuile note 320×88 (y 452-540), plus sombre (#13181A). Pas de note = pas de tuile. Deux réponses = deux tuiles, jamais de tuile éteinte.
- **Devant** : tuiles mot et phrase en contour 1 px, fond du fond ; au dos elles se remplissent (surface) : on voit ce qui a répondu.

### E. Deux blocs nus (3, avec le style du 5) — le plus calme
- **Dos** : aucune boîte, aucun trait. Portrait rond 72 (y 52-124). Mot 52 (y 140-216), traduction (y 222-242), point vert 4 px (y 264), phrase 24, interligne 40 (y 288-368), traduction (y 378-418). Trait 320×1 (y 444), note (y 456-540).
- **Devant** : mot, point, phrase. Beaucoup de noir, c'est voulu.

### F. Carte photo (4 + image) — la plus « vraie app »
- **Dos** : une seule carte surface 320×412, rayon 24 (y 44-456). Son haut = l'image 320×104, qui se fond dans la carte par un dégradé de 40. Mot (y 164-228), traduction (y 234-254), phrase (y 290-366), traduction (y 376-416). Note sous la carte (y 468-544), 13 gris, 3 lignes.
- **Devant** : même carte, sans traductions ni note.

## Les cas (mêmes places partout)

- **Question** : à la place du mot : question en français 20 blanc, 3 lignes au plus, le mot visé en vert et le terme arabe entre parenthèses en gris : « … l'**excellence** (Ihsân) ? ». Dos : à la place de la phrase, la réponse 16 blanc (interligne 26) où le **même mot revient en vert** ; l'arabe de la réponse dessous, 20, puis rien. Devant : place de la réponse vide. Marche tel quel dans A, B, D, F.
- **Citation de hadith** (exacte seulement) : à la place de la phrase : guillemet 28 vert pâle centré au-dessus, arabe 22 blanc, traduction 14 gris, puis source 11 gris faible en majuscules, centrée (ex. recueil + numéro, pris dans la carte). Pas exacte : texte normal, sans guillemet ni source. Jamais de trou à deviner dans une citation.
- **Mot neuf** : le dos tout de suite. Pastille « NOUVEAU » 11 vert sur vert en fond, en haut à gauche (x 20, y 44). Mot → sa traduction → phrase → sa traduction apparaissent sur place (fondu, 400 ms chacun), phrase lue 2 fois. Un seul bouton « Suivant » 320×56. Pas de fond bleu : un bord vert 1 px à 35 % sur le bloc ou la carte.

## Les 6 points : 4 façons (sans image, question y 44-120)

1. **Deux temps (son modèle)** : les 6 traductions d'affilée (15 blanc, pas de 32, y 132-324), vide 24, puis les 6 en arabe d'affilée (20, pas de 32, y 348-540). Petit numéro vert 11 devant chaque ligne ; toucher une ligne allume sa jumelle. Devant : numéros seuls. Point trop long : deux pages qu'on glisse (français, puis arabe).
2. **Un à un** : 6 rangées fixes (pas de 64, y 132-516). Toucher = la rangée suivante s'ouvre sur place (français 15 blanc, arabe 20 dessous) ; les suivantes restent voilées, on devine. Sous la liste : « 2/6 » à gauche, « Tout voir » 13 gris à droite (y 524).
3. **Grille 2×3** : tuiles 154×124, écart 12 (y 132-528), la n°1 en haut à droite (sens arabe). Dans chacune : numéro 11 vert, arabe 20, français 13 gris. Toucher une tuile l'ouvre ; « Tout voir » ouvre tout.
4. **Un seul à la fois** : un point au centre, en grand (arabe 26, français 15 gris), 6 petits points dessous, on glisse. « Tout voir » passe à la façon 1.

Accord conseillé : A et E → 1 (bloc 1 = traductions, bloc 2 = arabe) · C et F → 2 (les voiles) · D → 3 · B → 4.

## Mon avis
- Mots : A d'abord (son préféré, propre), puis F et E. Question : B ou F. 6 points : façon 1 dans A, façon 2 dans C.
- À vérifier en maquette : hauteur réelle du mot 44 en Noto Naskh, phrase de 3 lignes dans B (carré serré), façon 1 quand un point fait 2 lignes.
- Cœurs séparés par cas : mot, question, 6 points, mot neuf, citation.
