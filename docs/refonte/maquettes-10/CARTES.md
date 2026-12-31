# T-041 — 10 layouts de carte (sombre, 360×740)

Rien n'est codé ni rendu : les px sont à vérifier dans la maquette avec la vraie police arabe. Textes d'exemple : ceux de la maquette 4, aucun inventé.

## Commun aux 10
- **Couleurs** : fond #0F1214, surface #181D21, trait #2A3137, blanc #F1F3F4, gris #A3ADB5, gris faible #77828B, vert #4ADE80. Ni blanc pur ni noir pur (éblouit sur sombre).
- **Texte** : arabe Noto Naskh, interligne 1.7, jamais < 20. Français interligne 1.4, jamais < 14. Marges 20.
- **Vert** = mot visé aux 4 endroits (mot, traduction, dans la phrase, dans sa traduction), réglable.
- **Haut** (y 0-28) : barre 3 px + « 7/20 » 12 gris faible à droite.
- **Devant** : la question seule, toucher n'importe où retourne. Chercher avant de voir fixe mieux que relire.
- **Bas du dos** (y 660-724, zone du pouce) : « À revoir » à gauche (154×56, contour, gris), « Je sais » à droite (154×56, fond vert, texte sombre 16 gras), rayon 16.
- **Son** : haut-parleur 40 (zone 48) à gauche de la phrase = phrase ; toucher le mot = mot.
- **Note** : toujours en dernier. Surface, trait vertical vert 3 px, « Note » 12 vert, texte 14 gris faible.
- **Nouvelle carte** : fond #13202B, « Nouveau » 12 vert en haut à gauche, dos montré tout de suite (on ne peut pas se rappeler ce qu'on n'a jamais vu), un seul bouton « Suivant » 320×56. Mot, traduction, traduction de la phrase apparaissent l'un après l'autre, puis la phrase est lue 2 fois.
- **6 conditions** : devant = question + 6 cases numérotées vides (savoir combien chercher aide à se vérifier) ; au dos elles se remplissent à la même place, en deux paquets de 3 séparés de 12. Ligne = français 15 blanc + arabe 20 gris dessous, pas de 58 → 360 px, tient sans défiler. Si trop long : 14 px, puis 2 cartes.
- **Citation exacte** : arabe 22 blanc, français 15 gris italique dessous, trait vertical gris 3 px à droite, source 12 gris faible en bas à droite ; « Source » = petit texte souligné. Pas exacte → texte normal, sans guillemets.
- **Ajout 1, sans image** : jamais de trou, le texte remonte. **Ajout 2, phrase de 3 lignes ou plus** : 24 → 22 → 20, puis la note se replie en une ligne.

## 1. Fidèle
Son Anki, nettoyé : une colonne centrée, image en haut.
- **Devant** : image 360×170 (y 28), mot 48 vert centré (y 260).
- **Dos** : image 360×150 · mot 40 vert · traduction 15 gris · trait 32×2 (20 autour) · phrase 24 blanc centrée · traduction 15 gris · note 320 · boutons.
- **6** : sans image, question 18 centrée, liste centrée.
- **Sans note** : image à 170, blocs descendus de 20.
- **Nouvelle** : commun, image dès le début.
- **Citation** : remplace le groupe phrase.

## 2. Fil
Son idée d'ordre de lecture : haut → bas sans retour, sur un rail à gauche.
- Rail : trait 2 px à x 20, un point 8 px par élément, texte à x 40.
- **Devant** : mot 44 vert (y 120), un seul point.
- **Dos** : mot 44 vert · traduction 16 gris · (28) traduction de la phrase 16 blanc · phrase 24 blanc · note.
- **6** : les points du rail portent les numéros 1 à 6.
- **Sans note** : rail fini par un point plein après la phrase.
- **Nouvelle** : les points s'allument au rythme du son.
- **Citation** : guillemet à la place du point, source au bout du rail à droite.

## 3. Deux blocs
Deux boîtes nettes ; devant, les mêmes boîtes vides : rien ne bouge au retour.
- **Devant** : boîte A 320×150 (y 60), mot 44 vert centré ; boîte B 320×190 (y 240), contour pointillé, vide.
- **Dos** : A = mot 40 vert + traduction 15 gris. Écart 30. B = phrase 24 · trait 1 px · traduction 15. Note sous B, sans boîte (y 460).
- **6** : A = question (320×90) ; B étirée 320×420, 6 lignes séparées par un trait.
- **Sans note** : B centrée dans la place libre.
- **Nouvelle** : bord vert 1 px sur A et B.
- **Citation** : B devient la citation, source dans son coin bas-droit.

## 4. Carré
Un carré 312×312 au centre (y 190), le reste vide : l'œil ne bouge pas.
- **Devant** : carré surface rayon 24, mot 48 vert centré.
- **Dos** : dans le carré : mot 32 vert · traduction 14 gris · trait · phrase 22 · traduction 14. Note sous le carré (y 520).
- **6** : faiblesse : question 17 au-dessus, carré allongé à 312×456.
- **Sans note** : rien sous le carré.
- **Nouvelle** : carré bord vert.
- **Citation** : seule dans le carré, source dessous à droite.

