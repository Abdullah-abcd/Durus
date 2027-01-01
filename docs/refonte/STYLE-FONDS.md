# La recette des fonds Durus (un seul style partout)

But : calme, serein, beau, captivant, à regarder pendant un cours. De loin, sans détails : l'imagination fait le reste.
Vertical d'abord.

1. **Ciel** : un grand dégradé de 4 à 6 couleurs naturelles (aube, couchant, nuit), lumière diffuse autour de l'astre.
2. **Astre** : petit (rayon 5 à 7 % de la largeur), grand halo doux. Jamais géant.
3. **Nuages** : de simples traits effilés. **Étoiles** : des points plus ou moins forts.
4. **Formes** : 3 à 6 plans. Chaque plan = une couleur en dégradé, une seule limite d'ombre en S depuis le sommet,
   un liseré de lumière sur la crête, la brume au pied. Montagne, dune, colline : la même façon.
5. **Eau** : elle garde le dégradé du ciel (miroir calme) ; dessus, de petits traits très fins, courts, inégaux,
   de la teinte de l'astre, serrés sous lui et rares vers les bords. Toujours derrière le premier plan.
6. **Grain** partout. **Vie** : brume, sable ou eau qui bougent lentement.
7. **Porte** (rare) : une silhouette plate et haute, sans épaisseur ni perspective.

Refusé : neige et ravins détaillés, rochers, arbres, êtres vivants, petits objets, rivière, soleil ou lune géants,
tout orange « planète Mars », effet 3D.

## Appris au tour 14-16
- Des formes simples partout, riches en nuances : dégradé, face éclairée et face à l'ombre. Les nuages aussi (traits fins ou grandes formes rondes).
- Un seul astre : disque au bord un peu fondu, grand halo. La lune : voir tour 18.
- Le reflet du soleil ou de la lune se reconnaît dans l'eau, léger et mouvant.
- De vraies montagnes (sommets, ombre), l'astre haut et visible. La nuit, pas de lueur à l'horizon sans astre.
- Composer d'abord pour le téléphone debout ; couché, l'image s'étend.

## Appris au tour 17
- Une seule version à la fois, avec tous les avis reçus.
- Le même soleil (taille, halo) dans tous les lieux et moments.
- Dans l'eau, on reconnaît le rond de l'astre.
- Un bouton Avant / Après compare avec la version d'avant (images avant-<lieu>-<moment>.jpg, captures du fond seul de l'ancienne version, non gardées dans git).

## Appris au tour 18 : la recette pour ajouter un lieu
1. Ciel : les cinq moments de MOMENTS. Astre : astreP (soleil fondu ; lune = petit rond net, lueur très légère). Nuit : firmament ; aurore : voiles (deux rubans nets).
2. Sol : peu de grandes formes lisses, une face claire et une face à l'ombre, un bord pris par la lumière, la brume entre les plans.
3. Eau : reflet() une seule fois (le rond presque entier), houle() pour le mouvement.
4. Pas de petits traits de nuage devant un paysage qui a déjà des nuages ; nuages de nuit sombres et calmes.
5. Montagne : pic() (versants creux, calotte de neige), jamais de triangles à arête brisée.
6. Avant / Après : avant.js dessine l'ancienne version, animée, dans le même écran.


## Appris au tour 19
- Net plutôt que flou : halo doux mais bord du soleil et de la lune francs ; flous de couches réduits.
- Reflet de l'astre : presque rond, ondulé très légèrement.
- Temps qu'il fait = une palette de plus (`neige`, `pluie` dans MOMENTS) + un voile de flocons ou de pluie : chaque lieu l'obtient sans rien dessiner.
- Nuages nets : cinq ciels (`nuages5`) qui changent selon le lieu et le moment ; aucun la nuit ni sous les aurores.

## Appris au tour 20
- Refusé : petits nuages en bloc (« collés »), montagnes toutes pareilles à pics blancs, bande de brume au bord du lac, traits droits dans la neige.
- Nuages = voiles effilés d'un seul tenant, teintés par le ciel et allumés côté astre, qui glissent. Aucun la nuit ni sous la neige.
- Neige et pluie = un choix en plus sur chaque moment (la neige blanchit le sol dans la lumière du moment ; la pluie ne change aucune couleur). Un lieu de plus les obtient sans rien dessiner.
- Aurores : calculées par la puce graphique (WebGL), jamais en bandes d'images.
- Lac : une rive d'en face qui finit net dans l'eau.

