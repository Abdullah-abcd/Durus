# Durus, l'expérience 3 (T-033) — 24/12/2026

Suite de `EXPERIENCE-2.md` : ce qui n'est pas nommé ici reste (couleurs, gros boutons, 4 bascules, options d'essai, `En boucle`, carte de l'événement). Améliorations, pas refonte.
« (n) » = demande n de `SES-MOTS.md`, « Retour sur la maquette 2 ». « F-x » = `FAITS-3.md` §x.
Mesures en dp dans la zone utile : **360 × 728** (écran 360 × 800), **320 × 568** (320 × 640). Notation : `360 | 320`.
Durus n'écrit aucun texte religieux : événements, questions, preuves, biographies viennent des listes vérifiées. Aucune image de personne dessinée : les captures de leçons déjà là, sinon un aplat sarcelle.

## 0. Où est chaque demande
| n | Où | Écart, dit simplement |
|---|---|---|
| 1, 2, 3, 4 | §1.1 à 1.4 | aucun |
| 5 | §1.5 | Rangé : appui long sur Réécouter. « Trois boutons ronds, c'était un de trop ; le lent reste à un geste. » |
| 6 | §1.6 | aucun |
| 7 | §2 | aucun ; la règle de YouTube reste ta décision (§12) |
| 8 | §9 | On ne promet ni une durée ni « jamais de question » : Android peut en poser une. |
| 9 | §3.5 | aucun |
| 10, 11 | §3 | La longue se fait par morceaux de 20 min : « une longue chaque jour, sans y passer une heure ». |
| 12, 13 | §6 | aucun |
| 14 | §6.4 | « YouTube ne donne pas le texte de toutes les vidéos. Durus le prend pour ton fil et la suite, et dit quand il n'y en a pas. » |
| 15, 16 | §5.4 | aucun |
| 17 | §5 | Seuils 95 et 80 au lieu de 90/80/50/40 : « ce sont ceux des études ; à 90 % on ne comprend qu'à moitié ». Le chiffre ne s'affiche que s'il est vrai. |
| 18 | §8 | Le partage vers Durus est montré d'abord : « 2 gestes, aucun réglage ». |
| 19 | §4 | Pas de compteur de série : « une série cassée décourage » (F-F1). |
| 20 | §7 | Pas d'IA en direct : « gratuit, immédiat, sans Internet, rien ne sort du téléphone ». |
| 21 | §7.3 | Pas de résumé : la question à laquelle la vidéo répond. « Un résumé enlève l'envie de regarder et peut faire dire au savant ce qu'il n'a pas dit. » |
| 22 | §10 | aucun |
| 23 | tout | — |

## 1. Cartes
### 1.1 Une seule grille, devant et derrière (1, 2, 3)
Deux blocs : celui du haut est accroché en haut, celui du bas en bas. L'espace vide est entre les deux. **Aucune zone ne change de place ni de taille quand on retourne.**

| Zone | y `360` | y `320` | Devant | Derrière |
|---|---|---|---|---|
| A Barre | 0–48 | 0–44 | `✕` · 10 traits + « 3 sur 10 » · `↶` · réglages | pareil |
| B **Mot** | 56–136 | 48–108 | mot arabe voyellé, 48 sp `|` 36 sp, centré | pareil |
| C Sens (réservé) | 136–192 | 108–150 | place gardée, vide (aucun rectangle) | sens 22 sp + « vient de … » 13 sp |
| D **Phrase** | 204–300 | 154–218 | phrase arabe 26 `|` 20 sp, 2 lignes, mot souligné ambre | pareil |
| E Traduction (réservé) | 300–352 | 218–258 | place gardée, vide | traduction 15 `|` 14 sp, 2 lignes |
| F Image + son | bas −236 à −140 | bas −196 à −124 | image 144 × 81 `|` 112 × 63 à gauche (x 16) · `Réécouter` rond 72 `|` 56 au centre du reste · `En boucle` 48 à droite | pareil |
| H Boutons | bas −124 à −60 | bas −116 à −60 | **`Voir le sens`** pleine largeur, haut 64 `|` 56 | `À revoir` (40 % à gauche) · **`Je sais`** (60 % à droite, plein) |
| I Liens | bas −52 à −12 | bas −52 à −12 | vide | `La phrase est fausse` · `Voir dans la leçon` |

