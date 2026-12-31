# Faits 3 : son, liens, textes, recherche, retour, mises à jour, cartes (T-032, 24/12/2026)

Code lu au commit `60fcf98` (`app/…` = `app/src/main/java/com/durus/app/…`). Rien essayé sur un téléphone.
« Non confirmé » = pas vérifié. « Conseil » = mon avis.

## A. Le son des cartes
**Réponse : oui, l'appli peut ne prendre que quelques secondes. Le plus souvent, elle ne devrait rien redemander : le son vient de passer pendant la leçon.**

Existant
- Le téléchargement prend le son seul (m4a) par morceaux de 4 Mo, avec un début et une longueur choisis (`app/work/DownloadWorker.kt:123-127, 175`).
- Chaque piste adaptée connaît la place de son en-tête et de sa table des temps (`core/…/media/Tracks.kt:18-27`).
- Le lecteur garde les 300 derniers Mo lus (`app/player2/MediaSources.kt:101`).
- Les cartes rejouent le passage (`app/ui2/cards/LessonVoice.kt:104`) sans rien garder (`app/player/PlayerParts.kt:82`). `ClipSource.kt` prévoit d'ajouter une source sans toucher aux écrans.
- Media3 1.11.2, déjà dans l'appli, sait télécharger une partie d'un fichier : `DownloadHelper.getDownloadRequest(…, startPositionMs, durationMs)` ([notes 1.8.0](https://github.com/androidx/media/blob/release/RELEASENOTES.md)). Il donne la plage du passage, **pas l'en-tête** : il faut aussi garder l'en-tête et la table (lu dans `DownloadHelper.java`, 1.11.2).

Conseil
1. Carte créée pendant la leçon : lire le passage dans le cache du lecteur, avec 0,3 s de marge (`Sentences.kt`), et le copier sans ré-encoder (`MediaExtractor` + `MediaMuxer`, fournis par Android) dans `filesDir/cards/<id>.m4a`. **0 demande à YouTube** si les octets sont encore là.
2. Sinon : 1 recherche de la leçon (2 demandes, `app/net/NewPipeDownloader.kt:38-42`), l'en-tête, puis une plage par passage. Une leçon à la fois, par la porte `YoutubeGate`, en Wi-Fi par défaut.
3. La carte joue ce petit fichier : sans Internet, sans attente.
4. Échec : la carte rejoue la leçon en ligne, comme aujourd'hui ; 3 nouveaux essais au plus.

Place : 116 Ko pour 7 s, 130 Ko avec l'image, donc 130 Mo pour 1 000 cartes (FAITS-audio §5). Pris sur le réseau : un peu plus, taille non confirmée.

À tester sur téléphone : copie depuis le cache, coupe exacte.

**Comment les autres durent**
- **NewPipe** : F-Droid, son propre dépôt, GitHub. Il écrit que le mettre sur le Play Store viole les règles de Google. Aucun compte ([README](https://github.com/TeamNewPipe/NewPipe)).
- **Seal** : [F-Droid](https://f-droid.org/en/packages/com.junkfood.seal/index.html) ; met à jour yt-dlp tout seul.
- **yt-dlp** : 15 versions entre le 29/01 et le 12/12/2026 ([journal](https://github.com/yt-dlp/yt-dlp/blob/master/Changelog.md)).
- Le point commun : pas de compte, pas de Play Store, code ouvert, **réparation rapide**. NewPipe est tombé en janvier 2026, réparé vers le 29/01 par la 0.28.2 ([PiunikaWeb](https://piunikaweb.com/2026/01/28/newpipe-content-unavailable-error-fix/)).

**Ce qui est arrivé en vrai**
- youtube-dl : retiré de GitHub en 2020 après une plainte DMCA, remis le 16/11/2020 ([GitHub](https://blog.github.com/news-insights/policy-news-and-insights/standing-up-for-developers-youtube-dl-is-back/)).
- Vanced (appli YouTube modifiée) : arrêté en mars 2022 « pour raisons légales » ([TorrentFreak](https://torrentfreak.com/youtube-vanced-app-forced-to-shut-down-for-legal-reasons-220314/)).
- Invidious : arrêt demandé par YouTube en juin 2023 ([Slashdot](https://news.slashdot.org/story/23/06/15/1956200/youtube-tells-open-source-privacy-software-invidious-to-shut-down)).
- NewPipe, Seal : aucune action en justice trouvée (non confirmé).

**Risques pour l'utilisateur**
- Compte : yt-dlp prévient qu'un compte **utilisé avec l'outil** peut être banni ([wiki](https://github.com/yt-dlp/yt-dlp/wiki/Extractors)). Je n'ai vu aucune connexion Google dans le code lu : ne jamais en ajouter.
- Adresse : trop de demandes = refus temporaire. yt-dlp cite environ 300 vidéos par heure sans compte (même page). Durus se limite à 60 demandes par heure et s'arrête 15, 30 puis 60 min après un refus (`core/…/gate/GateRules.kt:56-57`). Un vrai Samsung a déjà été refusé (`inbox`, v1.0.70).
- 5 secondes ou une vidéo entière : même recherche de départ, moins d'octets. Aucune preuve trouvée que l'un soit plus puni que l'autre.
- Règle : les [conditions de YouTube](https://www.youtube.com/static?template=terms&gl=FR&hl=fr) interdisent de télécharger sans permission, même 5 secondes, même en famille. Le téléchargement déjà présent aussi. C'est au propriétaire de décider.

## B. Ouvrir un lien YouTube dans Durus (Android 12 et plus)
**Réponse : possible, mais la personne doit le régler elle-même, une fois. Aucune appli ne peut le faire à sa place.**
- Ouverture automatique sans réglage : il faut que le site cite l'appli. [Le fichier de youtube.com](https://www.youtube.com/.well-known/assetlinks.json) ne cite que des applis de Google.
- Une seule appli par site. Si YouTube est installé, il faut d'abord lui retirer ses liens ([Android](https://developer.android.com/training/app-links/verify-applinks)).
- `ACTION_APP_OPEN_BY_DEFAULT_SETTINGS` ouvre la bonne page de Durus. Elle peut manquer sur certains téléphones ([Settings.java](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/provider/Settings.java)).

| Moyen | Gestes (comptés d'après la doc, pas sur téléphone) |
|---|---|
| Réglage, YouTube absent ou déjà réglé | environ 8, une fois : bouton dans Durus, « Ouvrir les liens », « Ajouter un lien », 4 cases, « Ajouter » |
| En plus si YouTube est installé | environ 2 : couper « Ouvrir les liens » de YouTube |
| **Partager → Durus** | environ 2 ou 3 à chaque fois, **aucun réglage**, YouTube reste intact |

- L'appli déclare déjà les 4 adresses YouTube et le partage (`AndroidManifest.xml:42-56`). Une vidéo absente donne un message bref (`app/ui/MainActivity.kt:145-153`). À faire : la fenêtre « Ouvrir quand même » et le bouton de réglage.
- Conseil : montrer « Partager → Durus » d'abord, le réglage en option.

## C. Textes des vidéos et part de mots connus
**Réponse : le texte s'obtient pour une vidéo ouverte, pas « pour toutes ». Le pourcentage serait faux aujourd'hui.**
- L'appli lit les sous-titres d'origine, humains ou automatiques, avec 2 essais au plus (`app/data/source/SubtitleSource.kt:47-86`). Lecture serveur : refusée (FAITS-contenu §2).
- Part des vidéos avec sous-titres automatiques arabes : **non confirmé**, aucune mesure. Sous-titres humains : 0,6 % en moyenne (FAITS-contenu §2).
- La mesurer : le téléphone note, pour chaque vidéo ouverte, « arabe automatique / humain / aucun / refus » et le délai (non confirmé lui aussi). 400 vidéos donnent ± 5 points, mais seulement sur ce que la famille regarde.
- À l'avance : 2 ou 3 demandes par vidéo (calcul), pour 60 par heure au total. Conseil : **le fil du jour et la suite, 5 à 10 par jour, en Wi-Fi**, texte gardé. Jamais le catalogue entier.

**Compter les mots**
- `:core/words` découpe les sous-titres, enlève voyelles et lettres collées (و، ف، ب، ال، ـها…), puis cherche dans une liste (`WordFinder.kt:39-112`).
- **Limite mesurée** : 2 000 lemmes ne relient que 65 % des mots des titres ; sur des sous-titres, non mesuré (FAITS-contenu §5). Un « 90 % » affiché serait donc inventé.
- Calcul honnête : mots connus ÷ mots **reconnus**, en comptant les répétitions, sans les noms propres. Si moins de 85 % des mots sont reconnus (seuil maison) : pas de badge.

**Seuils dans la recherche** (surtout en anglais, langue étrangère ; transfert à l'arabe non confirmé)

| Étude | Résultat |
|---|---|
| Hu et Nation 2000, lecture | 80 % : personne ne comprend assez ; 95 % : 35 à 41 % des gens ; conseil 98 % ([résumé dans Schmitt](https://www.lextutor.ca/cover/papers/schmitt_etal_2011.pdf)) |
| Laufer 2010, lecture | 95 % minimum, 98 % idéal (cité par Durbahn) |
| Schmitt 2011, lecture | pas de seuil net : 90 % → 50 % compris, 95 % → 60 %, 98 % → 68 % ([PDF](https://www.lextutor.ca/cover/papers/schmitt_etal_2011.pdf)) |
| van Zeeland 2012, écoute | 90 % → 7,35/10, 95 % → 7,65, 98 % → 8,22 ([réplication](https://www.cambridge.org/core/product/1D217A56A2E0056E67802A6A8360FDDE/core-reader)) |
| **Durbahn 2024, vidéo** | **95 % idéal, 80 % minimum** ([Cambridge](https://www.cambridge.org/core/product/DFCA6605076705D5762C98F286D16B27)) |

- Conseil : **95 % et plus vert « facile » ; 80 à 94 % orange « avec les sous-titres » ; moins de 80 % gris « avec la traduction »**. Pas de rouge : un débutant verrait tout en rouge.
- D'abord un simple tri « le plus facile pour toi », sans chiffre. Le thème passe avant.

## D. Chercher avec une phrase
Aujourd'hui, la recherche exige **tous** les mots tapés (`app/data/catalogdb/CatalogStore.kt:255-258`) : « une vidéo sur le jeûne quand tu es au Hajj » a peu de chances de trouver.

| Option | Prix officiel lu le 24/12/2026 | Problème |
|---|---|---|
| Gemini gratuit | 0 $ ; limites visibles seulement dans [AI Studio](https://ai.google.dev/gemini-api/docs/rate-limits) | textes utilisés par Google et lisibles par des humains ; **offre gratuite interdite pour une appli proposée en Europe** ; interdit si l'appli peut être utilisée par des moins de 18 ans ([règles](https://ai.google.dev/terms)) |
| Gemini 3.1 Flash-Lite | 0,25 $ / 1,50 $ par million de tokens ([prix](https://aistudio.google.com/docs/pricing)) | règle des 18 ans, Internet, clé |
| Claude Haiku 5.5 | 0,10 $ / 0,50 $ (Haiku 4.5 : 1 $ / 5 $) ; moitié prix en lots ; pas d'offre gratuite, 5 $ au départ ([prix](https://platform.claude.com/docs/about-claude/pricing)) | Internet, clé |
| Gemini Nano (ML Kit) | gratuit | DOOGEE absent de la [liste](https://developers.google.com/ml-kit/genai) : **non** sur le S Mini |
| Modèle de sens embarqué | gratuit | [multilingual-e5-small](https://huggingface.co/Xenova/multilingual-e5-small/tree/main/onnx) : 118 Mo ; [EmbeddingGemma 1](https://ai.google.dev/gemma/docs/embeddinggemma) : moins de 200 Mo de mémoire |

- Le S Mini a un Helio G99, 8 Go de mémoire et Android 13 ([GSMArena](https://m.gsmarena.com/doogee_smini-12647.php)) : un modèle de 118 Mo devrait tenir ; vitesse non confirmée. Il faudrait aussi environ 160 Mo pour 418 000 titres (calcul).
- **Clé** : jamais dans l'appli, un APK s'ouvre. À l'avance : secret GitHub Actions. En direct : petit relais, par exemple Cloudflare Workers (100 000 demandes gratuites par jour, [prix](https://developers.cloudflare.com/workers/platform/pricing/)), avec une limite par téléphone.

**Recommandation unique : tout préparer sur le serveur, chercher dans le téléphone.**
1. Une table relue de mots liés fr/en/ar (jeûne = صيام = صوم = fasting ; Hajj = حج = Arafat) et des sujets par vidéo, livrée avec le catalogue.
2. Le téléphone enlève les mots vides, élargit, trie : d'abord les vidéos qui touchent **tous** les thèmes, puis une partie.
3. Raison : gratuit, immédiat, sans Internet, rien ne sort du téléphone.

Une IA peut aider **une fois** à ranger les titres : 418 000 titres × 40 tokens lus et 30 écrits = environ 4 $ avec Haiku 5.5 en lots (mon calcul, hors consignes et réflexion). Payer demande l'accord du propriétaire. Essayer d'abord 50 phrases réelles ; si moins de 8 sur 10 donnent une bonne vidéo dans les 5 premières, ajouter alors le relais.

## E. Résumés
- Essai réel sur une plateforme vidéo : un résumé qui **donne les faits réduit les vues** ; un résumé à suspense les augmente en histoire et sciences humaines, les réduit en science ([HICSS](https://scholarspace.manoa.hawaii.edu/items/19eb99cd-e714-498e-a39f-b984fba302af)).
- Poser une question avant la vidéo aide à retenir ce point : 76 % contre 67 % au test ([Toftness](https://pure.royalholloway.ac.uk/files/30437641/JARMAC_Toftness_et_al.pdf)).
- Erreurs : 45 % des réponses d'assistants sur l'actualité ont un problème important ([UER](https://www.ebu.ch/news/2025/10/ai-s-systemic-distortion-of-news-is-consistent-across-languages-and-territories-international-study-by-public-service-broadcaste)). Sur l'islam, le meilleur des modèles testés sans recherche : 48 % de bonnes réponses ([2026](https://www.arxiv.org/pdf/2601.07528)). Risque : faire dire au savant ce qu'il n'a pas dit.

**Recommandation : pas de résumé.** Sous le titre, une seule ligne : **la question à laquelle la vidéo répond** (« Peut-on jeûner le jour de Arafat pendant le Hajj ? »), sans la réponse, tirée du titre ; rien si le titre ne la dit pas. Chapitres seulement s'ils viennent de la chaîne.

## F. Revenir chaque jour
1. Montrer une série **intacte** motive ; montrer une série **cassée** fait moins continuer. L'effet baisse si on peut réparer (7 études, [Silverman et Barasch](https://www.colorado.edu/business/faculty-research/2023/04/19/or-track-how-broken-streaks-affect-consumer-decisions)).
2. Essai avec 60 000 élèves au Pérou : message de série, +2,8 points de connexion (base 5,3 %) ; rappel personnalisé, +3,8 ; rappel simple, +1,4 ([2026](https://www.ipr.northwestern.edu/documents/working-papers/2026/wp-26-05.pdf)).
3. GitHub a retiré ses compteurs en 2016 : les longues séries ont baissé, et les jours à une seule action aussi. Le compteur pousse donc aussi à faire le minimum ([étude](https://ar5iv.labs.arxiv.org/html/2006.02371)).
4. Petit objectif : quand Duolingo a séparé la série de l'objectif du jour, +3,3 % de gens encore là à 14 jours ([Duolingo](https://blog.duolingo.com/improving-the-streak)).
5. Gel de série : en permettre 2 a donné +0,38 % d'actifs ([Duolingo](https://blog.duolingo.com/how-duolingo-streak-builds-habit)).
6. Jokers prévus d'avance : après un jour raté, 55 % reviennent contre 37 % ([UCLA](https://anderson-review.ucla.edu/emergency-reserves/)).
7. Habitude : 66 jours en moyenne ; rater une fois n'a pas d'effet notable ([UCL](https://www.ucl.ac.uk/news/2009/aug/how-long-does-it-take-form-habit)).
8. Carte de chaleur seule : non confirmé, aucune étude trouvée.

(4 à 7 : FAITS-etude §2.) Conseil : calendrier vert dont les jours vides restent **neutres**, « 5 jours sur 7 », 5 minutes suffisent, total qui ne baisse jamais, un seul rappel choisi.

## G. Fenêtre de mise à jour
- Android 12 et plus peut installer **sans question** si l'appli se met à jour elle-même, a la permission et vise une version assez récente ([PackageInstaller](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/content/pm/PackageInstaller.java)). Durus remplit ces conditions (`Updater.kt:251-253`, `AndroidManifest.xml:13`, cible 35). Android peut quand même demander (`Updater.kt:280-290`). Android 8 à 11 : toujours une confirmation.
- La première fois : autoriser Durus à installer (`Updater.kt:87-94`).
- L'appli **se ferme** pendant l'installation. Elle ne se rouvre seule que si « Afficher par-dessus les autres applis » est accordé ; sinon une notification à toucher (`UpdatedReceiver.kt:16-23`, [règle Android](https://developer.android.com/guide/components/activities/background-starts)).
- Rapports `inbox` : le S Mini passe bien de version en version ; gestes et durée non notés.
- **On peut dire** : « 1 bouton. Tes cartes et ta liste restent. D'habitude, rien d'autre à faire. »
- **Seulement avec la permission** : « Durus se rouvre seul ». Sinon : « touche la notification ».
- **Ne pas promettre** : une durée en secondes, ni « jamais de question ».

Fichier déjà pris à l'avance (`app/ui2/data/AppUpdates.kt:39`) : proposer à l'ouverture, avec « Plus tard ».
**À prévoir** : Google étend au monde entier en 2027 la vérification des développeurs, y compris hors Play Store, par étapes ([Help Net Security](https://www.helpnetsecurity.com/2026/11/20/android-developer-verification-power-users/)). Compte gratuit pour amateurs, sans pièce d'identité : 50 appareils ([Android](https://developer.android.com/developer-verification) ; un billet de juin disait 20). Effet sur les mises à jour d'une appli déjà installée : non confirmé.

## H. Cartes
1. **Rien ne bouge** : garder ensemble ce qui va ensemble aide à apprendre (g = 0,63 ; 58 comparaisons ; [TUM](https://www.clearinghouse.edu.tum.de/wp-content/uploads/2019/06/CHU_KR-23_Schroeder-2018_Lernmaterial.pdf)). Devant et derrière identiques : pas d'étude directe trouvée.
2. **Une seule chose par carte** : le mot. La phrase est là pour aider ([20 règles](https://www.supermemo.com/en/archives1990-2015/articles/20rules), règle 4).
3. **Moins de texte = plus vite** (règle 12) : phrase courte.
4. **Mots qui se ressemblent** : une grande cause d'oubli (règle 11).
5. **Texte + son + image** : moins d'oublis que le texte seul (58,8 contre 83,2 ; 25 personnes, noms concrets ; [étude](https://jurnal.usk.ac.id/SiELE/article/view/39630/0)).

**50 mots par jour, combien de révisions ?**
Méthode : calcul des 21 réglages de `core/cards/Fsrs6.kt` recopié en Python et comparé aux valeurs de référence du dépôt (1 098 étapes, 0 écart ; notes « oublié » et « je sais »). 365 jours simulés, mémoire moyenne de FSRS, 70 % de mots sus à la première note, ratés revus le jour même. Moyenne sur 14 jours.

| Mots par jour (souvenir visé 90 %) | 1 mois | 3 mois | 6 mois | 1 an |
|-|-|-|-|-|
| 5 | 17 | 29 | 36 | 50 |
| 15 | 51 | 87 | 108 | 149 |
| **50** | **176** | **290** | **363** | **492** |
| 50, visé 85 % | 117 | 212 | 271 | 388 |

- À ajouter : les mots nouveaux, et les ratés revus le jour même (à 50 mots : 42 à 75 par jour).
- Si une carte prend 8 s (hypothèse), 50 mots = environ 36 min par jour au bout d'un mois, 82 min au bout d'un an.
- Anki annonce pareil : environ 10 révisions par mot nouveau ([manuel](https://docs.ankiweb.net/manual/deck-options.md)).

Conseil : 5, 10, 15 en vue. Dans « personnaliser », écrire le temps prévu (« 50 mots : environ 35 min par jour bientôt, plus d'une heure dans un an »).
