# Étude de faits pour la refonte de Durus (T-010), 24/12/2026

Lecture : les chiffres viennent des pages citées (souvent l'entreprise qui parle d'elle-même). « non confirmé » = pas vu à la source.
« Pour Durus » = ma proposition, pas un fait.

## 1. Premier lancement et navigation

- Duolingo : reculer l'écran d'inscription (on essaie avant de créer un compte) a donné environ +20 % d'utilisateurs actifs par jour ; les réglages suivants +8,2 %. [First Round](https://review.firstround.com/the-tenets-of-a-b-testing-from-duolingos-master-growth-hacker)
  Pour Durus : aucun compte, aucune question obligatoire ; la première chose visible est une vidéo prête à jouer.
- Duolingo a remplacé son accueil par un chemin unique parce que les gens ne savaient pas s'ils utilisaient « bien » l'appli. Aucun chiffre publié. [Duolingo](https://blog.duolingo.com/new-duolingo-home-screen-design)
  Pour Durus : l'accueil répond à « qu'est-ce que je fais maintenant ? » avec une seule grande carte et un seul bouton (Reprendre / Commencer).
- Menu caché contre visible (NN/g, 179 personnes) : sur mobile, navigation cachée utilisée 57 % contre 86 % en combiné ; découverte du contenu plus de 20 % plus faible ; 4 entrées ou moins = toutes visibles. [NN/g](https://www.nngroup.com/articles/hamburger-menus/)
  Pour Durus : 3 ou 4 onglets en bas, icône + mot, aucun menu hamburger.
- Android recommande 3 à 5 destinations dans la barre du bas. [Android](https://developer.android.com/design/ui/mobile/guides/layout-and-content/layout-and-nav-patterns)
  Pour Durus : Aujourd'hui, Explorer (recherche + filtres), Mots, Ma liste (plus tard + progression).
- Netflix : on perd la personne si rien ne l'accroche en 90 secondes ; l'image prend plus de 82 % de l'attention, 1,8 s par titre ; les visages avec une émotion lisible font mieux que les visages neutres. [Netflix](https://about.netflix.com/en/news/the-power-of-a-picture)
  Pour Durus : grandes vignettes avec le visage réel du savant (image tirée de la vidéo, jamais retouchée ni inventée), titre court, peu de texte.
- Headspace : un mini questionnaire avant de recommander un cours a fait passer les démarrages de 31 % à 63 % (+7,6 points par rapport au même cours sans questions) ; les jours de méditation réelle n'ont pas changé de façon significative. [Irrational Labs](https://irrationallabs.com/case-studies/headspace-doubled-course-starts/)
  Pour Durus : au plus 2 questions en images (niveau d'arabe, sujet), passables ; juger sur « vidéo vraiment regardée », pas sur « cours ouvert ».
- Même étude : les gens ne retrouvaient pas facilement leur cours en revenant. [Irrational Labs](https://irrationallabs.com/case-studies/headspace-doubled-course-starts/)
  Pour Durus : la reprise est en haut de l'accueil, toujours au même endroit, avec « il reste 12 min ».
- Headspace Android : réécriture complète, tests de 15 % à 80 %, note Play de 3,56 à 4,7, +15 % d'actifs par mois (plusieurs causes mêlées). [Android](https://developer.android.com/stories/apps/headspace-excellence?hl=en)
  Pour Durus : la refonte s'accompagne de tests automatiques dès le premier écran.
- Khan Academy met en avant un contenu « Next Up » personnalisé (plus de 16 millions de clics, sans comparaison publiée). [Khan Academy](https://blog.khanacademy.org/keeping-your-streak-alive-insights-tips-from-the-last-6-months/)
  Pour Durus : à la fin d'une vidéo, une seule « suite » claire ; les autres suggestions plus petites.
- YouTube (web) reprend la vidéo mise en pause sur mobile, environ 1 s avant le point d'arrêt. [9to5Google](https://9to5google.com/2021/10/03/youtube-continue-watching/)
  Pour Durus : reprendre quelques secondes avant, pour retrouver le fil de la phrase.
- Netflix « Continuer à regarder », Audible, Brilliant, Calm : aucun chiffre publié trouvé sur la reprise ou l'objectif du jour ; aucun chiffre trouvé non plus sur une durée idéale avant la première vidéo (non confirmé).
  Pour Durus : objectif maison à mesurer en test : du premier lancement à une vidéo qui joue, 1 toucher et moins de 5 s.

## 2. Revenir chaque jour sans manipulation

- Duolingo : séparer la série de l'objectif du jour (1 leçon suffit) : +3,3 % de rétention à J14, +1 % d'actifs ; mais moins de gens atteignent leur objectif. [Duolingo](https://blog.duolingo.com/improving-the-streak)
  Pour Durus : un jour compte dès un petit geste réel (quelques minutes écoutées ou quelques cartes) ; l'objectif choisi est séparé et facultatif.
- Duolingo : permettre 2 gels de série : +0,38 % d'actifs ; animation de palier : +1,7 % de nouveaux encore là à J7. [Duolingo](https://blog.duolingo.com/how-duolingo-streak-builds-habit)
  Pour Durus : jours de repos automatiques et gratuits, sans rien à acheter ni à activer.
- Série rompue affichée = les gens persévèrent moins ; l'effet est plus faible si on peut réparer (7 expériences, plus de 4 000 personnes). Conseils : ne pas notifier la rupture, compter par semaine. [INSEAD](https://knowledge.insead.edu/marketing/consumer-streaks-are-motivating-key-keeping-them-alive)
  Pour Durus : jamais « série perdue », pas de compteur remis à zéro en rouge ; « 4 jours cette semaine » et un total qui ne redescend jamais.
- « Réserve de secours » (ex. 7 jours visés, 2 jokers) : rebond après un jour manqué 55 % contre 37 % pour un objectif dur ; jusqu'à 40 % d'objectifs atteints en plus dans un défi de pas. [UCLA](https://anderson-review.ucla.edu/emergency-reserves/)
  Pour Durus : objectif proposé « 5 jours sur 7 », présenté comme normal.
- Habitude : 66 jours en moyenne ; rater une occasion n'a pas eu d'effet notable. [UCL](https://www.ucl.ac.uk/news/2009/aug/how-long-does-it-take-form-habit)
  Pour Durus : après une absence, accueil neutre : « On reprend ici ».
- Rappel : essai randomisé (abonnés Calm inactifs) : un moment fixe le matin a un peu mieux marché (OR 1,14) que les autres ; tout le monde a baissé avec le temps. [PMC](https://pmc.ncbi.nlm.nih.gov/articles/PMC8734923/)
  Pour Durus : un seul rappel, désactivé par défaut, à un moment choisi par la personne (« après Isha » par exemple) ; aucune relance.
- Duolingo envoie son rappel 23,5 h après la dernière visite ; son meilleur texte : +5 % d'actifs ; la pastille rouge sur l'icône : +6 %. [First Round](https://review.firstround.com/the-tenets-of-a-b-testing-from-duolingos-master-growth-hacker)
  Pour Durus : ne pas copier les pastilles ni les messages culpabilisants ; rappel calme, sans mascotte.
- Récompenses : les récompenses matérielles attendues diminuent la motivation intérieure (d ≈ -0,34), le retour verbal positif l'augmente (d ≈ +0,33) ; méta-analyse sur tâches de laboratoire. [Deci, Koestner, Ryan 1999](https://leeds-faculty.colorado.edu/dahe7472/deci%201999.pdf)
  Pour Durus : ni points, ni pièces, ni badges à gagner ; montrer ce qui a été appris (leçons finies, mots connus, chapitres du livre).
- Quran.com : série = au moins un verset par jour ; objectifs au choix (temps, pages, versets), surplus ou retard reporté ; aucun classement mentionné sur la page. [Quran.com](https://quran.com/product-updates/quran-reading-streaks)
  Pour Durus : objectif en leçons ou minutes choisi par la personne, et le retard se répartit sans reproche.
- Sincérité (éviter l'ostentation) : aucune étude ni avis savant vérifié ici (non confirmé).
  Pour Durus : progression privée, sur le téléphone ; pas de classement, pas de partage de série ou de score ; on partage la leçon, jamais sa performance. Aucun texte religieux ajouté sans source validée.

## 3. Applications d'islam et d'arabe

- Bayyinah TV (4,4/5, 488 avis iOS) : contenu très aimé ; plaintes : vidéos qui coupent, son des anciens cours, arrêt écran éteint sans téléchargement, « reprendre » en retard de 2 cours (dit corrigé). [App Store](https://apps.apple.com/us/app/bayyinah-btv/id1530635769?l=en), [avis](https://grand-screen.com/apps/bayyinah-tv/reviews/)
  Pour Durus : écran éteint et reprise exacte sont des exigences de base, avec tests automatiques ; enchaînement à la leçon suivante même écran verrouillé.
- Tarteel (4,7/5, ~11 000 avis iOS) : aimés : détection des erreurs, recherche à la voix, suivi ; plaintes : reconnaissance qui se trompe, prix, essai qui devient payant, batterie. [App Store](https://apps.apple.com/us/app/tarteel-%D8%AA%D8%B1%D8%AA%D9%8A%D9%84-ai-quran/id1391009396), [comparatif tiers](https://unstar.app/blog/muslim-pro-quran-majeed-athan-pillars-tarteel-quran-prayer-apps-ranked-2026)
  Pour Durus : pas de fonction « IA » qui juge la récitation tant qu'elle n'est pas fiable ; rien de payant.
- Muslim Pro : plaintes : publicités, relances Premium, lourdeur ; confiance abîmée par l'affaire des données de localisation de 2020 (l'entreprise a nié la vente). [comparatif](https://unstar.app/blog/muslim-pro-quran-majeed-athan-pillars-tarteel-quran-prayer-apps-ranked-2026), [Al Jazeera](https://www.aljazeera.com/news/2020/11/18/muslim-pro-app-denies-selling-user-data-to-us-military)
  Pour Durus : « sans pub, rien ne quitte le téléphone » écrit clairement ; peu de fonctions, bien faites.
- Quran.com : aperçu des avis trop pauvre pour conclure (non confirmé). [avis](https://justuseapp.com/en/app/1118663303/quran-by-quran-com-%D9%82%D8%B1%D8%A2%D9%86/reviews)
  Pour Durus : le prendre comme lien de référence pour le Coran plutôt que de refaire un lecteur.
- Language Reactor : aimés : sous-titres propres, statut d'un mot en un geste, audio + capture pour les cartes ; plaintes : export à modèle figé, réglages de révision limités. [forum](https://forum.languagelearningwithnetflix.com/t/my-language-reactor-review/13008) (un avis détaillé)
  Pour Durus : toucher un mot = pause, sens, « + » ; la carte prend seule la phrase, l'audio et l'image.
- Migaku : aimé pour le minage de phrases ; plaintes : plantages, audio ou capture absents des cartes, carte qui enregistre toute la vidéo, mots connus impossibles à saisir. [avis Chrome](https://chromewebstore.google.com/detail/migaku-really-learn-langu/lkhiljgmbeecmljiogckofcalncmfnfo/reviews)
  Pour Durus : découpe de l'audio bornée à la phrase et testée ; bouton « je le connais ».
- LingQ : marquer un mot connu est trop lent (il faut d'abord créer une fiche) ; la définition automatique est souvent mauvaise. [forum](https://forum.lingq.com/t/lingqing-known-words-taking-up-reading-enjoymenttime/385984)
  Pour Durus : « connu » et « à apprendre » en un geste chacun ; définitions vérifiées, sinon « sens non disponible ».
- Yomitan : fenêtre de définition au toucher, audio, plusieurs dictionnaires, carte Anki automatique. [GitHub](https://github.com/yomidevs/yomitan)
  Pour Durus : même principe sur les sous-titres, hors ligne, anglais d'abord puis français.

## 4. Cartes mémoire

- FSRS-6 (21 paramètres) est la version que décrit le wiki officiel ; FSRS-7 est sorti dans la bibliothèque de référence fsrs-rs 7.0.0 (10/11/2026) ; son arrivée dans Anki : non confirmé. [wiki](https://github.com/open-spaced-repetition/awesome-fsrs/wiki/ABC-of-FSRS), [releases](https://github.com/open-spaced-repetition/fsrs-rs/releases), [Recabulary](https://www.recabulary.com/blog/fsrs-7/)
  Pour Durus : FSRS-6 maintenant, derrière une petite interface pour changer plus tard ; garder tout l'historique des révisions.
- Kotlin : [FSRS-Kotlin](https://github.com/open-spaced-repetition/FSRS-Kotlin), FSRS-6, licence MIT, quelques fichiers sans paquet publié. Java : [java-fsrs](https://github.com/open-spaced-repetition/java-fsrs), MIT, Maven `io.github.open-spaced-repetition:fsrs` 1.0.0, Java 17, Android non mentionné, version FSRS non écrite. [Maven](https://central.sonatype.com/artifact/io.github.open-spaced-repetition/fsrs)
  Pour Durus : copier FSRS-Kotlin avec sa mention MIT (compatible avec notre GPL-3.0) et le tester contre des valeurs de référence.
- Rétention visée par défaut 90 % ; la charge monte vite au-delà ; rester sous 97 %. [manuel Anki](https://docs.ankiweb.net/manual/deck-options.md)
  Pour Durus : 90 % fixé, aucun réglage visible ; boutons « Oublié / Je sais » (deux seulement, choix maison à tester).
- 20 nouvelles cartes par jour entraînent environ 200 révisions par jour ; des centaines au début submergent. [manuel Anki](https://docs.ankiweb.net/manual/deck-options.md)
  Pour Durus : 5 nouveaux mots par jour par défaut (soit ~50 révisions), le reste attend ; séance du soir bornée, ex. 3 minutes. Ces valeurs sont une proposition.
- AnkiDroid : API `AddContentApi` (ajout direct, permission demandée), dépendance JitPack `api-v1.1.0` sous LGPL ; repli par partage, une carte à la fois. [wiki](https://github-wiki-see.page/m/ankidroid/Anki-Android/wiki/AnkiDroid-API)
  Pour Durus : envoi vers AnkiDroid en option, jamais obligatoire ; les cartes vivent d'abord dans Durus.
- Médias : `addMediaFromUri(uri, nom, "audio"|"image")` renvoie le texte `[sound:…]` ou `<img>` à mettre dans le champ. [source](https://github.com/ankidroid/Anki-Android/blob/main/api/src/main/java/com/ichi2/anki/api/AddContentApi.kt)
  Pour Durus : image et extrait audio enregistrés au moment du « + », exportables tels quels.
- Export fichier : texte avec en-têtes `#separator`, `#deck`, `#columns`, `#guid column` ; `<img src>` et `[sound:]` ; les médias doivent être copiés dans `collection.media`. [manuel](https://docs.ankiweb.net/manual/importing/text-files.md)
  Pour Durus : le texte seul ne transporte pas les médias ; utiliser l'API (ou plus tard un paquet .apkg), avec un guid stable contre les doublons.

## 5. Livres

- Un lien ordinaire vers une page Amazon ne demande ni compte ni mention d'affiliation ; les règles ci-dessous visent les « liens spéciaux » avec identifiant partenaire. [règles](https://affiliate-program.amazon.com/help/operating/policies)
  Pour Durus : lien simple, sans identifiant, ouvert dans le navigateur ou l'appli Amazon.
- Programme Partenaires : mention obligatoire « As an Amazon Associate I earn from qualifying purchases » (ou équivalent admis). [contrat](https://affiliate-program.amazon.com/help/operating/agreement)
  Pour Durus : rien à afficher tant qu'il n'y a pas de compte partenaire (aucun sans accord d'Abdullah).
- Appli mobile partenaire : présente sur Google Play, Apple ou Amazon, gratuite, contenu original, pas de pages Amazon en WebView, pas de liens masqués ou raccourcis. [règles](https://affiliate-program.amazon.com/help/operating/policies)
  Pour Durus : distribuée en APK par GitHub, elle ne remplit pas la condition « boutique d'applications » : ne pas compter sur l'affiliation.
- Compte partenaire : 180 jours pour obtenir des ventes après la demande, sinon elle peut être retirée ; frais ou fermeture après 3 ans sans revenu. [dormance](https://affiliate-program.amazon.com/help/node/topic/G7MJTPEP9NC3YKMG)
  Pour Durus : sans intérêt pour un usage familial.
- ISBN : `https://openlibrary.org/isbn/<isbn>.json` donne la fiche de l'édition ; couverture des livres arabes non vérifiée. [Open Library](https://openlibrary.org/dev/docs/api/books)
  Pour Durus : stocker l'ISBN avec chaque livre ; la fiche (titre, couverture, lien) est préparée et vérifiée à l'avance, pas devinée par le téléphone.
- Liens de recherche Amazon par ISBN (`/s?k=<isbn>`) et librairies islamiques précises : format et adresses non confirmés ici. Les liens `gp/mas/dl/android` documentés visent l'Appstore (applications), pas les livres. [doc](https://developer.amazon.com/docs/reports-promo/deeplink-to-the-amazon-client.html)
  Pour Durus : tester chaque lien de livre à la main avant publication ; prévoir plusieurs vendeurs par livre.
- Shamela : ses conditions ne donnent aucun droit de redistribution. [conditions](https://shamela.ws/page/terms)
  Pour Durus : lien vers la page du livre, ne pas embarquer ses fichiers.
- OpenITI : corpus de textes anciens utilisable gratuitement (engagement de signaler les erreurs) ; licence exacte non lue. [OpenITI](https://kitab-project.org/docs/openITI) Waqfiyah et archive.org : droits édition par édition, non confirmés.
  Pour Durus : un texte ancien libre ne rend pas libre son édition moderne ; vérifier la licence avant d'intégrer une ligne.

## 6. Android : fluidité (versions au 23/12/2026)

- Le projet : compileSdk/targetSdk 35, AGP 8.7.3, Kotlin 2.4.21, Compose BOM 2024.12.01, Media3 1.5.1 (`app/build.gradle.kts`, `build.gradle.kts`).
  Pour Durus : la refonte part des versions à jour ci-dessous, montées une par une avec la CI.
- Stables : Compose 1.13.1, Material3 1.5.0, BOM 2026.12.00 (correspondance Material3 non lue). [Compose](https://developer.android.com/jetpack/androidx/releases/compose), [BOM](https://developer.android.com/develop/ui/compose/bom/bom-mapping)
  Pour Durus : BOM 2026.12.00.
- Stables : Media3 1.11.2 (1.12 en RC), Navigation 3 1.2.2, AGP 9.5.x. [Media3](https://developer.android.com/jetpack/androidx/releases/media3), [Nav3](https://developer.android.com/jetpack/androidx/releases/navigation3), [AGP](https://developer.android.com/build/releases/gradle-plugin)
  Pour Durus : Navigation 3 et Media3 1.11.2 ; vérifier compileSdk exigé avant la montée.
- R8 en mode complet : Reddit : démarrage à froid 40 % plus rapide, 30 % d'ANR en moins (un cas). [Android](https://developer.android.com/blog/posts/fully-optimized-wrapping-up-performance-spotlight-week)
  Pour Durus : activer R8 + réduction des ressources, et tester la lecture sur la version release (NewPipe/Rhino demandent des règles « keep » : à vérifier).
- Baseline Profiles : exécution environ 30 % plus rapide dès le premier lancement ; Compose n'en fournit que pour ses propres bibliothèques. [Android](https://developer.android.com/develop/ui/compose/performance/baseline-profiles)
  Pour Durus : générer un profil (accueil, défilement, ouverture du lecteur) avec Macrobenchmark en CI ; effet d'une installation par APK à mesurer.
- Geste retour prédictif : animations système sur Android 15+ pour les applis qui utilisent les API de retour prises en charge ; bloquer le retour à la racine les désactive. [Android](https://developer.android.com/develop/ui/compose/system/predictive-back-setup)
  Pour Durus : `BackHandler`/`PredictiveBackHandler` seulement, jamais `onBackPressed`.
- Transitions à éléments partagés : avec retour prédictif, toutes versions de Navigation 3 ou navigation-compose ≥ 2.8. [Android](https://developer.android.com/develop/ui/compose/animation/shared-elements/navigation)
  Pour Durus : la vignette grandit en lecteur ; une seule animation signature, courte.
- Préchargement : Media3 a `DefaultPreloadManager`, qui classe les éléments par proximité. [notes](https://developer.android.com/jetpack/androidx/releases/media3), [blog](https://android-developers.googleblog.com/2025/09/introducing-preloading-with-media3.html)
  Pour Durus : préparer d'avance l'adresse de flux de la vidéo « Reprendre » et de la suivante ; limiter en données mobiles.
- Image dans l'image : `supportsPictureInPicture`, `setAutoEnterEnabled` (Android 12+), `sourceRectHint` ; ratio hors 2,39:1 – 1:2,39 = plantage. [Android](https://developer.android.com/develop/ui/compose/system/pip-setup)
  Pour Durus : PiP automatique en quittant une vidéo, ratio borné par le code, repli avant Android 12.

## Risque à garder en tête

- Les règles de l'API YouTube interdisent la lecture en arrière-plan, le blocage des pubs et le téléchargement ; Durus n'utilise pas cette API (NewPipe), mais va contre leur esprit. [règles](https://developers.google.com/youtube/terms/developer-policies-guide) En 2026, YouTube a fermé des contournements de lecture en fond dans des navigateurs. [9to5Google](https://9to5google.com/2026/02/02/youtube-background-playback-workarounds-not-working-third-party-browsers/)
  Pour Durus : « plus aucun problème de vidéo » ne peut pas être garanti : moteur remplaçable, mise à jour automatique, secours par lecteur officiel, message clair en cas de panne ; diffusion familiale seulement.
