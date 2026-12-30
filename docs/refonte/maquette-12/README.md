# Maquette 16, la nature (`fonds`)
`fonds.js` et `fonds.css` (à publier) : 12 paysages calculés en direct et leurs sons ; le mode d'emploi est en tête de `fonds.js`. 13 images de `img/` sont maintenant tirées de ces scènes : `IMAGES=1 node essai-fonds.js` les refait ; ne plus lancer `dessins.js` sur elles (dattes, the, livres, dunes, dunes-nuit, pierres, monts, pic, route, lac, mer, eau, lac-rose). Essai : `node essai-fonds.js [captures]`.

# Maquette 15, la leçon (`lot-e`)
`lot-e` tient la voix, les sous-titres (`PAGES` : deux lignes et leur traduction), « D'avance » (`ligne`, `pos` : la même horloge dans l'essai et dans la leçon), l'écran nu, les paysages dessinés, le visuel et la correction d'un mot. Simulé : son et minutage. Dans « D'avance », la voix est celle du téléphone, si elle est arabe et sans Internet.

# Maquette 14 (« apaisé », T-052)
Son avis : `../SES-MOTS-10-maquette.md`. Le découpage : `LOTS2.md`. Le nouveau « Parler, Coran, invocations, prière, preuves » est dans `lot-d` ; tout le reste a été allégé dans `app`, `lot-a`, `lot-b`, `lot-c`.
- **Leçon** : trois boutons (−15, lecture, +15), cœur et merci petits, le reste sous « … » (`F.plus`). Sous-titre : deux lignes au plus, qui suivent la voix. Mots nouveaux : 3 au plus par vidéo, les plus fréquents, jamais un rare. `.bravop` (la phrase) et `.bravoc` (le cours) partent seuls.
- **Accueil** : semaine, gros bouton, « Que 3 minutes ? », prière (heures d'exemple), parler arabe. **Shorts** partout, **Pause** 10 ou 30 min (a remplacé « Je mange » et « Juste écouter »). Portrait, `large` en option. Icône et couleur (`F.icone`).
- **Test** : une phrase, finit par une facile. Fin d'étape : l'animation attend la classe `pret`. **Question du soir** : mini-jeu ; « Au hasard » choisit qui commence (ni mise ni gain).
- Exemples à remplacer : phrases des sous-titres, fréquence des mots, heures de prière. Le vrai minutage mot à mot demande une vraie transcription.
- Attention : ne jamais nommer une classe `ar` (elle met l'écran à l'envers) ; `essai.js` le vérifie.
- Essais : `VITE=1 node essai.js [captures]`, `node essai-ecran.js`, `node essai-micro.js`.

## Avant : maquette 13 (« la dernière »)
Son avis : `../SES-MOTS-9-maquette.md`. Les nouveautés sont dans `lot-a` (apprendre), `lot-b` (arriver, famille), `lot-c` (regarder, explorer), branchés par `window.LOTS` (voir `LOTS.md`) ; publier aussi `lot-*.js` et `lot-*.css`.

## Avant : version 4 : ses deux retours du 29/12 appliqués (T-050)
Un comparateur (`durus-look-v3`) : « Ce qui a changé » (26 tuiles ; en haut le plus récent, « Nouveau 1 » à « Nouveau 14 », puis « Avant »), 1 choix qui reste (longues listes), puis « Mon appli » entière, Valider ou Il manque. Pour ajouter un lot : mettre les nouvelles lignes en tête de `NEUFS` avec `n: 1` et retirer `n` des anciennes. Réglé, ne plus demander : nuit, un gros bouton, la montée, 5 onglets, les 5 idées, paysage et savant ensemble.
- `app.js`, `app.css` : l'appli, dessinée d'après `{liste}`. `choix.js` : le comparateur et l'envoi. `donnees.js` : écrit par `python3 generer.py` ; ne pas le modifier à la main. `micro.js` : parti de la maquette 11, les appels qui gardent et réveillent n'ont pas changé.
- **Le jour est retiré** (« on dirait des couleurs inversées ») : une seule lumière, la nuit. Les images `img/*-j.webp` ne servent plus, ne pas les publier.
- Lot 2 du 29/12 : `arrivee` (vidéo, vrai prénom et rôle, « Juste ta famille ») ; `wa` (dans Durus pour un proche, ou lien YouTube simple) ; `recues` (chat compris, une carte par personne, points, glisser) ; `ens` (la plus aimée passe lundi ; à égalité, la première proposée) ; `phrases` ; marques de la famille sur la barre ; savant derrière sa voix (`opt.savant`) ; `motChoisi` (le plus dur pas encore connu) ; `SORTE` (un fond par sorte de carte) ; `LIVRES` (un long livre : 6 étapes de 20 min au plus par chapitre, une leçon jamais coupée entre deux chapitres) ; glisser du doigt sur toutes les barres, ± 10 s dans un passage.
- Deux fonctions neuves : « Que 3 minutes ? » (`troismin`, `fini3` : la vraie leçon avance de 3 min, une carte, journée réussie) et « La question du soir » (`soir` : cartes déjà dans le dépôt, avec leur source).
- Retour raté au micro : « Pas envoyé » et ses mots reviennent, même page rechargée. Les messages courts (`poseDit`) et ceux du micro (`--avis`) ne cachent jamais un titre.
- `node dessins.js [noms]` : dessine toutes les images de `img/` (nuit `x.webp` ; jour `x-j.webp`, plus utilisé), sauf le portrait. Tout est tracé, aucun être vivant.
- 5 onglets : Aujourd'hui, Sentier, Coran, Explorer, Famille. L'onglet Shorts est parti : on tombe sur un short dans Explorer, puis ça continue. Les cartes sont une étape d'Aujourd'hui.
- Publier `index.html app.css app.js choix.js donnees.js micro.js f/ img/`, avec les capacités `db`, `comments`, `dictation`. Retirer les anciens `img/cuir-*`, `img/lac-jour.webp`, `img/livres-4.webp`, `f/ruqaa.woff2`.
- Base : `choix/<id>` (type `validation` ou `partiel`, avec `choix`, `vus`, `reste` ; réveille Claude), `choix/encours-<appareil>` (à chaque choix, ne réveille personne), `retours/<id>` (micro).
- Envoyer un moment (`moment`) : « Envoyer 3 min » dans le lecteur, puis la personne (2 appuis). Chez elle : carte « Pour toi » sans la longueur totale, passage de 3 min, puis « Continuer la leçon ».
- Réagir (`reac`) : cœur, BarakAllahu fik, voix, posés à la seconde ; l’autre les voit à ce moment. Ni compteur ni classement. En démonstration, la barre « Toi / Chez Mère » montre les deux côtés.
- Chat : carte d’explication épinglée en bas jusqu’à la croix. WhatsApp : message et lien simulés ; le vrai lien profond (ouvrir le moment sans l’appli, puis rejoindre) reste à faire. Rien sur les forfaits.
- Marques de réaction : jamais superposées (la place est un peu décalée), un appui les rejoue.
- Simulé : son, vidéos, réponses de la famille, mise à jour, moments « dans la vidéo » des cartes. Les sous-titres sont les phrases des cartes, marqués « d'exemple ». Invocations, sens et explication du Coran : lignes grises « Texte avec sa source, à venir », jamais un texte de mémoire.
- Essais : `node essai.js [captures]` (3 tailles, tous les boutons des 8 mélanges ; `TAILLE=320` pour une seule, `VITE=1` sans les mélanges ni 430, `SUITE=1` seulement les fonctions du 29/12) et `node essai-micro.js`. Captures dans /tmp/m12.
- Retour du 29/12 à 17:05, lot 1 : texte du micro en direct dans la barre du haut (option `bande` de `micro.js`, mise en place par `choix.js` ; chaque écran ouvert s'écrit entre crochets), bouton plein écran ; arabe plus grand que le français, pas de mot seul (vérifié par `essai.js`) ; carte : réécouter au centre ; « Envoyer 3 min » : frise, ±30 s, sous-titre d'exemple, 1, 2, 3 ou 5 min. `micro.js` n'est plus la copie exacte de la maquette 11 (affichage seulement).
