# Durus, l'architecture de la refonte (T-011) — 24/12/2026

Sources : `SES-MOTS.md`, `FAITS-fiabilite.md` (A1…F9 = ses défauts), `FAITS-contenu.md`, `FAITS-etude.md`, `EXPERIENCE.md` (écrans, §6 à §8 font foi pour le classement, les recommandations et la progression). Code lu : `app/` au commit `e754580`.
« non confirmé » = pas vu à la source ; à vérifier au lot indiqué. Rien ici n'a été compilé.

## 0. Versions vérifiées le 24/12/2026 (pages officielles)
| Pièce | Aujourd'hui | Cible | Vérifié |
|---|---|---|---|
| Media3 | 1.5.1 | **1.11.2** (stable, déc. 2026 ; 1.12 en RC, non prise) | minSdk 23 depuis 1.9 ; `StuckPlayerException` (1.9) ; wake lock par défaut (1.9) ; pré-cache dans `DefaultPreloadManager` (1.9) ; `ContentFrame` dans `media3-ui-compose` (1.9). compileSdk exigé : **non confirmé** |
| Navigation 3 | — | **1.2.2** (18/11/2026) | `androidx.navigation3:navigation3-runtime` et `-ui` ; **compileSdk 36** ; `NavDisplay`, `NavKey`, `rememberNavBackStack`, éléments partagés (1.1), `NavigationBackHandler` (1.2) |
| Room | — | **2.8.5** (09/09/2026) | minSdk 23, KSP, Kotlin ≥ 2.0, `room-ktx` vide, plugin Gradle `androidx.room` (schémas exportés), AGP ≥ 8.4. `androidx.room3` : état non confirmé, non pris |
| AGP / compileSdk | 8.7.3 / 35 | **8.13.x / 36** | API 36 demande AGP ≥ 8.9.1 ; AGP 8.13 demande Gradle ≥ 8.13 (le CI a 8.14.3). AGP 9.4 demande Gradle 9.6 |
| FSRS-Kotlin | — | copie de `FSRS.kt` + `models.kt` | FSRS-6, 21 paramètres, MIT, pas de paquet publié, utilise `java.time` |
| NewPipeExtractor | v0.27.2 | inchangé, suivi automatique (§8) | depuis v0.27.0 : Java 17, jetons PoToken ANDROID/IOS retirés |
- rejeté : AGP 9.x maintenant, parce que Gradle 9.6 et le Kotlin intégré changeraient tout le build en même temps que la refonte. Exception : si Compose 1.13 (BOM 2026.12.00) exige compileSdk 37 (non confirmé), il faut AGP ≥ 9.1.1 ; l'erreur `checkAarMetadata` du lot B0 tranche.
- À ajouter : `kotlinx.serialization` (clés de navigation, JSON du catalogue ; remplace `org.json`), KSP, DataStore, `kotlinx-coroutines-test`.