- Retourner = fondu de 120 ms dans C, E, I et coupe du bouton H. Aucun glissement, aucune rotation.
- Arabe d'interface : la grille est en miroir (image à droite, `أعرفها` à gauche).

### 1.2 Cas particuliers
| Cas | Règle |
|---|---|
| Phrase longue | Plus de 2 lignes : on montre au plus 9 mots autour du mot nouveau, coupés aux signes de ponctuation si possible, « … » du côté coupé. Appui sur la phrase = feuille avec la phrase entière. Le son reste entier. |
| Traduction longue | 2 lignes puis « … » ; même feuille. |
| Sans image (carte) | Zone F : aplat sarcelle de même taille avec l'icône livre. |
| Bascule `Image` éteinte | La zone image disparaît pour **toutes** les cartes, des deux côtés ; Réécouter passe au centre. |
| Sans phrase (mot seul) | D et E restent vides, sans pastille. Le son, s'il existe, dit le mot. |
| Son seul (bascule `Phrase écrite` éteinte) | Devant, D montre une bande « Écoute » avec l'icône oreille ; derrière, la phrase s'écrit à cette place. |
| 200 % | Mot plafonné à 1,3 ×, image cachée, le bloc du haut défile sous le bloc du bas qui reste fixe. Boutons H : 72 de haut. |
| Hors ligne | Tout marche (§2). `Voir dans la leçon` grisé. |
| Vide | « Touche un mot dans une leçon pour le garder. » + `Voir une leçon` · `Commencer avec 5 mots courants`. |

### 1.3 Aller vite d'une seule main (4)
- Le pouce ne bouge pas : `Voir le sens` puis `Je sais` sont sous le même pouce (côté droit). Deux appuis = une carte sue.
- Appui n'importe où sur B à E = retourner. Derrière : glisser vers `Je sais` ou vers `À revoir` fait pareil que le bouton.
- La carte suivante arrive en 150 ms, son parti. Noter coupe le son en cours.
- **`↶` annule la dernière note** (une seule), sans message.
- 15 mots par jour ou moins : paquets de 10 avec l'écran de fin d'EXPERIENCE-2 (`Terminer` · `Encore 10`). Plus de 15 : **à la suite**, un trait plus épais tous les 10, écran de fin seulement quand tout est vu ou après `✕`.

### 1.4 Séance et fin
Inchangé (EXPERIENCE-2 §1.4) ; « pas de mot nouveau si 10 cartes attendent » ne vaut que jusqu'à 15 par jour.

### 1.5 0,75× : rangé (5)
Le bouton `Lent` quitte la carte. **Appui long sur `Réécouter` = une écoute lente.** Aide montrée une fois, à la 3e carte : « Reste appuyé pour écouter lentement. » Dans la feuille « Ce que montre la carte », sous les 4 bascules inchangées, une ligne : « Vitesse du son : `Normale` · `Lente` ».

### 1.6 Nombre de mots par jour (6)
Réglages, et dernier écran du premier jour :
- Trois grosses tuiles égales (104 × 88 `|` 92 × 80) : **5** « environ 4 min » · **10** « environ 7 min » · **15** « environ 11 min ». 10 choisi par défaut.
- Dessous, un bouton texte avec l'icône curseurs : `Un autre nombre`.
- Feuille « Un autre nombre » : `−` **20** `+` (pas de 5, de 20 à 100), puis deux lignes qui se recalculent : « Bientôt : environ 14 min par jour » · « Dans un an : environ 33 min par jour ». Bouton plein `Choisir 20`. Au-delà de 30 : « Tu peux revenir à 15 quand tu veux. Rien n'est perdu. »
- Une fois choisi : une 4e tuile « 20 » apparaît, choisie ; les trois autres restent, mêmes tailles.
- **Calcul** (F-H, 8 s par carte, hypothèse) : minutes après un mois = N × 0,72 ; après un an = N × 1,65 ; arrondi à la minute. Après 7 jours d'usage, les 8 s sont remplacées par la vraie moyenne de la personne.