## 5. Affiche
Plein écran, aucune boîte : typo géante et vide.
- **Devant** : mot 72 vert centré (y 300).
- **Dos** : mot 56 vert à droite (y 70) · traduction 18 gris à droite · vide 60 · phrase 28 blanc · traduction 16 gris · note en une ligne 14 sans boîte. Boutons = bande 360×72 coupée en deux, sans rayon.
- **6** : grand « 6 » 72 gris faible en haut à droite, liste français 16 / arabe 20, pas de 60.
- **Sans note** : le vide grandit.
- **Nouvelle** : mot seul 1 s, puis le reste.
- **Citation** : arabe 28 centré entre deux traits fins, source dessous à droite.

## 6. Rideau
La question reste en haut, la réponse monte du bas : on ne perd jamais la question des yeux.
- **Devant** : zone haute 360×250, mot 48 vert centré ; en bas poignée 40×4 + « Voir » 12 (y 620).
- **Dos** : zone haute inchangée ; panneau surface (y 280 → 740, rayon haut 24) : traduction du mot 20 blanc · trait · phrase 24 · traduction 15 · note · boutons dans le panneau.
- **6** : zone haute 110 (question 17), panneau dès y 130.
- **Sans note** : panneau plus bas (y 380), mot recentré.
- **Nouvelle** : panneau déjà ouvert.
- **Citation** : dans le panneau, source au-dessus des boutons à droite.

## 7. Contexte
La phrase d'abord : on devine le mot vert dans sa phrase (un mot se retient mieux en situation).
- **Devant** : phrase 26 blanc centrée (y 220), mot en vert, haut-parleur dessous.
- **Dos** : phrase à la même place · traduction 15 gris · (32) bande surface 320×72 : mot 32 vert à droite, traduction 18 blanc à gauche · note.
- **6** : devant = question ; dos = 6 bandes 320×56, écart 4, français 14 à gauche, arabe 20 à droite sur la même ligne.
- **Sans note** : la bande du mot descend près des boutons.
- **Nouvelle** : ordre commun (mot d'abord), puis la phrase.
- **Citation** : jamais de trou à deviner dans une citation ; affichée entière au dos.

## 8. Pouce
Tout le texte dans la moitié basse, près du pouce ; le haut = image ou vide calme.
- **Devant** : image 360×300 ; mot 48 vert à gauche (y 470).
- **Dos** : image 360×200 · mot 36 vert à droite et traduction 15 gris à gauche, même ligne (y 240) · trait 320 · phrase 22 · traduction 15 · note · boutons.
- **6** : sans image, liste dès y 150.
- **Sans note** : image à 300.
- **Nouvelle** : « Nouveau » posé sur l'image.
- **Citation** : sous l'image, source à droite.

## 9. Tuiles
Mosaïque : chaque info a sa tuile, toujours au même endroit.
- **Devant** : tuile mot 320×200 (y 50), mot 48 vert ; les autres tuiles éteintes (#14181B).
- **Dos** (écart 16) : rangée 1 : tuile mot 152×120 à droite (34 vert) + tuile traduction 152×120 à gauche (18 blanc) ; rangée 2 : tuile phrase 320×170 (phrase 22, traduction 14) ; rangée 3 : tuile note 320×90.
- **6** : question 17, puis grille 2×3 de tuiles 152×116 : n° 12, français 14 (2 lignes), arabe 20.
- **Sans note** : tuile phrase 320×276, phrase 26.
- **Nouvelle** : les tuiles s'allument une à une.
- **Citation** : tuile pleine largeur, source dans son coin.

## 10. Sous-titre
Deux choses à l'écran, pas plus ; la phrase passe en bas comme un sous-titre pendant qu'elle est lue.
- **Devant** : mot 64 vert centré (y 280).
- **Dos** : mot 56 vert (y 200) · traduction 20 blanc (y 290) · bande y 500-620 : phrase 22 blanc, le mot lu s'éclaire avec la voix, traduction 14 gris. Note = pastille « Note » 12 vert qui s'ouvre au toucher (seul layout où elle est cachée).
- **6** : liste commune, pas de sous-titre.
- **Sans note** : pas de pastille.
- **Nouvelle** : commun.
- **Citation** : au centre à la place du mot, 26, sans sous-titre.

## Mon avis
- À tester en premier : 3 (rien ne bouge), 6 (question toujours visible), 2 (son ordre de lecture), avec 1 comme repère.
- Risques : 4 serre trop les 6 conditions ; 7 et 10 s'écartent de ses règles (mot en gros, note visible) ; 5 a des boutons plus bas que la zone commune.
- Mots et science : un seul format suffit dans 1, 2, 3, 6, 9.
