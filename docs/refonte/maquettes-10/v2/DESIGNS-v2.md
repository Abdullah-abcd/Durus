# 10 nouveaux designs de Durus (T-044)

Source : DEMANDES-6.md (ses retours gagnent). Chaque design = un autre modèle d'usage ET un autre style.

## Socle commun (vaut pour les 10, non répété)
- Sombre, très peu de texte, icônes grandes (28 px et plus) avec un mot court, texte toujours horizontal, une action principale par écran. Barre d'onglets en bas, loupe toujours visible.
- **Chemins** : un par sujet (prière, ablutions, hajj…), livre pour débutants par défaut, chapitres = étapes dans l'ordre du livre, parties de 5 à 20 min enchaînées, 5 à 6 savants au choix. Test au début (coche ce qu'on sait), le même à la fin. Niveau demandé une seule fois.
- **Lecteur** : ✕ en haut à gauche = sortir (la position est gardée) ; à la fin d'une partie, deux boutons : « Étape suivante » et « Terminer ». Vidéo à image fixe → mode audio avec belle image. Toute vidéo commencée garde une barre fine de progression sur sa vignette, et « Reprendre » remonte à l'accueil.
- **Cartes** : modèle « Deux blocs ». Mot en gros en haut, phrase dessous, tout centré, contenu vers le haut/milieu ; au dos rien ne bouge, les traductions apparaissent en gris et petit sous le mot et sous la phrase, note en bas ; boutons seuls en bas. Vert « réussi » = vert de l'app un peu plus clair et saturé (proposé `#2FBF71`, à caler sur l'app).
- **Images** : paysages, objets, et savants en **emplacements** `[photo savant]` (le constructeur les fournit). Aucun texte religieux écrit par l'app, aucun chiffre inventé : `x` = valeur réelle de l'app.
- **Envie saine** : séances qui ont une fin, progrès jamais perdu, pas de série à ne pas casser, pas de compte à rebours, pas de classement.
- `→ n` = mène à l'écran n du même design.

## 1. L'Essentiel
**Idée** : un seul bouton, mais on voit ce qu'on va regarder, et trois moments dans la journée.
**Style** : noir pur `#000000`, surfaces `#111413`, texte `#F2F4F3`, gris `#8A918E`, accent vert `#2FBF71`. Typo Inter + IBM Plex Sans Arabic. Cartes à coins 28 px, bouton rond de 96 px. Images : une seule grande photo de paysage par écran, assombrie en bas.
1. **Accueil** : trois petits ronds ☀ ◐ ☾ en haut (celui du moment allumé) · grande photo de la leçon avec titre, savant, durée · rond vert ▶ « Continuer » → 3 · dessous « Pour toi » : 3 vignettes → 3. Toucher un rond ☀ ◐ ☾ change la proposition (leçon, cartes, écoute).
2. **Chemin** (onglet) : liste des étapes du livre, une ligne par étape, coche ou anneau ; en bas « Ce que tu maîtriseras » → 3.
3. **Lecteur** : socle ; fin → 4 ou accueil.
4. **Cartes** : 3 à 5 cartes, puis écran « Terminé ✓ » + « Ensuite : titre ».
5. **Chercher** (onglet) : champ + micro ; tuiles de sujets en photos d'objets ; rangée `[photo savant]` → ses chemins.
**Finir / partager** : la fin nette et l'aperçu de la suite ; bouton « Envoyer cette leçon » sur l'écran de fin.
**Faiblesse** : l'exploration est secondaire ; tout dépend de la qualité des recommandations.

## 2. La Montée
**Idée** : un sentier qui monte sans fin ; on fait défiler, on voit le sommet de chaque sujet.
**Style** : bleu nuit `#0B1320`, surfaces `#141E2E`, texte `#EAF0F7`, gris `#7F8DA3`, accent ambre `#E8B04A` (lumières), vert réussi `#2FBF71`. Typo Manrope + Noto Kufi Arabic. Étapes = médaillons ronds de 72 px reliés par un trait fin lumineux. Images : vraies photos de montagne et de ciel en fond, flou léger, jamais de dessin.
1. **Sentier** (accueil) : fond photo qui change à chaque chapitre · médaillons en zigzag doux, celui en cours éclairé avec « Reprendre » → 3 · au-dessus de chaque chapitre, un panneau « Au bout : ce que tu sauras faire » · bouton flottant ↑ ramène à sa position.
2. **Étape** (feuille qui glisse du bas) : titre, parties avec durées, savant `[photo savant]`, « Commencer » → 3, « Je connais déjà » → test.
3. **Lecteur** : socle ; à la fermeture, le médaillon s'allume sous les yeux.
4. **Sujets** (onglet) : choisir un autre sentier (prière, ablutions, hajj…), chacun avec sa photo ; changer de savant.
5. **Chercher** (onglet) : résultats placés « sur le sentier » (dit dans quelle étape se trouve la vidéo).
6. **Cartes** (onglet) : celles des étapes faites.
**Finir / partager** : voir le sommet approcher ; au sommet, une image sobre « Sujet terminé » à envoyer.
**Faiblesse** : beaucoup de photos à trouver ; long défilement pour un sujet de nombreux chapitres.