## 2. Son téléchargé par défaut (7)
- **Ce qu'on voit : rien.** Le son part à l'arrivée de la carte, sans attente, Internet ou pas. Aucun nuage, aucune roue.
- Carte créée pendant la leçon : le son est copié tout de suite depuis ce qui vient d'être lu (F-A). Sinon il est pris la nuit, en Wi-Fi (§11.1).
- **Pas encore là, Internet présent** : `Réécouter` porte un fin anneau ambre qui se remplit ; le son passe par Internet en attendant. Aucun texte.
- **Pas encore là, sans Internet** : `Réécouter` grisé, icône nuage barré, une ligne dessous : « Le son arrive au prochain Wi-Fi. » La carte se fait en lecture.
- **Échec après 3 essais** : la carte continue par Internet comme aujourd'hui ; rien n'est dit sur la carte. Réglages montre : « Son des cartes : 412 dans le téléphone · 3 en attente · 54 Mo » et la bascule « Seulement en Wi-Fi » (allumée).

## 3. Aujourd'hui = le fil d'aujourd'hui (9, 10, 11)
### 3.1 L'écran (zone utile moins les onglets : 664 `|` 504)
| y `360` | Contenu |
|---|---|
| 0–56 | date + date hégirienne (inchangé) · réglages |
| 56–104 | **« Le fil d'aujourd'hui »** 24 sp · à droite « 1 sur 3 » |
| 104–148 | bande des 7 jours (inchangée) |
| 148–188 | ligne d'événement 40 (ou carte 96 à la première ouverture, §3.5) |
| 188–452 | **les pas**, 88 chacun `|` 72 : à gauche le fil (trait 2 dp + point 20), image 96 × 54 `|` 80 × 45, titre 2 lignes, puis « 6 min · Croyance · badge » |
| 452–492 | `Petit jour · 5 min` (bouton texte, icône feuille) |
| bas −72 à −16 | **bouton plein fixe** : `Commencer · 6 min`, puis `Continuer · 20 min`, puis `Les mots · 4 min` |

- Sous le titre, une ligne : « 3 pas · environ 25 min ».
- Le trait du fil se remplit d'ambre de haut en bas ; un pas fait porte une coche et son titre s'éteint un peu.

### 3.2 Composition (calculable, figée pour la journée à la première ouverture)
Temps du jour **T** choisi le premier jour : `5` · `15` · `30` · `60` min (15 par défaut ; « Temps par jour » dans Réglages).
| Pas | Règle |
|---|---|
| 1 Courte | durée ≤ min(10, T ÷ 3) ; matière la plus aimée, autre que celle du pas 2 ; jamais vue ; un savant pas écouté hier ; la plus facile pour lui (§5.4) ; « On voit le savant » d'abord |
| 2 Longue | la leçon de son plan (livre en cours), sinon une leçon de plus de 20 min de sa matière. Si elle dépasse le temps restant : **un morceau** = T − pas 1 − pas 3, arrondi à 5 min, au moins 10. Écrit « 20 min de la Leçon 2 ». Fait quand ce temps est vu ou la vidéo finie. |
| 3 Mots | cartes dues + nouvelles du jour ; temps = cartes × 8 s |
- Total ≤ T × 1,15. Quatre pas au plus. Jamais une vidéo entière plus longue que T.
- T = 5 : une courte + 5 cartes. Tous les 3 jours, une ligne facultative sous les pas : « 20 min de ta leçon, si tu as le temps » (ne compte pas).
- Pas de plan : le pas 2 prend une vidéo de 10 à 20 min ; un jour sur deux, de plus de 20 min, en morceau.
- Leçon sans texte : le pas 3 prend les cartes dues ; aucune : pas de pas 3.

### 3.3 Fin nette
Après le dernier pas, écran plein : coche ambre qui se dessine (600 ms), **« Le fil d'aujourd'hui est fini. »**, trois lignes (« 2 leçons · 26 min · 4 mots nouveaux »), le point du jour qui se remplit. `Terminer` (plein) · `Encore une leçon` (texte).
De retour sur Aujourd'hui : les pas cochés, le titre devient « Fini pour aujourd'hui », le bouton plein devient un bouton de surface `Explorer`. Rien de neuf ne se rajoute.

