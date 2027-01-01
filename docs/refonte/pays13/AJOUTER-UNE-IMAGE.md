# Ajouter une image aux fonds vivants (moteur v13)

Image demandée avec le prompt « ciel nu » (ciel d'une seule couleur, sans nuage, soleil ni lune), 941 × 1672.

1. La mettre dans `images/` sous le nom `<f>-image.png`, ajouter une entrée dans `SCENES` de `auto.py` :
   eau, sol, rectangles des plantes, fenêtres, place de la lune. Tout le reste est automatique.
2. `python3 auto.py dossier` (il enchaîne `vivre.py` : les plantes entières qui bougent et le fond reconstitué derrière).
   Puis `obstacles.py dossier noms` (pots que les pétales ne traversent pas) et `fenetres.py dossier noms` (vitres allumées en entier). Ensuite `reconstruit.py dossier noms` (redessine proprement ce qu'il y a derrière les plantes et les pots ;
   il faut `onnxruntime` et le modèle libre LaMa `lama.onnx`, variable `LAMA` pour son chemin), puis `fleurs.py dossier noms`.
3. Dans `reglages.js` : `cumulus` (hauteur, largeur). Ajouter le nom à `window.ORDRE` et son `<script>` dans `index.html`.
4. Regarder le décor sur fond rose vif, zoomer sur les feuilles, essayer avec un serveur web, pas en `file://`.

Anciennes images (ciel avec nuages peints) : `vivre.py`, puis `nuages.py` (cherche les restes de nuages) ;
`retouche.py` est la correction à la main de Mostar.
Nuages, pluie, sable, pétales, soleil, lune et moments sont fabriqués par le moteur.

Leçons à garder : ne faire bouger seule qu'une fleur entière (un seul cœur, centré) ; le vent est un ressort amorti poussé
par des rafales, jamais un va-et-vient régulier ni une butée ; un morceau qui bouge ne contient que de la plante
(pas de marche, de porte ni de pot) ; l'ouverture d'un pot est ronde ; une fumée de sable change de teinte en fondu.
