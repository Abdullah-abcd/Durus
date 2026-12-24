# Durus — faits de fiabilité (T-008)

Lecture complète de `app/src/main`, commit `e0f09e9`, 24/12/2026. Rien n'a été compilé ni essayé sur un vrai téléphone.
- **[code]** : le défaut se lit directement dans le code. **[NC]** : non confirmé, il faut un essai pour être sûr.
- Taille : S = moins d'une demi-journée, M = 1 à 3 jours, L = plus. Chemins relatifs à `app/src/main/java/com/durus/app/`.
- Gravité : 🔴 grave (coupe la vidéo, perd des données, touche tout le monde), 🟠 gênant, 🟡 mineur ou à venir.

## 0. Ce que disent les vrais téléphones

`origin/inbox:reports.jsonl` : 157 lignes, dont 43 de vrais téléphones (114 viennent de l'émulateur `v1.0.99999`).
Téléphones : DOOGEE Smini (20), Samsung SM-G981B (13), OnePlus 8 Pro (7), Samsung SM-S938B (2), Xiaomi (1).

| Panne réelle | Nombre | Versions |
|---|---|---|
| Téléchargement refusé : YouTube demande « êtes-vous un robot ? » (`SignInConfirmNotBotException`) | 13 (Samsung 11, OnePlus 2) | 66, 70 |
| Réponse YouTube trop courte (`ParsingException`) | 1 | 84 |
| Lecture refusée, aucun autre chemin réseau | 1 | 84 |
| Sous-titres refusés par les 5 clients essayés | 1 | 70 |
| Signalé par des gens : mauvais savant (2), vidéo cassée (1) | 3 | — |

**La panne n° 1 mesurée est le refus « robot » de YouTube** (2 téléphones, plusieurs essais des mêmes leçons possibles). Aucun plantage ni gel reçu d'un vrai téléphone, mais ce n'est
pas une preuve : ces rapports peuvent se perdre (F1). Les blocages de lecture n'envoient aucun rapport.

## 1. Versions des moteurs

| Pièce | Dans l'app | Dernière stable | À savoir |
|---|---|---|---|
| NewPipeExtractor | v0.27.2 | v0.27.2 | À jour |
| Media3 | **1.5.1** (`app/build.gradle.kts:95-99`) | **1.11.2** (15/12/2026) | 6 versions de retard (1.6 à 1.11) ; 1.12 est en RC |
| Kotlin / AGP | 2.4.21 / 8.7.3 | non vérifié | compileSdk 35, minSdk 26 |
| Compose BOM / coroutines / Coil / OkHttp | 2024.12.01 / 1.9 / 2.7 / 4.12 | non vérifié | anciennes |

Media3, ce que la mise à jour apporte ([notes officielles](https://github.com/androidx/media/blob/release/RELEASENOTES.md)) :
- **1.6.0** : le service reste au premier plan 10 min après une pause, un arrêt ou une erreur (aide A3 et A5). Attention :
  `onTaskRemoved` doit alors appeler `pauseAllPlayersAndStopSelf()` (`player/PlaybackService.kt:131-136` fait `stopSelf()`).
- **1.6.1** : une notification fermée par l'utilisateur ne revient plus.
- **1.9.0** : détection d'un lecteur bloqué (`StuckPlayerException`, délai de 10 min par défaut en chargement, réglable) ;
  wake lock activé par défaut ; `DefaultPreloadManager` sait pré-télécharger sur disque (utile pour les Clips).
- **1.9** demande minSdk 23 : pas de problème (26 ici). Le compileSdk exigé par 1.11 est à vérifier au moment de la mise à jour.

NewPipeExtractor ([versions](https://github.com/TeamNewPipe/NewPipeExtractor/releases)) :
- v0.26.3 contourne l'obligation SABR de YouTube en passant par un autre client ; v0.26.4 répare la suite des playlists ;
  v0.27.0 retire des clients ANDROID/IOS ; v0.27.1 ne concerne pas YouTube. Contenu de v0.27.2 : non confirmé.
- Conclusion : l'app dépend d'un contournement qui peut tomber n'importe quel jour. Il faut un plan B (B2).

## 2. Défauts classés

### A. Lecture vidéo
#### A1 🔴 La réparation automatique d'un chargement bloqué ne marche jamais [code] — `player/Playback.kt:549-573` — S
- La boucle fait `if (!p.isPlaying) continue` (l.556) AVANT le contrôle « bloqué depuis 10 s » (l.562). Or `isPlaying` est
  toujours faux pendant un chargement : le contrôle n'est jamais atteint.
- Scénario : réseau très lent, la roue tourne sans fin, l'app ne tente rien.
- Correction : déplacer le contrôle avant le `continue`, avec un test. Puis utiliser la détection de Media3 1.9+, délai court.
#### A2 🔴 Une coupure de réseau arrête la leçon et rien ne la relance [code] — `Playback.kt:366-375, 296-351` — M
- `onPlayerError` réessaie tout de suite, sans attente, 2 fois au plus : tunnel ou ascenseur = tout est épuisé.
- Le compteur `attempt` n'est jamais remis à zéro après une lecture réussie (seulement l.302). Longue leçon : 1er lien
  expiré → essai 1, 2e → mode secours 480p, 3e → arrêt.
- La reprise au retour du réseau n'existe que dans l'écran lecteur, et seulement pour le refus « robot »
  (`ui/player/PlayerScreen.kt:153-165`). Écran éteint ou mini-lecteur : rien. Et si le MÊME réseau revient, `changes` ne bouge
  pas forcément (`core/Network.kt:28-33`).
- Correction : reprise dans la couche lecteur, pas dans l'écran. Attente croissante, écoute du réseau, compteur remis à zéro
  après 30 s de lecture saine, et des types d'erreur séparés (réseau / lien expiré / format / refus / vidéo supprimée).
#### A3 🔴 La position peut repartir à zéro et écraser la sauvegarde [code ; moment où Android tue le service : NC] — S
- `Playback.kt:265-268` : `reload()` prend `player?.currentPosition`. Si le service a été détruit puis recréé, le nouveau
  lecteur est vide et vaut 0. `playOrRecover()` (l.111-114, bouton Lecture de `ui/player/PlayerControls.kt:147`) part de 0,
  puis la sauvegarde des 5 s remplace la vraie position.
- Scénario : pause à 48 min, on quitte, Android arrête le service, on revient, Lecture → 0:00 et la place est perdue.
- Le mini-lecteur (`togglePlay`, l.226-233) lit la position gardée : il est correct.
- Correction : une seule fonction « reprendre » qui lit la position enregistrée ; ne jamais enregistrer un recul non voulu.
#### A4 🔴 Qualité fixe : une connexion faible ne fait pas baisser l'image [code] — `player/engine/NewPipeEngine.kt:55-60, 111, 147-154, 188` — L
- Le moteur choisit une seule hauteur (720p par défaut) et ne donne que celle-là au lecteur : aucune adaptation possible.
- Aucun cache vidéo sur disque ; réserve de lecture laissée aux valeurs par défaut. Revenir en arrière retélécharge.
- Scénario : 3G ou Wi-Fi faible le soir → arrêts répétés, alors que 240p ou 360p passerait.
- Correction : manifeste DASH avec 3 ou 4 hauteurs du même codec (Media3 choisit), cache disque (`CacheDataSource`), départ
  bas sur réseau mobile, passage au son seul en dernier recours.
#### A5 🟠 Épisode suivant écran éteint : enchaînement fragile [NC] — `Playback.kt:81-92, 378-411, 455-470` — M
- À la fin, le lecteur est « terminé » : le service peut perdre le premier plan pendant les 8 s de compte à rebours et la
  recherche réseau. La préparation du suivant se fait au début (l.335), mais son cache dure 30 min (`NewPipeEngine.kt:112`) :
  pour toute leçon plus longue, il faut tout redemander à ce moment-là.
- Correction : préparer le suivant 60 s avant la fin et l'ajouter à la vraie file Media3 ; pas de compte à rebours en arrière-plan.
#### A6 🟠 Appuyer sur Lecture relance tout sur réseau lent [code] — `Playback.kt:115-118` — S
- 3 s après l'appui, si ça ne joue pas encore, tout est rechargé, même si le chargement avançait normalement ou si un appel
  téléphonique bloque le son.
- Correction : supprimer ce délai, le remplacer par la surveillance d'A1 (aucun octet reçu depuis N s).
#### A7 🟠 Une erreur de l'ancienne vidéo touche la nouvelle [code] — `Playback.kt:366-371, 526-531` — S
- La vidéo A continue pendant que B se prépare. Si A échoue, l'erreur est appliquée à B (essais consommés, chargement relancé).
- Correction : attacher chaque erreur, essai et tâche à un identifiant de lecture.
#### A8 🟠 Une leçon finie peut revenir dans « Continuer » [code ; fréquence NC] — `data/repo/LibraryRepository.kt:45-54`, `Playback.kt:354-399` — S
- À la fin, deux sauvegardes partent en parallèle (« en pause, pas finie » et « finie »), sans ordre garanti.
- Correction : une seule file d'écriture ordonnée, et « finie » ne peut être annulée que par une nouvelle lecture.
#### A9 🟠 Menus qualité et langue vides après 30 min [code] — `NewPipeEngine.kt:120-122, 170-186` — S
- Ils lisent un cache périmé au bout de 30 min. Correction : garder ces choix dans l'état de la lecture en cours.

**A10 🟠 Leçon téléchargée dont le fichier a disparu : lecture impossible [code]** — `Playback.kt:327-329`, `data/repo/DownloadRepository.kt:96` — S
- Les 3 essais relisent le même fichier absent ; jamais de retour vers internet. Scénario : ménage dans les fichiers.
- Correction : vérifier que le fichier existe, sinon passer en ligne et proposer de retélécharger.

**A11 🟠 Série introuvable pour toujours après une panne passagère [code]** — `data/repo/CatalogRepository.kt:158-181`, `Playback.kt:419-433` — S
- L'échec réseau est enregistré comme « cette vidéo n'a pas de playlist » (`-`), sans date de fin.
- Correction : ne garder que les vraies réponses négatives, avec une durée de vie (7 jours).

**A12 🟡 Le son repart seul dans une voiture ou une enceinte [code, voulu à l'origine]** — `player/PlaybackService.kt:57-80` — S
- Tout appareil Bluetooth audio relance la leçon pendant 24 h. Correction : réglage, casques seulement, délai plus court.

**A13 🟡 Le lecteur est un objet global de 612 lignes, sans test [code]** — `player/Playback.kt` — L
- File, réseau, reprise, recommandations, compte à rebours et réglages sont mêlés. C'est la cause commune d'A1 à A9.
- L'état n'est pas gardé si Android ferme l'app : le lecteur et l'écran ouvert sont perdus.
- `FallbackEngine` ne contient qu'un moteur : le « secours » prévu n'existe pas.

### B. YouTube et réseau
#### B1 🔴 Trop de demandes à YouTube, sans chef d'orchestre [code ; lien avec le blocage probable, NC] — L
- Ouvrir une leçon : la vidéo, la suivante, jusqu'à 5 clients pour les sous-titres (`data/source/SubtitleSource.kt:56-83`),
  recherche de vidéos et de playlists (`PlayerScreen.kt:749, 782`), chaîne puis jusqu'à 6 playlists (`CatalogRepository.kt:158-178`).
- Accueil : 30 onglets « Direct » toutes les 10 min (`data/hub/Lives.kt:18-25`). Clips : 40 chaînes (`CatalogRepository.kt:269`).
- Flux RSS : 77 chaînes actives toutes les 30 min (`work/RefreshWorker.kt:39`) et à l'ouverture ; les 334 une fois par semaine.
- Aucune limite commune ni priorité. Après un refus, tout le reste continue d'insister.
- Correction : une seule porte vers YouTube (`YoutubeGate`) : la vidéo demandée passe d'abord, débit limité, arrêt de tout le
  secondaire pendant 15 à 60 min après un refus. Surtout, **préparer catalogue, séries, directs et recommandations côté serveur**
  (GitHub Actions → fichier JSON) : le téléphone ne demande à YouTube que la vidéo regardée.
#### B2 🔴 Un seul moteur : si YouTube change, toute l'app s'arrête [code] — `player/engine/` — L
- La mise à jour automatique toutes les 6 h (`build.yml`) aide, mais il faut attendre NewPipe puis que chacun installe.
- Correction : garder l'interface `StreamEngine` et ajouter un vrai second chemin. Au minimum : le lecteur YouTube officiel intégré
  (IFrame), ou l'ouverture dans YouTube, proposé dès le refus. (Avec IFrame : pubs possibles et pas de son écran éteint.)
#### B3 🟠 « En ligne » alors qu'il n'y a pas internet, et l'inverse [code] — `core/Network.kt:16-37`, `ui/home/HomeScreen.kt:131-134` — S
- L'app ne vérifie pas que le réseau marche vraiment (Wi-Fi d'hôtel = « en ligne »). Une perte de 1 s remplace tout l'Accueil
  par l'écran hors ligne, puis le remet : on perd sa place.
- Correction : `NET_CAPABILITY_VALIDATED`, délai de 3 s, et un bandeau au lieu de remplacer la page.
#### B4 🟠 Délais longs, sans limite totale [code] — `core/Http.kt` — S
- 20 s de connexion et 30 s de lecture par demande, aucun `callTimeout`. Correction : 8 s / 15 s / 25 s au total.
#### B5 🟡 Traduction des titres par une adresse Google non officielle [code] — `data/translate/TitleTranslator.kt:134` — M
- Peut être coupée sans prévenir. Correction : titres traduits à l'avance dans le catalogue serveur.
#### B6 🟠 Un lien partagé peut lire une vidéo hors liste blanche [code] — `ui/MainActivity.kt:120-139` — S
- `handleLink` → `playById` joue n'importe quelle vidéo YouTube. C'est contraire à la promesse « que des vrais savants ».
- Correction : contrôler la chaîne ; sinon, écran « cette chaîne n'est pas dans Durus ».

### C. Téléchargements
#### C1 🔴 Fichier abîmé ou incomplet marqué « terminé » [code ; non reproduit] — `work/DownloadWorker.kt:103-139, 155-163` — M
- Chaque ajout relance le travail avec `REPLACE`. L'ancien ne s'arrête qu'entre deux morceaux de 4 Mo : pendant ce temps deux
  travaux peuvent écrire à la fin du même fichier.
- Si YouTube renvoie un morceau vide, la boucle sort (l.135) et la leçon est marquée `DONE` (l.138) même si elle n'est pas entière.
- Scénario : on ajoute une 2e leçon pendant le téléchargement de la 1re → son haché ou qui s'arrête au milieu.
- Correction : file unique (`KEEP` / `APPEND_OR_REPLACE`), contrôle d'arrêt dans la boucle intérieure, écriture à une position
  précise, taille finale vérifiée, nom `.part` jusqu'à la fin. Étudier le `DownloadManager` officiel de Media3.
#### C2 🟠 Peut télécharger la voix doublée au lieu de l'arabe [code] — `data/source/NewPipeSource.kt:111-125` — S
- Choix par format et débit, sans regarder la piste « originale ». La lecture en ligne, elle, le fait (`pickAudio`).
- Correction : une seule fonction de choix du son pour les deux.
#### C3 🟠 Téléchargement bloqué pour toujours si son fichier a été effacé [code] — `DownloadWorker.kt:76, 113` — S
- L'ancienne adresse reste gardée, « Réessayer » échoue toujours. Correction : fichier absent → recommencer à zéro.
#### C4 🟡 Pas de notification visible, travail coupé par Android vers 10 min [code] — M
- Reprise prévue, mais lente pour une longue série. Choix fait après la boucle de plantages de la v31 : ne pas remettre un
  service au premier plan sans essai sur vrais téléphones.

### D. Fluidité et démarrage
#### D1 🔴 Pendant une lecture, l'app refait un gros travail toutes les 5 s [code ; effet ressenti NC, à mesurer] — L
- `LibraryRepository.save` (l.45-54) réécrit la liste entière (jusqu'à 1000 leçons en JSON), relit et décode 20 listes, copie
  toute la table de progression, puis prévient tous les écrans.
- L'Accueil recalcule alors `home.journey` et `home.recent` (`HomeScreen.kt:154-160`), qui décodent jusqu'à 300 contextes et
  peuvent aller sur le réseau.
- `HomeScreen` écoute 14 flux en haut de page (l.131-153), `PlayerScreen` 6 (l.113-154) : un changement redessine toute la page.
- Correction : tables normalisées (`context_items`), mise à jour de la seule position, flux de position séparé, chaque carte
  écoute sa propre progression, parcours recalculé seulement quand une leçon se termine.
#### D2 🔴 Base de données et fichiers lus sur le fil d'affichage [code] — M
- Démarrage : `core/AppGraph.kt:43-73` (ouverture et migration, ~18 réglages, fichiers des savants) et `DurusApp.kt:22` →
  `update/Updater.kt:138-151` (analyse d'APK). Ensuite : `MainActivity`, `ForYouScreen`, `ClipsScreen`, réglages.
- Scénario : écran figé au lancement sur téléphone modeste ; risque de gel si une grosse écriture est en cours.
- Correction : démarrage asynchrone derrière l'écran de lancement, réglages dans DataStore, `StrictMode` qui échoue en test.
#### D3 🟠 L'APK public n'est pas optimisé [code] — `app/build.gradle.kts` — M
- `isMinifyEnabled=false`, toutes les icônes embarquées (`material-icons-extended`), aucun baseline profile.
- Correction : R8 avec règles pour NewPipe/Rhino, icônes copiées une à une, baseline profile (Accueil, lecteur, Clips).
  À valider par le téléphone virtuel avant publication : R8 peut casser NewPipe.
#### D4 🟠 Chaque titre traduit redessine tous les titres [code] — `ui/components/Components.kt:112-120`, `TitleTranslator.kt:110` — S
- Une seule grande carte partagée. Correction : un flux par titre, ou la traduction déjà dans la donnée.
#### D5 🟠 Recherche et sujets : balayage complet [code] — `data/search/SearchIndex.kt`, `data/db/Daos.kt:95-110` — M
- 20 000 titres mis en mémoire, `LIKE '%…%'` sans index. Correction : table SQLite FTS avec texte normalisé.
#### D6 🟠 Clips : une vue lecteur recréée par page, image seule préchargée [code] — `ui/clips/ClipsScreen.kt` — M
- Correction : `DefaultPreloadManager` de Media3, avec 2 ou 3 lecteurs réutilisés.
#### D7 🟡 Caches sans limite [code] — `Components.kt:560-585` (`MemCache`), `Playback.kt:419`, table `kv`, table `translations` — S
- Ils ne se vident jamais. Correction : taille maximale et date de fin.
#### D8 🟡 Images : aucun réglage commun [code] — S
- Pas d'`ImageLoader` défini. `ShortCell` essaie jusqu'à 3 adresses par clip. Correction : chargeur unique, taille demandée, repli gardé.

### E. Données
#### E1 🔴 Une liste blanche vide viderait l'app de tout le monde [code] — `data/source/WhitelistSource.kt:29-38`, `CatalogRepository.kt:82-85` — S
- `[]` est accepté et enregistré : plus aucune chaîne, donc écrans vides. Une liste à moitié pleine fait aussi supprimer les
  vidéos des chaînes absentes (`deleteOtherChannels`). Scénario : un script publie un mauvais fichier.
- Correction : refuser moins de N chaînes ou une chute de plus de 20 %, garder la version d'avant, écrire puis renommer, et le
  même contrôle avant publication.
#### E2 🟠 Vieux clips montrés comme nouveaux [code] — `data/source/NewPipeSource.kt:64-68`, `data/db/Daos.kt:50-53` — S
- Sans date, on invente « maintenant moins i heures », et cela écrase la vraie date. À l'inverse, une durée apprise plus tard
  n'est jamais gardée (`values.remove("duration")`) : durée 0 pour les vidéos venues du RSS.
- Correction : date inconnue = vide ; ne remplacer que par une donnée meilleure.
#### E3 🟠 Migrations sans filet [code] — `data/db/Database.kt:19-65` — M
- Erreurs des `ALTER` avalées, pas de test, pas de retour arrière prévu. Correction : schémas gardés dans le dépôt et test de
  chaque version 1→n avec de vraies données (Room le fait officiellement).
#### E4 🟠 Réglages et listes perdus en cas d'écritures croisées [code] — `data/repo/SettingsRepository.kt:86-88`, `Signals`, `SeenClips`, `Activity`, `Pins` — S
- Lire puis réécrire sans verrou. Correction : DataStore, ou de vraies tables avec transaction.
#### E5 🟡 Sauvegarde Android restaurée sur un autre téléphone [code] — `AndroidManifest.xml:17` — S
- `allowBackup=true` sans règle : des téléchargements « terminés » sans fichier. Correction : exclure `downloads` et les états.
#### E6 🟠 Mauvais savant affiché (2 signalements réels) — `CatalogRepository.scholarOf` (l.183), `data/search/NameMatcher.kt` — M
- Le savant est deviné par le nom dans le titre. Cause exacte des 2 cas : non confirmée.
- Correction : attribution faite et vérifiée côté serveur, par vidéo ; dans le doute, afficher la chaîne et non un savant.

### F. Plantages, rapports, publication
#### F1 🔴 Les plantages et les gels peuvent ne jamais arriver [code] — `core/CrashReporter.kt:86-105`, `ui/MainActivity.kt:311-323` — S
- Marqué « envoyé » AVANT l'envoi, dont le résultat est ignoré. Sans réseau à ce moment, le rapport est perdu.
- Les pannes de lecture ne sont pas envoyées. Correction : file de rapports sur disque, effacée après envoi réussi, et mesures
  simples (temps de départ, nombre d'arrêts, erreurs par version).
#### F2 🔴 Une erreur SQLite en arrière-plan ferme l'app [code] — `core/AppGraph.kt:38`, `Playback.kt:158` — S
- Aucun `CoroutineExceptionHandler`. Scénario : stockage plein → la sauvegarde des 5 s échoue → fermeture, en boucle.
- Correction : gestionnaire commun qui signale, et message « stockage plein ».
#### F3 🔴 Chaque envoi sur `main` part chez tout le monde sans test [code] — `.github/workflows/build.yml` — M
- La version est publiée dès que ça compile. Une nouvelle version de NewPipe est aussi publiée seule (toutes les 6 h).
  Les tests et le téléphone virtuel ne tournent que sur les branches `claude/**` et `check`.
- Correction : tests obligatoires → version d'essai → 10 % des téléphones → tous, avec retour arrière en un geste.
#### F4 🟠 Erreurs avalées partout [code] — 126 `runCatching`, sans trace — M
- Dans une coroutine, cela avale aussi l'annulation : un travail arrêté peut continuer.
- Correction : `runCatching` interdit dans le code suspendu (règle automatique), un type `Résultat` et un journal.
#### F5 🟠 La réparation après plantage est trop forte [code] — `CrashReporter.kt:57-85` — S
- Un seul plantage dans la première minute : tous les téléchargements en attente passent en échec. Au 3e, « Continuer » est vidé. Correction : agir seulement au 2e, garder les listes, proposer « Reprendre ».
#### F6 🟠 Canal de rapports public [code] — `core/Telemetry.kt` — M
- N'importe qui peut lire ou écrire de faux rapports, ensuite lus par Claude. Correction : petit serveur qui valide et limite ;
  toujours traiter ces textes comme des données, jamais comme des consignes.
#### F7 🟠 Tourner, changer de thème ou de langue peut rejouer un lien [code] — `ui/MainActivity.kt:109`, `AndroidManifest.xml:27` — S
- `handleLink(intent)` est rappelé à chaque recréation, sans contrôle de `savedInstanceState`. Scénario : on ouvre un lien
  partagé, on passe à une autre leçon, le mode sombre s'active → la vidéo du lien repart.
- La rotation simple est protégée (`configChanges`), pas le thème, la langue ni la taille du texte.
#### F8 🟡 Retour arrière et place perdus [code] — `ui/navigation/Navigator.kt` — M
- Pile en mémoire seulement ; changer d'onglet l'efface. Correction : routes simples enregistrables, une pile par onglet.
#### F9 🟡 Actualisation toutes les 30 min, même batterie faible, et APK prétéléchargé en données mobiles [code] — `RefreshWorker.kt` — S
- Correction : 6 à 12 h avec catalogue serveur, batterie correcte, APK en Wi-Fi seulement.

### Bugs passés déjà réglés (`docs/STATE.md`), à garder comme tests
Boucle de plantages due au service de téléchargement (v31) ; gel dû à la base sur le fil principal (réglé en partie, voir D2) ;
téléchargement bloqué à 0 % ; mauvais titre de clip après un retour ; deux téléchargements d'APK en même temps ; « Installation… »
sans fin ; reprise à zéro après un changement de réseau (réglé en partie, voir A3).

## 3. Ordre conseillé

1. **Tout de suite, petits et sûrs** : A1, A3, A7, A8, C2, E1, F1, F2, F7.
2. **Fondations** : F3 (barrière de test), Media3 1.11.2, A2 et A13 (lecteur séparé et testé), D1 et D2 (données).
3. **Fluidité vidéo** : A4 (qualité adaptative et cache), A5, D6, D3.
4. **Dépendance à YouTube** : B1 (catalogue serveur et porte unique), puis B2.

## 4. Fin
### (1) Sain, à garder
- Interface `StreamEngine` ; ordre des codecs (H.264 d'abord) et choix de la voix originale en lecture.
- L'ancienne vidéo continue jusqu'à ce que la nouvelle soit prête ; préparation de la suivante.
- Sous-titres séparés du lecteur : leur panne ne coupe jamais la vidéo.
- Secours IPv4/IPv6 (`core/Route.kt`), testé ; reprise des téléchargements selon la taille réelle.
- Image coupée en arrière-plan (moins de données) ; son coupé si le casque est débranché ; wake lock réseau.
- Liste blanche livrée dans l'app et mise à jour à distance ; une seule actualisation à la fois (verrou), 8 chaînes en parallèle.
- Installation des mises à jour (`Updater`) : verrou, reprise, essayée sur Android 11, 14 et 16 virtuels.
- Clés stables sur les listes ; SQLite en WAL ; textes en 3 langues ; idée d'auto-réparation après plantage (à adoucir).
### (2) Dix garde-fous
1. **Publication bloquée** sans tests unitaires, essai sur téléphone virtuel et déploiement progressif.
2. **Lecteur = machine à états pure** (demandé, chargement, lecture, attente réseau, refusé, fini), testée sans Android.
3. **Un identifiant par lecture** : toute réponse ou erreur d'une ancienne lecture est ignorée.
4. **Une seule porte vers YouTube** : priorité, débit, pause après refus ; un test compte les demandes par écran (budget).
5. **Un seul écrivain pour la progression**, ordonné ; test : jamais de recul non voulu, « fini » reste fini.
6. **Aucun accès disque ou réseau sur le fil d'affichage** : `StrictMode` fait échouer l'essai.
7. **Données à distance validées** (nombre minimum, chute maximum, format) avec retour à la dernière bonne version.
8. **Migrations testées** depuis chaque ancienne version ; écritures de fichier par « écrire puis renommer ».
9. **Aucune erreur muette** : règle automatique contre `runCatching` dans le code suspendu, erreurs typées, rapport conservé.
10. **Mesure de fluidité** (Macrobenchmark) : départ, défilement, ouverture d'une vidéo ; l'essai échoue si c'est plus lent.
### (3) Tests existants et trous
- **Unitaires** : un seul fichier, `RouteTest.kt`, 2 tests (réseau IPv4/IPv6). Rien sur le lecteur, la base, le tri, la recherche.
- **Téléphone virtuel** (`tests/phone/essai.py`, Android 14, un modèle) : 5 situations (français, arabe sombre, grand texte, sans
  internet, petit écran) avec 14 appuis et 250 gestes au hasard, plus le Coran hors ligne. Réussi = ouvert sans plantage.
- **Mise à jour** (`essai_maj.py`) : Android 11, 14, 16, avec un faux serveur. Bon modèle à copier.
- La branche `test-report` ne contient en ce moment qu'un essai **annulé** (`status=cancelled`), sans `rapport.json`.
- **Trous** : aucune vidéo réellement lue (YouTube refuse les serveurs GitHub : 85 des 114 rapports de l'émulateur) ; réseau
  lent ou coupé pendant la lecture ; écran éteint ; épisode suivant ; service tué ; téléchargements ; migrations ; stockage plein ;
  app fermée par Android ; fluidité mesurée ; Samsung, Xiaomi et DOOGEE réels.
- **À faire** : un faux YouTube local (petites vidéos, erreurs, lenteur) branché sur `StreamEngine`, pour tester tout cela sans blocage.
### (4) Carte de l'app
**Écrans** (`Navigator.kt`, pile en mémoire, pas de routes en texte) : onglets Accueil, Pour toi, Clips, Coran, Ma liste. Pages :
Chaîne, Playlist, Savant, Lecteur, Réglages, Recherche, Savants, Sujet, Nouveautés, Livre, Série (niveau), Savants préférés
(aussi l'accueil du 1er lancement), Récitateur, Dossier et sa section. Sans réseau : `OfflineHome` remplace l'Accueil.

**Tables** (`durus.db`, version 6, SQLite direct) :
| Table | Contenu |
|---|---|
| `channels`, `videos` | chaînes (url, id, nom, image) ; vidéos (id, titre, chaîne, date, durée, clip) |
| `progress` | position et durée par vidéo |
| `contexts` | listes en cours : clé `pl:` / `ch:` / `v:` / `shorts` / `wl`, leçons en JSON, index, position, fini |
| `favorites` | aimés, à voir plus tard, playlists, abonnements |
| `downloads` | fichiers, état, collection (`size` contient en fait le nombre d'échecs) |
| `kv`, `translations` | réglages et caches divers sans fin ; titres traduits |

**Flux** :
```
GitHub whitelist.json ─► WhitelistSource ─► CatalogRepository ◄─ RSS YouTube (30 min + ouverture)
                                                 │  └─► videos/channels ─► Accueil, Pour toi, Clips, Recherche
Appui sur une vidéo ─► Playback (global) ─► NewPipeEngine ─► YouTube ─► ExoPlayer (PlaybackService)
                          │ toutes les 5 s
                          └─► LibraryRepository ─► progress/contexts ─► Accueil, Ma liste (recalcul complet, D1)
Télécharger ─► downloads ─► DownloadWorker ─► fichier m4a ─► Playback (hors ligne)
Plantage/diag ─► ntfy.sh ─► automation.yml (chaque heure) ─► branche inbox
main ─► build.yml ─► version GitHub ─► Updater ─► téléphones (sans test, F3)
```
