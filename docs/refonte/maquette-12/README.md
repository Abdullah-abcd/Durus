# Maquette 12 : choisir le visuel final (T-050)
Un comparateur (`durus-look-v2`) : 4 choix à deux options (Nuit ou Jour, Un bouton ou La radio, La montée ou Les livres, 5 onglets ou 3 gros), puis 5 idées nouvelles à garder ou enlever, puis « Mon appli » assemblée et entièrement cliquable. Pourquoi ces choix : `../AVIS-TOUS.md`.
- `app.js`, `app.css` : l'appli, dessinée d'après `{couleur, accueil, sentier, menu, idees}`. `choix.js` : le comparateur et l'envoi. `donnees.js` : écrit par `python3 generer.py` depuis le dépôt (sourates, sentiers, compilations, icônes) ; ne pas le modifier à la main. `micro.js` : copie exacte de la maquette 11.
- Les 5 idées : Par cœur, Raconte, Coup de main, Mots à la radio, Je l'applique. Enlevée, une idée disparaît de l'appli.
- La fenêtre de mise à jour revient à chaque ouverture de « Mon appli » en grand, tant qu'elle n'est pas faite. « Plus tard » laisse utiliser l'appli.
- Publier `index.html app.css app.js choix.js donnees.js micro.js f/ img/`, avec les capacités `db`, `comments`, `dictation`.
- Base : `choix/<id>` (type `validation` ou `partiel`, avec `choix`, `idees`, `reste` ; réveille Claude), `choix/encours-<appareil>` (à chaque choix, ne réveille personne), `retours/<id>` (micro).
- Simulé : le son, les vidéos, les messages et réponses de la famille, le téléchargement de la mise à jour. Les paysages remplacent les photos de récitateurs, absentes du dépôt.
- Essais : `node essai.js [captures]` (3 tailles, tous les boutons des 16 mélanges ; `TAILLE=320` pour une seule, `VITE=1` sans les mélanges) et `node essai-micro.js` (envoi, refus, panne, micro). Captures dans /tmp/m12.