## 3. Les Livres
**Idée** : une petite bibliothèque : on choisit un livre, on l'ouvre, on le termine.
**Style** : brun noir `#14100C`, surfaces `#211A13`, texte ivoire `#F3EBDD`, gris `#9C8F7C`, accent doré mat `#C9A45C`, vert réussi `#2FBF71`. Typo Fraunces (titres) + Inter (texte) + Amiri (arabe). Couvertures droites à coins 6 px, tranche dorée fine = progression. Images : photos de livres, bois, cuir, lumière chaude.
1. **Étagère** (accueil) : « Reprendre » : le livre ouvert, sa tranche remplie, ▶ → 3 · « Pour commencer » : 3-4 couvertures avec image → 2 · rangée `[photo savant]`.
2. **Livre** : couverture, savant qui l'explique (changer : 5 à 6 choix), sommaire = chapitres numérotés avec coche · « Tester ce que je sais » · « Commencer » → 3.
3. **Lecteur** : socle ; sous la vidéo, le chapitre en cours et le suivant.
4. **Cartes** (onglet) : rangées par livre, comme des marque-pages.
5. **Chercher** (onglet) : par sujet, par livre, par savant ; micro.
**Finir / partager** : la tranche qui se dore ; un livre fini passe sur l'étagère « Terminés » ; « Conseiller ce livre ».
**Faiblesse** : suppose que chaque sujet a un livre ; peu adapté à celui qui veut une réponse rapide.

## 4. Les Savants
**Idée** : on choisit d'abord auprès de qui on apprend ; tout le reste suit ce savant.
**Style** : anthracite `#121212`, surfaces `#1C1C1C`, texte `#EDEDED`, gris `#8C8C8C`, accent vert sauge `#5FBF8F` (réussi `#2FBF71`). Typo DM Sans + Noto Naskh Arabic. Portraits en grands ronds (120 px) à bord fin ; listes très aérées. Images : `[photo savant]` en noir et blanc, fond uni ; aucune autre image.
1. **Accueil** : « Reprendre avec » : grand rond `[photo savant]`, leçon en cours, ▶ → 4 · grille de ronds `[photo savant]` avec nom et « vérifié ✓ » → 2.
2. **Savant** : portrait, ses chemins par sujet (pastilles), ses livres expliqués, « Suivre » → 3.
3. **Chemin du savant** : étapes en ligne droite, parties et durées, test début/fin → 4.
4. **Lecteur** : socle ; rond du savant en haut → 2.
5. **Chercher** (onglet) : un sujet → « Qui l'explique ? » : ronds des savants qui ont ce chemin.
6. **Cartes** (onglet) : socle ; petit rond du savant en haut de chaque carte.
**Finir / partager** : attachement à un enseignant, pas à l'app ; « Faire connaître ce savant » envoie sa page.
**Faiblesse** : dépend de photos autorisées et de bonne qualité ; risque de s'attacher à une personne plus qu'au contenu ; le débutant ne sait pas qui choisir (il faut un choix par défaut).

## 5. Le Test
**Idée** : la question d'abord : on découvre ce qu'on ne sait pas, on regarde seulement ça, puis on refait le même test.
**Style** : ardoise `#0F1417`, surfaces `#182026`, texte `#E6ECEF`, gris `#7D8A92`, accent bleu glacier `#6CB6D9`, vert réussi `#2FBF71`, « à voir » en gris clair (jamais de rouge). Typo Sora + IBM Plex Sans Arabic. Rectangles nets à coins 12 px, traits fins, grille stricte. Images : petites photos d'objets (tapis, eau, livre) en vignettes carrées.
1. **Accueil** : sujet en cours · barre en deux tons : su / à voir · bouton « Continuer » → 3 · « Nouveau sujet » → 2.
2. **Test de départ** : une question par écran, deux à quatre grandes réponses, sans note ; à la fin : liste « Tu sais déjà » ✓ et « À voir » ▶.
3. **À voir** : seulement les parties qui manquent, dans l'ordre du livre → 4 ; les autres repliées mais ouvrables.
4. **Lecteur** : socle ; en haut, la question à laquelle cette partie répond.
5. **Test de fin** : le même ; écran « avant / après » côte à côte.
6. **Chercher** (onglet) et **Cartes** (onglet) : les questions ratées deviennent des cartes (mot de la question repris en vert dans la réponse).
**Finir / partager** : l'écran avant/après est la récompense ; « Proposer ce test à quelqu'un ».
**Faiblesse** : chaque question doit être tirée d'une vidéo et vérifiée (gros travail) ; peut sembler scolaire ; mal adapté à l'arabe et au Coran.

