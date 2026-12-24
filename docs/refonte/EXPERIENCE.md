# Durus, la nouvelle expérience (T-011) — 24/12/2026

Sources : `SES-MOTS.md` (la commande), `FAITS-contenu.md` (fait foi), `FAITS-etude.md`, carte de l'app. Maquette : `/mnt/project-files/durus-maquette/index.html`.
« (n) » renvoie à la demande n de `SES-MOTS.md`. Ce qui est « proposition » est à mesurer en essai, pas un fait.

## 1. Les 5 défauts de fond de l'app actuelle
1. **Elle pose une question avant de donner.** Premier écran : « Choisis tes savants », 30 noms, un bouton gris. Une personne fatiguée ne sait pas répondre. (1)
2. **L'accueil est un rayon de magasin, pas une réponse.** Savants, jours blancs, livres par niveau, cours complets : 6 blocs de même poids, 5 onglets, « Voir plus » partout. Rien ne dit « fais ceci maintenant ». (7)
3. **Tout est rangé par source (chaîne, playlist), rien par personne.** « Plus tard », reprise, livres suivis, téléchargements et progression vivent dans des endroits différents ; aucun jour, aucun plan. (7, 11)
4. **La vidéo est un fichier, pas une leçon.** Titre traduit à la machine sur 3 lignes, nom de chaîne en arabe brut, panne YouTube en plein milieu, pas de sens des mots, pas de suite claire. Sans arabe, on est perdu. (2, 9)
5. **La confiance est décorative.** Une arche dorée et un nom : aucune preuve visible, des images fixes de texte mises au même rang que le savant filmé, des doublons. (3, 5, 6)

## 2. Trois concepts
- **A. Le flux.** Un YouTube propre : fil infini de vidéos classées. Facile le premier soir, mais passif : pas de plan, pas de progression, on consomme.
- **B. L'école.** Un chemin imposé (niveau 1, 2, 3) comme Duolingo. Progression forte, mais le niveau n'est connu que pour quelques livres (FAITS-contenu §3) et un adulte fatigué ne veut pas d'un programme imposé.
- **C. Le Fil.** L'app est **une seule ligne du temps** : à gauche ce que j'ai appris, au centre aujourd'hui, à droite ce que j'ai prévu, au bout « plus tard ». Chaque soir elle répond par **une** leçon prête. Garder, prévoir, suivre un livre, réviser ses mots : tout tombe sur cette ligne.

| Critère | A. Flux | B. École | C. Le Fil |
|---|---|---|---|
| Fatigué, premier soir | bon | moyen (test de niveau) | **très bon : 1 carte, 1 bouton** |
| Envie de revenir | faible | forte mais par pression | **forte : la ligne se remplit, rien à perdre** |
| Jamais perdu sans arabe | moyen | bon | **bon : tout en français, mots au toucher** |
| Confiance | moyen | bon | **bon : preuve à un appui de chaque nom** |
| Progression réelle | nulle | bonne | **bonne : la ligne EST la progression** |