## Appris au tour 21 (montagnes)
- Une montagne : silhouette en crête cassée (jamais de courbes lisses), une grande masse très haute, contreforts à l'ombre, neige en coulées, brume au pied.
- L'échelle vient de sapins minuscules et lointains : sans eux, c'est une colline.
- Deux compositions gardées : le massif au bord du lac, et la vallée vue de haut avec sa rivière.
- Sous la neige, la roche reste visible, sinon la montagne disparaît dans le ciel.


## Appris au tour 22
- Arbres : des étages dentelés avec un côté éclairé, dessinés une fois puis posés en groupes inégaux ; jamais des triangles en rangée.
- Une plaine n'est jamais vide : ondulations à crête claire, herbe (plus grande devant), fleurs selon la saison, bouquets d'arbres avec leur ombre.
- Reflets sur une rivière : les mêmes petits traits effilés que la mer, jamais des taches. Glace : reflet flou, étiré, immobile.
- Ciel chargé : grandes masses de rubans fondus, lentes. Beaucoup de traits fins rapides font « vitesse de dessin animé ».
- Arc-en-ciel : demi-cercle entier au milieu du ciel, bien franc.
- Feuilles et pétales : images détaillées (nervures), balancement de pendule, retournement, trois profondeurs, certaines posées au sol ou sur l'eau.
- Ne pas remettre les palmiers ni l'île : jugés « cheap », ils cachaient le soleil.
- Sons : de vrais enregistrements libres, joués par morceaux au hasard (jamais de boucle audible).