### 3.4 Ajouter au fil, sans déranger (11)
- Sous toute vidéo, l'icône `Prévoir` devient **`Au fil`** ; elle ouvre la feuille « Quand ? » existante (Aujourd'hui, Demain, …).
- Ajouté pour aujourd'hui : rangé sous un petit titre « En plus », après les pas ; ne compte pas pour finir.
- **Une seule proposition par jour**, à la fin d'une vidéo du fil, sous le bouton du pas suivant : une ligne avec image, « Pour demain ? » et `+ Demain`. Jamais de fenêtre, jamais sur Aujourd'hui.

### 3.5 Événement du jour (9)
- Première ouverture : la carte actuelle (une vidéo, une croix), inchangée.
- **Après la croix, et à chaque retour de la journée** : une ligne ambre clair de 40, icône croissant, « Jours blancs · aujourd'hui ». Appui = la carte revient.
- **Avant** : la même ligne dès 3 jours avant (« dans 3 jours », « demain »). À l'appui, feuille avec la bascule `Me le rappeler la veille` : notification à l'heure du rappel, texte « Jours blancs · demain ». Rien d'autre.

### 3.6 États
| État | Ce qu'on voit |
|---|---|
| Premier jour | 3 questions (langue, temps par jour, matières), puis un fil de 2 pas : une courte + « 5 mots courants » |
| Hors ligne | ligne « Sans Internet. » ; les pas préparés (§11.1) marchent ; les autres sont grisés avec le nuage barré |
| Vide, sans Internet | « Le fil a besoin d'Internet une fois. » + `Mes téléchargements` |
| 200 % | image cachée, bouton 72 de haut |

## 4. Revenir chaque jour (19)
| Choix | Pourquoi (F-F) |
|---|---|
| **Pas de compteur de série** | une série cassée fait moins revenir (1) ; un compteur pousse au minimum (3) |
| **Calendrier du mois** dans Mon fil : cases de 40 `|` 36, trois tons : vide = même ton que les jours à venir, ambre clair = petit jour, ambre plein = fil fini | montrer ce qui est fait motive ; un trou neutre ne punit pas |
| Au-dessus : « 4 jours cette semaine » et trois totaux qui ne baissent jamais : « 37 jours · 212 mots · 18 h » | (1), (7) |
| Une semaine de 5 jours ou plus porte une petite étoile ; 2 jours libres par semaine, sans rien demander | jokers prévus d'avance : 55 % reviennent contre 37 % (6) |
| **`Petit jour · 5 min`** toujours visible : une courte + 5 cartes ; il colore la case | petit objectif séparé : +3,3 % (4) |
| **Un seul rappel**, heure choisie le premier soir (`7 h` · `13 h` · `20 h` · `Autre` · `Pas de rappel`) ; texte : « Ton fil : 15 min · Leçon 3 de Kitâb at-Tawhîd » | rappel personnalisé : +3,8 points (2) |
- Rappel jamais envoyé si le fil est fini. Ignoré 3 jours : un tous les 3 jours. Ignoré 10 jours : il s'arrête seul.
- **Retour après 3 jours ou plus** (essai : 10 jours) : titre « Bon retour. », sous-titre « On reprend doucement. », le fil est un petit jour, avec le lien `Le fil complet`. Cartes : 10 au plus, les autres attendent sans être comptées. Aucun mot sur les jours passés.
- Carte de chaleur seule : aucune preuve (F-F8) ; gardée car demandée, et elle ne montre que du positif.

## 5. Difficulté : le badge (15, 16, 17)
### 5.1 Calcul
Part = mots connus ÷ mots **reconnus**, répétitions comptées, sans noms propres (F-C). Le badge existe seulement si : le texte de la vidéo est dans le téléphone, au moins 150 mots, et au moins 85 % des mots reconnus.
### 5.2 Ce qu'on voit
| Part | Badge (pastille 24 de haut : point de couleur + chiffre) | Texte à l'appui |
|---|---|---|
| ≥ 90 % | vert « 96 % » | « Facile pour toi » |
| 75 à 89 % | orange « 87 % » | « Avec les sous-titres » |
| < 75 % | rouge doux « 62 % » | « Avec la traduction » |

Seuils suivis de son exemple : vert à partir de 90 % (et non 95), orange de 75 à 89, rouge doux en dessous.

