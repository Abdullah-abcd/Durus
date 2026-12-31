# Ajouter une image aux fonds vivants (moteur v12)

Image demandée avec le prompt « ciel nu » (ciel d'une seule couleur, sans nuage, soleil ni lune), 941 × 1672.

1. La mettre dans `images/` sous le nom `<f>-image.png`, ajouter une entrée dans `SCENES` de `auto.py` :
   eau, sol, rectangles des plantes, fenêtres, place de la lune. Tout le reste est automatique.
2. `python3 auto.py dossier` (il enchaîne `vivre.py` : les plantes entières qui bougent et le fond reconstitué derrière).
   Puis `obstacles.py dossier noms` (pots que les pétales ne traversent pas) et `fenetres.py dossier noms` (vitres allumées en entier). Puis `fleurs.py dossier noms` (quelques fleurs qui bougent seules).
3. Dans `reglages.js` : `cumulus` (hauteur, largeur). Ajouter le nom à `window.ORDRE` et son `<script>` dans `index.html`.
4. Regarder le décor sur fond rose vif, zoomer sur les feuilles, essayer avec un serveur web, pas en `file://`.

Anciennes images (ciel avec nuages peints) : `vivre.py`, puis `nuages.py` (cherche les restes de nuages) ;
`retouche.py` est la correction à la main de Mostar.
Nuages, pluie, sable, pétales, soleil, lune et moments sont fabriqués par le moteur.
