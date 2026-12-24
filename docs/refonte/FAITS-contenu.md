# Faits mesurés : contenu des vidéos (T-009)
Mesuré le 24/12/2026 depuis une machine cloud, sur de vraies données. « Non confirmé » = pas pu être vérifié.
Table brute : `echantillon.csv` (300 vidéos). Scripts d'essai : `/tmp/contenu` (temporaires, hors dépôt).

## 0. À traiter en premier : la liste des chaînes de Durus est en retard
- `data/whitelist.json` : 334 chaînes, 418 338 vidéos. BatchShuyukh `output/` (3 listes) : 564 chaînes, 816 386 vidéos.
- **13 chaînes de Durus ne sont plus dans aucune liste de BatchShuyukh** (11 402 vidéos).
- Parmi elles, `UCIJb7cFk_LP88IYaC-UO32g` (« الشيخ عبدالله السعد », 23 vidéos) est un **homonyme chiite**. Vu sur les images et dans
  les titres (« حوزاتنا العلمية », « الإمام المهدي ع », « الشعائر الحسينية »).
- Autre exemple : la chaîne d'al-Ḥuwaynī (`UC43bHWI3eZwfxOONWdQBi-w`, 4 557 vidéos), que la règle v14 de BatchShuyukh retire à la demande d'Abdullah.
- Les 11 autres : `UC9nTEdcKJQZ3UlgN3_5hDdA`, `UCESwfNH54P2OJ9gR1AvEINw`, `UCBvXEdQKi7Z3UiX3p7yBXTQ`, `UCPeOd1dt6ScOga878RuHkpw`,
  `UCARm82Z7nFV6krWI3ySxiRg`, `UCXaYt91lMOCXWKcCSsGo2fg`, `UCTW9RVTNVMznbIiQuEwsQsA`, `UClniC97PWjnhXS6G0gJe3Ig`,
  `UC8b2PfcB85tyZ5pPC6jQT2w`, `UCpu4lsQVemVeaLbQYsyuMkQ`, `UCyuvXDZxLvq7b43CDiULGLw` (raison du retrait non vérifiée une par une).
- Conseil : l'index quotidien recopie la liste de BatchShuyukh, avec un contrôle avant publication. Aucun classement
  d'images ou de titres ne remplace la vérification du savant.

## 1. Le savant bouge, ou image fixe
### Méthode
- 60 chaînes au hasard, 5 vidéos chacune, prises dans les 300 dernières de la chaîne = 300 vidéos.
- Images `i.ytimg.com/vi/ID/hq1.jpg`, `hq2`, `hq3` (480×360) : 299 sur 300 répondent. Repli `1/2/3.jpg` (120×90) : 300 sur 300.
- YuNet (OpenCV, licence MIT, fichier de 232 Ko), sans carte graphique. Haar non essayé : absent d'OpenCV 5.
- Vérité : planches regardées une par une, par un seul juge. 3 étiquettes (26, 27, 28) corrigées après un second regard provoqué par
  l'algorithme : le score « réglage » est donc un peu flatté.
- Seuils réglés sur les vidéos 0-149, vérifiés sur 150-299 (autres chaînes).
### Règle essayée
| Classe | Règle | Vu à l'œil (300) |
|---|---|---|
| V : personne filmée | visage ≥ 0,8 % de l'image sur au moins 2 images, et la zone du visage change (≥ 15/255) | 68 (23 %) |
| P : photo fixe d'un savant | visage sur au moins 2 images, zone du visage fixe | 38 (13 %) |
| F : film ou images sans l'orateur | pas de visage, et les 3 images diffèrent toutes | 38 (13 %) |
| T : fond fixe ou texte | au moins 2 images identiques (écart < 2/255), pas de visage | 156 (52 %) |

