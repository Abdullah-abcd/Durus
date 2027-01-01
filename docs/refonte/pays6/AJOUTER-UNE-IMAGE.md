# Ajouter une image (941 × 1672) aux scènes vivantes

1. Mettre `nom.png` dans le dossier `D` de `prep.py`.
2. Ajouter une entrée dans `SCENES` : `horizon` (bas du ciel), `sol` (où tombe la pluie), `penchant` (angle), `meteo="sable"` au besoin,
   `eau`, `plantes` (zones), `pas_ciel` (murs ou dômes crème pris pour des nuages).
3. `python3 prep.py nom`, puis **regarder `v6/nom.png`** : ciel en rouge, pièces en couleurs, eau en bleu, sol en points.
4. Ajouter `nom` à `window.ORDRE` et son `<script>` dans `index.html`.

`vivant.js` est commun à toutes les scènes : ne rien écrire de propre à une image dedans.
Les deux ruelles viennent de l'ancienne chaîne (`cut6.py` puis `ruelles.py`).

## Les moments de la journée
Rien à demander en plus à ChatGPT : `moments.js` fabrique aube, coucher, crépuscule et nuit à partir de l'image de jour, sur le téléphone.
Par image, dans `reglages.js` : `astre` (place de la lune), `fenetres` (rectangles autour des fenêtres à allumer), `lueurs` (arches, portes).
La page doit être servie par un serveur web pour l'essai (`python3 -m http.server`), pas ouverte en `file://`.