## 6. L'Écoute
**Idée** : l'app s'utilise à l'oreille : grande image, grosse commande, écran éteint possible.
**Style** : indigo profond `#0D0B1E`, surfaces `#1A1733`, texte `#F1EFFA`, gris `#8E8AA8`, accent sable `#E3C9A0`, vert réussi `#2FBF71`. Typo Outfit + Tajawal. Tout est rond : commandes de 88 px, coins 32 px. Images : paysages plein écran (désert, mer, ciel de nuit), une par leçon.
1. **Accueil** : photo plein écran de la leçon en cours · titre, savant · ▶ géant → 2 · petit 🔊 « Me lire l'écran » · dessous « À écouter ensuite » : 3 vignettes.
2. **Lecteur audio** : photo, ⏪ 10 s, ⏸, ⏩ 10 s, vitesse, minuteur d'arrêt · bouton « Voir la vidéo » si l'image compte · ✕ garde la position.
3. **Chemin** (onglet) : étapes en liste, chaque ligne a ▶ et se lit à voix haute.
4. **Chercher** (onglet) : micro géant au centre ; on dit le sujet ; 3 résultats en grandes vignettes.
5. **Cartes** (onglet) : la voix dit le mot et la phrase ; deux grands boutons « Je sais » / « Pas encore ».
**Finir / partager** : s'utilise en marchant ou en voiture ; la fin annonce la suite ; « Envoyer cet audio ».
**Faiblesse** : certaines leçons perdent leur sens sans image ; reconnaissance vocale non vérifiée en arabe et avec accents ; gêne en public.

## 7. Les Extraits
**Idée** : de courts extraits de compilations qui s'enchaînent ; un bouton « Rester » ouvre la leçon longue.
**Style** : noir cinéma `#050505`, surfaces `#161616`, texte `#FFFFFF`, gris `#9A9A9A`, accent blanc (boutons pleins blancs), vert réussi `#2FBF71`. Typo Figtree + Almarai. Vidéo plein écran, boutons-pilules, bandeau bas translucide. Images : la vidéo elle-même ; photo de paysage quand l'image est fixe.
1. **Lecture** (accueil) : extrait d'environ 3 min, son coupé jusqu'au premier toucher · en bas : titre, savant, **« Rester »** → 2, « Suivant » · en haut : sujet de la série et points de position · la série a une fin : écran « Série terminée », rien ne repart seul.
2. **Leçon longue** : la vidéo entière reprise au même endroit ; ses parties ; ✕ revient à l'extrait.
3. **Séries** (onglet) : compilations par sujet en grandes affiches ; « Reprendre » en tête.
4. **Chemin** (onglet) : les leçons longues où l'on est « resté », rangées en étapes du livre.
5. **Chercher** (onglet) et **Cartes** : socle ; « Garder en carte » sous chaque extrait.
**Finir / partager** : goûter sans effort puis choisir d'approfondir ; un extrait court se partage facilement.
**Faiblesse** : ressemble aux applis de vidéos courtes, on peut regarder sans retenir ; données mobiles ; il faut de bonnes compilations déjà vérifiées.