## Appris au tour 23
- Pas de petits détails de la vraie vie (fissures, nervures, brins d'herbe, glaçons) : de grandes formes, des dégradés, un peu de flou.
- Jamais d'arc-en-ciel.
- Neige sur les arbres : la même forêt fondue, seulement pâlie ; pas de traits blancs arbre par arbre.
- Eau en hiver : une eau de glace claire, sans objets dessus.
- Prairie : collines en dégradés comme les dunes, un peu de terre ; pas d'herbe.
- Très nuageux : nappes floues fabriquées par bruit, jamais des traits.
- Au-dessus des nuages : aucune météo ni feuilles ; la saison teinte les nuages.
- Chaque saison doit être belle à regarder, jamais triste.

## Appris au tour 24
- Ciel nuageux : des nuages nets et gros, comme ceux d'au-dessus des nuages (lumière en haut, ombre dans la couleur du ciel, vitesses différentes). Jamais de bruit flou : « on dirait de la brume ».
- Brume : des bouffées irrégulières, jamais une bande droite (faux horizon).
- Montagne : une grande masse, de larges faces, aucune petite rayure sombre (« cicatrices »).
- Vallée : des pentes de forêt les unes derrière les autres et de l'eau devant ; ni plaine vide, ni rivière qui s'arrête, ni arbres minuscules isolés.
- Feuilles et pétales : seulement là où il y a des arbres.

## Appris au tour 25
- Montagnes : des dégradés comme sur les dunes (lumière près des arêtes, ombres profondes qui changent de couleur vers le bas), jamais deux aplats.
- Brume : aucune bande ni trait. La brume n'est gardée que si elle embellit (lumière, halos ronds).
- Grand lac : montagne, rive lointaine et eau, sans arbres alignés ; l'eau doit se distinguer du ciel (rive, reflet tassé, profondeur).
- Nuages : des formes différentes, une hauteur chacun, jamais l'un sur l'autre ; « Très nuageux » retiré.

## Appris au tour 26
- Une montagne se peint comme les dunes : arêtes et couloirs en éventail, un dégradé par versant (roche ET neige, lumière et ombre), la lumière du lieu par-dessus, liseré sur les arêtes, petits éperons en biais (fonction `pic`).
- Jamais de massif posé sur un autre qui laisse une « coupure ». Au fond, des silhouettes continues et pâles.
- Sapins : chaque étage reçoit la lumière en haut et l'ombre dessous.
- Reflet : rides larges et lentes (amp ≤ 0,8, pas fin), sinon bord en escalier.

## Appris au tour 27
- Couleur des montagnes : sommets à la lueur rose orangé du soleil bas, ombres bleues du ciel, reflet chaud au pied.
- Un arrière-plan de montagne est une vraie montagne (arêtes, neige), plus pâle, jamais une silhouette plate.
- Entre deux massifs : une seule montagne entière, de l'eau à ses pieds, une seule ligne d'eau. Aucune petite forme ambiguë.
- Petits traits de nuages : seulement par temps peu nuageux, 1 à 3 par groupe, groupes espacés.

## Appris au tour 28
- Réalisme en 2D : fines stries le long des pentes et coulées de neige qui suivent les creux (jamais de traits droits, qui font des éclats).
- Aucun décor plat « en carton » : tout arrière-plan a des arêtes et des ombres comme le premier plan.
- Nouveaux lieux sûrs : silhouettes simples à faces éclairées et ombrées, les pieds dans un miroir d'eau, brume entre les plans.
- Falaises : des pans à arêtes cassées, pas des colonnes rondes.

## Appris au tour 29
- La montagne 5 est validée (« magnifique ») : ne plus la toucher.
- Nouveaux lieux : seulement des choses qui existent, en formes simples, faciles à reconnaître (refusés : rochers inventés, bassins de sel, canyon).
- Icebergs : les vraies formes (tabulaire, à deux pointes), parois nettes, rainures bleues.

## Appris au tour 30
- Quand il aime un rendu, ne changer que ce qu’il demande (la forme), jamais les couleurs et les dégradés.
- Un effet (lueur) est une option sur tous les paysages, pas un nouveau lieu.
- Refusé : champs répétitifs avec des côtés vides (lavande). Un volcan doit avoir cratère et panache.

## Appris au tour 31
- Avant de livrer une scène : un lecteur neuf voit l’image seule, sans savoir ce qu’elle doit montrer. Non reconnue = non livrée.
- Partir de vraies photos de référence (iceberg : au-dessus et sous l’eau ; volcan : roche sombre, lave, panache).
- Un ajout qui va partout (montgolfières, lueur) est un mode, pas un lieu.

## Appris au tour 32
- Un iceberg se reconnaît à sa forme connue : vu en coupe, sommet blanc, masse bien plus grande sous l'eau, grandes cannelures douces. Des facettes plates font un caillou.
- Le panache et les étincelles à la taille de la montagne ; boules de fumée éclairées une à une, sans copie au bord dur.
- Nuages en tour : étages de boules inégales, jamais une boule seule en haut ni un flanc droit.
- Un ajout (montgolfières, voiliers) ne va que là où il est crédible, et prend la couleur du ciel du lieu.
- Vérifier que tous les boutons tiennent sur un écran de 360 px de large.

## Appris au tour 33
- Quand un objet connu est demandé, le peindre avec le pinceau déjà validé (montagne 5 : `pic()`), retourné pour la partie immergée.
- Un ajout qui dépend du moment (étoiles filantes, voie lactée) passe le paysage à la nuit quand on le touche, sinon « je ne le vois pas ».
- Sous l'eau : grandes formes douces, un peu floues de près, aucun être animé.
- Boutons sans objet dans un lieu : cachés plutôt que grisés.

## Appris au tour 34
- Sous l'eau : des roches en dégradé, sans trait, avec la lumière posée sur le dessus et de fines gorgones en contre-jour. Les arêtes cerclées de blanc font éclats de verre, les coraux en boules font dessin d'enfant.
- Étoile filante : un fuseau très fin, nul à la queue, une tête minuscule, la traînée qui reste puis s'efface. Pas de gros halo rond.
- Voilier : voiles en dégradé avec ventre, coutures et ombre ; coque éclairée ; reflet de la silhouette en bandes qui ondulent.
- Les animations tournent même si le téléphone demande moins d'animations : avant, tout le paysage était figé.

## Appris au tour 35
- Une forme donnée en photo se trace d'après la photo (l'iceberg), puis se peint comme la montagne 5.
- Le reflet rond du soleil ne doit jamais être une tache pleine : tranches glissantes.
- La vague : peinte à demi-définition dans sa bande, rafraîchie à 30 images/s (sinon la page rame).
- Un élément qui balance est un petit calque cadré, jamais un calque plein écran.
