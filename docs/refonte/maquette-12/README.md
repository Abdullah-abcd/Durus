# Maquette 12, version 3 : son retour du 29/12 appliqué (T-050)
Un comparateur (`durus-look-v3`) : « Ce qui a changé » (18 tuiles, les 5 « Nouveau » en premier puis « Recommander », un appui montre le vrai écran), 2 choix (longues listes ligne par ligne ou d'un coup ; leçon sans image : paysage ou savant), puis « Mon appli » entière, Valider ou Il manque. Réglé, ne plus demander : nuit, un gros bouton, la montée, 5 onglets, les 5 idées.
- `app.js`, `app.css` : l'appli, dessinée d'après `{couleur, liste, ecoute}`. `choix.js` : le comparateur et l'envoi. `donnees.js` : écrit par `python3 generer.py` ; ne pas le modifier à la main. `micro.js` : copie exacte de la maquette 11.
- `node dessins.js [noms]` : dessine toutes les images de `img/` (nuit `x.webp`, jour `x-j.webp`), sauf le portrait. Tout est tracé, aucun être vivant.
- 5 onglets : Aujourd'hui, Sentier, Coran, Explorer, Famille. L'onglet Shorts est parti : on tombe sur un short dans Explorer, puis ça continue. Les cartes sont une étape d'Aujourd'hui.
- Publier `index.html app.css app.js choix.js donnees.js micro.js f/ img/`, avec les capacités `db`, `comments`, `dictation`. Retirer les anciens `img/cuir-*`, `img/lac-jour.webp`, `img/livres-4.webp`, `f/ruqaa.woff2`.
- Base : `choix/<id>` (type `validation` ou `partiel`, avec `choix`, `vus`, `reste` ; réveille Claude), `choix/encours-<appareil>` (à chaque choix, ne réveille personne), `retours/<id>` (micro).
- Envoyer un moment (`moment`) : « Envoyer 3 min » dans le lecteur, puis la personne (2 appuis). Chez elle : carte « Pour toi » sans la longueur totale, passage de 3 min, puis « Continuer la leçon ».
- Réagir (`reac`) : cœur, BarakAllahu fik, voix, posés à la seconde ; l’autre les voit à ce moment. Ni compteur ni classement. En démonstration, la barre « Toi / Chez Mère » montre les deux côtés.
- Vidéos reçues (`recues`, depuis Famille) : une seule en grand, le reste attend ; vues et aimées en dessous ; ni pastille rouge ni classement. Une vidéo est « vue » quand elle finit ou reçoit un cœur.
- Chat : carte d’explication épinglée en bas jusqu’à la croix. WhatsApp : depuis « Envoyer 3 min », message et lien simulés ; le vrai lien profond reste à faire. Rien sur les forfaits.
- Marques de réaction : jamais superposées (la place est un peu décalée), un appui les rejoue.
- Simulé : son, vidéos, réponses de la famille, mise à jour, moments « dans la vidéo » des cartes. Les sous-titres sont les phrases des cartes, marqués « d'exemple ». Invocations, sens et explication du Coran : lignes grises « Texte avec sa source, à venir », jamais un texte de mémoire.
- Essais : `node essai.js [captures]` (3 tailles, tous les boutons des 8 mélanges ; `TAILLE=320` pour une seule, `VITE=1` sans les mélanges) et `node essai-micro.js`. Captures dans /tmp/m12.
