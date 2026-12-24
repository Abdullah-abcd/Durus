# Durus, l'expérience 4 (T-038) — 24/12/2026

Base : `EXPERIENCE-3.md` (E3). Ce qui n'est pas nommé ici reste comme dans E3. « (n) » = point n de `DEMANDES-4.md`. F4 = `FAITS-4.md`, PF = `PROGRAMME-FAITS.md`, LF = `LIVRES-FAITS.md`, SR = `SANS-REGARDER.md`.
Écran : **360 × 720 dp** (petit : 320 × 568). Notation `360 | 320`. Trois langues, six thèmes. Rien essayé sur un vrai téléphone. Durus n'écrit aucun texte religieux : tout vient de PF, avec sa source. Aucun visage, aucune femme, aucun instrument dans la maquette.

## 0. Le but
1. **Sortir avec de vraies bases** : la science dans l'ordre que des savants ont conseillé, et l'arabe de zéro, pas des morceaux au hasard.
2. **Un seul bouton par jour** : fatigué, on ouvre, on appuie, on suit ; 5 minutes suffisent pour avancer.
3. **Voir que ça monte** : chaque soir une étape qui se remplit, des cartes qu'on sait, des mots qu'on reconnaît dans de vraies leçons.
### La boucle d'un soir
| Temps | Ce qu'il fait | Ce qu'il voit à la fin |
|---|---|---|
| **5 min** | `Petit jour` : une courte leçon de son étape + 5 cartes. Ou `Juste écouter` (idée 1). | la case du jour se colore ; « Étape 2 : 3 sur 6 » |
| **10 à 15 min** | Le fil : courte leçon → un morceau de leçon longue (ou 3 pages du livre) → ses cartes | « Le fil d'aujourd'hui est fini. » + ce qui a monté (§3.1) |
| **Plus** | « Après cette leçon » (§6.5) : 4 idées, dont une qui fait avancer le Chemin ; `+ Demain` sur chacune | le fil de demain est déjà prêt |
### Les 42 demandes
| n | § | n | § | n | § | n | § | n | § | n | § |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | 4.1 | 8 | 4.1, 5.3 | 15 | 6.2 | 22 | 2.4, 2.5 | 29 | 5.3 | 36 | 9.1 |
| 2 | 4.2 | 9 | 10 | 16 | 6.4 | 23 | 6.5 | 30 | 5.2 | 37 | 9.3 |
| 3 | 4.3 | 10 | 6.5 | 17 | 6.6 | 24 | 3 | 31 | 5.1, 12 | 38 | 9.4 |
| 4 | 4.4 | 11 | 6.3 | 18 | 7.2 | 25 | 3.4 | 32 | 5.4 | 39 | 11.3 |
| 5 | 4.5 | 12 | 1 | 19 | 7.2 | 26 | 6.5 | 33 | 8 | 40 | 11 |
| 6 | 4.6 | 13 | 7.1 | 20 | 7.2 | 27 | E3 §3.5, 8.1 | 34 | 8 | 41 | 12.1 |
| 7 | 4.6 | 14 | 7.1 | 21 | 2 | 28 | 5 | 35 | 9.2 | 42 | 12.1, 13 |