En comptant chaque chaîne selon sa taille : V 37 %, T 52 %, F 6 %, P 5 % (60 chaînes seulement : marge d'erreur large).
### Justesse
| | 4 classes | « V ou pas V » | V annoncé et vrai | V retrouvé |
|---|---|---|---|---|
| Réglage (150) | 92 % | 95 % | 23/24 | 23/29 |
| **Contrôle (150)** | **83 %** | **89 %** | **25/27** | **25/39** |
| Cours seuls, contrôle (77) | 82 % | 91 % | 14/15 | 14/21 |
| Tout (300) | 87 % | 92 % | 48/51 | 48/68 |

**Conclusion : faisable.** Une vidéo annoncée « le savant bouge » l'est 94 fois sur 100. L'erreur courante est l'oubli
(29 % sur les 300, 36 % sur le contrôle) : la vidéo est seulement moins bien classée, l'utilisateur n'est pas trompé.
### Règle 2 (lot B5b, 24/12/2026)
Ajout : V aussi si un seul visage ≥ 1,2 % et trois images très différentes (≥ 15), ou si deux visages ≥ 0,3 % qui bougent, 3 visages au plus par image. Mêmes images, aucun téléchargement en plus.
| | V annoncé et vrai | V retrouvé |
|---|---|---|
| Les 300 (réglage) : avant → après | 47/50 → 54/58 | 47/68 → 54/68 |
| **169 vidéos neuves, 32 autres chaînes : avant → après** | 13/15 → **22/24** | 13/28 → **22/28** |

Vidéos neuves : `echantillon-controle.csv`, étiquetées avant l'essai par un seul juge ; 14 incertaines (photo ou film ?) non comptées. Si les 4 annoncées parmi elles sont fausses : 22/28 justes.
Cinq des neuf gains viennent d'une seule chaîne. La condition « le visage bouge » a été ajoutée après ce contrôle, par prudence (elle a retiré un vrai).
### Pièges vus
- **La vignette ment** : un visage dans la vignette = savant filmé dans 60 cas sur 113 seulement. Des chaînes mettent une photo du
  savant puis un texte fixe (175-179, 202, 204) ; à l'inverse, 296 a une vignette de paysage et un savant filmé. Il faut hq1/hq2/hq3.
- Prières et khutbas des Haram : la caméra montre la foule, l'imam apparaît une fois. C'est la plus grosse part des oublis (11 sur 20 sont des récitations).
  Des visages de fidèles sont pris pour l'orateur (33, 162).
- Génériques : la 1re ou la 3e image est un logo (35-44, 190-194, 220-224). Exiger 2 images identiques règle la plupart des « T ».
  Un savant filmé entre deux génériques est oublié (134, 222, 224).
- Photo avec sous-titres qui défilent (120-129) : bien classée P, car on regarde la zone du visage et non toute l'image.
- YuNet dit « un visage », pas **qui**. Il ne reconnaît pas le savant.
- Femmes ou enfants visibles : non testé.
- Une chaîne n'a pas toujours un seul style : 43 chaînes sur 60 sont homogènes « V / pas V » sur 5 vidéos. Décider vidéo par vidéo.
- Storyboards : non testés, ils demandent la réponse du lecteur YouTube, refusée ici (voir 2).
### Coût
- 2 100 images téléchargées en 20 s (16 à la fois), sans refus. Analyse : 54 ms par vidéo, une seule tâche.
- Pour 418 338 vidéos, par calcul : 1,25 million d'images, environ 21 Go, 3 h 20 de téléchargement et 6 h 20 d'analyse (moins de 2 h
  sur 4 cœurs). À couper en lots. Un tel volume d'images sans refus : non confirmé.

## 2. Sous-titres
- **Impossible à lire depuis un serveur.** Essai de la méthode exacte de `SubtitleSource.kt` sur 3 vidéos, 5 clients :
  15 refus « Sign in to confirm you're not a bot ». yt-dlp : page en erreur 429, même refus. Arrêté là, sans chercher à contourner.
- Même refus sur les téléphones d'essai de GitHub, et sur un vrai Samsung SM-G981B (boîte `inbox`, v1.0.70).
- Donc **part des vidéos avec sous-titres automatiques, langues et qualité : non confirmé.** Aucun chiffre à promettre.
- Sous-titres ajoutés par la chaîne (champ officiel `contentDetails.caption`, déjà relevé par BatchShuyukh sur les vidéos récentes) :
  **0,6 % en moyenne** sur 481 chaînes (0,3 % sur les 307 chaînes communes avec Durus). Seules 3 chaînes dépassent la moitié :
  `ittibaa` (100 %), Raslān (90 %), Khālid al-Ghāmidī (90 %).
- `subtitle_languages` dans BatchShuyukh (en 72 chaînes, fr 20, ms 17, ur 13, id 8…) est surtout déduit des titres et descriptions :
  utile pour « chaîne traduite », pas une preuve de piste de sous-titres. Le texte incrusté dans l'image n'est pas détecté.
- Traduction YouTube (`&tlang=`) : codée dans l'app, non vérifiable d'ici. Repli de l'app : Google Translate public (`gtx`) :
  répond 200 d'ici en français, qualité correcte sur 2 titres. Service non officiel, sans garantie.
### Conséquence
- Filtre fiable dès maintenant : « chaîne traduite en français / anglais ». Pas « vidéo avec sous-titres ».
- Le téléphone peut noter, pour chaque vidéo **ouverte**, les pistes trouvées (langue, automatique ou humaine). Le filtre
  « sous-titres » se remplit alors peu à peu, avec un état « inconnu ».
- Voie officielle pour les sous-titres humains : `videos.list part=contentDetails`, 1 unité pour 50 vidéos.

## 3. Sujets, livres, niveaux
Base : 40 376 titres réels, 334 chaînes (300 derniers au plus par chaîne). 94 % contiennent de l'arabe.
### Ce que l'app sait faire
| Classement actuel | Résultat |
|---|---|
| `Topic` (21 sujets, mots dans le titre) | aucun sujet : **52 %** ; un seul : 38 % ; plusieurs : 10 % |
| `Courses.subjectOf` (11 matières) | 50 % des titres |
| `Book` (16 livres) | 3,4 % des titres ; 5,0 % des cours |
| Niveau | seulement par livre, par mot du titre, ou par **nombre de leçons** (12 au plus = débutant), ce qui ne dit rien de la difficulté |

- Relecture à la main de 120 titres au hasard : 73 cours, 44 récitations, 3 hors sujet.
  Sur les 73 cours : **39 bien rangés (53 %), 34 sans aucun sujet**. Livres nommés dans le titre : 29, reconnus par l'app : **5**.
- Causes : `Topic.of` et `Book.of` comparent le texte brut, sans `TextNorm` (إ/أ/ا, ة/ه, ى/ي, chiffres) ; il manque les grands livres
  (Sunan, Muwaṭṭaʼ, Ṭaḥāwiyya, Mumtiʻ, Rawḍ, Nayl al-Awṭār, Tadmuriyya, Ḥamawiyya, Alfiyya…) ; les questions courtes
  (« هل يجوز… ») ne contiennent pas de mot de matière.
- Fausses pistes : une sourate (القيامة، الأنبياء…) ou un mois (ذو الحجة، رمضان) range une récitation en « Au-delà », « Hajj » ou « Jeûne ».
  **Il faut séparer récitation et cours avant tout.**
### Essai d'amélioration (dictionnaire de 69 livres et programmes + texte normalisé)
- Récitation ou cours, par le titre seul : 96 sur 100 justes (nouveaux titres, relus). 33 % des titres sont des récitations.
- Livre trouvé pour **25 %** des cours, contre 5 % : cinq fois plus. Sur 100 nouveaux titres : 17 livres trouvés sur 20 nommés, 1 erreur
  (question *sur* Bulūgh al-Marām).
- Numéro de leçon lisible dans 77 % des titres de cours de livre. **115 suites** (chaîne + livre) d'au moins 5 leçons,
  dont **93 ont au moins 90 % des numéros sans trou**, rien qu'avec les 300 derniers titres. « Suivre un livre du début à la fin » est donc faisable.
  Limites : numérotation par chapitre, deux séries du même livre dans une chaîne. Préférer la playlist quand elle existe.
- Playlists : 36 chaînes sur 60 en ont (1 391). 607 nomment un livre avec le dictionnaire élargi, 329 avec celui de l'app.
- Niveau : aucune donnée YouTube ne le donne. Fiable seulement par livre, avec une table écrite et relue à la main ; sinon ne rien afficher.
- Le reste des cours sans sujet (surtout des questions courtes) : classement par IA en lots, titres seuls. Justesse et coût non mesurés.
### Durées
Moins de 1 min : 18 % · 1-5 : 27 % · 5-15 : 24 % · 15-30 : 10 % · 30-60 : 11 % · plus de 60 : 10 %. Filtre « durée » fiable (0,9 % sans durée).
### Doublons
- Règle : même durée à 1 s, au moins la moitié des mots en commun, mêmes numéros, même sourate.
  60 paires relues : environ 52 à 55 vraies. Les fausses sont surtout deux récitateurs sur la même sourate :
  **exiger aussi le même savant**. Sans le contrôle des numéros et sourates, environ 3 paires sur 10 étaient fausses.
- Sur les 40 376 titres (listes coupées à 300) : 1 151 vidéos en trop (2,9 %), au moins.
- Listes **complètes** de 4 savants (43 chaînes, 15 043 vidéos) :

| Savant | Vidéos | En trop entre chaînes | Avec la même chaîne |
|---|---|---|---|
| al-Albānī | 8 646 | 6,2 % | 8,3 % |
| as-Sudays | 3 015 | 3,0 % | 4,9 % |
| al-Khuḍayr | 2 652 | 1,8 % | 2,1 % |
| ar-Ruḥaylī | 730 | 0,1 % | 2,2 % |

- Non attrapé : même cours recoupé, autre générique, titre très différent. Le vrai total est donc plus haut.
- Aujourd'hui l'app n'écarte que le même identifiant (`distinctBy { it.id }`).

## 4. Où calculer : un travail quotidien GitHub Actions
### Vitesse mesurée d'ici
| Source | Mesure |
|---|---|
| RSS, 334 chaînes | 11 s, 334 réponses sur 334, 3 956 vidéos (15 au plus par chaîne) |
| Listes par yt-dlp (titre + durée, sans clé) | 40 376 vidéos en 210 s ; 15 043 en 69 s |
| Lecteur YouTube (sous-titres, storyboards) | refusé |

- Toutes les vidéos par yt-dlp : environ 35 min **par calcul**. Depuis GitHub : non confirmé (adresses partagées, blocages possibles).
- 3 chaînes dépassent 20 000 vidéos ; la liste complète y est peut-être coupée (non testé).
- Nouveautés : au moins 330 vidéos en 7 jours, dans 43 chaînes ; 12 chaînes atteignent le plafond de 15 du flux. Un passage par jour suffit
  presque partout ; reprendre la liste quand les 15 entrées sont toutes nouvelles.
### API officielle (comme BatchShuyukh)
- BatchShuyukh : GitHub Actions, une fois par jour (08:23 UTC), limite interne 9 500 unités sur 10 000, reprise automatique le lendemain, cache sur la branche `data`.
- `playlistItems.list` : 1 unité pour 50 titres → 418 338 vidéos ≈ 8 400 unités. `videos.list` (durée, sous-titres humains, langue) : autant.
  Premier remplissage ≈ 2 jours de quota, ensuite quelques dizaines à quelques centaines d'unités par jour.
- Le quota est celui du projet Google : partager la clé de BatchShuyukh prendrait sur son quota. Idéal : lire son cache `data`
  (déjà payé ; contenu exact non vérifié ici).
- **Conseil** : API pour la liste et les durées (stable, autorisée), RSS pour les nouveautés, i.ytimg.com pour les images. yt-dlp en secours seulement.
### Taille du fichier (mesurée sur les 40 376 titres, extrapolée à 418 338)
| Contenu | Compressé par vidéo | Total |
|---|---|---|
| Avec titre | 32 octets | 13,5 Mo |
| Sans titre | 20 octets | 8,6 Mo |

- Trop gros pour un seul fichier quotidien. **Un petit fichier commun** (30 derniers jours + séries de livres + sélection par sujet) et **un fichier par chaîne**
  chargé à l'ouverture, avec une version pour ne télécharger que ce qui change.
- Dépôt public : minutes gratuites sur les machines standard, 6 h au plus par tâche (règle connue, non revérifiée). Publier sur une branche
  réécrite ou une « release », pas dans l'historique de `main`, qui grossirait chaque jour.
### Format conseillé, par vidéo
| Champ | Exemple | Source | Fiabilité |
|---|---|---|---|
| `id`, `c` chaîne, `t` titre, `d` durée, `p` date | | API / RSS | sûre |
| `k` type | cours / récitation / prêche | titre + type de chaîne | 96 % (récitation ou cours) |
| `v` image | V / P / F / T / inconnu | hq1-3 + YuNet | V juste à 94 % ; 64 à 71 % des V retrouvés |
| `b` livre, `n` leçon | `bulugh`, 12 | dictionnaire normalisé | 17/18 justes ; numéro présent 77 % |
| `s` sujets | [`fiqh`] | livre → sujet, puis mots, puis IA | 53 % des cours aujourd'hui |
| `l` niveau | 1-3 ou vide | table par livre, relue | vide si inconnu |
| `g` groupe de doublon | id du meilleur exemplaire | durée + mots + savant | environ 9 sur 10 |
| `tr` traduction | [`fr`] | chaîne traduite | par chaîne |
| `h` sous-titres humains | oui / non | API `caption` | officielle |
| `r` version des règles | 3 | | pour recalculer |

- Ordre d'affichage : V, puis F et P, puis T. Dans un groupe de doublons, garder V d'abord, puis la chaîne officielle.
- Une suite de livre reste dans **la même chaîne**, même si une autre chaîne a une meilleure image.
- Classe « inconnu » : traiter comme du milieu, jamais cacher.

## 5. Mots arabes
- Le dossier n'est ni sur `main` ni dans la copie locale de `/home/user/arabe` : il est sur les branches (lu sur `origin/claude/project-thread-ir9n8w`).
- `docs/essai-500/mots-a-apprendre.csv` : **386 mots**. Colonnes : `rang, arabe, type, sens_en, sens_ancien, etat, source, extrait_source,
  mot_a_verifier, doublon_de, note`. **Sens en anglais seulement ; aucun sens français** (prévu plus tard, D-003 / T-005 de ce dépôt).
- `lemmes.csv` : 2 000 lemmes (`rang, lemme, classe, racine, total_sur, total_maximum, exemples`), avec les formes vues. `racines.csv` : 4 900 racines.
- Source : 500 livres Shamela (OpenITI), 78 millions de mots. Non relu par un professeur ; 15 mots ont un sens à vérifier.
- **Licence, à régler avant diffusion** : Wiktionary (CC BY-SA : citer et partager pareil), Buckwalter (GPL v2, 193 sens), copie numérique de Lane
  (non confirmée). Durus est en GPL-3.0 : compatibilité avec chaque source non confirmée. La liste des mots et leur rang n'ont pas ces sens dedans.
- Couverture essayée sur les titres de cours (275 639 mots ; **pas** sur des sous-titres, illisibles d'ici) :

| Liste | Mot exact | Avec و ف ب ل ال et ـه ـها… retirés |
|---|---|---|
| 386 mots à apprendre | 27 % | 45 % |
| 2 000 lemmes et leurs formes | 57 % | 65 % |

- Relier un mot de sous-titre : normaliser (`TextNorm`) → forme exacte dans `lemmes.csv` → retirer préfixes et suffixes → lemme → sens.
  Un mot sans voyelles peut avoir plusieurs sens (ذهب : or / aller) : montrer la phrase et « sens possible ».
- La liste vient de livres classiques : parole des cours et dialecte non couverts. Sous-titres automatiques : fautes attendues, taux non confirmé.

## 6. Résumé : promettre ou non
| Demande | Réponse |
|---|---|
| Savant qui bouge en premier | Oui |
| Filtres sujet, livre, durée | Oui, avec dictionnaire élargi et texte normalisé |
| Livre suivi du début à la fin | Oui (suites numérotées et playlists) |
| Recommandations sans doublon | Oui, pour les copies nettes |
| Niveau | Seulement pour les livres connus |
| Filtre « sous-titres » | Pas encore : chaînes traduites oui, vidéo par vidéo non |
| Cartes de mots arabes | Oui en anglais ; français à faire ; licences à régler |
