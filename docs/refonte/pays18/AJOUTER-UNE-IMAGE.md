# Ajouter une image aux fonds vivants (moteur v15)

Image demandée avec le prompt « ciel nu » (ciel d'une seule couleur, sans nuage, soleil ni lune), 941 × 1672.

1. La mettre dans `images/` sous le nom `<f>-image.png`, ajouter une entrée dans `SCENES` de `auto.py` :
   eau, sol, rectangles des plantes, fenêtres, place de la lune. Tout le reste est automatique.
2. `python3 auto.py dossier` (il enchaîne `vivre.py` : les plantes entières qui bougent et le fond reconstitué derrière).
   Puis `obstacles.py dossier noms` (pots que les pétales ne traversent pas) et `fenetres.py dossier noms` (vitres allumées en entier). Ensuite `reconstruit.py dossier noms` (redessine proprement ce qu'il y a derrière les plantes et les pots ;
   il faut `onnxruntime` et le modèle libre LaMa `lama.onnx`, variable `LAMA` pour son chemin), puis `net.py dossier noms` (découpes propres), puis `fleurs.py dossier noms`,
   et en dernier `controle.py dossier noms` : au repos l'image doit être identique à l'originale.
3. Dans `reglages.js` : `cumulus` (hauteur, largeur). Ajouter le nom à `window.ORDRE` et son `<script>` dans `index.html`.
4. Regarder le décor sur fond rose vif, zoomer sur les feuilles, essayer avec un serveur web, pas en `file://`.

Anciennes images (ciel avec nuages peints) : `vivre.py`, puis `nuages.py` (cherche les restes de nuages) ;
`retouche.py` est la correction à la main de Mostar.
Nuages, pluie, sable, pétales, soleil, lune et moments sont fabriqués par le moteur.

Leçons à garder : ne faire bouger seule qu'une fleur entière (un seul cœur, centré) ; le vent est un ressort amorti poussé
par des rafales, jamais un va-et-vient régulier ni une butée ; un morceau qui bouge ne contient que de la plante
(pas de marche, de porte ni de pot) ; l'ouverture d'un pot est ronde ; une fumée de sable change de teinte en fondu.
Aussi : un végétal soudé à d'autres (palmiers devant des buissons) reste immobile ; une plante en pot vibre à peine ;
pas de pétales pour une fleur seule, rares pour trois, et toujours depuis le bord de la fleur.
Rafales, reflets du soleil et de la lune, ombres des nuages et étoile filante viennent du moteur : rien à régler par image.
Moteur version 16 : la poussière du vent de sable est dessinée en aplats, aux couleurs du sol, et toucher le paysage lance un souffle (plantes, pétales, ronds sur l'eau) : rien à régler par image.
Moteur version 17 : bancs de poussière modelés, étoiles au toucher, glisser de côté fait avancer la journée : rien à régler par image.
Moteur version 18 : toucher le paysage montre un verset (versets.py les télécharge avec la récitation ; les sons et l'audio ne vont pas dans le dépôt). Ciel, soleil, lune, nuages, eau, plantes, fleurs et sol sont trouvés tout seuls ; à indiquer dans reglages.js pour une nouvelle image : montagne, palmier, mer, s'il y en a.