## 1. Principes : des mécanismes, pas des promesses
| # | Invariant | Mécanisme qui le rend impossible à casser | Tue |
|---|---|---|---|
| I1 | La logique ne dépend pas d'Android | module Gradle `:core` en Kotlin/JVM pur : `import android.*` ne compile pas | A13 |
| I2 | Une réponse d'une ancienne lecture ne touche jamais la nouvelle | lecteur = fonction pure `reduce(State, Event) → (State, Effects)` dans un seul fil ; chaque effet et chaque événement porte un `PlayId` ; le tri des `PlayId` périmés est fait à **un seul endroit**, avant `reduce` | A1, A6, A7 |
| I3 | La position ne recule pas seule ; « fini » reste fini | un seul écrivain (`ProgressWriter`, file ordonnée) ; la règle est **dans le SQL** de l'unique `UPSERT` (§4.3) ; un test d'architecture interdit `ProgressDao` ailleurs | A3, A8, D1 |
| I4 | Aucune demande à YouTube hors budget | un seul `OkHttpClient` YouTube, construit dans `net/HttpClients.kt`, avec `GateInterceptor` ; `OkHttpClient.Builder()` interdit ailleurs (test d'architecture) ; une requête sans étiquette de priorité échoue | B1 |
| I5 | Une vidéo hors liste blanche ne peut pas être jouée | `PlayerController.play()` n'accepte qu'un `AuthorizedVideo`, dont le constructeur est privé au paquet `catalog` de `:core` ; seule `Catalog.authorize(id)` en fabrique | B6 |
| I6 | Un mauvais fichier distant ne vide jamais l'app | validation + signature + bascule dans une transaction + dernière bonne version gardée ; la base du catalogue est **séparée** de la base personnelle | E1 |
| I7 | Une mise à jour ne perd pas de données | schémas Room exportés, test de chaque migration, schéma **additif** vérifié par test, copie de la base avant migration, import de l'ancienne base sans y écrire | E3 |
| I8 | Rien sur le fil d'affichage | Room refuse les requêtes sur ce fil (jamais `allowMainThreadQueries`) ; `StrictMode` + `penaltyDeath` en essai | D2 |
| I9 | Aucune erreur muette | type `Outcome<T>` ; règle detekt : `runCatching` et `catch (e: Exception)` interdits dans le code suspendu ; `CoroutineExceptionHandler` commun ; rapports dans une file sur disque (`outbox`) effacée après envoi réussi | F1, F2, F4 |
| I10 | Un écran = un seul état | `StateFlow<UiState>` immuable par écran ; la position de lecture est un flux à part, lu au dessin | D1, D4 |
| I11 | Rien n'est publié sans essais | le travail de publication a `needs:` tous les essais ; `main` ne publie plus seul ; le téléphone n'installe que ce que `updates.json` signé lui attribue | F3 |
| I12 | Les essais sont exacts | `Clock`, `Random` et `Dispatcher` injectés partout dans `:core` ; temps virtuel | — |

**Ce que rien ne peut garantir.** YouTube peut casser NewPipe n'importe quel jour, refuser un téléphone (« robot », panne n° 1 mesurée : 13 cas), imposer un nouveau format, supprimer une vidéo, et ses règles interdisent la lecture en fond. Les sous-titres peuvent manquer. Les fabricants (DOOGEE, Xiaomi, Samsung) peuvent tuer le service malgré tout. Ce qu'on garantit à la place : la panne est **reconnue en moins de 15 s**, la position n'est **jamais perdue**, un second chemin est essayé **avant** tout message, le message est clair avec une issue, et la réparation arrive sans geste autre qu'« Installer ».

## 2. Modules : quatre, pas plus
| Module | Type | Contenu |
|---|---|---|
| `:core` | Kotlin/JVM pur | `player` (machine), `media` (`DashManifestBuilder`, choix des pistes), `gate` (budgets), `catalog` (modèles, `CatalogValidator`, `authorize`), `rank`, `rec`, `plan`, `progress`, `cards` (FSRS), `words` (lemmes), `text` (`TextNorm`), `util` (`Outcome`, `Clock`) |
| `:app` | Android | Room, DataStore, Media3, NewPipe, WebView, WorkManager, écrans Compose, `update` |
| `:testing` | Kotlin/JVM | faux YouTube (`FakeYoutubeServer`, `FakeStreamEngine`), jeux de données, anciennes bases v1 à v6 |
| `:benchmark` | `com.android.test` | Macrobenchmark et profil de démarrage (module séparé obligatoire) |
- Pourquoi `:core` vaut son coût : c'est le seul moyen **compilé** d'interdire Android dans la logique ; ses essais tournent en secondes sans téléphone ; quatre agents y travaillent en parallèle dans des paquets disjoints ; le serveur lance le **même** validateur (`gradle :core:run --args=validate`).
- rejeté : un module par fonction (10 et plus), parce que pour 15 000 lignes et un seul produit le coût Gradle dépasse le gain.
- rejeté : un seul module avec des paquets, parce que rien n'empêche alors un `import android` de revenir dans le lecteur (c'est l'histoire de `Playback.kt`).
- rejeté : Hilt, parce que `AppGraph` (injection à la main) suffit ; il devient asynchrone et ne crée plus rien sur le fil d'affichage.

## 3. Lecteur
### 3.1 Pièces
```
écrans ──intent──► PlayerController (:app, un par processus) ──Event──► PlayerMachine.reduce (:core, pur)
   ▲ state: StateFlow<PlayerState>, position: StateFlow<PositionSample>          │ Effects
   └──────────────────────────────────────────────────────────────◄──────────────┤
Media3Adapter (ExoPlayer dans PlaybackService) ◄─ Prepare/Play/Seek ─┤   StreamEngine ◄─ Resolve ─┤   ProgressWriter ◄─ SaveProgress
```
- `PlayId` : entier croissant, jamais réutilisé, enregistré. Il est mis dans `MediaItem.mediaId` (`"<playId>:<videoId>"`) : tout retour de Media3 le porte.
- L'état vit dans `PlayerController`, pas dans le service : si Android détruit le service, l'état reste ; si Android tue l'app, la ligne `playback_session` (§4) le refait en `Paused`.
- La machine ne lit **jamais** `player.currentPosition`. La position ne lui arrive que par `PositionTick(playId, …)` ; au départ elle vient de la base (`progress`). C'est ce qui rend A3 impossible.

### 3.2 États, événements, effets
| État | Sens |
|---|---|
| `Idle` | rien |
| `Resolving(playId, req, mode, attempt)` | on demande les flux au moteur ; l'ancienne vidéo continue à jouer |
| `Buffering(playId, media, pos, since, lastBytesAt)` | prêt à jouer, attend des données (départ ou reprise) |
| `Playing(playId, media, healthySince)` | joue |
| `Paused(playId, media, pos, by)` | `by` = User, Focus, Noisy (casque débranché), Restored |
| `WaitingNetwork(playId, req, pos, n, retryAt)` | pas de réseau utilisable ; reprend seul |
| `Blocked(playId, req, pos, reason, exits)` | `reason` = BotCheck, EngineBroken, Gone, NoStream ; `exits` ⊆ Embed, Downloaded, Retry(at), PlanTomorrow |
| `Embed(playId, req, pos)` | lecteur officiel YouTube affiché (second moteur) |
| `Ended(playId, upNext, countdown?)` | fini ; propose la suite |
Contexte commun : `queue`, `index`, `wantPlay`, `visibility` (Foreground, Background, Pip), `net` (validated, metered), `speed`, `maxHeight`, `audioLang`.

Événements : `Play(AuthorizedVideo, queue, startAt?)`, `Toggle`, `SeekTo`, `Next`, `Prev`, `Stop`, `SetSpeed`, `SetMaxHeight`, `SetAudioLang`, `ExitChosen` · `PositionLoaded`, `Resolved`, `ResolveFailed(cls)` · `PlayerReady`, `PlayerBuffering`, `PositionTick(pos, buffered, bytes)`, `PlayerError(cls)`, `Transitioned(newVideoId)`, `PlayerEnded` · `NetChanged`, `VisibilityChanged`, `FocusChanged`, `Noisy`, `Restored(session)`, `TimerFired(kind)`. Tous sauf les réglages portent un `PlayId`.
Effets : `LoadPosition`, `Resolve(mode)`, `Prepare(media, startAt, play)`, `PlayerPlay/Pause/Seek/Stop`, `EnableVideoTrack(bool)`, `Append(nextMedia)`, `Schedule(kind, delay)`, `CancelTimers`, `SaveProgress(sample, cause)`, `PreResolve(videoId)`, `GatePenalty`, `ShowEmbed`, `Report(metric)`.

### 3.3 Transitions
| De | Événement | Vers | Effets |
|---|---|---|---|
| tout | `Play(v)` | `Resolving(new id)` | `LoadPosition`, puis `Resolve(Normal)` ; l'ancien lecteur n'est pas arrêté |
| `Resolving` | `Resolved` | `Buffering` | `Prepare(startAt = max(0, enregistré − 3 s))` ; arrêt de l'ancien |
| `Resolving` | `ResolveFailed(Network)` | `WaitingNetwork` | `Schedule(Retry, backoff(n))` |
| `Resolving` | `ResolveFailed(Refused)` | `Embed` si Foreground, sinon `Blocked(BotCheck)` | `GatePenalty`, `ShowEmbed` ou notification |
| `Resolving` | `ResolveFailed(Gone / NoStream)` | `Blocked` | marque la vidéo ; passe à la suivante de la file après 4 s |
| `Buffering` | `PlayerReady` + `wantPlay` | `Playing(healthySince = now)` | — |
| `Buffering` | `PositionTick` sans octet nouveau depuis 12 s, réseau validé | `Buffering` | 1re fois `Prepare` au même point ; 2e fois `Resolve(Fresh)` |
| `Playing` | `PositionTick` | `Playing` | `SaveProgress(Tick)` toutes les 10 s ; après 30 s sains : compteurs à zéro ; à 90 s de la fin : `PreResolve(suivante)` puis `Append` |
| `Playing/Buffering` | `PlayerError(Network)` | `WaitingNetwork(pos)` | `SaveProgress`, `Schedule(Retry)` |
| idem | `PlayerError(ExpiredLink)` | `Resolving(Fresh)` même position | 3 au plus par minute, sinon `Blocked(EngineBroken)` |
| idem | `PlayerError(Format)` | `Resolving(Safe)` puis `Resolving(AudioOnly)` puis `Blocked(NoStream)` | — |
| idem | `PlayerError(Stuck)` | `Buffering` | `Prepare` au même point |
| `WaitingNetwork` | `NetChanged(validated)` ou `TimerFired(Retry)` | `Resolving` ou `Buffering` | attente 1, 2, 4, 8, 16, 30 s puis 30 s sans fin tant que `wantPlay` ; jamais d'abandon |
| `Playing` | `Toggle`, `Focus perdu`, `Noisy` | `Paused(by)` | `PlayerPause`, `SaveProgress(Pause)` |
| `Paused` | `Toggle` | `Buffering` ; si le lecteur est vide (service recréé) : `Resolving` depuis la position enregistrée | — |
| `Playing` | `Transitioned` | `Playing(new id)` | `SaveProgress(Done)` de l'ancienne, écrite avant tout le reste |
| `Playing` | `PlayerEnded` | `Ended` | `SaveProgress(Done)` ; compte à rebours 8 s **seulement** si Foreground et suite de livre ; en Background la suite part tout de suite |
| `Blocked/Embed` | `ExitChosen` | selon la sortie | — |
| tout | `VisibilityChanged` | même état | `EnableVideoTrack(visibility ≠ Background)` |
| tout | événement dont le `PlayId` n'est pas le courant ni celui en préparation | inchangé | aucun (compté dans un rapport) |
`classify(erreur) → Network | ExpiredLink (403/410 googlevideo) | Format | Refused (robot, 429) | Gone | Stuck | LocalMissing | Unknown` est une fonction pure avec un essai par cas réel de `reports.jsonl`. `Unknown` est traité comme `ExpiredLink`.
`mode` : Normal (toutes les hauteurs) → Fresh (sans cache de résolution) → Safe (H.264 ≤ 480p ou flux unique) → AudioOnly.

### 3.4 Flux, qualité, cache
- **Qualité adaptative (A4).** `DashManifestBuilder` (`:core`, pur) écrit **un** manifeste DASH : une `AdaptationSet` vidéo avec 3 à 5 `Representation` du **même codec** (H.264 d'abord : 144, 240, 360, 480, 720) en `SegmentBase` (plages `init` et `index` de l'itag), et une `AdaptationSet` audio (piste originale, même fonction `pickAudio` pour lecture et téléchargement : C2). Media3 choisit seul la hauteur (`AdaptiveTrackSelection`). Réseau mobile : estimation de départ basse et plafond 480p par défaut. Flux OTF ou direct : chemin actuel à une hauteur. Essai : fichiers de référence + lecture du manifeste par `DashManifestParser`.
- **Cache disque.** Un `SimpleCache` LRU de 300 Mo (`cacheDir/media`) derrière `CacheDataSource` ; clé = `videoId/itag` (jamais l'adresse, qui change et expire) : revenir en arrière ne retélécharge pas, et un lien expiré se remplace sans rien perdre.
- **Téléchargements (C1, C3, A10).** Un second `SimpleCache` sans éviction (`filesDir/downloads`) rempli par `CacheWriter` dans **un** travail WorkManager unique (`KEEP`). « Téléchargé » = tous les octets de la clé sont dans ce cache. Le lecteur passe toujours par la même chaîne `téléchargé → cache → réseau` : un fichier disparu devient tout seul une lecture en ligne. Plus d'ajout en fin de fichier, donc plus de fichier abîmé. Les anciens fichiers `.m4a` restent lisibles (`download.legacy_path`).
  - rejeté : `DownloadService` de Media3, parce qu'un service au premier plan a déjà causé la boucle de plantages de la v31 ; limite acceptée : Android coupe le travail vers 10 min, il reprend là où il en était.
- **Résolution gardée** jusqu'à la date `expire=` du lien moins 10 min (plus de délai fixe de 30 min : A5, A9). Qualités et langues vivent dans `media`, donc dans l'état.
- **Préchargement.** `DefaultPreloadManager` : Courts (2 lecteurs réutilisés, D6), carte du jour et leçon suivante. En Wi-Fi : résolution + 5 premières secondes. En données mobiles : résolution de la carte du jour seulement.
- **Enchaînement écran éteint (A5).** La suivante est ajoutée à la **vraie file Media3** 90 s avant la fin : la transition se fait dans Media3, sans minuteur ni coroutine. `onTaskRemoved` appelle `pauseAllPlayersAndStopSelf()` (demandé depuis Media3 1.6).
- **Blocage.** `StuckPlayerException` de Media3 (délais réglés à la construction ; noms des réglages non confirmés) **et** la règle des 12 s de la machine, qui est testée.
- **Petite fenêtre.** `setAutoEnterEnabled(true)` (Android 12+), `onUserLeaveHint` avant ; ratio borné par `pipRatio(w, h)` pur entre 1:2,39 et 2,39:1 ; en `Pip` l'image reste active. Le mini-lecteur dans l'app est le même lecteur, autre dessin.
- **Réseau (B3, B4).** `NET_CAPABILITY_VALIDATED`, changement retenu après 3 s ; délais 8 s connexion, 15 s lecture, 25 s au total.

### 3.5 Moteurs et second chemin
`StreamEngine.resolve(videoId, mode): Outcome<ResolvedMedia>` (suspendu, plus de `MediaSource` dans l'interface : le moteur rend des descriptions de flux, `:app` construit la source).
1. `NewPipeEngine`, avec un fournisseur de jetons PoToken par WebView (porté de l'app NewPipe, GPL-3.0 ; API dans la v0.27 : non confirmé, lot B11).
2. `EmbedEngine` : lecteur officiel YouTube intégré (IFrame dans une WebView). Essayé **avant** tout message quand l'app est visible. Limites dites à l'écran : pubs possibles, pas de son écran éteint. La position est lue par l'API IFrame et passe par `ProgressWriter`. En-tête `Referer` exigé : non confirmé.
3. Sorties : leçon téléchargée, « Prévoir pour demain », nouvel essai à l'heure donnée par la porte.
- rejeté : yt-dlp embarqué, parce qu'il ajoute Python et environ 40 Mo, démarre en plusieurs secondes et subit le même refus « robot ». À revoir si NewPipe reste cassé plus de 48 h deux fois.
- rejeté : deux versions de NewPipe dans l'APK, parce que la panne vient de YouTube, pas d'une régression de NewPipe.

### 3.6 Porte unique `YoutubeGate` (logique dans `:core`, état gardé sur disque)
| Priorité | Qui | Budget |
|---|---|---|
| P0 `Play` | la vidéo que la personne vient de demander | toujours, une à la fois |
| P1 `Aux` | sous-titres de la vidéo en cours (2 clients au plus), leçon suivante | 6 par minute |
| P2 `Preload` | carte du jour, Courts voisins | 10 par 10 minutes |
| P3 `Background` | secours RSS (§5.5) | 30 par heure |
Plafond global : 60 demandes par heure hors segments vidéo (`googlevideo.com`) et images. Après un `Refused` : P1 à P3 fermées 15 min, puis 30, puis 60 ; P0 garde un essai par appui. Budgets par écran, vérifiés par essai avec le faux YouTube : Aujourd'hui 0 (1 en P2), Explorer 0, Savant 0, Livre 0, ouvrir une leçon ≤ 3, un Court ≤ 2.

## 4. Données
### 4.1 Choix
- **Room 2.8.5, deux bases.** `user.db` : précieuse, migrations strictes. `catalog.db` : jetable, refaite depuis les fichiers (`fallbackToDestructiveMigration`). Raisons : schémas exportés et `MigrationTestHelper` (E3), SQL vérifié à la compilation, flux par table (D1), fil d'affichage refusé (D2), outil officiel.
- Réglages et état de la porte : DataStore Preferences (E4).
- rejeté : SQLite direct, parce que c'est l'état actuel (erreurs avalées, aucun test, JSON dans des colonnes).
- rejeté : SQLDelight, parce qu'il fait la même chose avec un outil non officiel de plus.
- rejeté : une seule base, parce qu'un catalogue faux ou une reconstruction ne doit jamais pouvoir toucher la progression.
- Recherche : `@Fts4` (officiel dans Room) sur le texte normalisé par `TextNorm` (D5). rejeté : FTS5, parce que Room ne le déclare pas par annotation.

### 4.2 `user.db` (version 1)
| Table | Colonnes | Index |
|---|---|---|
| `video_ref` | `video_id` PK, `title`, `title_tr`, `channel_id`, `channel_name`, `scholar_id`, `duration_s`, `kind`, `visual`, `book_id`, `lesson_no`, `subjects`, `dup_group`, `snap_at` | `dup_group` |
| `progress` | `video_id` PK, `position_ms`, `duration_ms`, `done` 0/1, `done_at`, `started_at`, `updated_at` | `updated_at`, `done` |
| `journal` | `day` (jour local), `type` (listen, lesson_done, card_review, word_known, chapter_done, book_done), `ref`, `seconds`, `at` ; PK (`day`, `type`, `ref`) | `type, day` |
| `list_ctx` | `ctx_key` PK, `kind` (playlist, channel, book, compilation, single), `title`, `source_ref`, `idx`, `finished`, `updated_at` | `updated_at` |
| `list_item` | `ctx_key`, `pos`, `video_id` ; PK (`ctx_key`, `pos`) | `video_id` |
| `plan` | `id` PK, `video_id`, `ctx_key`?, `day`? (vide = « Plus tard »), `ord`, `state` (todo, done, removed), `slips`, `rule_id`?, `created_at`, `done_at` | `state, day, ord` ; unique `video_id` si todo |
| `plan_rule` | `id` PK, `ctx_key`, `days_mask`, `per_day`, `from_day`, `active` | — |
| `saved` | `key` PK, `kind` (scholar, channel, book, playlist, compilation), `ref`, `added_at`, `has_book` | `kind` |
| `download` | `video_id` PK, `audio_itag`, `video_itag`?, `bytes_total`, `bytes_done`, `state`, `fail_count`, `legacy_path`?, `collection`?, `added_at` | `state` |
| `card` | `id` PK, `guid` unique, `lemma` unique, `surface`, `sense_en`?, `sense_fr`?, `sense_state` (ok, possible, missing), `sentence_ar`, `sentence_tr`?, `video_id`, `start_ms`, `end_ms`, `image_path`?, `audio_path`?, `state` (new, review, known, suspended), `stability`, `difficulty`, `due_at`, `last_review_at`, `reps`, `lapses`, `created_at` | `state, due_at` |
| `review_log` | `id` PK, `card_id`, `at`, `rating`, `elapsed_days`, `scheduled_days`, `s_before`, `d_before` | `card_id` |
| `word_known` | `lemma` PK, `state` (known, ignored), `at` | — |
| `signal` | `video_id`, `kind` (shown, opened, skipped, hidden, shared), `at` ; gardé 180 jours | `video_id` |
| `sub_track` | `video_id`, `lang`, `auto`, `seen_at` ; PK (`video_id`, `lang`, `auto`) | — |
| `outbox` | `id` PK, `kind`, `payload`, `created_at`, `tries` | — |
| `playback_session` | `id` = 1, `ctx_key`, `idx`, `last_play_id`, `speed`, `updated_at` | — |
| `import_state` | `source` PK, `done_at`, `rows` | — |
- `video_ref` est la photo de toute vidéo que la personne a touchée : ses listes s'affichent même si le catalogue est vide ou refait.
- La position d'une liste n'existe qu'à un endroit (`progress` de la vidéo `idx`) : deux vérités ne peuvent plus se contredire (A8).
- `journal` est en ajout seul (EXPERIENCE §8). Deux déclencheurs SQL : `UPDATE` avec `seconds` plus petit → `RAISE(ABORT)` ; `DELETE` → `RAISE(ABORT)`. Les totaux ne peuvent donc pas redescendre. « Effacer mes données » supprime le fichier.

### 4.3 Écrivain unique de progression
`ProgressWriter` : un `Channel` illimité lu par une seule coroutine ; chaque `Sample(videoId, posMs, durMs, cause, listenedMs, at)` = une transaction :
```sql
INSERT INTO progress(...) VALUES(...) ON CONFLICT(video_id) DO UPDATE SET
  position_ms = CASE WHEN :cause IN ('Seek','Restart') OR :pos >= position_ms - 10000 THEN :pos ELSE position_ms END,
  done        = CASE WHEN :cause = 'Restart' THEN 0 WHEN (:dur > 0 AND :pos >= 0.9 * :dur) OR :cause = 'Done' THEN 1 ELSE done END,
  done_at     = CASE WHEN done = 0 AND ((:dur > 0 AND :pos >= 0.9 * :dur) OR :cause = 'Done') THEN :at ELSE done_at END, updated_at = :at;
INSERT INTO journal(day,'listen',video_id,seconds) ... ON CONFLICT DO UPDATE SET seconds = seconds + :listened;
-- au passage de done 0 → 1 : journal(day,'lesson_done',video_id,0), list_ctx.idx avancé, plan.state = 'done'
```
`listenedMs = clamp(pos − posPrécédente, 0, tempsRéel × vitesse × 1,1)` (un saut ne compte pas comme écoute). Écritures : toutes les 10 s, à la pause, à la transition, à la fin. Le temps affiché à l'écran vient du flux en mémoire, pas de la base.

**Précisions du lot B6 (le code fait foi : `data/userdb/schema/Tables.kt`).**
- L'`UPSERT` est fait en deux ordres dans la même transaction (`INSERT OR IGNORE` puis l'unique `UPDATE` ci-dessus) : `ON CONFLICT DO UPDATE` demande SQLite 3.24, Android 8 à 10 ont une version plus ancienne. De même, les copies se font par `ATTACH` et non `VACUUM INTO` (SQLite 3.27).
- Un seul `todo` par vidéo : déclencheur SQL, car Room refuse un index partiel lors de la vérification d'une migration.
- Colonnes ajoutées : `video_ref.published_at` ; `saved.title, subtitle, image, url, count` ; `download.legacy_thumb, legacy_subs, collection_title, collection_pos` ; `import_state.seen_until`.

### 4.4 `catalog.db` (jetable)
`channel(id PK, name, name_tr, avatar, official, scholar_id, category, langs, n, file_hash, loaded_hash)` · `video(id PK, channel_id, title, title_fr, title_en, duration_s, published_at, kind, visual, book_id, lesson_no, level, dup_group, tr, human_subs, rules_ver, extra)` avec index (`channel_id, published_at`), (`published_at`), (`book_id, channel_id, lesson_no`), (`dup_group`) · `video_subject(video_id, subject_id)` index (`subject_id`) · `video_fts` (FTS4 : titres normalisés) · `subject` · `scholar`, `scholar_proof`, `scholar_teacher`, `channel_scholar` · `book`, `series`, `series_item` · `compilation`, `compilation_segment` · `lemma(lemma PK, rank, root, cls, sense_en, sense_fr, sense_state, pack)`, `lemma_form(form PK, lemma)` · `meta(key, value)`.

### 4.5 Passage de la version 6 actuelle, sans perte
- L'ancienne base `durus.db` n'est **ni migrée ni modifiée**. `LegacyImporter` l'ouvre en lecture seule, table par table, en lisant d'abord `PRAGMA table_info` (les v6 réelles diffèrent : erreurs d'`ALTER` avalées), et écrit `user.db` dans **une** transaction qui pose aussi `import_state`. Coupé au milieu : rien n'est écrit, il recommence. Relancé : même résultat.
- Correspondances : `progress` → `progress` (+ `done` si la liste était finie) ; `contexts` (JSON) → `list_ctx` + `list_item` + `video_ref` ; la position du contexte gagne si elle est plus récente ; `favorites` « à voir plus tard » → `plan` sans jour, les autres → `saved` ; `downloads` → `download` avec `legacy_path` si le fichier existe, sinon `state = missing` ; `kv` réglages → DataStore ; `channels`, `videos`, `translations` : non repris (refaits par le catalogue).
- L'ancien fichier est gardé 3 versions stables et 30 jours : une version de retour (§8) retrouve ses données intactes.
- Essais : bases v1 à v6 fabriquées en rejouant l'ancien `migrate()` + données réalistes (1 000 leçons, JSON abîmé, colonnes manquantes). Bloquant : mêmes positions, même ordre de « Continuer », même nombre de lignes.

### 4.6 Sauvegarde et export
- Avant chaque migration de `user.db` et une fois par semaine : `VACUUM INTO files/backup/user-<n>.db`, 3 gardées. Migration ratée → la copie est remise et un rapport part.
- Sauvegarde Android : règles `dataExtractionRules` ; on inclut `user.db` et DataStore, on exclut `catalog.db`, les caches et les téléchargements. `DownloadReconciler` compare à chaque démarrage `download` au cache réel (E5).
- Export à la main (Réglages) : `durus-<date>.zip` = `user.json` (format versionné, indépendant du schéma) + images et sons des cartes. L'import **fusionne** : position la plus avancée, `done` gagne, journal par maximum, cartes par `guid`.
- Cartes vers AnkiDroid : API `AddContentApi` en option, `guid` stable.

## 5. Catalogue serveur
### 5.1 Travail quotidien (`.github/workflows/catalog.yml`, 03:23 UTC, et à la main)
1. **Entrées.** Chaînes : `data/whitelist.json` de Durus, **inchangé par défaut** (décision D-025). Savants : BatchShuyukh `scholars/app/index.json` + `S001.json`… (dossier absent de son `main` aujourd'hui : en attendant, `data/scholars.json` actuel). Listes de vidéos, dans cet ordre : cache de la branche `data` de BatchShuyukh (contenu non confirmé) → API officielle avec une clé propre à Durus → yt-dlp en dernier secours. Nouveautés : RSS (334 demandes, 11 s mesurées).
2. **Calcul** par règles versionnées (`r`) : type, livre et leçon, sujets, niveau (table relue), groupe de doublon (même savant exigé), image V/P/F/T (hq1-3 + YuNet ; retard rattrapé par 20 000 vidéos par jour, `?` en attendant).
3. **Validation** par `CatalogValidator` de `:core` (le même que sur le téléphone), puis signature, puis publication. Un échec ne publie rien.
- `catalog/rules.json` : `{"scholar_levels_shown": null, "channel_deny": [], "min_channels": 200, "max_drop": 0.2}`. `null` = aucun filtre par niveau, donc **exactement la liste actuelle de `main`**. Quand Abdullah décide : par exemple `["N4","N3"]`. La règle s'applique au serveur (tous les téléphones voient pareil) ; `level` est toujours envoyé.
- Quota YouTube : jour normal ≈ quelques dizaines d'unités (RSS gratuit ; `playlistItems.list` seulement pour les chaînes dont les 15 entrées RSS sont toutes nouvelles ; `videos.list` pour les durées, 1 unité pour 50). Premier remplissage sans cache : ≈ 16 800 unités, soit 2 jours sous une limite interne de 9 500 par jour, avec reprise. État du travail : branche `catalog-state`.

### 5.2 Fichiers (branche orpheline `catalog`, réécrite chaque jour, les 7 derniers manifestes et leurs fichiers gardés)
Tous en UTF-8, gzip, **nommés par leur empreinte** : un manifeste désigne toujours un ensemble cohérent.
```json
// manifest.json  +  manifest.sig (SHA256withRSA, base64)
{"schema":1,"version":20261224,"generated_at":"2026-12-24T03:23:00Z","min_app":90,"rules":3,
 "counts":{"channels":334,"videos":418338,"scholars":212,"series":115,"compilations":0,"lemmas":2000},
 "files":{"common":{"path":"common.3fa9c1d2.json.gz","sha256":"…","bytes":412345},
          "scholars":{…},"books":{…},"compilations":{…},"words":{…},"engine":{…},"updates":{…},
          "scholar":{"S001":{"path":"s/S001.77ab01ce.json.gz","sha256":"…","bytes":2100}},
          "channel":{"UCF85EP-aYn34KtxT9iYG8sg":{"path":"ch/UCF85….9c1e44b0.json.gz","sha256":"…","bytes":18234,"n":141}}},
 "removed":[{"channel":"UC…","reason":"…"}]}
// vidéo (FAITS-contenu §4) ; champ absent = inconnu
{"id":"AAAAAAAAAAA","c":"UC…","t":"شرح كتاب التوحيد 12","tf":"…","d":3120,"p":1766534400,"k":"c","v":"V",
 "b":"tawhid","n":12,"s":["aqida"],"l":1,"g":"a1B2c3D4e5F","tr":["fr"],"h":0,"r":3}
// common : 30 derniers jours, suites de livres, sélection par sujet, leçon d'accueil
{"schema":1,"subjects":[{"id":"aqida","fr":"Croyance","en":"Creed","ar":"العقيدة","near":["tawhid","tafsir"]}],
 "channels":[{"id":"UC…","name":"…","name_tr":"…","avatar":"…","official":true,"scholar":"S012","scholars":["S012"],"category":null,"langs":["fr"],"n":141}],
 "series":[{"id":"UC…:tawhid","book":"tawhid","channel":"UC…","scholar":"S012","playlist":"PL…","title":"…","items":["id1",null,"id3"]}],
 "picks":{"aqida":["id…"]},"welcome":"id…","videos":[ … ]}
// ch/<id> : {"schema":1,"channel":"UC…","videos":[ … sans "c", date décroissante ]}
// scholars : {"schema":1,"levels_shown":null,"scholars":[{"id":"S001","name_fr":"…","name_en":"…","name_ar":"…","birth":1330,"death":1420,
//   "country":"SA","level":"N4","photo":{"url":"…","source":"…","licence":"…"},"specialties":["fiqh"],"teachers":["S004"],"channels":["UC…"]}]}
// s/S001 : {"schema":1,"id":"S001","bio":{"fr":"…","en":"…","ar":"…"},
//   "proofs":[{"quote_ar":"…","quote_fr":"…","by":"S003","source":"…","page":"2/14","url":"…","checked":true,"kind":"tazkiya","date":"…"}]}
// books : {"schema":1,"books":[{"id":"tawhid","title_ar":"…","title_fr":"…","title_en":"…","author":"S020","subject":"aqida","level":1,"isbn":"…",
//   "links":[{"shop":"…","url":"https://…","checked_at":"2026-12-20"}]}]}
// compilations : {"schema":1,"compilations":[{"id":"…","title":"…","subject":"aqida","keywords":["…"],"segments":[{"v":"id","s":120,"e":245,"label":"…"}]}],
//   "extra_videos":[ … vidéos hors liste blanche utilisées ci-dessus … ]}
// words : {"schema":1,"pack":"essai-500","licence":null,"senses":["en"],"lemmas":[{"l":"علم","rank":12,"root":"علم","cls":"n","en":"knowledge","st":"ok"}],"forms":{"العلم":"علم"}}
// engine : {"schema":1,"clients":[ … innertube_clients.json … ],"order":["web","web_embedded"],"flags":{"embed_first":false,"preload":true,"max_height":720}}
// updates : voir §8
```
- Savants : champ absent = « non confirmé », l'écran n'affiche rien à la place. Photo affichée seulement si `licence` est remplie. Preuve affichée seulement si `checked` est vrai. Niveau `D` ou `en_cours` : jamais de mention « Vérifié ».
- Compilations : le validateur exige que chaque `v` soit dans une chaîne de la liste blanche **ou** dans `extra_videos`. Sur le téléphone, une vidéo `extra` n'obtient qu'un `AuthorizedSegment(compilation, n)` : jouable de `s` à `e` dans sa compilation, absente de la recherche, des pages et des recommandations.
- Mots : paquet remplaçable en entier sans nouvelle version de l'app ; `licence: null` = le serveur ne publie pas les sens (`st: "none"`) ; l'écran dit « sens non disponible » et la carte garde la phrase. Sans fichier `words`, la capture marche encore.
- `engine` : versions des clients YouTube et interrupteurs à distance (couper le préchargement, lecteur officiel d'abord, plafond de qualité) : une réparation sans APK.

### 5.3 Validation (serveur avant publication, téléphone avant bascule)
Format strict ; `version` plus grande que la courante (un vieux manifeste rejoué est refusé) ; empreintes ; signature ; chaînes ≥ `min_channels` et ≥ 80 % de la veille ; vidéos et savants ≥ 90 % ; un fichier de chaîne ≥ 80 % de son ancien `n` sauf s'il est dans `removed` ; toute référence existe (chaîne, savant, livre, vidéo de suite) ; `s < e ≤ d` ; identifiants au bon format ; `common` ≤ 2 Mo, tout fichier ≤ 5 Mo.
- **Vraie baisse voulue** (savants filtrés, chaînes supprimées) : lancée à la main avec le nombre exact de chaînes restantes et la raison ; le manifeste signé porte
  `"drop":{"version","channels","videos","scholars","reason"}`, gardé dans les suivants. Le téléphone l'accepte, même sous 200 chaînes (jamais sous 20).
- **Téléphone longtemps éteint** : chaque manifeste porte `"before"`, les chiffres de la version juste avant (le serveur vérifie qu'ils sont vrais). Un téléphone plus en retard
  se compare à eux, pas à son vieux catalogue. Le serveur refuse `drop` sans l'annonce à la main ; un manifeste en ligne mal signé arrête la signature.
- **Signature** : avec la clé qui signe déjà l'APK (`app/durus.jks`, secret `DURUS_KEY_PASSWORD`) ; le téléphone vérifie avec le **certificat de sa propre installation** : aucune clé nouvelle, aucun geste d'Abdullah. En essai, la clé de vérification est injectée (les builds de test n'ont pas la vraie signature).
- rejeté : simple empreinte sans signature, parce qu'elle ne protège pas la promesse « que de vrais savants » si le dépôt est modifié sans les secrets.

### 5.4 Sur le téléphone
- Téléchargement dans `files/catalog/staging/<version>/` → validation → chargement dans `catalog.db` en une transaction → `meta.version`. Un échec annule la transaction : la version d'avant est toujours là.
- L'APK embarque un catalogue de départ (`common`, `scholars`, `books`, leçon d'accueil) : premier lancement sans réseau possible, écran jamais vide.
- Volume : manifeste ≈ 60 Ko, `common` < 1 Mo, tout ≈ 14 Mo. Données mobiles : manifeste + `common` + les chaînes ouvertes. Wi-Fi et en charge : toutes les chaînes changées (recherche complète hors ligne). Une fois par jour.
- Deux adresses : `raw.githubusercontent.com`, puis jsDelivr (limites non confirmées).

### 5.5 Si le serveur tombe en panne
Rien n'est publié : les téléphones gardent la dernière bonne version et tout marche. Le travail en échec ouvre une fiche dans le QG. Après 3 jours sans nouveau manifeste, le téléphone lit lui-même le RSS de ses chaînes suivies (10 au plus par jour, priorité P3) : seules les nouveautés manquent ailleurs. GitHub en panne : pareil.

### 5.6 La bascule (lot B8), telle qu'elle est faite
- **Double écriture.** `user.db` fait foi dès qu'elle est prête ; chaque geste est aussi écrit dans `durus.db`, à la même date. Retour à 1.0.87 : rien n'est perdu. Si l'ouverture ou l'import échoue, la séance entière reste sur `durus.db`, et le démarrage suivant recommence. Cette double écriture et `data/db/` partent avec les anciens écrans.
- **Nouveaux écrans** : `AppGraph.userData` (`UserData.db.user()`, `UserData.progress`), `AppGraph.settingsStore`, `AppGraph.published` (`PublishedCatalogue.db.catalog()`, `.store.search`, `.client.load`). Les deux flux valent `null` juste après l'ouverture : prévoir ce cas.
- **Réglages** : l'ancien écran écrit `kv`, recopié dans DataStore. L'inverse n'est pas fait : un réglage changé dans un nouvel écran n'est pas vu par les anciens.
- **Catalogue absent** (404) : liste blanche et RSS comme avant. Présent : aucune demande YouTube pour l'Accueil ; `CatalogFeed` le verse dans l'ancienne table `videos`. L'adresse se change avec le réglage `catalog_url`.

## 6. Écrans
- **Navigation 3.** Clés `@Serializable` : `Today`, `Explore(filters)`, `Words`, `Thread(tab)`, `Scholar(id)`, `Book(id)`, `Channel(id)`, `Subject(id)`, `Compilation(id)`, `Shorts(startId)`, `Quran`, `Search(q)`, `Settings`. **Une pile par onglet** : `Map<Tab, NavBackStack>` créée par `rememberNavBackStack` (gardée après l'arrêt de l'app) ; `NavDisplay` montre la pile de l'onglet courant ; décorateurs d'état gardé et de `ViewModel` par entrée (artefact `lifecycle-viewmodel-navigation3` : version non confirmée).
  - rejeté : `navigation-compose` 2.x, parce que la pile y appartient au contrôleur et que les routes sont du texte.
  - rejeté : garder `Navigator.kt`, parce qu'il ne restaure rien (F8).
- **Le lecteur n'est pas une destination** : c'est un calque au-dessus de `NavDisplay` (plein écran ↔ mini-lecteur par glissement) ; il survit aux changements d'onglet ; son ouverture fait partie de l'état gardé.
- **Liens.** `LinkInbox` traite chaque intention une seule fois (identifiant gardé dans l'état sauvegardé) : thème, langue ou rotation ne rejouent rien (F7). Un lien passe par `Catalog.authorize` ; refus → écran « Cette chaîne n'est pas dans Durus ».
- **État d'écran unique.** Un `ViewModel` par entrée expose **un** `StateFlow<XUiState>` (`data class` immuable, listes immuables), construit par `combine(...).stateIn(WhileSubscribed(5 s))`. Forme commune : `content`, `loading`, `offline`, `message`. Filtres et recherche dans `SavedStateHandle`. Les écrans ne voient que des interfaces de dépôt déclarées dans `:core` : ils se construisent et se testent avec de faux dépôts.
- **Règles de performance Compose** (vérifiées, pas espérées) : `key` et `contentType` sur toute liste ; aucune lecture de base ou de réseau dans la composition ; la barre de progression lit la position dans `drawBehind` (aucune recomposition) ; chaque carte reçoit sa donnée déjà prête (titre traduit, progression) ; rapports du compilateur Compose en CI, échec si un `UiState` est instable ; un seul `ImageLoader` Coil (taille demandée, repli hq → mq) ; icônes copiées une à une (plus de `material-icons-extended`) ; polices embarquées (Figtree, Noto Naskh Arabic, Aref Ruqaa) ; R8 complet et profil de démarrage (§9).
- **Animations.** `SharedTransitionLayout` autour de `NavDisplay` et du calque lecteur : la vignette devient le lecteur (320 ms), seule animation signature. Retour prédictif fourni par Navigation 3. « Réduire les animations » → fondus de 120 ms. Durées et courbes : EXPERIENCE §9, dans `design/Motion.kt`.
- **Droite à gauche.** `start`/`end` seulement, icônes `AutoMirrored` ; texte arabe toujours en RTL même en interface française ; chiffres occidentaux ; la barre de lecture et ses boutons restent de gauche à droite (règle Material pour les médias) ; images jamais retournées. Captures en arabe dans les essais bloquants.
- Démarrage : `AppGraph.start()` asynchrone derrière l'écran de lancement ; la carte du jour d'hier est lue en premier (une requête).

## 7. Algorithmes (tous dans `:core`, purs)
Classement, carte du jour, trois blocs de fin, progression : **EXPERIENCE §6, §7 et §8 sont la définition** ; ici, seulement ce qu'il faut en plus pour les calculer.
```
// Sans doublon
seenGroups  = { dup_group ?: video_id  pour chaque vidéo avec progress.position > 60 s ou done, ou dans plan (todo), ou signal hidden }
oneOf(group)= tri par (rangImage, chaîne officielle du savant d'abord, durée décroissante, id) → premier
candidates(q) = requête catalog.db → retirer seenGroups → grouper par dup_group → oneOf → score (§6) → tri (score, date, id)
blocs de fin : shown = {} ; pour bloc dans [suite, plusLoin, compléter] : prendre les meilleurs dont le groupe ∉ shown
               et dont la chaîne n'est pas déjà dans le bloc ; shown += groupes pris
intérêt[sujet] = Σ journal(listen).seconds/60 × 0,97^(aujourd'hui − day), sujets lus dans video_ref
stabilité : à score égal l'ordre dépend de l'id seul ; « déjàVue » et signal 'shown' changent au plus une fois par jour

// Plan et « Plus tard » (EXPERIENCE §5.3)
later(v)          : INSERT plan(video_id = v, day = NULL)                       // un geste, unique par vidéo
schedule(v, day)  : UPSERT plan SET day, ord = max(ord du jour) + 1
rollOver(today)   : pour chaque plan todo avec day < today : slips += 1 ; si slips ≥ 3 : day = NULL sinon day = today   // au 1er lancement du jour
rule(ctx, jours, parJour) : ne crée que les 14 prochains jours ; leçon = première non faite de la suite ; refait après chaque 'done' ou report
today(now) = 1 reprise (position > 60 s, non finie, la plus récente) ; 2 plan du jour par ord ; 3 leçon suivante d'un livre suivi ;
             4 plus ancien « Plus tard » ; 5 meilleur score (sujets aimés, d ≤ duréeHabituelle, v = V) ; après 21 h, à égalité, la plus courte

// Progression (lue dans journal, jamais stockée en compteur)
jourFait(day) = Σ seconds(listen, day) ≥ 180  ou  nombre(card_review, day) ≥ 3
totaux = count(lesson_done), Σ seconds(listen)/3600, count(word_known) + count(card en état known)

// Cartes : FSRS-6 (w = 21 paramètres par défaut de FSRS-Kotlin ; rétention visée r = 0,90 ; G : À revoir = 1, Je sais = 3)
F = 0,9^(−1/w20) − 1 ;  R(t, S) = (1 + F·t/S)^(−w20) ;  intervalle(S) = max(1, arrondi(S/F · (r^(−1/w20) − 1))) jours
première note : S = w[G−1] ; D = clamp(w4 − e^(w5·(G−1)) + 1, 1, 10)
ensuite : D' = clamp(w7·D0(4) + (1 − w7)·(D − w6·(G − 3)·(10 − D)/9), 1, 10)
  réussi (G = 3), t ≥ 1 jour : S' = S·(1 + e^w8·(11 − D)·S^(−w9)·(e^(w10·(1 − R)) − 1))
  oublié (G = 1)             : S' = min(S, w11·D^(−w12)·((S + 1)^w13 − 1)·e^(w14·(1 − R)))
  même jour                  : S' = S·e^(w17·(G − 3 + w18))·S^(−w19)
due_at = maintenant + intervalle(S') ; une ligne review_log par note (pour passer à FSRS-7 plus tard)
séance(now) = dues (due_at ≤ fin du jour) triées par R croissant, puis nouvelles par rang du lemme, 5 nouvelles par jour ; arrêt à 3 min
```
La source de vérité de FSRS est le code copié de FSRS-Kotlin (MIT, mention gardée), derrière `interface Scheduler`. Essai bloquant : 200 suites de notes comparées aux valeurs de la bibliothèque de référence, écart < 0,01 jour.
```
// Capture d'un mot (toucher dans les sous-titres)
lemma(form) = lemma_form[norm(form)] ?: lemma_form[sansAffixes(norm(form))] ?: norm(form)   // و ف ب ل ال … ـه ـها
sens = lemma.sense_en/fr ; plusieurs lemmes possibles → sense_state = possible ; aucun → missing (« sens non disponible »)
phrase = la réplique touchée + ses voisines jusqu'à une ponctuation forte, 12 s au plus
son  = [début − 0,3 s ; fin + 0,3 s], 15 s au plus, coupé par Media3 Transformer depuis le cache → m4a
image = l'image affichée (PixelCopy de la surface) → webp 480 px ; en audio seul : hq de la vidéo. Jamais d'image fabriquée.
la carte est créée tout de suite ; son et image manquants sont refaits par un travail tant que le flux est en cache
règle « un seul mot nouveau par phrase » : on ne propose en carte que les phrases où un seul lemme n'est ni connu ni déjà en carte
```

## 8. Mises à jour
- **Barrière.** `release.yml` : essais JVM → règles (detekt, architecture) → migrations → téléphones virtuels avec faux YouTube → captures → fluidité → **le même APK R8 que celui testé** est publié. `build.yml` actuel (publication à chaque envoi sur `main`) est supprimé.
- **Deux canaux, un fichier signé** (`updates` du catalogue) : `{"trial":{"code":131,"url":"…","sha256":"…"},"stable":{"code":128,"url":"…","sha256":"…","rollout":50},"blocked":[130]}`. Le téléphone d'Abdullah est en canal d'essai (réglage). Les autres installent `stable` si `hash(installId) % 100 < rollout`.
- **Déploiement.** essai → 24 h sans plantage et ≥ 20 lectures réussies → `stable` à 50 % → 24 h → 100 %. Avec 5 téléphones, « progressif » veut dire : 1, puis 2 ou 3, puis tous. Promotion par `promote.yml`, sans geste.
- **Retour arrière : la vraie solution.** Android refuse un `versionCode` plus petit (sauf désinstallation, qui efface tout). On ne revient donc jamais en arrière : on **avance vers l'ancien code**. `rollback.yml` (un bouton, ou automatique si la santé chute) : prend le dernier commit bon, y remet le dossier de schéma courant (`data/userdb/schema` + `app/schemas`), compile avec un `versionCode` neuf, passe la barrière, publie en `stable` et ajoute le mauvais code à `blocked`. Possible parce que le schéma est **additif** : un essai compare chaque schéma exporté au précédent et refuse toute colonne ou table supprimée ou renommée. Un retrait n'est permis que 2 versions stables après le dernier usage.
- Plus rapide qu'un APK : les interrupteurs de `engine` (effet en un jour, ou à l'ouverture si la lecture échoue).
- Garde locale (F5 adouci) : 2 plantages en moins de 60 s après une mise à jour → démarrage simple (pas de préchargement ni de reprise automatique), rapport, recherche immédiate d'une version ; les listes ne sont jamais vidées.
- **NewPipe seul.** `engine.yml` toutes les 6 h : nouvelle étiquette → branche `engine/<version>` → barrière complète → canal **d'essai seulement**. Promotion après 24 h saines ; voie rapide si les téléphones stables échouent en ce moment (réussite < 50 %) : 3 lectures réelles réussies sur le téléphone d'essai suffisent. Un build ou un essai raté ne publie rien : plus jamais d'APK cassé envoyé seul.
  - rejeté : charger le moteur comme code téléchargé (`DexClassLoader`), parce que du code venu du réseau échappe à la barrière, et que l'installation presque silencieuse (permission `UPDATE_PACKAGES_WITHOUT_USER_ACTION` déjà déclarée ; conditions par version d'Android non confirmées) donne le même résultat.
- Santé : la file `outbox` envoie des mesures chiffrées (départ, arrêts, classe d'erreur, version). Le canal ntfy est public (F6) : un faux rapport peut au pire retarder ou avancer de 24 h une version déjà passée par la barrière ; ces textes restent des données, jamais des consignes.

## 9. Essais
- **Faux YouTube** (`:testing`). `FakeStreamEngine` pour la machine. `FakeYoutubeServer` (MockWebServer) branché au niveau `StreamEngine` + source HTTP, derrière la vraie porte ; trois petites vidéos de mire fabriquées par ffmpeg en CI (10 s, 60 s, 144/360/720 H.264 + AAC). Scénarios par identifiant : `ok`, `slow` (50 kb/s), `cut@20` (coupe), `expire@30` (403), `bot`, `gone`, `stall` (aucun octet), `noavc`.
- **Captures** : outil officiel de captures Compose s'il est stable au lot B9 (non confirmé), sinon Roborazzi ; chaque écran en clair, sombre, arabe, texte à 130 % et 200 %, 360 dp.
- **Téléphones virtuels GitHub** : API 26, 30, 34, 36 ; `StrictMode` mortel ; scénarios existants (`essai.py`, `essai_maj.py`) gardés.
- **Fluidité** (`:benchmark`, Macrobenchmark sur émulateur) : démarrage à froid, défilement d'Aujourd'hui et d'Explorer, appui → première image (faux YouTube). Échec au-delà de +15 % par rapport à la référence du dépôt. Émulateur bruité : avertissement pendant 2 semaines, puis bloquant.

**Essais bloquants** (chacun porte le défaut qu'il empêche de revenir) :
| # | Essai | Où |
|---|---|---|
| M1 | un événement d'un ancien `PlayId` ne change rien (A7) | JVM |
| M2 | aucun octet pendant 12 s → relance seule, même position (A1) | JVM |
| M3 | tunnel de 30 min → `WaitingNetwork` → reprise seule au retour, sans appui (A2) | JVM |
| M4 | compteurs à zéro après 30 s saines ; 5 liens expirés sur 3 h ne bloquent pas (A2) | JVM |
| M5 | service recréé, Lecture → position enregistrée − 3 s, jamais 0 (A3) | JVM |
| M6 | Lecture sur réseau lent ne recharge pas (A6) ; les menus qualité et langue restent pleins après 2 h (A9) | JVM |
| M7 | fin → `done` écrit une fois, jamais de retour dans « Continuer » (A8) | JVM |
| M8 | refus → porte fermée pour P1 à P3, lecteur officiel proposé avant tout message (B1, B2) | JVM |
| M9 | suivante ajoutée 90 s avant la fin ; en arrière-plan, aucun compte à rebours (A5) | JVM |
| M10 | 10 000 suites d'événements au hasard : aucune exception, aucun effet périmé, position jamais en recul sans `SeekTo` | JVM |
| D1 | import des bases v1 à v6 : rien de perdu, deux fois = même résultat (E3) | JVM |
| D2 | chaque migration Room ; schéma additif | JVM |
| D3 | 1 000 échantillons en désordre → ordre final exact ; `journal` ne baisse jamais (A8, D1) | JVM |
| D4 | disque plein → pas de fermeture, message (F2) | appareil |
| D5 | validateur : liste vide, −21 % de chaînes, mauvaise signature, mauvaise empreinte, vieux manifeste → refus, version d'avant gardée (E1) | JVM |
| D6 | app tuée pendant le chargement du catalogue → ancien catalogue intact | appareil |
| D7 | identifiant hors liste → aucun `AuthorizedVideo` ; lien partagé hors liste → écran de refus (B6) | JVM + appareil |
| D8 | recommandations : jamais deux vidéos du même groupe, jamais une vue ; date sans valeur reste vide (E2) | JVM |
| G1 | demandes YouTube comptées par écran ≤ budget (§3.6) | appareil |
| P1 | vidéo de 60 s jusqu'au bout écran éteint → la suivante joue | appareil |
| P2 | mode avion puis retour pendant la lecture → reprise seule | appareil |
| P3 | service tué en pause à t → Lecture reprend à t − 3 s ; app tuée → onglet, pile et défilement retrouvés (F8) | appareil |
| P4 | petite fenêtre aux ratios extrêmes ; thème, langue, rotation ne rejouent pas un lien (F7) | appareil |
| P5 | téléchargement puis hors ligne ; fichier du cache effacé → lecture en ligne (A10, C1, C3) | appareil |
| P6 | mise à jour essai → stable, puis `rollback.yml` : données intactes | appareil |
| U1 | captures de tous les écrans sans écart ; fluidité dans le seuil ; 250 gestes au hasard × 5 réglages sans plantage | appareil |
**Jamais vérifiable ici** : le vrai YouTube (refusé depuis GitHub), les tueurs de batterie DOOGEE, Xiaomi et Samsung, le Bluetooth, la vraie fluidité d'un téléphone modeste. Réponse : canal d'essai sur le téléphone d'Abdullah + mesures de l'`outbox` par version.

## 10. Plan de migration en lots
Principe : le nouveau code naît dans des dossiers **neufs** (`core/`, `app/.../data/userdb`, `data/catalogdb`, `net`, `player2`, `design`, `nav`, `screen/*`) ; l'ancien (`ui/`, `player/Playback.kt`, `data/db`) reste intact jusqu'au lot qui le remplace. Réglage `shell = old | new` (essai : `new` ; famille : `old` jusqu'à l'accord). Chaque lot compile, passe la barrière et peut partir seul.
Fichiers partagés, modifiés **seulement par le pilote** entre deux lots : `settings.gradle.kts`, `app/build.gradle.kts`, `AndroidManifest.xml`, `AppGraph.kt`, `MainActivity.kt`. Textes : un fichier `strings_<lot>.xml` par lot.
Taille : S = moins d'un jour d'agent, M = 1 à 3, L = 3 à 6.
| Lot | Contenu | Crée / supprime | Dépend | Taille | Accepté si |
|---|---|---|---|---|---|
| B0 Socle | AGP 8.13, compileSdk 36, Media3 1.11.2, KSP, sérialisation, `:core` et `:testing` vides, detekt, `Outcome`, gestionnaire d'erreurs commun, `StrictMode`, `outbox`, `release.yml` + canal d'essai | crée `core/`, `testing/`, `release.yml` ; supprime `build.yml` | — | M | l'APK d'essai lit une vraie vidéo sur le téléphone d'Abdullah ; un envoi sur `main` ne publie plus ; essais actuels verts |
| B1 Machine | `core/player`, `core/gate` | crée | B0 | M | M1 à M10 verts ; 100 % des transitions du §3.3 couvertes |
| B2 Catalogue pur | `core/catalog`, `core/media` (`DashManifestBuilder`), `core/text` | crée | B0 | M | D5, D7 (JVM) ; manifeste de référence lu par Media3 |
| B3 Classement | `core/rank`, `rec`, `plan`, `progress` | crée | B0 | M | D8 ; exemples d'EXPERIENCE §6 à §8 en essais |
| B4 Cartes | `core/cards`, `core/words` | crée | B0 | M | 200 suites FSRS conformes ; lemmes : 65 % des mots de titres reliés (mesure FAITS §5) |
| B5 Serveur | `catalog/` (scripts), `catalog.yml`, branches `catalog` et `catalog-state` | crée | format §5 ; B2 pour le validateur | L | 3 jours de publication de suite ; D5 côté serveur ; quota < 500 unités par jour après remplissage |
| B6 Données | `data/userdb`, `data/catalogdb`, `data/legacy` (`LegacyImporter`), `data/settings`, `data/backup`, `ProgressWriter` | crée, `app/schemas/` | B0 | L | D1 à D4 ; ancien `durus.db` inchangé octet pour octet |
| B7 Lecteur Android | `net/` (porte, clients), `player2/` (`PlayerController`, `Media3Adapter`, service, caches, moteurs), faux YouTube ; `Playback` devient une façade vers `PlayerController` | crée ; vide `Playback.kt` (612 → ~80 lignes) ; supprime `player/engine/` ancien | B1, B2 | L | P1 à P5, G1 ; l'ancienne interface marche sans changement visible |
| B8 Bascule | client du catalogue, dépôts sur Room, travail quotidien ; RSS réduit au secours | supprime `data/db/`, `WhitelistSource`, `RefreshWorker` 30 min, `TitleTranslator` réseau | B5, B6 | M | D6 ; Accueil ancien alimenté par le catalogue ; 0 demande YouTube à l'ouverture |
| B9 Coquille | `design/`, `nav/`, calque lecteur, premier lancement, `screen/today`, `screen/thread` | crée | B3, B6, B7 | L | captures ; P3 ; premier lancement → vidéo en 1 appui et < 5 s (faux YouTube) |
| B10 Explorer | `screen/explore`, `scholar`, `book`, `subject` | crée | B8, B9 | L | recherche < 100 ms sur 400 000 titres ; filtres ; page Savant sans champ inventé |
| B11 Second chemin | `player2/embed`, `player2/potoken` | crée | B7 | M | M8 sur appareil : `bot` → lecteur officiel sans message d'erreur |
| B12 Mots | `screen/words`, sous-titres doubles, capture, médias des cartes | crée | B4, B6, B9 | L | carte créée en 1 appui ; son ≤ 15 s ; tout marche hors ligne ; « sens non disponible » montré |
| B13 Mises à jour | `updates`, `promote.yml`, `rollback.yml`, `engine.yml`, garde locale | modifie `update/` | B0, B5 | M | P6 ; une étiquette NewPipe simulée cassée ne publie rien |
| B14 Vitesse | R8 complet, règles NewPipe/Rhino, profil de démarrage, `:benchmark`, icônes | crée `benchmark/` | B9 | M | U1 fluidité ; lecture réelle validée sur l'APK R8 en canal d'essai |
| B15 Rayons | `screen/shorts`, `quran`, `compilation`, `share` | crée | B10 | M | Courts ne défilent pas seuls ; segment hors liste jouable seulement dans sa compilation |
| B16 Ménage | arabe en miroir, grand texte, suppression de l'ancien | supprime `ui/`, `Navigator.kt`, `Playback.kt`, `data/repo` ancien | tous | S | `shell = new` pour tous ; aucun fichier ancien ; tous les essais bloquants verts |
**En parallèle sans conflit de fichiers** : vague 1 : B0 seul. Vague 2 : B1, B2, B3, B4 (quatre paquets de `:core`), B5 (`catalog/`), B6 (`app/data`), soit 6 agents. Vague 3 : B7 et B8, puis B13. Vague 4 : B9. Vague 5 : B10, B11, B12, B14 (dossiers distincts). Vague 6 : B15, puis B16.
Lien avec les lots d'EXPERIENCE §10 : son lot 1 = B0, B1, B2, B6, B7, B11 et le début de B9 ; 2 = B3 + B9 ; 3 = B5 + B8 ; 4 et 5 = B10 ; 6 et 7 = écrans de B3 dans B9 et B10 ; 8 = B4 + B12 ; 9 = B15 ; 10 = B13, B14, B16. Seul écart voulu : la barrière de publication passe en premier (B0), parce que F3 touche tout le monde à chaque envoi.

## 11. À décider par Abdullah (fiches QG, le travail n'attend pas)
1. Niveaux de savants affichés (`scholar_levels_shown`) ; d'ici là, liste actuelle. Rappel de FAITS-contenu §0 : 13 chaînes de la liste actuelle ne sont plus chez BatchShuyukh, dont un homonyme chiite (`channel_deny` est prêt).
2. « Rien ne quitte ton téléphone » (EXPERIENCE §5.9) contredit les rapports de panne et de santé dont dépend le déploiement : soit la phrase devient « seulement des rapports de panne anonymes », soit les rapports se limitent au canal d'essai.
3. Clé d'API YouTube propre à Durus (ou lecture du cache de BatchShuyukh) pour le premier remplissage.
4. Traduction des titres faite au serveur : outil et coût à choisir ; sans cela `tf` reste vide et le titre arabe s'affiche.
5. Licences des sens des mots avant toute diffusion du paquet `words`.