- Appui = feuille honnête : « 87 % des mots de cette leçon sont dans tes mots connus. Compté sur 1 240 mots. 9 % n'ont pas été reconnus et ne comptent pas. »
- **Le chiffre se cache** (pas de badge du tout, jamais un chiffre deviné d'après le titre) : pas de texte, texte trop court, moins de 85 % reconnus.
- **Moins de 300 mots connus** : aucun badge, tout serait rouge. À la place, le fil et les listes sont déjà triés « le plus facile pour toi », sans chiffre.
### 5.3 Où
Sur les pas du fil, « La suite », les vidéos déjà ouvertes et celles préparées la nuit (5 à 10 par jour, F-C).
### 5.4 Effet
- **Recommandations** (fil, tirage, sous la vidéo) : le thème d'abord ; dans le thème : vert, orange, sans badge, puis rouge seulement s'il n'y a rien d'autre.
- **Recherche** : rien n'est écarté. Ordre : ce qui répond le mieux ; à égalité, le plus facile d'abord. Filtre dans « Affiner » : `Facile pour moi`.

## 6. Lecteur et sous-titres (12, 13, 14)
1. **Mot vert** (texte vert + fond vert très clair, coins 6) = déjà dans tes mots, pris seul ou par toi. Appui = sens + `Retirer`.
2. **Tout autre mot** : appui = feuille avec le sens vérifié + bouton plein **`Ajouter à mes mots`** ; le mot devient vert aussitôt. Sans sens vérifié : « Pas encore de sens vérifié pour ce mot. », pas de bouton.
3. Aide, une seule fois, sous le texte : « Vert : déjà dans tes mots. Touche un autre mot pour l'ajouter. »
4. **Bouton sous-titres** → feuille à deux bascules : `Arabe` · `Français` (la langue de l'appli). Quatre états : les deux, arabe seul, français seul, rien. Appli en arabe : une seule bascule.
5. Place fixe sous la vidéo : ligne arabe 22 sp, ligne traduite 15 sp. Une ligne éteinte laisse sa place vide : la vidéo ne saute pas.
6. **Réglages → Langue** : `Français` · `English` · `العربية`. Tout suit : interface, titres, traduction, sens de lecture.
### 6.4 Vidéo sans texte
Sous la vidéo, une pastille : « Pas de texte pour cette leçon. » Pas de mots à toucher, pas de badge, pas de pas « mots de cette leçon ». Le téléphone note le cas (mesure F-C).

## 7. Recherche (20, 21)
### 7.1 Taper une phrase
Champ : « Écris ta question ou un sujet ». Tout se passe dans le téléphone (F-D) : mots vides enlevés, mots élargis par la table fr/en/ar relue.
### 7.2 Les résultats disent pourquoi
- Sous le champ : **« Compris : `jeûne ✕` `Hajj ✕` »**. Enlever une pastille relance.
- Section 1 : « Parle des deux : jeûne + Hajj ». Section 2 : « Parle de : jeûne ». Section 3 : « Parle de : Hajj ».
- Chaque ligne : image, titre avec **les mots trouvés surlignés en ambre clair**, savant, durée, badge s'il existe.
- Rien : « Rien trouvé pour ces mots. » + `Essayer avec un seul mot` ; la barre des matières reste.
### 7.3 La question, pas le résumé
Sous le titre, une ligne en italique, icône point d'interrogation : la **question à laquelle la vidéo répond**, sans la réponse. Elle vient du titre, préparée et relue à l'avance ; si le titre ne la dit pas : pas de ligne. La même ligne est montrée 3 secondes avant le début de la vidéo (une question posée avant aide à retenir : 76 % contre 67 %, F-E). Chapitres : seulement ceux de la chaîne.

## 8. Liens reçus (18)
| Cas | Ce qu'on voit |
|---|---|
| Vidéo dans Durus | le lecteur, directement |
| **Pas dans Durus** | feuille : icône bouclier vide, **« Cette vidéo n'est pas dans Durus. »**, « Sa chaîne n'est pas dans la liste vérifiée, ou la vidéo est trop récente. » Boutons : `Fermer` (plein) · **`Ouvrir quand même`** (contour). Ouverte, elle garde un bandeau fixe « Hors de Durus · non vérifiée », sans recommandations ni mots. |
| Pas une vidéo (chaîne, liste) | « Durus ouvre seulement les vidéos. » + `Fermer` |
| Hors ligne | « Sans Internet. Le lien est gardé pour plus tard. » (rangé dans Mon fil) |
**Aide** (Réglages → « Ouvrir les liens YouTube »), deux cartes :
1. « Le plus simple : Partager → Durus », deux petits dessins, « Aucun réglage ».
2. « Toujours avec Durus » : 3 étapes dessinées + bouton `Ouvrir le réglage` ; si YouTube est installé, une étape de plus. Quand Android dit que c'est fait : « Réglé » avec une coche.
Après le premier lien partagé, une ligne discrète en bas du lecteur, une fois : « Ouvrir ces liens directement ? » → cette aide.

## 9. Fenêtre de mise à jour (8)
Feuille basse, à l'ouverture, quand le fichier est déjà dans le téléphone :
- Titre : **« Une nouvelle version est prête »**
- Trois lignes à icône : « Un seul bouton. » · « Tes cartes et ton fil restent. » · « Durus se ferme un instant et se rouvre seul. » (sans la permission d'affichage : « …, puis touche la notification. »)
- Une ligne « Nouveau : … » (une phrase des notes de version).
- `Mettre à jour` (plein) · `Plus tard`.
- Toute première fois : « Android demande une autorisation, une seule fois. »
- Après : message bref « Durus est à jour. »
**Elle n'apparaît pas** : pendant une vidéo, pendant les cartes, pendant le premier jour, quand l'appli s'ouvre par un lien ou un rappel, ni dans les 24 h après `Plus tard` (il reste le point sur les réglages). Elle attend le prochain retour sur Aujourd'hui.

## 10. Savant (22)
Sous le nom, trois onglets : **`Leçons` · `Vie` · `Fiabilité`**. « Pourquoi lui faire confiance » quitte la page principale : les preuves sont derrière l'onglet.
### 10.1 Fiabilité
- En tête : le niveau donné par le projet Savants (son texte, tel quel) et « 12 éloges · 2 critiques · 2 réponses ».
- Pastilles : `Tout` · `Éloges` · `Critiques et réponses`. Tri : `Les plus forts d'abord` · `Par date`.
- **Une carte par citation**, même forme pour un éloge et une critique (bord gris, jamais de rouge) : étiquette (« Éloge », « Critique ») · auteur et qui il est (une ligne) · date · texte arabe avec **le passage important surligné en ambre clair** · traduction surlignée pareil · ligne « Contexte » · `Voir la source` avec le nom du site.
- La **réponse** est accrochée sous sa critique, en retrait, reliée par un trait. Sans réponse reçue : « Réponse : non trouvée à ce jour. »
- En bas, repliés : `À ne pas confondre avec` · `Non confirmé` · `Où on a cherché`.
### 10.2 Vie
- « Ses maîtres » : liste (nom, ce qu'il a étudié, années, niveau du maître s'il est connu du projet).
- **Frise en traits parallèles** : le temps va de gauche à droite sur 328 `|` 288 de large, toute la vie tient sans défiler. Une rangée de 44 par maître, institut ou métier : le nom au-dessus, le trait (haut 10) dessous. Trois groupes de couleur : Études (sarcelle), Instituts (ambre), Métiers (encre). En haut, une rangée « Vie » avec des losanges (naissance, voyages, décès).
- **Toucher un trait ou un losange** = feuille : dates, lieu, détail, `Voir la source`.
- Date de début ou de fin inconnue : le trait finit en pointillé. Aucune date : rangé sous « Dates inconnues », sans trait. **Rien n'est jamais deviné.**
### 10.3 États
Rien reçu : « Preuves en cours de vérification. », onglets `Vie` et `Fiabilité` grisés. Hors ligne : tout se lit, `Voir la source` grisé. 200 % : frise remplacée par la liste datée. Étiquette « Exemple » dans la maquette tant que les vraies données manquent.

## 11. Trois idées en plus, et ce qu'on enlève
1. **Le fil se prépare la nuit.** En Wi-Fi et en charge, Durus prépare demain : la courte téléchargée, les textes (donc le badge juste), le son des cartes. Le matin, une ligne sous le titre : « Prêt · marche sans Internet ».
2. **Mes questions.** Chaque phrase cherchée peut être gardée (`Garder cette question`). Quand une nouvelle vidéo y répond, elle est proposée comme « Pour demain ? » (§3.4) avec « Répond à ta question ».
3. **Le pas suivant sur l'écran d'accueil du téléphone.** Un petit widget : le titre du pas, sa durée, un bouton. Un rappel qui ne sonne pas.

**On enlève** : le bouton `Lent` de la carte (appui long) · `Autre chose` et `Prévoir` sur Aujourd'hui (une seule chose à finir) · le son « Par Internet » comme marche normale · la carte « Ce soir » de l'onglet Mots (c'est le pas 3 ; `Réviser` reste) · les points « Pourquoi lui faire confiance » sur la page du savant (onglet) · tout résumé · tout compteur de série ou nombre « en retard » · le badge des débutants.

## 12. Maquette : ordre, essais, incertitudes
### 12.1 Changements, dans l'ordre
1. Carte §1.1 à 1.5. 2. Mots par jour §1.6. 3. Son §2. 4. Aujourd'hui en fil §3.1 à 3.4. 5. Événement §3.5. 6. Mon fil §4. 7. Badge §5. 8. Lecteur §6. 9. Recherche §7. 10. Liens §8. 11. Mise à jour §9. 12. Savant §10. 13. Idées §11.
Puis chaque écran en sombre, hors ligne, 200 %, 320 × 640, anglais et arabe ; captures.

### 12.2 Essais à ajouter dans ses options
`Carte : phrase longue` · `sans image` · `mot seul` · `son seul` — `50 mots par jour` — `Débutant (40 mots connus)` — `Fil fini` — `Petit jour` — `Retour après 10 jours` — `Jours blancs dans 3 jours` — `Sans Internet` — `Mise à jour prête` — `Lien reçu : dans Durus` · `pas dans Durus` — `Vidéo sans texte` — `Savant sans données` — `Petit écran` — `English` · `العربية`.

### 12.3 Phrases clés en trois langues
| Français | English | العربية |
|---|---|---|
| Le fil d'aujourd'hui | Today's thread | خيط اليوم |
| Le fil d'aujourd'hui est fini. | Today's thread is done. | اكتمل خيط اليوم. |
| Petit jour · 5 min | Short day · 5 min | يوم قصير · 5 دقائق |
| Voir le sens | Show meaning | أظهر المعنى |
| À revoir · Je sais | Again · I know it | للمراجعة · أعرفها |
| Ajouter à mes mots | Add to my words | أضف إلى كلماتي |
| Bon retour. | Welcome back. | مرحبًا بعودتك. |
| Cette vidéo n'est pas dans Durus. | This video is not in Durus. | هذا المقطع ليس في دروس. |
| Ouvrir quand même | Open anyway | افتح على أي حال |
| Une nouvelle version est prête | A new version is ready | نسخة جديدة جاهزة |
| Voir la source | See the source | عرض المصدر |
L'arabe d'interface est à faire relire par un arabophone avant l'appli.

### 12.4 Ce qui reste incertain
- **Tous les chiffres de dessin** (tailles, 9 mots, 150 mots, 300 mots connus, 3 jours, morceaux de 20 min) : à essayer, non mesurés.
- **8 s par carte** : hypothèse ; les minutes affichées en dépendent.
- **Copie du son depuis ce qui vient d'être lu, coupe exacte** : jamais essayé sur téléphone (F-A).
- **Télécharger, même 5 secondes, est interdit par les conditions de YouTube** : sa décision (F-A).
- **Part des vidéos avec texte arabe** : inconnue ; si elle est basse, badges et mots verts seront rares.
- **Seuils 95/80** : mesurés en anglais ; pour l'arabe, non confirmé.
- **Table de mots liés, sujets et questions par vidéo** : n'existent pas encore ; les ranger avec une IA coûte environ 4 $, avec son accord.
- **`Ouvrir quand même`** : j'ouvre dans Durus avec un bandeau ; il veut peut-être l'ouvrir dans YouTube, ou le bloquer pour les enfants.
- **Données Fiabilité et Vie** : format à convenir avec le fil « Prouver chaque savant » ; beaucoup de dates manqueront.
- **Main gauche** : réglage miroir non dessiné.
- Rien de tout cela n'a été vu sur un vrai téléphone.