**Retenu : C, « Le Fil ».** Une seule image mentale (une ligne, un point ambre = aujourd'hui) remplace 5 onglets et 6 listes. Le plan, « plus tard », la reprise et la progression sont le même objet vu à des dates différentes : rien à apprendre, rien à chercher.

## 3. Navigation
4 onglets, icône au trait + mot, toujours visibles : **Aujourd'hui · Explorer · Mots · Mon fil**. Pas de menu caché. Réglages : roue en haut à droite d'Aujourd'hui.
Shorts (« Courts »), Coran, compilations et livres ne sont plus des onglets : ce sont des rayons d'**Explorer**. Téléchargements : filtre de **Mon fil**.
Retour : geste système prédictif partout ; le lecteur se réduit en mini-lecteur (glisser vers le bas) au lieu de se fermer.

## 4. Premier lancement
- Écran unique. Logo, une phrase (« De vrais savants. Sans publicité. »), **une grande carte vidéo** (courte, classe V, chaîne traduite si possible) et un bouton : **Regarder**. Un appui = la vidéo joue (flux préparé pendant l'affichage).
- Aucun compte, aucune question, aucune permission. Langue = celle du téléphone. Lien discret « Je choisis moi-même » → Explorer.
- Après cette première vidéo : **une** question facultative en images (« Qu'est-ce qui t'intéresse ? », 6 matières, « Plus tard » visible). Jamais deux questions de suite.
- Les aides apparaissent une fois, au bon moment, en une ligne (ex. premier sous-titre : « Touche un mot pour voir son sens »).

## 5. Écrans
Pour chacun : but · action principale · contenu · états · gestes · animation.

### 5.1 Aujourd'hui
- **But** : répondre à « aujourd'hui, quel cours je fais ? ». **Action** : `Regarder` (ou `Reprendre · il reste 12 min`).
- **Contenu**, dans cet ordre fixe : date + bande de 7 jours (point plein = jour fait, anneau ambre = aujourd'hui) ; **la carte du jour** (image vivante, titre français, titre arabe, savant, durée, étiquette « On voit le savant ») ; « Ce soir : 5 mots · 1 min » ; « Ensuite » (2 lignes : les prochaines du plan). Rien d'autre.
- **Choix de la carte du jour** : voir §7.3. Lien « Autre chose » = la suivante de la file, sans menu.
- **États** : vide (jamais : une leçon d'accueil est toujours embarquée) · chargement (la carte d'hier reste, liseré animé) · sans réseau (la carte devient la première leçon téléchargée ; sinon « Pas de réseau. Tes mots sont là. » → cartes) · refus YouTube (voir lecteur). Mise à jour : une ligne en haut « Nouvelle version · Installer », un appui, puis disparaît.
- **Gestes** : glisser la carte vers la gauche = « Autre chose » ; appui long = Garder / Prévoir. **Animation** : la vignette grandit en lecteur (élément partagé, 320 ms).

### 5.2 Lecteur
- **But** : comprendre la leçon. **Action** : lecture / pause (toute l'image).
- **Contenu** : vidéo ; **sous-titres doubles** (arabe grand, français dessous) ; sous la vidéo : titre français, titre arabe, savant (appui = sa page), puis une seule rangée d'icônes : Garder, Prévoir, Télécharger, Petite fenêtre, Partager. Si la vidéo est une leçon de livre : ligne « Leçon 2 sur 47 · Kitāb at-Tawḥīd » → le livre.
- **Sous-titres, repli honnête** (FAITS-contenu §2 : le taux réel est inconnu). 4 états affichés tels quels : `Arabe + français` · `Arabe seul` (le français vient de la traduction automatique, marqué « traduction automatique ») · `Français seul` · **`Pas de sous-titres pour cette vidéo`** avec ce qui reste vrai : le titre traduit, la matière, et le bouton `Voir les chaînes traduites` (le seul filtre fiable aujourd'hui). Jamais de faux texte, jamais d'écran vide. Le téléphone note les pistes trouvées pour remplir peu à peu le filtre.
- **Toucher un mot** : pause, feuille du bas : le mot en grand, sa forme simple, **sens** (anglais d'abord pour la v1, français ensuite ; « sens possible » s'il y en a plusieurs ; « sens non disponible » sinon), la phrase, deux boutons : **Garder** (principal) et `Je le connais`. Fermer = la lecture reprend 2 s avant.
- **Fin de vidéo** : §7.2. **Petite fenêtre** : en quittant l'app, PiP automatique (ratio borné) ; dans l'app, mini-lecteur au-dessus des onglets.
- **États** : chargement (image de la vidéo + liseré, jamais de roue sur fond noir) · sans réseau (reprend seul au retour, « On attend le réseau » ; propose la version téléchargée) · **refus de YouTube** : « YouTube ne répond pas pour l'instant. » + `Réessayer` + `Écouter une leçon téléchargée` + `Prévoir pour demain` ; essai du 2e moteur avant d'afficher quoi que ce soit ; jamais de terme technique.
- **Gestes** : double appui gauche/droite = ±10 s ; glisser bas = mini-lecteur ; appui long = vitesse 1,5. Reprise toujours 3 s avant le point d'arrêt.

### 5.3 Mon fil (plan, plus tard, progression)
- **But** : tout retrouver au même endroit. **Action** : `Regarder` sur la première ligne d'aujourd'hui.
- **Contenu** : une ligne verticale. Sélecteur à 2 positions : **À venir** (Aujourd'hui, Demain, jours de la semaine, puis « Plus tard ») et **Déjà fait** (la ligne du temps, §8). Filtres en puces : Tout · Livres suivis · Téléchargés.
- **Garder en un geste** : partout, l'icône signet sur une vidéo = ajoutée à « Plus tard », sans question ; le message du bas propose `Choisir un jour` (7 pastilles : Auj., Dem., Mer.…). Glisser une ligne à droite = fait ; à gauche = retirer ; appui long = déplacer.
- **Report sans reproche** : une leçon prévue et non faite glisse seule au lendemain ; après 3 glissements elle part dans « Plus tard ». Aucun compteur de retard.
- **États** : vide (« Rien de prévu. » + `Trouver une leçon`) · sans réseau (les téléchargées en premier, les autres grisées avec une icône).

### 5.4 Livre suivi
- **But** : suivre l'explication d'un livre, leçon par leçon, livre en main. **Action** : `Leçon suivante · 3`.
- **Contenu** : titre du livre (français, arabe), savant, niveau s'il est connu, anneau « 2 sur 47 » ; rangée **`J'ai le livre`** (bascule) / **`Trouver le livre`** (feuille : 2 ou 3 vendeurs, liens simples vérifiés à la main, sans identifiant partenaire, ISBN affiché ; ouverts dans le navigateur) ; liste des leçons (numéro, durée, fait / en cours / à venir) ; `Prévoir : 1 leçon tous les…` (jours cochés) qui remplit Mon fil.
- **Règles** : une suite reste dans la même chaîne ; préférer la playlist ; un trou de numérotation est montré (« leçon 12 introuvable »), jamais masqué.
- **États** : hors ligne (leçons téléchargées jouables, `Télécharger les 3 suivantes`).

### 5.5 Explorer (recherche, filtres, rayons)
- **But** : trouver ce qu'on veut. **Action** : le champ de recherche.
- **Contenu** : champ (cherche titres FR et AR normalisés, savants, livres, sourates) ; **filtres** en une rangée qui défile : Matière · Livre · Savant · Durée (‹ 5, 5-15, 15-30, 30-60, › 60 min) · **On voit le savant** · **Chaîne traduite** · Niveau (seulement là où il est connu) ; compteur de résultats en direct ; `Effacer`. Sous les filtres, quand rien n'est cherché, les rayons : Matières (11 tuiles), **Livres par niveau**, **Compilations**, **Courts**, **Coran**, Savants.
- « Sous-titres » n'est **pas** un filtre tant que la donnée n'existe pas vidéo par vidéo (FAITS-contenu §2).
- **États** : aucun résultat (« Rien avec ces filtres. » + le filtre à retirer en un appui) · sans réseau (recherche dans l'index local + téléchargées).
- **Compilations** : page d'un sujet = d'abord **une compilation d'extraits** (enchaînement de courts extraits, durée totale affichée), puis les vidéos complètes ; filtre « Que les compilations ».
- **Courts** : plein écran vertical, **ne descend jamais seul** : fin d'un extrait = il s'arrête, bouton `Suivant`. Lien « La leçon complète » quand elle est connue.
- **Coran** : récitateurs + **recherche par sourate** ; lecture audio d'abord, petite fenêtre, téléchargement. Pas de lecteur de mushaf refait : lien vers une référence.

### 5.6 Savant
- **But** : savoir à qui on a affaire. **Action** : `Commencer par…` (sa leçon la plus adaptée).
- **Contenu** : **nom en calligraphie arabe** (police Aref Ruqaa) sur fond uni : c'est le portrait par défaut, car la photo manque souvent et n'est jamais inventée ; nom français ; ligne « Vérifié par le projet Savants » ; **Preuves** : chaque ligne = qui a dit quoi, dans quelle source, avec lien ; données reçues du projet Savants, **rien n'est écrit par l'app** ; sans preuve reçue, la section dit « Preuves en cours de vérification » ; ses livres expliqués ; ses leçons (V d'abord) ; `Suivre`.
- **États** : sans réseau (fiche et preuves en cache).

### 5.7 Mots (cartes du soir)
- **But** : retenir les mots rencontrés. **Action** : `Réviser · 5 cartes`.
- **Contenu** : séance bornée (5 nouveaux mots par jour, 3 minutes au plus ; le reste attend) ; carte : mot arabe, appui = sens + la phrase d'origine + l'image de la leçon ; 2 boutons : `À revoir` / `Je sais` (FSRS-6, rétention 90 %, aucun réglage visible). Fin : « C'est tout pour ce soir. » Liste des mots gardés (recherche, `Je le connais`). Export AnkiDroid en option.
- **États** : vide (« Touche un mot dans une leçon pour le garder. » + `Voir une leçon`) · hors ligne : marche entièrement.

### 5.8 Partage
- Feuille : **image de la leçon** fabriquée sur le téléphone (image de la vidéo, nom du savant en calligraphie, titre français, petite marque Durus), lien YouTube officiel dessous. `Partager l'image` (principal) · `Copier le lien`. On partage la leçon, jamais sa progression.

### 5.9 Réglages
- Apparence (Auto / Clair / Sombre) · Taille du texte · Langue · Rappel du soir (**éteint** par défaut, une heure choisie, aucune relance) · Téléchargements (Wi-Fi seulement, place prise) · Mise à jour (**un appui** : « Version 2.1 prête · Installer ») · Vie privée (« Rien ne quitte ton téléphone. ») · Effacer mes données.

## 6. Classement des vidéos (calculable)
Champs de l'index (FAITS-contenu §4) : `v` ∈ {V, F, P, T, ?}, `d` durée, `p` date, `k` type, `b`/`n` livre et leçon, `s` sujets, `g` groupe de doublon, `tr`, `h`.
```
rangImage(v)   = V:0  F:1  P:1  ?:1  T:2          // savant filmé, puis images, puis texte fixe
score(video)   = 100·(2 − rangImage) + 20·suivi(savant) + 15·sujetAimé + 10·traduite(langue)
                 + 8·fraîcheur(p) − 30·déjàVue − 1000·écartée
fraîcheur(p)   = max(0, 1 − âgeEnJours/365)
tri d'une liste = score décroissant ; à égalité : date décroissante
```
- Une suite de livre garde **son ordre de leçons**, sans tri par image. `?` n'est jamais caché.
- **Doublons** : dans un groupe `g`, n'afficher qu'un exemplaire : V d'abord, puis la chaîne officielle du savant, puis la plus longue. Une vidéo vue marque tout son groupe comme vu.
- L'étiquette « On voit le savant » n'apparaît que pour `v = V` (juste 94 fois sur 100) ; le filtre aussi.

## 7. Recommandations (calculables, sur le téléphone)
### 7.1 Profil, privé
`intérêt[sujet] = Σ minutes vues × 0,97^jours` ; `savantsSuivis` ; `niveauArabe` estimé = mots connus ; `duréeHabituelle` = médiane des 10 dernières séances.
### 7.2 Après une vidéo : 3 blocs, jamais plus
1. **La suite** (1 seule, grande, compte à rebours annulable de 8 s seulement dans une suite de livre) : leçon n+1 du même livre et de la même chaîne ; sinon vidéo suivante de la même playlist ; sinon la mieux notée du même savant sur le même sujet.
2. **Plus loin** (2 au plus) : même sujet, durée plus longue ou niveau du livre +1.
3. **Pour compléter** (2 au plus) : sujet voisin (table fixe sujet → voisins), autre savant.
- Filtre commun : jamais une vidéo vue, gardée, ou du même groupe `g` qu'une vidéo déjà montrée dans ces 3 blocs ; jamais deux fois la même chaîne dans un bloc.
### 7.3 La carte du jour (premier vrai de la liste)
1. vidéo commencée et non finie (reprise) ; 2. leçon prévue aujourd'hui dans Mon fil ; 3. leçon suivante d'un livre suivi ; 4. la plus ancienne de « Plus tard » ; 5. meilleure `score` parmi sujets aimés, durée ≤ `duréeHabituelle` (15 min au début), `v = V`.
Le soir (après 21 h) à égalité, la plus courte passe devant.

## 8. Progression (calculable, privée)
- **Un jour est fait** dès 3 minutes écoutées, **ou** une leçon finie (même courte), **ou** 3 cartes révisées. Rien d'autre ne compte.
- **Affiché** : « 4 jours cette semaine » (jamais de série, jamais de zéro rouge) ; 3 totaux **qui ne redescendent jamais** : leçons terminées (vue à 90 %), heures écoutées, mots connus ; par livre : `leçons faites / leçons` ; par matière : minutes.
- **Ligne du temps** (« Déjà fait ») : un point par jour fait ; sous le point, les leçons finies, les mots appris, les étapes de livre (« Chapitre terminé », « Livre terminé »). Les jours sans rien ne sont pas montrés : la ligne se resserre, elle ne montre pas de trou.
- **Jamais** : points, pièces, badges, classement, comparaison, notification de rupture, partage de chiffres. Après une absence : « On reprend ici. »
- Objectif facultatif (« 5 jours sur 7 » proposé), séparé du reste ; le retard ne s'accumule pas.
- Stockage : journal ajout-seul `(date, type, id, secondes)` ; tous les chiffres en sont recalculés (pas de compteur qui peut se dérégler).

## 9. Système de design « Encre et ambre »
Identité : **la ligne et le point**. Une ligne fine relie tout ; le point ambre = aujourd'hui, et seulement lui. Sarcelle nuit + ambre : ni crème, ni or, ni arches.
### Couleurs
| Rôle | Clair | Sombre |
|---|---|---|
| Fond | `#F1F4F2` | `#0A1415` |
| Surface (cartes) | `#FFFFFF` | `#122021` |
| Surface 2 | `#E4EAE7` | `#1A2C2D` |
| Texte | `#0E1F1E` | `#E8EFEC` |
| Texte secondaire | `#4D605D` | `#9FB2AE` |
| Trait | `#D3DCD8` | `#263A3B` |
| Marque / bouton principal | `#0F4B47` (texte blanc) | `#F0B04A` (texte `#1A1203`) |
| Ambre (point du jour, accent) | `#E39A2D` ; en texte `#8A5A0A` | `#F0B04A` |
| Réussite | `#1F7A4D` | `#5CC48D` |
| Alerte (rare) | `#B3402A` | `#F0876F` |
Contraste texte ≥ 4,5:1, vérifié. Pas de couleurs dynamiques du téléphone (l'identité reste la même).
### Typographie (polices libres, OFL, embarquées)
- Latin : **Figtree** (400, 600, 700). Arabe de lecture : **Noto Naskh Arabic**. Noms de savants et logo : **Aref Ruqaa** (calligraphie ruqʿa).
- Échelle (sp) : 28/34 titre d'écran · 20/26 titre de carte · 16/24 texte · 14/20 secondaire · 13 minimum. Arabe : ×1,25 par rapport au latin voisin, interligne 1,7.
- Grand texte : tout en `sp`, essayé à 130 % et 200 % ; les rangées passent en colonne, aucun texte coupé sans « … » + accès complet.
### Espacements et formes
Grille de 4 dp : 4, 8, 12, 16, 24, 32. Marge d'écran 20 dp. Rayons : 20 (cartes), 14 (boutons), 999 (puces). Une seule ombre, légère, pour les feuilles ; les cartes se distinguent par la surface, pas par l'ombre.
### Composants
Carte vidéo (image 16:9, durée, étiquette V) · Bouton principal (56 dp de haut, pleine largeur, un seul par écran) · Bouton discret (texte) · Puce de filtre · Feuille du bas · Message du bas (4 s, une action) · Ligne du fil (point, trait, contenu) · Anneau de livre · Nom calligraphié · Barre d'onglets (64 dp).
### Mouvement
| Usage | Durée | Courbe |
|---|---|---|
| Appui (échelle 0,97) | 90 ms | linéaire |
| Entrée d'écran, feuille | 280 ms | `cubic-bezier(0.2, 0, 0, 1)` (emphase, décélère) |
| Sortie | 200 ms | `cubic-bezier(0.3, 0, 1, 1)` |
| Vignette → lecteur (élément partagé) | 320 ms | emphase |
| Point du jour qui se remplit | 600 ms | ressort doux |
Une seule animation signature (la vignette qui devient lecteur). « Réduire les animations » du téléphone = fondus de 120 ms.
### Toucher, droite à gauche
Cible ≥ 48 dp, 8 dp entre deux cibles ; action principale dans le tiers bas (pouce, écran de 360 dp). Interface en arabe : miroir complet (ligne du fil à droite, flèches inversées) ; texte arabe toujours `dir="rtl"` même dans l'interface française ; chiffres occidentaux. Images jamais retournées.
### Images
Toujours tirées de la vidéo (hq1-3). Jamais d'être dessiné, de visage inventé, de motif imitant un mushaf. Sans image fiable : aplat sarcelle + nom calligraphié.

## 10. Lots de construction (du plus utile au moins utile)
Chaque lot est livrable seul, testé (testeur + captures), avec ses tests automatiques.
| Lot | Contenu | Dépend de |
|---|---|---|
| **1. Socle et lecteur** | nouvelle base (journal, index par fichiers), 2 moteurs, lecteur fiable (reprise, réseau, refus), premier lancement en 1 appui, design système, 4 onglets vides | architecture |
| **2. Aujourd'hui + Mon fil** | carte du jour (§7.3), Garder / Prévoir en un geste, ligne À venir, report doux, mini-lecteur et petite fenêtre | 1 |
| **3. Index quotidien** | GitHub Actions : liste BatchShuyukh, classes V/F/P/T, livres + leçons, doublons, sujets ; classement §6 | 1 |
| **4. Explorer** | recherche normalisée, 7 filtres, rayons, page Savant avec preuves du projet Savants | 3 |
| **5. Livres** | suivi leçon par leçon, « j'ai le livre / trouver le livre », plan automatique, téléchargement des suivantes | 2, 3 |
| **6. Suite et recommandations** | 3 blocs de fin (§7.2), profil privé | 3 |
| **7. Progression** | « Déjà fait », totaux, ligne du temps | 2 |
| **8. Mots** | toucher un mot, Garder, cartes FSRS, repli sans sous-titres ; anglais d'abord | 1, licences des sens réglées |
| **9. Partage, Courts, Coran, compilations** | image de partage, Courts sans défilement automatique, recherche de sourate, compilations par sujet | 4 |
| **10. Finitions** | grand texte, arabe (miroir), profil de démarrage, mise à jour en un appui avec test avant diffusion | tous |

## 11. Ce qui reste incertain (à dire à Abdullah, pas à cacher)
- Sous-titres : part des vidéos qui en ont, non confirmée. Le lot 8 doit rester utile même à 0 % (cartes de mots tirés des titres, liste des 386 mots).
- Sens français des mots : à faire ; licences des sens anglais à régler avant diffusion.
- Niveau : seulement par livre, table relue à la main (les niveaux de la maquette sont des exemples à valider).
- Preuves des savants : format à convenir avec le projet Savants ; la maquette montre un gabarit marqué « Exemple ».
- « Plus aucun problème de vidéo » : impossible à garantir (YouTube) ; on garantit un message clair et une issue à chaque panne.
