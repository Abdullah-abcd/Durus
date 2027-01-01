# Ajouter une image (941 × 1672) aux fonds vivants (moteur v9)

1. Mettre `nom.png` dans le dossier `D` de `prep.py`, ajouter une entrée dans `SCENES` (horizon, sol, penchant, météo, eau, plantes, pas_ciel).
2. `python3 prep.py nom` puis **regarder `v6/nom.png`** (ciel en rouge, pièces en couleurs, eau en bleu, sol en points).
3. `python3 propre.py v6/s nom` : contours propres (commun à toutes les images, rien à régler). Vérifier le décor sur fond rose vif.
   Puis `python3 fusion.py v6/s nom` (commun aussi : fleurs entières, toit immobile, rien ne bouge au bord coupé).
4. Dans `reglages.js` : `astre` (lune), `cumulus` (hauteur, largeur), `fenetres`, `lueurs: []` (pas de rond de lumière inventé).
5. Ajouter `nom` à `window.ORDRE` et son `<script>` dans `index.html`. Essayer avec un serveur web, pas en `file://`.

Nuages, pluie, sable, pétales et moments de la journée sont fabriqués par le moteur : ne rien découper pour eux.
Jamais de lampe là où l'image n'en a pas.

Lumières : seulement les vraies fenêtres, sans en oublier (un rectangle autour suffit : la forme exacte est trouvée seule). Le soleil se place tout seul.
