# Refonte de Durus : point de reprise (à lire en premier)

Branche : claude/project-thread-412c6y (partie de claude/project-thread-45k2r6, la version prête mais NON publiée).
Ne pas toucher main : durus--D-026 et D-025 attendent sa réponse dans le QG.
Compiler ici : ANDROID_HOME=/opt/android, script /tmp/build.sh (à refaire si la machine est neuve : sdkmanager platforms;android-35 build-tools;35.0.0). Pas d'émulateur ici (pas de /dev/kvm) : essai sur GitHub.

## Étapes
- [x] Ses mots relevés : SES-MOTS.md
- [x] FAITS-*.md
- [x] ARCHITECTURE.md (lots B0 a B16) et EXPERIENCE.md (Fable)
- [x] Maquette en ligne (privee) : https://claude.ai/artifact/QUyVa2QabjCPpsucRGTwhJ (artifact be2a15f4-2253-46e5-8a18-39ec01508679), sources docs/refonte/maquette. Question durus--D-028 ouverte au QG : NE PAS faire les ecrans B9 a B12 avant son oui.
- [x] B0 a B8 finis et fusionnes ici (core, serveur du catalogue, Room, lecteur player2, bascule) ; tout compile, essais verts
- [x] Sa reponse a la maquette 1 (24/12 03:53) : il aime, avec des changements (SES-MOTS.md, fin). D-028 = applied.
- [x] EXPERIENCE-2.md (Fable) : cartes, Decouvrir, sujets, savant, jour. Il gagne sur EXPERIENCE.md. FAITS-audio.md, FAITS-hegire.md.
- [ ] En cours (24/12 05:10) : maquette 2 (Opus, /tmp/t12/src, copie dans docs/refonte/maquette), regles de EXPERIENCE-2 dans :core (lot-core2), essai de mise a jour 1.0.87 vers la refonte (lot-maj)
- [ ] Ensuite : testeur neuf, publier la maquette (meme artifact be2a15f4...), nouvelle question au QG durus--D-029, puis ecrans B9 a B12 apres son oui, B13, B14 a B16

## Decision audio des cartes (sa demande, 03:56 et 03:58)
Il veut le son sans Internet « meme si c'est pas permis », usage familial. Mesure : un MP3 officiel existe pour 2 videos sur 60. Donc l'extrait (3 a 12 s) est fait et garde DANS le telephone, jamais envoye ni mis sur GitHub ; les regles de YouTube l'interdisent, le lui dire. Obligatoire de l'enlever si l'app va un jour sur le Play Store. MP3 officiel de binbaz.org.sa d'abord quand il existe.

## A savoir pour la suite
- B3 : l'appelant met toutes les videos planifiees dans `kept` et appelle `refill` apres chaque done, rollOver ou changement de regle. Classement hors du fil d'affichage.
- B4 doit etre branche pour ecrire `word_known` dans le journal. `lemma_form` : cle (form, lemma).
- B1 : brancher PlayerLoop ; delai de 3 s avant NetChanged et delais HTTP 8/15/25 s a faire en B7. R8 doit garder les noms des exceptions NewPipe.
- B0 : ne pas fusionner sur main sans son accord. Apres fusion, la famille ne recoit plus rien sans lancement a la main (PUBLIER.md).
- Rien n'est publie, rien n'est essaye sur un vrai telephone.