## 8. Le Foyer
**Idée** : la famille apprend ensemble : une leçon commune, des « vu », des cœurs.
**Style** : noir chaud `#15110F`, surfaces `#221B18`, texte `#F5EDE6`, gris `#A39489`, accent terre cuite `#D9825B`, vert réussi `#2FBF71`. Typo Nunito Sans + Readex Pro. Ronds de membres (initiale ou image choisie), cartes à coins 24 px, bulles douces. Images : objets de la maison (lampe, tapis, livres, thé), lumière du soir.
1. **Foyer** (accueil) : nom du foyer · leçon commune en grande vignette ▶ → 3 · ronds des membres : anneau plein = « vu » · dessous, leçons envoyées par les proches avec ♡ · « Inviter ».
2. **Mon chemin** (onglet) : étapes personnelles ; sur chaque étape « Proposer au foyer ».
3. **Lecteur** : socle ; à la fin : ♡ et mots prêts positifs (liste fixe, pas de texte libre).
4. **Chercher** (onglet) : « Envoyer à… » sur chaque vidéo.
5. **Cartes** (onglet) : personnelles ; aucune comparaison entre membres.
**Finir / partager** : on avance parce que les proches avancent ; le partage reste dans l'app.
**Faiblesse** : demande comptes, serveur, protection des données ; pression possible entre proches ; il faut un mode seul complet.

## 9. Le Ciel
**Idée** : l'app change avec l'heure : aube, jour, nuit ; chaque moment propose une seule chose.
**Style** : trois ambiances sombres. Aube : fond `#1B1420`, accent rosé `#E8A48C`. Jour : fond `#0E1A22`, accent bleu `#7CC4E8`. Nuit : fond `#070A14`, accent argent `#C8D2E6`. Texte `#F0F2F5`, gris `#8B93A1`, vert réussi `#2FBF71`. Typo Plus Jakarta Sans + Vazirmatn. Grandes bandes horizontales à coins 20 px, pictos fins. Images : le même paysage photographié à trois heures.
1. **Maintenant** (accueil) : photo du ciel de l'heure · une seule bande éclairée : matin = leçon, journée = cartes, soir = écoute · ▶ → 3 · les deux autres bandes, plus sombres, restent ouvrables · petite ligne « Reprendre » si une vidéo est en cours.
2. **Semaine** (glisser vers le bas) : points allumés par moment ; jour vide neutre.
3. **Lecteur** : socle, teinté selon l'heure.
4. **Chemin** (onglet) : étapes du livre ; choisir à quel moment on préfère la leçon.
5. **Chercher** (onglet) et **Cartes** (onglet) : socle.
**Finir / partager** : trois petites raisons d'ouvrir à des heures naturelles ; rappels coupés par défaut ; « Envoyer la leçon du jour ».
**Faiblesse** : celui qui n'a qu'un moment voit deux bandes vides ; trois ambiances = trois fois plus de réglages visuels à soigner.

## 10. La Mosaïque
**Idée** : tout le savoir en un coup d'œil : une grille de sujets en photos qui se remplissent.
**Style** : graphite vert `#0C1210`, surfaces `#16201C`, texte `#ECF2EE`, gris `#82908A`, accent émeraude `#2FBF71`, liseré laiton `#B89B5E`. Typo Space Grotesk + Reem Kufi. Tuiles carrées à coins 4 px, séparées de 2 px, sans ombre. Images : photos d'objets vues de près (eau, pierre, tissu, papier), une par sujet ; tuile non commencée en noir et blanc, tuile en cours à moitié en couleur, tuile finie en couleur.
1. **Grille** (accueil) : en tête, tuile double « Reprendre » ▶ → 3 · dessous, tuiles des sujets, un mot chacune → 2 · rangée `[photo savant]`.
2. **Sujet** : la photo en bandeau · livre par défaut, savant (changer) · chapitres en petites tuiles numérotées qui prennent la couleur · « Tester ce que je sais » · « Commencer » → 3.
3. **Lecteur** : socle ; retour : la tuile gagne sa couleur.
4. **Chercher** (onglet) : la grille se filtre en direct pendant qu'on tape ou qu'on parle.
5. **Cartes** (onglet) : une tuile par sujet, avec le nombre réel de cartes à revoir.
**Finir / partager** : envie de voir la grille entière en couleur ; « Envoyer ma mosaïque » (image sans chiffre).
**Faiblesse** : montre tout d'un coup, peut impressionner le débutant ; ne dit pas par où commencer sans la tuile « Reprendre ».

## Mon avis
- Les plus proches de ses mots : **1 L'Essentiel** (n°1 + n°2 mélangés), **2 La Montée** (route qui monte, sans fin), **5 Le Test** (question d'abord).
- À prendre comme onglets d'un autre design plutôt que seuls : **8 Le Foyer**, **7 Les Extraits**, **6 L'Écoute**.
- Non vérifié : rien n'a été vu sur un vrai téléphone ; les hex sont des propositions à contrôler à l'écran (contraste) ; le vert exact de l'app n'a pas été lu dans le code ; les polices arabes sont à tester avec de vrais mots.