## 1. Architecture : quatre onglets
| Onglet (icône) | Ce qu'il fait, en une phrase | Action principale |
|---|---|---|
| **Aujourd'hui** (soleil) | Le fil du jour, tiré du Chemin : je suis sans réfléchir. | `Commencer · 6 min` |
| **Chemin** (marches) | Où j'en suis, en science et en arabe, et ce que j'ai déjà monté. | `Continuer l'étape 2` |
| **Explorer** (loupe) | Chercher, par la voix ou par écrit ; Coran, savants, compilations. | le champ de recherche |
| **Cartes** (carte) | Réviser pour ne rien oublier : mots d'arabe et science. | `Réviser · 12 cartes · 4 min` |
- Barre du bas : 4 cases de 90 `|` 80, haut 64, icône 24 + nom 12 sp. Réglages : roue en haut à droite d'Aujourd'hui.
- **Où va chaque chose** : programme → Chemin, bascule `Science` ; livres d'arabe → Chemin, bascule `Arabe` ; cartes → Cartes ; Coran → première tuile d'Explorer, et l'étape 1 y mène ; paquets → `Emporter` (flèche ↓ en haut du Chemin, sur chaque étape, et dans Réglages) ; vidéos gardées → ligne « Gardées · 6 » sous le fil.
- **Une action principale par écran** : un seul bouton plein (couleur d'accent), fixe en bas, haut 64 `|` 56. Tout le reste : bouton de surface ou texte.
- **On enlève** : l'onglet `Mon fil` (son calendrier monte dans Chemin, ses gardées descendent sous le fil) · la question « matières » du premier jour (le Chemin décide) · les onglets `Leçons · Vie · Fiabilité` du savant (un badge et un bouton, §7.2) · l'onglet `Mots` devient `Cartes`.
- **Premier jour, 4 écrans, une question chacun** : Langue (`Français` · `English` · `العربية`) → « Tu veux apprendre » (`La science` · `L'arabe` · `Les deux`, choisi par défaut) → « Où en es-tu ? » (§2.3) → Temps par jour (E3 §3.2). Puis le fil.

## 2. Le Chemin
### 2.1 L'écran
| y `360` | Contenu |
|---|---|
| 0–56 | « Le Chemin » 24 sp · à droite `↓` (Emporter) |
| 56–104 | bascule à deux segments `Science` · `Arabe` (haut 40) |
| 104–176 | **Mon progrès** : « Étape 2 sur 12 » + barre en 12 traits · à droite les 7 points de la semaine. Appui = §3.3 |
| 176–216 | bandeau gris, icône livre ouvert : **« Assemblé à partir de sources. À valider par un étudiant en science. »** Appui = feuille Sources (§2.6) |
| 216–bas −88 | le chemin, défilant : une marche par étape (haut 88), reliées par un trait vertical à gauche |
| bas −72 à −16 | bouton plein : `Continuer l'étape 2 · 10 min` |
- Une marche : rond 40 avec le numéro · le but (2 lignes, 16 sp) · dessous « 3 leçons sur 6 · 4 cartes sur 9 ». À droite, un chevron.
- États : **faite** (rond plein + coche) · **en cours** (anneau qui se remplit) · **ouverte** (anneau vide) · **connue** (coche en contour, §2.3) · **pas encore** (rond gris + « D'abord : étape 5 »). « Pas encore » s'ouvre quand même : on peut lire et regarder ; seul le fil n'y puise pas.
- Trois titres de degré, fixes en défilant : `Fondements · 12 étapes` · `Intermédiaire` · `Avancé`. Intermédiaire et Avancé : listes de textes de PF §2 (Wâsitiyya, Âjourroûmiyya, Bayqoûniyya, 'Oumdat al-ahkâm, un abrégé de fiqh ; puis Waraqât, Rahbiyya, Tahâwiyya, Bouloûgh al-marâm), grisées, avec « S'ouvre après les fondements ». Rien d'autre n'y est dessiné.
### 2.2 Les 12 étapes (copiées de PF §2, rien d'ajouté)
| N° | But affiché | Avant | Source affichée |
|---|---|---|---|
| 1 | Réciter et comprendre al-Fâtiha et les sourates 99 à 114 | rien ; accompagne toutes les étapes | Ibn Bâz, Leçons importantes, leçon 1 |
| 2 | Les 5 piliers de l'islam, sens des deux attestations | rien | leçon 2 |
| 3 | Les 6 piliers de la foi ; l'excellence (ihsân) | 2 | leçons 3 et 5 |
| 4 | Les catégories du tawhîd et du polythéisme | 2, 3 | leçon 4 |
| 5 | La prière : 9 conditions, 14 piliers, 8 obligations | 1, 2 | leçons 6 à 8 |
| 6 | La prière : tachahhoud, actes recommandés, annulatifs | 5 | leçons 9 à 11 |
| 7 | Les ablutions : conditions, obligations, annulatifs | 5 | leçons 12 à 14 |
| 8 | Bon comportement, politesse, invocations | rien | leçons 15-16 ; al-Qâsim, niveau préliminaire |
| 9 | Éviter le polythéisme et les péchés ; toilette et prière du mort | 4, 5 | leçons 17 et 18 |
| 10 | La croyance avec ses preuves (Trois fondements, Quatre règles, Annulatifs de l'islam) | 2 à 4 | al-Qâsim, niveau 1 |
| 11 | Les hadiths qui portent la religion : 40 Nawawi (42 hadiths) | 2, 3 | al-Qâsim, niveau 1 |
| 12 | Porte vers la suite : tajwîd, Livre du Tawhîd | 10, 5 à 7 | al-Qâsim, niveau 2 |
- Liens exacts des sources : PF §1 et §2. Vidéos de chaque étape : PF §6, dans cet ordre. Étapes 5 et 6 : « Leçons en cours de choix » (aucune série trouvée) ; elles gardent leurs cartes.
- **Étape en cours** = le plus petit numéro non fait dont les « Avant » sont faits ou connus. **Faite** = toutes ses leçons vues (90 % du temps) et chaque carte réussie une fois.
- **Étape 1, à part** : elle ne bloque rien. Un jour sur trois, la courte du fil est une sourate de l'étape 1, jusqu'à la 17e.
### 2.3 Commencer, et sauter ce qu'on sait
- « Où en es-tu ? » : trois tuiles. `Je commence` → étape 1 et 2. `Je connais des bases` et `J'ai déjà étudié` → la liste des 12 buts avec une case : « Coche ce que tu sais déjà. » Bouton plein `C'est bon`.
- Plus tard, sur toute étape : bouton texte `Je connais déjà`. S'il y a 5 cartes validées : « 5 questions, 1 minute » ; 4 réussies → **connue**. Moins de 5 cartes : la case suffit.
- Une étape connue garde ses cartes, à long intervalle. **2 cartes ratées en 7 jours** dans une étape connue → une ligne sur le Chemin : « Revoir l'étape 3 ? » `Oui` · `Non`. Jamais de reproche.
- Sous le choix, une ligne grise : « Tu coches toi-même. Durus ne te note pas. »
### 2.4 L'écran d'une étape
En haut : numéro, but, « Texte : … », `Source ›`, pastilles « Avant : 2 · 3 ». Puis deux listes repliables : **Leçons** (image, titre, savant, durée, langue, coche) et **Cartes** (« 4 sur 9 sues »). Bouton plein : `Continuer · 10 min`. En texte : `Emporter cette étape · 78 Mo` · `Je connais déjà`.
- **Étape 1** : 17 lignes (al-Fâtiha, puis 99 à 114). Chaque ligne : n° et nom · `Écouter` (ouvre le Coran, §7.1) · `Comprendre` (la vidéo d'al-Badr de PF §6) · coche.
- **Étape 11** : 42 lignes. D'abord ceux que des imams ont appelés fondements (Ibn Rajab, PF §3) : **1, 5, 6** (Ahmad), **4** (Ishâq), **12, 13, 10** (Abou Dâwoûd), avec la ligne « Selon Ahmad, rapporté par Ibn Rajab » ; puis les autres dans l'ordre du livre. Chaque ligne : n°, texte arabe, traduction de R. Maach, **degré**, `Source ›`. Maquette : textes des n° 1 et 5 seulement (PF §5, cartes 9 et 10) ; les autres lignes portent « Exemple ».
### 2.5 Les règles
Sous l'étape 7, une marche de même forme mais carrée : **« Les règles · 10 »**, sous-titre « Une règle sert pour beaucoup de cas ». Écran : les 10 lignes de PF §3 (règle arabe mot pour mot, aide de travail en gris, `Source ›`).
- Sous **chaque** règle, fixe : « Une règle a des exceptions. Elle ne donne pas une fatwa. » (az-Zâmil, PF §3).
- Place dans le chemin : les sources ne la fixent pas. Étiquette « Place à valider ». Le fil n'y puise pas avant validation.
### 2.6 Feuille Sources (le Chemin n'est pas l'avis de l'appli)
Titre « D'où vient ce chemin ». Quatre blocs : (1) « Les bases avant l'avancé » : les 4 citations de PF §1, arabe + lien. (2) « Les listes » : Ibn Bâz, al-Qâsim, Ibn 'Outhaymîn, as-Souhaymî, liens. (3) « Ce que Durus a fait » : « Nous avons rangé ces listes en 12 étapes. Aucun savant n'a donné ces 12 étapes telles quelles. » (4) « Pas encore validé par un étudiant en science. » + `Signaler une erreur`.
### 2.7 Ce qui en découle
- **Fil du jour** : pas 1 = courte (≤ 10 min) de l'étape en cours, ou une sourate de l'étape 1 un jour sur trois, ou la vidéo gardée « pour demain » si elle fait ≤ T ÷ 3 · pas 2 = morceau de la leçon longue de l'étape (E3 §3.2) ; avec `Les deux`, un jour sur deux : « 3 pages du livre » · pas 3 = cartes.
- **Recommandations** : toujours une idée de l'étape en cours (§6.5). **Cartes** : finir une leçon du Chemin donne ses cartes validées (idée 2) ; ordre : étape, puis rang.
- **Sous le titre d'Aujourd'hui** : « Étape 2 sur 12 · Les 5 piliers de l'islam », appui = l'étape.
### 2.8 Bascule Arabe
Même forme de chemin. Marches : **1** « Un livre pour Zayd · tes 400 premiers mots » (16 chapitres, 2 écrits) · **2** « Tes mots dans de vraies leçons » (leçons triées faciles pour toi, E3 §5.4) · **3** « 400 à 5 000 mots » · **4** « 5 000 à 12 000 » avec, à côté, « Les mots modernes » · **5** « 12 000 à 20 000 ». Marches 3 à 5 : grisées, « À venir », sans date. Bandeau : « Livre en cours d'écriture. Pas encore relu par un professeur d'arabe. »

## 3. Sentir son progrès
### 3.1 Chaque jour (écran de fin du fil, E3 §3.3 + ceci)
Sous la coche, trois lignes au plus, **seulement des choses qui ont monté** : « Étape 2 : 3 → 4 sur 6 » (la barre avance sous les yeux, 600 ms) · « 4 cartes de science · 5 mots » · « Tu as entendu 12 de tes mots dans cette leçon ».
- La 3e ligne existe seulement si le texte de la leçon est dans le téléphone (E3 §5.1) : nombre de mots verts entendus dans le temps regardé. Sinon, pas de ligne. Jamais un chiffre deviné.
### 3.2 Chaque semaine
Le premier jour ouvert après 7 jours, une carte en haut d'Aujourd'hui (fermable) : **« Ta semaine »** · « 4 jours · 5 leçons · 23 cartes sues » · et **Avant / maintenant** (idée 3) : « Le 3 déc., tu comprenais 41 % des mots de cette leçon. Aujourd'hui : 58 %. » + `La réécouter`.
### 3.3 Mon progrès (appui sur le bloc du Chemin)
Le calendrier du mois d'E3 §4 (trois tons, étoile des semaines de 5 jours), les trois totaux qui ne baissent jamais (« 37 jours · 212 mots · 41 cartes de science »), puis la liste des étapes faites avec leur date.
### 3.4 À chaque étape
Écran plein : « Étape 2 faite. » · le but, tel quel · « 9 cartes sues » · la marche suivante qui s'allume. `Continuer` (plein) · `Montrer ce que j'ai appris` (idée 5). Aucun mot de félicitation inventé.
### 3.5 Pas de série qui punit (25)
Rien ne change par rapport à E3 §4 : pas de compteur, un trou est neutre, 2 jours libres, « Bon retour. ». Pas de points, pas de classement.

## 4. Cartes
### 4.1 La grille, image en haut (1, 8)
Deux blocs comme E3 §1.1 : haut accroché en haut, bas accroché en bas. Rien ne bouge au retournement.
| Zone | y `360` | y `320` | Devant | Derrière |
|---|---|---|---|---|
| A Barre | 0–48 | 0–44 | `✕` · 10 traits + « 3 sur 10 » · `↶` · réglages. Sous les traits, 12 sp gris : d'où vient la carte (« Leçon : … » · « Zayd · p. 4 » · « Étape 3 ») | pareil |
| F **Image** | 56–146 | 48–120 | 160 × 90 `|` 128 × 72, centrée, coins 12 | pareil |
| B Mot | 154–226 | 124–180 | mot arabe voyellé 44 `|` 36 sp | pareil |
| C Sens | 226–274 | 180–218 | place vide | sens 22 sp + « vient de … » |
| D Phrase | 282–370 | 222–282 | phrase arabe 26 `|` 20 sp, 2 lignes, mot nouveau marqué (§4.2) | pareil |
| E Traduction | 370–418 | 282–318 | place vide | traduction, 2 lignes |
| G Son | bas −212 à −148 | bas −188 à −132 | `Réécouter` rond 64 `|` 56 au centre · `En boucle` 48 à droite | pareil |
| H Boutons | bas −124 à −60 | bas −116 à −60 | **`Voir le sens`** | `À revoir` (40 %) · **`Je sais`** (60 %) |
| I Liens | bas −52 à −12 | pareil | `Sans regarder` (œil barré) | `La phrase est fausse` · `Voir dans la leçon` |
- **Image en bas** (réglage) : la zone F disparaît, B à E remontent de 98 `|` 76 ; l'image 144 × 81 `|` 112 × 63 va à gauche de la zone G (comme E3).
- Sans image : la zone F reste, aplat de la couleur `marque` à 16 % avec l'icône livre. Bascule `Image` éteinte : F disparaît, B à E remontent.
- Belle sans décor : carte = surface du thème, coins 20, une ombre douce ; le mot est la seule grosse chose. Cas particuliers : E3 §1.2.
### 4.2 Le mot nouveau (2)
Réglages de la carte → ligne « Mot nouveau · Vert, coloré › » → feuille avec **une carte témoin en haut** qui change tout de suite :
- Style : `Coloré` (par défaut) · `Souligné` (trait de 3 dp sous le mot, texte normal).
- Où : `Dans la phrase` (par défaut) · `Phrase et grand mot`.
- Couleur : 5 ronds de 44. Deux tons par couleur (thèmes clairs / thèmes sombres), choisis seuls selon le thème, tous vérifiés ≥ 5,2 sur fond et surface :
  Vert (par défaut) `#1F6B4A` / `#7FD6A8` · Jaune `#8A5A00` / `#F2C14E` · Bleu `#1F5FBF` / `#8FC1FF` · Rose `#B0306A` / `#FF9EC0` · Violet `#6B3FA0` / `#C9A7F5`.
- Écart dit franchement : sur fond clair, un vrai jaune ne se lit pas ; le « jaune » y devient un jaune foncé. En `Souligné`, le trait garde le jaune vif `#F2C14E` partout.
- Même feuille, une ligne : « Image : `En haut` · `En bas` ».
### 4.3 L'ordre (3)
- **Nouvelles** : triées par (jour de découverte, source, place dans la source). Place = minute dans la vidéo, ou (chapitre, page, n) dans le livre, ou rang dans l'étape. Jamais de hasard.
- **À revoir** : triées par (jour de retour, puis la même clé). Dix cartes sues le même jour reviennent donc dans l'ordre où elles étaient nouvelles.
- **Ratée** : revient dans la séance après 3 autres cartes au moins, puis plus tôt les jours suivants, selon le calcul des intervalles. C'est la seule chose qui déplace une carte.
- Séance : d'abord les cartes à revoir, par blocs de même source ; puis les nouvelles. À code : remplace le tri de `séance(now)` (LF §3).
### 4.4 La carte de science (4)
Même grille, mêmes boutons. Ce qui change :
| Zone | Devant | Derrière |
|---|---|---|
| F | pastille pleine largeur 328 × 56 : rond avec le n° de l'étape + son but (1 ligne) | pareil |
| B + C | **la question**, 22 sp, 3 lignes au plus | pareil |
| D + E | vide | **la réponse, mot pour mot**, 18 sp ; liste numérotée si la source en a une ; défile si elle dépasse |
| G | pas de son ; à la place, une ligne : **`Source : Leçons importantes, p. 10 ›`** (haut 48, toute la largeur) | pareil |
| I | `Sans regarder` | `Signaler une erreur` · `Voir dans la leçon` |
- **Un appui sur la ligne Source** = feuille : le passage exact, l'auteur, le degré pour un hadith, puis `Ouvrir la page` (ou la vidéo à la minute). En haut, l'état : « Validée par … » ou **« À valider »**. Dans la maquette, toutes portent « Exemple · à valider ».
- Carte de fiqh : « Selon Ibn Bâz » écrit au-dessus de la réponse.
- Contenu de la maquette : les cartes 1 à 7 et 9 à 11 de PF §5 en français ; les cartes 8 et 12 en arabe (interface arabe seulement). **En anglais : aucune carte de science** ; à la place, « Science cards: French and Arabic for now. » (aucun texte anglais sourcé dans PF ; on n'en invente pas).
- Une carte en arabe ne s'affiche qu'avec l'interface arabe. Prérequis : une carte n'entre que si son étape est en cours, faite ou connue.
### 4.5 Choisir quoi mémoriser (5)
Onglet Cartes : bouton plein `Réviser · 12 cartes · 4 min` ; dessus, deux lignes « Arabe · 212 mots » et « Science · 41 cartes » ; dessous, bouton de surface **`Choisir quoi mémoriser`**.
- Feuille, trois lignes : `Une leçon déjà vue` (les leçons de son fil, avec « 4 cartes prêtes ») · `Un thème` · `Un savant`. Choisir → « 8 cartes prêtes » + `Les ajouter`. Elles entrent dans l'ordre de §4.3, sans dépasser son nombre par jour.
- Pas de cartes prêtes : « Pas encore de cartes pour cette leçon. » + `Me prévenir`. Durus n'en fabrique jamais sur le moment.
- Arabe : `Les mots de cette leçon` fait pareil avec les mots touchés et les mots les plus fréquents du texte.
### 4.6 Sans regarder en séance (6), et le son (7)
- Le lien `Sans regarder` est sur le devant de **chaque** carte (zone I) : un appui, on continue à l'oreille, même file, même compteur ; `✕` ramène à la même carte (SR §1 et §3, inchangés). Les cartes de science y passent aussi : la question et la réponse sont dites par la voix de la langue.
- Son : seul le passage de la phrase est gardé (environ 116 Ko pour 7 s, F4 §2, déjà construit). Rien à voir à l'écran (E3 §2).

## 5. Livres d'arabe
### 5.1 Le lecteur (28, 31)
Ouvert depuis Chemin → Arabe → le livre → liste des chapitres (titre arabe, « 15 pages », coche) → bouton plein `Lire · chapitre 1`.
| y `360` | Contenu |
|---|---|
| 0–48 | `✕` · « Page 4 sur 15 » + 15 points · `Aa` (taille : 3 crans) |
| 48–… | **l'image**, toute la largeur, hauteur selon son format, 264 au plus |
| suite | les phrases, de droite à gauche, Scheherazade New 28 `|` 24 sp, interligne 1,9 ; avant une parole, sa petite étiquette (« قَالَ زَيْدٌ ») 16 sp dans la couleur de la voix (`planche.json`) ; mot nouveau en vert |
| bas −72 à −16 | bouton plein `Page suivante` ; à la dernière page : `Finir le chapitre` |
- Papier : `#F6F0E2`, encre `#23201B`. Thèmes sombres : papier `#1E1B16`, encre `#EDE6D6`, voix `#F0A36B` · `#8FB8F0` · `#D2A98A`, mot nouveau `#7FD6A8` (contrastes vérifiés, 8 et plus).
- Page à deux images (page 9) : image, ses phrases, image, ses phrases. Glisser = tourner (vers la droite pour avancer, comme un livre arabe).
- **Toucher une phrase** : elle se teinte, et une bande basse montre la traduction (« pas encore traduit en français » si `fr` est vide, jamais traduit en silence). Toucher le mot vert : son sens.
- Maquette : pages 1, 4 et 9 de la planche, bandeau « Exemple · texte pas encore validé ». **Images recadrées pour ne montrer aucune femme** : `p01` entière ; `p04` colonnes 500 à 900 ; `p09a` colonnes 0 à 480 ; `p09b` colonnes 0 à 640. À dire au projet Arabe (§13).
### 5.2 Le son (30)
- Phrase touchée = elle est dite. En haut à droite de la zone basse, un bouton rond `▶ Lire la page` : il enchaîne les phrases, la phrase dite se teinte ; un appui l'arrête. C'est un bouton, pas un mode.
- `Aa` contient aussi « Voix : `Naturelle` · `Lente` ». `Lente` = une vraie prise lente (`sonLent`), jamais un son ralenti ; absente : le choix n'existe pas.
- **Aujourd'hui le livre n'a aucun son** : dans la vraie appli, ni bouton ni teinte. La maquette le montre derrière l'essai `Livre : avec son`.
### 5.3 Les cartes de l'histoire (29, 8)
- Une page lue donne ses nouveautés (4 au plus). Fin de chapitre : « Chapitre 1 lu · 33 nouveautés » → bouton plein `Faire les cartes · 5 min`.
- Carte du livre : zone F **agrandie** à 328 × 150 `|` 288 × 120 (l'image de sa moitié de page, recadrée au centre) ; B = **la phrase**, 28 sp, mot nouveau marqué ; C = sens du mot ; E = traduction de la phrase ; D vide. Barre : « Zayd · p. 4 ».
- Ordre : celui de l'histoire (§4.3). Deux cartes de la même image : l'image ne clignote pas, seule la phrase change. On a l'impression de relire.
- Nouveauté de grammaire (« الـ ») : même carte, étiquette « Grammaire » au lieu du sens.
### 5.4 Niveaux, et ceux qui savent déjà (32)
- Premier jour, si l'arabe est choisi : « Ton arabe ? » `Je commence à zéro` → Zayd · `Je lis un peu` → Zayd, avec `Je connais déjà` sur chaque chapitre · `Je comprends déjà des leçons` → marche 2 (leçons faciles pour moi), et le livre le plus haut dès qu'il existe.
- **Estimer** (maquette seulement) : « 10 phrases, 1 minute » : une phrase est dite, deux gros boutons `Compris` · `Pas compris`. Résultat : « Environ 1 500 mots. On te propose : … » + `Choisir un autre livre`. Proposé, jamais imposé. Pour de vrai : il faut des phrases enregistrées et des mots pièges vérifiés (LF §5).

## 6. Regarder
### 6.1 L'écran
Vidéo 360 × 203 en haut · zone fixe des sous-titres (E3 §6) · une rangée de 4 icônes de 48 avec leur nom dessous : `Audio seul` · `Sous-titres` · `+ Demain` · `Emporter` · puis « Après cette leçon ». Pas de bouton plein : l'action, c'est la leçon.
### 6.2 Audio seul (15)
- Un appui sur `Audio seul` : l'image devient la miniature, assombrie à 60 %, avec une petite pastille « Audio seul · moins de données ». Le son ne se coupe pas. Un nouvel appui : l'image revient.
- Réglages → « Avec les données mobiles : `Audio seul` · `Comme d'habitude` ». Même bouton dans le Coran.
- Honnête : environ 5 à 8 fois moins de données que la vidéo en 360p (F4 §1) ; sur quelques vieilles vidéos cela n'économise rien : la pastille n'écrit alors pas « moins de données ».
### 6.3 Petit lecteur réduit (11)
Fond **`#161B19` dans tous les thèmes**, texte `#ECEFED` (15,1), second texte `#A7AEAA` (7,7), haut 64. En audio seul : la miniature 56 × 56 assombrie avec un casque en contour gris clair, **plus aucune grande tuile blanche**. Thèmes sombres : un bord de 1 dp `#2A302D`.
### 6.4 Le court, puis la leçon entière (16)
- **Quand le lien est sûr** (le court est un passage coupé par Durus dans la leçon, ou la table court → long relue) : à la fin du passage, la lecture **ne s'arrête pas**, aucun appui. Une ligne paraît 4 s sous la vidéo : « Tu es dans la leçon entière · 42 min » · `M'arrêter ici`.
- **Quand il n'est pas sûr** : pas d'enchaînement. La première idée de « Après cette leçon » dit « Le même sujet, par le même savant », jamais « la suite ».
- La lecture s'arrête d'elle-même à la fin de la leçon, ou au morceau prévu par le fil (20 min) : « On s'arrête là ? » `Continuer` · `Garder la suite pour demain`.
- **Où je m'écarte** : il demande « sans qu'ils se rendent compte ». Je garde « sans clic », mais la ligne de 4 s dit ce qui se passe. Faire regarder 40 minutes à quelqu'un qui en voulait 1 sans le lui dire, c'est le tromper ; et s'il le sait, il revient demain sans méfiance.
### 6.5 « Après cette leçon » (23, 26, 10)
Quatre lignes, pas plus, puis le bouton texte **`D'autres idées`** (ce mot remplace l'ancien bouton ; le mot « tirage » n'est plus nulle part). Chaque ligne : image, titre, la **question à laquelle elle répond** (E3 §7.3), savant, durée, une étiquette, et `+ Demain` à droite.
| Place | Règle (premier candidat trouvé) | Étiquette |
|---|---|---|
| 1 | partie suivante de la même série ; sinon leçon suivante de l'étape en cours | « La suite » |
| 2 | même matière, au moins un mot rare du titre en commun (table de mots liés), autre savant, ≤ 10 min | « Même sujet » |
| 3 | une leçon non vue de l'étape en cours (si la place 1 n'en vient pas ; sinon de l'étape 1) | « Fait avancer ton chemin » |
| 4 | badge vert (E3 §5) dans une matière déjà regardée ; sinon même savant | « Facile pour toi » · « Même savant » |
- Dans chaque place, tri : sous-titres dans la langue de l'appli d'abord · jamais vue · la plus proche de 10 min · savant pas écouté aujourd'hui. `D'autres idées` : le candidat suivant de chaque place.
- **Toujours une ligne du Chemin, jamais zéro.** Hors ligne : seulement ce qui est dans le téléphone.
- Données utilisées, toutes déjà là : catalogue (titre, chaîne, savant, durée, langue, matière, série), table étape → vidéos, historique du téléphone, mots connus. Aucune donnée d'autres personnes, aucun serveur.
- `+ Demain` : un appui, l'icône devient une coche, la leçon va dans « Gardées ». Appui long : la feuille « Quand ? ». Le fil de demain la prend (§2.7).
- **Séries** : une série enchaîne seule (c'est un cours). **Entre deux leçons différentes, rien ne part seul.**
- **Où je m'écarte** : il veut qu'on « ne s'arrête pas ». Ma réponse : on n'a jamais à chercher (4 bonnes idées, une du Chemin), et garder est plus facile que quitter ; mais pas de lecture sans fin. Ce qui fait revenir, c'est finir content, pas s'endormir devant.
### 6.6 Compilations (17)
- Format reçu : `{id, titre, passages: [{videoId, debut, fin, titre, sousTitres?}]}`. Lecteur : barre de progression **en segments** (un par passage), sous la vidéo « 2 sur 5 · titre · savant ». À `fin`, le passage suivant part à son `debut`, préparé 5 s avant. `sousTitres` fournis : ils remplacent ceux de YouTube.
- Explorer : une rangée « Compilations ». Maquette : « Exemple » avec trois vidéos de PF §6 (sourates 112, 113, 114). Pour de vrai : essayer avec les compilations déjà faites (liste à recevoir).

## 7. Coran et savants
### 7.1 Coran (13, 14)
- Explorer → tuile `Coran`. Écran 1 : **« Choisis un récitateur »**. Tout en haut, si déjà écouté : la ligne `Reprendre · sourate 103` (bouton plein). Grille **3 par ligne**, cases 104 × 132 `|` 92 × 124 : rond 72 (aplat `marque` 16 % + première lettre arabe du nom, aucun portrait), nom sur 2 lignes, lecture en gris (« Hafs »).
- Écran 2 : nom du récitateur, champ « Numéro ou nom », les 114 sourates (n°, nom arabe, nom dans la langue). **Un appui = la sourate part tout de suite.**
- Lecteur : mêmes boutons (`Audio seul`, `Emporter`). Dessous : « Autres vidéos de cette sourate, même récitateur » (0 à 3), puis « Sourate suivante », qui enchaîne seule.
- Maquette : As-Soudays, Al-Mou'ayqilî, Al-Housarî (F4 §8) ; les autres cases viennent de la liste de l'appli actuelle.
### 7.2 Savant (18, 19, 20)
Tête de page : nom 24 sp · dessous **le titre officiel** 16 sp · puis une rangée : **le badge** (bouton de surface, haut 48) et `Biographie` (bouton texte). Puis ses leçons.
- Badge, trois cas : **titre officiel dans sa fiche** → bouclier plein + « Titre officiel », le titre écrit juste au-dessus · **vérifié, sans titre** → bouclier à coche + « Vérifié par le projet Savants » · **éloges d'autres savants confirmés** → 2e ligne de la même pastille : « Recommandé par 12 savants ».
- **Appui sur le badge** = « Preuves » : l'écran Fiabilité d'E3 §10.1, tel quel (éloges, critiques et réponses, sources, tout). `Biographie` = l'écran Vie d'E3 §10.2.
- Dans les grilles et les listes : sous le nom, une ligne avec le petit bouclier et le titre, sinon « Vérifié ».
- Le titre vient de la fiche du projet Savants, jamais de Durus. Maquette : étiquette « Exemple » si le champ manque.

## 8. Emporter (33, 34)
### 8.1 L'écran
En haut : « 41 Go libres dans ce téléphone ». Puis une carte mise en avant et six lignes, chacune avec sa taille :
1. **La suite de mon chemin** (en avant, bouton plein `Emporter`) : les 20 prochaines leçons et leurs cartes.
2. `Les fondements` : les 12 étapes. 3. `Une matière ›`. 4. `Un sujet ›` : mariage, etc. (sujets du catalogue). 5. `Un événement ›` : Ramadan, etc. (événements d'E3 §3.5).
6. `Un an tranquille` : 15 min par jour pendant un an, tiré du Chemin dans l'ordre. 7. `Coran et livres ›` : par récitateur (sourate, partie, entier) ; livres d'arabe (moins de 1 Mo par chapitre).
### 8.2 La feuille d'un paquet
« 547 leçons · 91 h » · deux tuiles : `Son léger · 2,0 Go` · `Son normal · 5,3 Go` · une phrase : **« Environ 7 nuits, en Wi-Fi et en charge. Les prochaines leçons d'abord : utile dès ce soir. »** · bouton plein `Emporter`. Ensuite la ligne du paquet montre « 164 leçons prêtes sur 547 » et `Pause`.
- **Calculs, à afficher tels quels** : Go = heures × 22 Mo (léger) ou × 58 Mo (normal) ; nuits = leçons ÷ 80, arrondi au-dessus (F4 §3). Pas de vidéo dans les paquets (30 à 45 Go pour 100 h).
- Si la place manque : la tuile est grisée, « Il manque 1,2 Go ».
- Coran : « As-Soudays · entier · 1,2 Go » (mesuré, F4 §8).
- **Franchement** : « d'un coup » n'existe pas. Un appui, puis plusieurs nuits ; Android peut couper la nuit, ça reprend seul ; on ne promet pas « fini demain matin ». Les règles de YouTube interdisent le téléchargement : décision du propriétaire (§13).
### 8.3 Sans Internet
Tout ce qui est emporté marche : fil, Chemin, cartes, livre, Coran, recherche dans le téléphone. Explorer ajoute la pastille `Dans le téléphone`. Le reste est grisé avec le nuage barré (E3 §3.6).

## 9. Chercher
### 9.1 Par une phrase (36)
Comme E3 §7 : « Compris : `jeûne ✕` `invités ✕` », résultats rangés et surlignés. Sous le champ, cinq pastilles de filtre, pas plus : `Séries complètes` · `Moins de 10 min` · `Sous-titres français` · `Facile pour moi` · `Dans le téléphone`.
### 9.2 Par la voix (35)
Micro à droite du champ. Un appui ouvre la fenêtre vocale d'Android ; au-dessus, trois pastilles `Français` · `English` · `العربية`. Le texte entendu s'écrit dans le champ, **corrigeable**, puis la recherche part. Sans service vocal sur le téléphone : le micro n'est pas affiché.
Franchement : c'est la voix d'Android, pas celle de Claude ; sa justesse en arabe n'est pas confirmée (F4 §5).
### 9.3 « Demander à mon IA » (37)
Bouton de surface sous les résultats, et à la place de « Rien trouvé ». Trois étapes, une par écran, numérotées en gros :
- **1** « Durus prépare ta question. » La question est montrée ; la première fois, on choisit `ChatGPT` · `Claude` · `Gemini` · `Autre` (retenu). Bouton plein `Copier et ouvrir ChatGPT`. Juste avant de partir, un dessin en 3 gestes : « Colle · Envoie · Copie la réponse ».
- **2** se passe dans l'IA. **3** Au retour dans Durus : « Colle la réponse ici. » Bouton plein `Coller`.
- Durus lit la réponse, garde seulement les mots à chercher, et montre les résultats **dans Explorer, comme une recherche normale**. Réponse illisible : « Je n'ai pas trouvé de mots dans cette réponse. » + `Réessayer`.
- Texte copié (anglais, avec sa question dedans) : `Give 5 to 8 search keywords for this question, in French, English and Arabic. Answer with one line only, starting with DURUS: and keywords separated by commas. Do not answer the question itself. Question: …`
- **L'IA ne répond jamais à la question de religion** ; son texte n'est jamais affiché. Elle donne des mots, Durus trouve des leçons de savants.
- Franchement : la réponse ne peut pas revenir seule, Android ne le permet pas (F4 §4). C'est 5 gestes en tout. « Continuer avec ChatGPT » (retour direct, abonnés payants) : à essayer à part, pas dans la maquette.
### 9.4 Historique (38)
Champ vide : « Récentes », avec trois pastilles `Toutes` · `Recherche IA` · `Gardées`. Un appui sur une ligne remet Explorer comme il était. Les recherches IA sont gardées seules ; `Gardées` = « Mes questions » d'E3 §11.

## 10. Thèmes (9)
Réglages → Apparence → ligne « Thème » avec un carré de la couleur en cours. Un appui : une rangée de **6 carrés de 48** (coins 12, nom dessous) se déplie et défile vers la droite. Un appui sur un carré = tout change tout de suite, sans bouton `Valider`. Dessous, une seule bascule : « Sombre la nuit » (suit le téléphone ; sans effet si le thème est déjà sombre).
| Thème | fond | surface | texte | texte second | accent | sur l'accent | marque | plus faible contraste de texte |
|---|---|---|---|---|---|---|---|---|
| **Vert** (par défaut) | `#F2F7F4` | `#FFFFFF` | `#17231E` | `#4F5F58` | `#17694C` | `#FFFFFF` | `#B26A00` | 6,1 |
| Blanc cassé | `#F6F0E2` | `#FFFBF2` | `#23201B` | `#5E564A` | `#8A4B14` | `#FFFFFF` | `#1F6B4A` | 6,0 |
| Clair | `#FFFFFF` | `#F2F4F6` | `#15181C` | `#515963` | `#0E6A6E` | `#FFFFFF` | `#B26A00` | 5,8 |
| Rose | `#FDF3F5` | `#FFFFFF` | `#2A1A1F` | `#6A4E56` | `#A8325A` | `#FFFFFF` | `#8A5A00` | 5,9 |
| Bleu nuit | `#0F1B2D` | `#182840` | `#E9EEF6` | `#A9B6C8` | `#F2C14E` | `#1A1405` | `#7FD6A8` | 7,2 |
| Sombre | `#101211` | `#1B1E1D` | `#ECEFED` | `#A7AEAA` | `#6FCF9E` | `#06140D` | `#F2C14E` | 7,4 |
- Vérifié par calcul (formule WCAG) : texte et texte second sur fond et sur surface, accent sur fond et sur surface, « sur l'accent » sur accent : tous ≥ 5,8. `marque` (traits de progrès, jamais du texte) : ≥ 3,8.
- Rôles : `accent` = bouton plein, lien, anneau en cours · `marque` = ce qui est fait (coches, fil rempli, cases du calendrier) · le carré du thème montre `fond` avec un coin `accent`.
- Six, pas plus. Le thème rose s'appelle « Rose », sans dire pour qui. Le thème Vert remplace les couleurs d'E3 ; s'il diffère de la maquette 3, ce tableau gagne.
- **Tous les réglages, en 5 lignes** : `Langue` · `Apparence` · `Temps et mots par jour` · `Son et données` (audio seul, Wi-Fi) · `Emporter`. Plus bas, en gris : rappel, liens YouTube, à propos.

## 11. Mes idées, mes refus, et la note pour plus tard
### 11.1 Six idées
| # | Idée | Gain | Pourquoi elle ne charge pas l'écran |
|---|---|---|---|
| 1 | **`Juste écouter`** : `Petit jour` ouvre une feuille à deux tuiles, `Regarder` · `Juste écouter` (la courte en audio seul, puis 5 cartes Sans regarder) | le soir d'épuisement, ou dans le bus, la journée compte quand même | deux tuiles dans une feuille qui existait |
| 2 | **Trois questions après la leçon** : à la fin d'une leçon du Chemin, ses cartes validées passent une fois (« 3 questions · 30 s »), puis vont dans les cartes | se tester juste après aide à retenir ; les cartes de science naissent seules, dans l'ordre | c'est l'écran de fin de la leçon, pas un écran de plus ; `Passer` est toujours là |
| 3 | **Avant / maintenant** (§3.2) : la même leçon, mesurée au début puis aujourd'hui | la preuve la plus forte du progrès : la même voix, mieux comprise | une ligne, une fois par semaine |
| 4 | **`Séries complètes`** : filtre d'Explorer, et l'étiquette « Série · 4 sur 10 » sur les lignes | suivre un cours du début à la fin, pas des morceaux | une pastille parmi cinq |
| 5 | **`Montrer ce que j'ai appris`** : à la fin d'une étape, une image à partager : le but de l'étape, ses sources, le nombre de cartes sues | fierté sans compétition ; fait connaître l'appli sans serveur | un bouton texte sur un écran vu 12 fois en tout |
| 6 | **Une règle le vendredi** : après validation, le fil du vendredi commence par une des 10 règles (§2.5) et sa leçon | les règles reviennent toute l'année, comme il le demande | elle prend la place du pas 1, elle ne s'ajoute pas |
### 11.2 Ce que je refuse, et pourquoi
- **La lecture sans fin et le « sans qu'il remarque »** (§6.4, §6.5) : on retient par l'envie et par l'ordre, pas par la ruse. **Une série à ne pas casser, des points, un classement** : ils font faire le minimum et font fuir après un trou (E3 §4). **Plus d'un rappel par jour**, et tout message qui fait honte.
- **Une IA qui répond sur la religion ou qui écrit une carte** : elle choisit un passage ou donne des mots ; le texte vient toujours de la source. **Une carte de science montrée comme sûre avant validation** : elle porte « À valider ».
- **Des titres ou des images « qui accrochent » refaits par Durus** : on garde ceux des chaînes et la question vraie de la leçon. **Fermer à clé les étapes** : « D'abord : étape 5 » conseille ; un adulte reste libre d'ouvrir.
### 11.3 Mode « ne sait pas lire » (39) : note pour plus tard, pas dans cette maquette
Une case au premier lancement : « Cette personne ne lit pas ». Effets : chaque écran dit son titre à voix haute ; les boutons gardent leur icône et grossissent ; le fil se lance par un seul gros bouton ; les cartes passent par Sans regarder ; la recherche se fait à la voix ; les événements sont dits la veille. Ce qui le rend dur : il faut une voix de synthèse sûre dans les trois langues, et relire chaque icône avec une vraie personne. Tâche à créer, après la prochaine version.

## 12. Vrai ou maquette, et construction
### 12.1 Chaque nouveauté
- **Pour de vrai à la prochaine version** : 4 onglets, une action par écran, 5 lignes de réglages · 6 thèmes · petit lecteur sombre · image en haut, mot nouveau coloré ou souligné · ordre des cartes · « D'autres idées », `+ Demain`, Gardées · audio seul avec miniature (déjà dans le code) · son des cartes par passage et Sans regarder en séance (déjà construits, à essayer sur le téléphone) · Coran : récitateurs puis sourates, par YouTube · le Chemin (écran, 12 étapes, sources, « je connais déjà ») **avec son bandeau « à valider »** · recherche à la voix (après un essai sur le téléphone ; arabe non confirmé) · Demander à mon IA par copier-coller, historique · `Juste écouter`, `Séries complètes`, image à partager.
- **Après un travail** : Chemin sans bandeau → validation par un étudiant en science · fil et recommandations tirés du Chemin → table étape → vidéos relue, séries des étapes 5 et 6 à trouver · cartes de science, trois questions après la leçon → textes autorisés (écrire à islamhouse), contrôle lettre pour lettre, validation humaine · règles, règle du vendredi → validation de leur place et de leur usage · 40 Nawawi et petites sourates → charger HadeethEnc, QuranEnc, Tanzil avec leurs conditions ; 12 numéros à contrôler, 2 à trouver · mots entendus, Avant / maintenant → seulement les leçons dont le texte est dans le téléphone · lecteur de livre et cartes de l'histoire → script d'export du projet Arabe, version validée, licence, français · court → leçon entière → table relue ou courts coupés par Durus · compilations → recevoir le format et celles déjà faites · Emporter → compter les demandes à YouTube, exiger le Wi-Fi, **et sa décision** sur la règle de YouTube · Coran en audio hors ligne → écrire à mp3quran, relier les récitateurs à la main · savant → le champ « titre officiel » et les preuves viennent du projet Savants · recherche par le sens → table de mots liés (modèle de 135 Mo au choix, plus tard).
- **Maquette seulement** : son du livre, « Lire la page », voix lente (aucun son n'existe encore) · livres 2 à 5 (pas écrits) · estimation du vocabulaire (pas de phrases enregistrées ni de mots pièges vérifiés) · contenu des paquets et leurs tailles (heures réelles pas encore comptées) · titres officiels et preuves marqués « Exemple ».
- **Impossible** (42) : la réponse de l'IA qui revient seule entre deux applis (« Continuer avec ChatGPT », abonnés payants : essai à part) · tout emporter « d'un coup » · deviner à coup sûr la version longue d'un court · une voix « qualité de Claude » hors ligne et gratuite. **Plus tard** : mode « ne sait pas lire » (§11.3).
### 12.2 Trois lots indépendants
Contrat commun, déjà fixé ici pour que personne n'attende : noms des couleurs `fond, surface, texte, texte2, accent, surAccent, marque` (§10) ; les 4 onglets et leurs noms (§13) ; le panneau « options d'essai » d'E3, où chacun ajoute ses lignes.
| Lot | Développeur A : suivre | Développeur B : mémoriser | Développeur C : regarder et chercher |
|---|---|---|---|
| 1 | Thèmes, réglages, barre à 4 onglets (§1, §10) | Grille des cartes, mot nouveau, image haut/bas (§4.1, 4.2) | Lecteur : audio seul, petit lecteur, `+ Demain` (§6.1 à 6.3) |
| 2 | Chemin Science : 12 étapes, étape, sources, règles (§2.1 à 2.6) | Carte de science, ordre, choisir quoi mémoriser (§4.3 à 4.6) | « Après cette leçon », court → long, compilations (§6.4 à 6.6) |
| 3 | Aujourd'hui tiré du Chemin, premier jour, progrès (§2.7, §3, idées 1, 3, 5) | Chemin Arabe, lecteur de livre, cartes de l'histoire, estimation (§2.8, §5) | Coran, savant, chercher, voix, mon IA, Emporter (§7, §8, §9) |
Ordre : lots 1 en même temps, puis 2, puis 3. Seul lien entre lots : B3 pose sa bascule `Arabe` dans l'écran de A2 (une case vide y est prévue).
### 12.3 Essais à passer
- **Tous les écrans** : 360 × 720 et 320 × 568 ; fr, en, ar (miroir) ; les 6 thèmes ; police à 200 % ; hors ligne. Captures de chacun.
- **Automatiques** : (1) contraste de chaque paire de §10 et §4.2 ≥ 4,5 ; (2) un seul bouton plein par écran ; (3) aucune zone des cartes ne bouge au retournement, image en haut comme en bas ; (4) ordre : 10 sues + 2 ratées reviennent comme en §4.3, 100 séances au hasard, jamais de mélange ; (5) « Après cette leçon » contient toujours une ligne du Chemin, et rien de déjà vu ; (6) le mot « tirage » n'est dans aucune des trois langues ; (7) aucune carte de science sans source ni sans état ; aucune en anglais ; (8) tailles des paquets = heures × 22 ou × 58 ; (9) Go, nuits et « 41 Go libres » cohérents ; (10) étape en cours = règle de §2.2, sur 50 états ; (11) aucune lecture ne part seule entre deux leçons hors série ; (12) le texte de l'IA n'est jamais affiché ; réponse sans `DURUS:` → message d'erreur.
- **Options d'essai à ajouter** : `Chemin : débutant` · `étape 3 en cours` · `fondements faits` — `Étape connue, 2 cartes ratées` — `Carte : science` · `science, réponse longue` · `du livre` · `image en bas` — `Mot nouveau : souligné jaune` — `Livre : avec son` — `Arabe : je comprends déjà` — `Court → leçon entière` · `lien pas sûr` — `Compilation` — `Audio seul` — `Coran : jamais écouté` · `à reprendre` — `Savant : titre officiel` · `vérifié` · `sans données` — `Paquet : en cours, nuit 2` · `place manquante` — `Mon IA : étape 3` · `réponse illisible` — `Pas de service vocal` — `Ta semaine` — les 6 thèmes.
- **Sur un vrai téléphone, pas prouvable ici** : la voix dans les 3 langues ; ouvrir l'IA et revenir ; une nuit de paquet ; l'arabe coloré sans casser les lettres liées (« لا ») ; audio seul sans noir au retour ; vingt cartes Sans regarder.

## 13. Textes clés, et ce qui reste ouvert
| Français | English | العربية | Français | English | العربية |
|---|---|---|---|---|---|
| Aujourd'hui · Chemin · Explorer · Cartes | Today · Path · Explore · Cards | اليوم · الطريق · استكشف · البطاقات | Assemblé à partir de sources. À valider par un étudiant en science. | Put together from sources. To be checked by a student of knowledge. | مجموع من مصادر. بانتظار مراجعة طالب علم. |
| D'abord : étape 5 | First: step 5 | أولًا: المرحلة 5 | Je connais déjà | I already know this | أعرف هذا |
| Une règle a des exceptions. Elle ne donne pas une fatwa. | A rule has exceptions. It does not give a fatwa. | للقاعدة استثناءات، وليست فتوى. | Source | Source | المصدر |
| À valider | To be checked | بانتظار المراجعة | Choisir quoi mémoriser | Choose what to memorise | اختر ما تحفظ |
| Sans regarder | Without looking | دون نظر | Lire la page | Read the page | اقرأ الصفحة |
| Audio seul · moins de données | Audio only · less data | صوت فقط · بيانات أقل | Tu es dans la leçon entière · 42 min | You are in the full lesson · 42 min | أنت في الدرس الكامل · 42 دقيقة |
| Après cette leçon | After this lesson | بعد هذا الدرس | D'autres idées | More ideas | اقتراحات أخرى |
| Fait avancer ton chemin | Moves your path forward | يقدّمك في الطريق | + Demain | + Tomorrow | + غدًا |
| Choisis un récitateur | Choose a reciter | اختر قارئًا | Titre officiel · Vérifié par le projet Savants | Official title · Verified by the Scholars project | منصب رسمي · موثّق من مشروع العلماء |
| Preuves · Biographie | Evidence · Biography | الأدلة · السيرة | Emporter | Take along | للحمل معك |
| Environ 7 nuits, en Wi-Fi et en charge. | About 7 nights, on Wi-Fi and charging. | نحو 7 ليالٍ، مع الواي فاي والشحن. | Demander à mon IA | Ask my AI | اسأل مساعدي الذكي |
| Colle la réponse ici. | Paste the answer here. | الصق الجواب هنا. | Juste écouter | Just listen | استماع فقط |
| Ta semaine | Your week | أسبوعك | | | |
L'arabe d'interface est à faire relire par un arabophone. Les noms des sourates viennent de Tanzil, jamais tapés à la main.
**Reste ouvert, à décider par le propriétaire** : (1) qui valide le Chemin et les cartes ; (2) la règle de YouTube pour les paquets ; (3) écrire à islamhouse et à mp3quran ; (4) les images du livre montrent une manche et une robe de la mère, sans tête : recadrées ici, à trancher avec le projet Arabe ; (5) `Coloré` et `Dans la phrase` par défaut ; (6) étape 7 avant la 5, étape 8 en premier, sujets lourds pour les enfants (PF §2) ; (7) tous les chiffres de dessin sont à essayer.