## Point du 24/12, 06:30 UTC
- Lots B0 à B9a fusionnés (72db4c3), essai sur téléphone virtuel vert à 4e569ad. Maquette 2 en ligne, attend durus--D-029.
- En cours : T-025 (Aujourd'hui, lecteur, bienvenue, fil, réglages), T-026 (Explorer, matières, livre, savant), T-027 (mots, cartes) : branches `lot-ecr1` à `lot-ecr3`, poussées sur GitHub sous `wip/` seulement si besoin. Garder les sons : seulement après « Oui, construis-la » à D-029.
- « Essai de la mise a jour » : la clé de test était cherchée au mauvais endroit, réparé, à vérifier.

## Point du 24/12, 09:35 UTC
- Écrans du jour, Explorer/savants, mots/cartes : faits, assemblés, tests verts (core 324, app 448). Toujours cachés derrière l'interrupteur d'essai.
- En cours : T-028 (B15), T-029 (B14), T-030 (essai sur téléphone virtuel de la nouvelle interface, titres identiques partout). Ensuite testeur neuf, B11, B13, B16.
- Fiches savants refaites à 09:01 UTC (220 fiches, `url` peut être vide = pas de « voir la source »). Pas dans l'appli sans accord écrit.

## Point du 24/12, 11:45 UTC
- NOUVEAU retour : fin de SES-MOTS.md (23 demandes). D-029 = « Pas encore, change des choses » : maquette 3 d'abord ; les écrans de la vraie appli concernés attendent son avis. Son des cartes : extrait téléchargé, choisi par lui.
- Lots prêts à fusionner : lot-v1 (Courts, Coran, compilations, partage), lot-v2 (vitesse, R8 en option), lot-v3 (essai téléphone de la nouvelle interface, titres). Copie : /mnt/project-files/durus-sauvegarde/lots-v.bundle.
- Ordre : fusion + essai téléphone ; faits à la source (FAITS-3.md) ; 🟣 Fable EXPERIENCE-3.md ; maquette 3 (Opus), testeur ; fiche QG.

## Point du 24/12, 12:35 UTC
- Lots v1 à v3 fusionnés, 859 tests verts, essai téléphone lancé (voir test-report, dossier nouvelle/). FAITS-3.md écrit.
- En cours : T-033, 🟣 Fable écrit EXPERIENCE-3.md, puis maquette 3 (Opus, sources /tmp/t12/src, copie docs/refonte/maquette).
- À faire : compilations à 11 groupes (/mnt/project-files/compilations/compilations-app.json ; ne pas afficher « écouté »), dans l'appli et catalog/sources.

## Point du 24/12, 14:00 UTC
- Maquette 3 construite et réunie (docs/refonte/maquette, git local /tmp/t12/src, page /tmp/t12/maq3.html). Reste : traduction de la partie B, testeur neuf, publication (artifact be2a15f4…), fiche QG.
- Premier essai de la nouvelle interface sur téléphone virtuel : 177 bons, 7 échecs, ouverture 1,0 s contre 2,1 s pour l'ancienne. T-034 corrige (branche locale lot-t34).

## Point du 24/12, 15:05 UTC
- T-034 fusionné (échecs du téléphone virtuel, 14 compilations), nouvel essai lancé. Maquette 3 traduite et réunie ; testeur neuf en cours, puis publication et fiche QG durus--D-030.
- Fiabilité : format prêt, /mnt/project-files/savants/DURUS.md + schema_app.json (exemples S014, S024) : à suivre pour l'écran réel, après son avis.

## Point du 24/12, 16:45 UTC
- T-035 fusionné (lecteur en pause, lien reçu, plan écrit dans l'ordre), 3e essai téléphone lancé.
- Maquette 3 : 2e testeur, 8 points en correction (Opus), puis publication sur l'artifact be2a15f4… et fiche QG durus--D-030.

## Point du 24/12, 17:15 UTC
- Maquette 3 en ligne (artifact be2a15f4…, version 1798132050-5a36). Attend son avis : durus--D-030. Il a déjà demandé le son téléchargé : ne pas redemander.
- En cours : T-036, moteurs sans écran (branche locale lot-m1). Après son oui : refaire les écrans selon EXPERIENCE-3 et docs/refonte/maquette ; Fiabilité selon /mnt/project-files/savants/DURUS.md.

## Point du 24/12, 18:10 UTC
- T-036 assemblé : 4 moteurs sans écran (petits sons `AppSounds`, mots connus `Ui2Graph.shares`, fil du jour `Ui2Graph.days`, recherche `study.answer`). Core 364, appli 572 essais verts.
- Le 3e essai sur téléphone virtuel n'avait pas démarré : le faux téléphone ne connaissait pas la réponse qui reste. Corrigé (19 essais verts), relancé avec ce commit.
- Limites : aucune liste de mots dans le catalogue, donc les pourcentages restent cachés ; recherche 22/25 sur des phrases neuves ; mots liés en arabe à relire.

## Point du 24/12, 19:35 UTC
- Téléphone virtuel, nouvelle interface (df9d4d9) : 198 bons, 0 échec, 4 non vérifiés.
- T-036 : 16 problèmes du 1er testeur corrigés et assemblés, essais complets verts. 2e testeur neuf en cours.
- À faire dans les écrans après son oui : UI2.md (« Compris », « Dans les titres », mots non trouvés), message du fil selon `DayNow.why`. « fawzan » seul ne désigne personne : proposer les savants de ce nom.

## Point du 24/12, 19:50 UTC
- T-036 : 2e tour, 11 problèmes corrigés et assemblés. L'écran « Lequel ? » (`Understood.maybe`) reste à faire avec les écrans de la maquette 3.
- T-037, sa demande de 19:07 : « Clic au milieu » pour de vrai dans Durus, dessin 🟣 Fable dans SANS-REGARDER.md (nom : « Sans regarder »), construction en cours. Ses choix : /mnt/project-files/qg-maquette-idees/sauvegardes-ses-idees/2026-12-24_19h08/mission-clic-au-milieu.md. Son idée « Cartes de Durus » (cartes faites seules depuis la vidéo, 5 par jour, stock) : même dossier, idees.jsonl, pas encore validée au-delà du but.

## Point du 24/12, 20:15 UTC
- T-037 « Sans regarder » construit et assemblé (core 415, appli 624, faux téléphone 21 essais verts ; user.db v3). Reste : testeur neuf, téléphone virtuel (étape 12b), vrai téléphone (20 cartes).
- Connu : une carte nouvelle ratée revient en fin de séance puis le lendemain ; le retour après 30 minutes qu'il veut n'existe pas encore.

## Point du 24/12, 21:00 UTC
- GRAND RETOUR sur la maquette 3 : DEMANDES-4.md (42 points), texte entier SES-MOTS-2.md. D-030 = changer des choses. Suite : faits vérifiés (FAITS-4.md), dessin 🟣 Fable (EXPERIENCE-4.md), maquette 4 sur la même adresse, dire « maquette » ou « pour de vrai ».
- « Sans regarder » : 8 problèmes corrigés et assemblés (67fddac) ; téléphone virtuel vert avant ces corrections. Reste un 2e testeur neuf.

## Point du 24/12, 21:15 UTC
- Faits prêts : FAITS-4.md (possible ou non), PROGRAMME-FAITS.md (12 étapes sourcées, cartes de science), LIVRES-FAITS.md (format des livres ; planche /mnt/project-files/durus-maquette/livre/planche.json).
- En cours : dessin 🟣 Fable EXPERIENCE-4.md, puis maquette 4. « Sans regarder » : 5 problèmes du 2e testeur en correction (rapport /tmp/t37c, liste ci-dessous).
  1 leçon bloquée si on ne touche pas à l'étape 2 (EyesFree.kt:359,404) ; 2 consigne dite une seule fois ; 3 reculer perd le son de la carte d'avant (EyesFreeRun.kt:103) ; 4 « Pas d'Internet » dit à tort (EyesFree.kt:467) ; 5 leçon sans mot (433) ; 6 test CardsModelTest instable (attendre tonight == 9 puis REVIEW).

## Point du 24/12, 21:45 UTC
- EXPERIENCE-4.md écrit par 🟣 Fable (dessin de la maquette 4). Suite : construire en lots (§12), sources de la maquette dans /tmp/t12/src (git local) et docs/refonte/maquette.
- « Sans regarder » : derniers points corrigés et assemblés. Téléphone virtuel lancé sur ce commit.

## Point du 25/12, 00:55 UTC
- Maquette 4 assemblée (3 lots + liens) : /mnt/project-files/durus-maquette/maq4.html ; sources dans docs/refonte/maquette (sans img.js ; git local /tmp/t12/src, branche m4, eb464e8).
- Essais automatiques réussis. Reste : testeur neuf, corrections, publier sur l'artifact be2a15f4 (même adresse), fiche QG D-031, micro de retour (/channel_private/retour-micro.md).
- « Sans regarder » : essai téléphone de cb504d4 : 1 échec, étape 24 « l'ancienne interface s'ouvre » après pm clear (écran resté au logo ~30 s, aucun plantage dans le journal). Cause non trouvée.
- Modèle du fil passé sur Sonnet (demande du propriétaire, 25/12).
- T-037, étape 24 : la nouvelle tentative de lancement après pm clear n'a jamais dessiné l'app (au logo ~3 min, `am start -W` très probablement sans réponse : étape 186 s au lieu de 8 s). Cause non confirmée (aucun plantage ; pas de trace des fils). Code de « Sans regarder » non exécuté par l'ancienne interface au démarrage. L'essai garde maintenant un fichier `.etat` (lancement, processus, fils Java, journal de l'app) et ne montre plus l'écran d'une étape d'avant : lire ce fichier si cela revient.
- T-037, étape 24, cause trouvée (.etat du 25/12 01:58) : « Destroy timeout of remove-task » d'Android, 1 s après `pm clear`, tue l'app relancée (« failed to attach »). C'est l'essai, pas l'appli : `depart()` ferme Durus, puis attend 5 s après `pm clear` ; le faux téléphone rejoue le cas. Reste : essai sur téléphone virtuel.

## Point du 25/12, 03:00 UTC
- Maquette 4 en ligne (artifact be2a15f4, version 1798167315-b660, db + dictation). Attend durus--D-031. Fiche progress durus-maquette-4.
- Retours de sa part : collection `retours/` de la base de la maquette (à lire à chaque réveil) et réponse à D-031.
- « Sans regarder » : essai téléphone relancé sur 90d911a ; lire origin/test-report.

## Point du 25/12, 04:47 UTC
- « Sans regarder » : essai téléphone virtuel réussi sur 7c2c326 (209 bons, 4 non vérifiés). T-037 fini. Reste : durus--D-031.

## Point du 25/12, 11:55 UTC
- Faits : 10 cartes (artifact 135b72cb) et 10 designs (artifact 84008c5c). Sources : docs/refonte/maquettes-10/ (sans img.js ; il est dans /tmp, reconstruit depuis maquette 4).
- Attend durus--D-032 (ses coeurs : collection coeurs/ de chaque artifact ; micro : retours/, merge {lu} dès lecture). NE PAS améliorer l'appli (DEMANDES-5 C, T-043) avant son oui.

## Point du 25/12, 19:10 UTC
- 2e essai : cartes (artifact 198c24b7), 10 designs (artifact 81f13008). Attend durus--D-033 (coeurs : coeurs/v2-… ; micro : retours/, merge {lu}). Appli actuelle (T-043) : pas avant son oui.
- Sources : docs/refonte/maquettes-10/v2 (images base64 lourdes non copiées : versions finies dans /mnt/project-files/durus/maquettes-10/v2/).

## Point du 26/12, 03:35 UTC
- 3e essai des cartes (ses mots : SES-MOTS-5-cartes.md) : artifact 60dd2fd6-9e1c-418c-8e3d-910a5f3c67ee, 5 cartes + onglet formes d'image. Sources : docs/refonte/maquettes-10/v3 (version finie : /mnt/project-files/durus/maquettes-10/v3/).
- Attend durus--D-034 (coeurs : coeurs/ ; micro : retours/, merge {lu}). Designs v2 (81f13008) pas encore commentés. Appli (T-043) : pas avant son oui.

## Point du 26/12, 07:15 UTC
- Ses cœurs sur le 3e essai : carte A ; image en rectangle. 4e essai (SES-MOTS-6-cartes.md) : artifact 8c047808-0612-4db6-be09-963fbbcf461c, 3 versions de A + 5 présentations du hadith. Sources : maquettes-10/v4.
- Attend durus--D-035 (cœurs coeurs/v4-… ; micro retours/, merge {lu}). Appli (T-043) : pas avant son oui.

## Point du 26/12, 21:40 UTC
- 5e essai des cartes (SES-MOTS-7-cartes.md) : artifact f343ab6d-cad9-4643-b774-16808d7253ed (comments déclaré : ne jamais unwatch). Sources : maquettes-10/v5.
- Attend durus--D-036. Réveil ou passage : lire retours/ sans « lu », coeurs/v5-… (réglages : coeurs/v5-reglages). Appli (T-043) : pas avant son oui.

## Point du 28/12, 03:10 UTC : PASSATION (le travail continue dans le projet « Durus »)
- État : rien dans l'appli, rien publié. Carte 2 « Serré » = base des prochaines maquettes (CARTE-VALIDEE.md, SES-MOTS-8-cartes.md). D-036 et D-037 appliquées.
- Attend sa réponse : aucune décision Durus ouverte (passation/durus) ; avis sur les 10 designs (artifact 81f13008) pas donné.
- Prochaine étape : la prochaine maquette part de « Serré » ; vert « nouveau » clair et saturé, non fluo. Appli (T-043) : seulement après un nouveau oui.
- Pièges : le micro de la maquette v5 (f343ab6d) réveille encore l'ANCIEN fil : le nouveau projet doit faire `watch` sur ses maquettes et lire retours/. Dans tasks.json, plusieurs tâches « doing » (T-007, 012, 013, 021-024, 038) sont anciennes : à revoir, rien ne tourne. Autres pièges : passation/durus.

## Point du 28/12, 03:30 UTC
- Retours du 28/12 sur les 10 designs : DEMANDES-7.md (lus, marqué `lu`).
- Maquette 11 « le sentier » (une seule appli) : artifact e7022ab5-6d34-4bb3-bfb7-c07c6d9fc4b6, sources `maquette-11/`. Attend son avis : base `retours/` (micro). Appli (T-043) : pas avant son oui.
- Chat famille gratuit (lu 28/12, pas essayé) : Supabase gratuit (base 500 Mo, pause après 1 semaine sans activité, données gardées) ou Cloudflare ; FCM gratuit pour les notifications ; les fichiers Firebase demandent la formule payante.

## Point du 28/12, 04:15 UTC
- Avis dans la maquette 11 : le micro prévient maintenant le fil (capacité `comments`, `micro.js` de la v5). Au réveil : lire `retours/` sans `lu`, marquer `lu`, fermer l’attente. Pas encore vu avec sa vraie voix.

## Point du 28/12, 05:30 UTC (« Oui aux 3 », point 1)
- PR 14 (maquette 11) réunie ici. Construit, caché derrière les 7 appuis : carte « Serré » (cards/SerreCard.kt), sentiers (assets/paths.json, 5 listes de la chaîne officielle de Raslân), onglets Aujourd'hui · Sentiers · Shorts · Mots · Explorer (« Mon fil » sur Aujourd'hui), Shorts avec « Rester » (extraits des compilations, 3 s).
- Essais ici : core + appli verts. Pas vu sur un vrai téléphone. Rien sur main : publier demande un nouveau oui.
- Pas fait : test avant/après, pop-up hadith, sentiers d'autres savants (seulement 3 chaînes marquées officielles).
- Maven Central répond 429 sur cette machine : miroir dans ~/.gradle/init.d (hors dépôt).
- Testeur : 5 défauts (sentier reverrouillé à la relecture, Shorts qui coupait la leçon, mini-lecteur absent, « suivant » passant les verrous, « Rester » sur leçon déjà commencée) corrigés dans 3bbf55a. Reste : « à partir de ce moment » (recherche) peut finir une leçon neuve en sautant près de la fin.
- 28/12, 05:35 UTC : la version publiée à la famille (main, c7046eb) est reprise dans cette branche (fe28e32). Différences voulues du nouveau lecteur : il reprend dès que le réseau revient, sans limite de 30 min ; les nouveaux écrans ui2 n'ont pas les nouveautés des écrans de main.

## Point du 29/12, 17 h 25 UTC
- Il a choisi « J'attends le nouveau visuel » : rien n'est publié, aucune question en attente. Le Coran enchaîné, la recherche des sourates, les signalements de son et le nouveau lecteur (c78ceba, essais sur téléphone virtuel réussis) restent sur cette branche et partiront avec le nouveau visuel, après une nouvelle question sur la version exacte.
- Visuel validé dans la maquette le 29/12 17 h 05 (fil des maquettes), avec des changements encore à faire. La fenêtre de mise à jour (PR 21) a été retirée de la version : pour la remettre, annuler l'annulation b38a3b9.
- Avant de publier le nouveau visuel : catalogue des leçons et parité des réglages manquent (docs/STATE.md, T-068).
