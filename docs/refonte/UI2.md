# Nouvelle interface (`com.durus.app.ui2`) — lot B9a, 24/12/2026

Dessin : `maquette/app.css`, `EXPERIENCE.md` §9, `EXPERIENCE-2.md` §0. L'ancienne interface (`ui`) reste celle de tout le monde.
**L'ouvrir** : Réglages → 7 appuis sur la version (canal d'essai) → « Nouvelle interface (essai) ». Revenir : Réglages → « Revenir à l'ancienne interface ». Hors du canal d'essai, `Ui2Switch.isOn` répond toujours non.

## Où sont les choses
| Dossier | Contenu |
|---|---|
| `design/` | `InkTheme`, `Durus.colors / textSize / reducedMotion`, `Type`, `Space`, `Radius`, `Motion`, `DurusIcons` (icônes de la maquette) |
| `component/` | les pièces ci-dessous |
| `nav/` | `Tab`, `Route`, `ShellState` (une pile par onglet, gardée), `Shell` (contenu, mini-lecteur, message, onglets, lecteur), `ScreenFrame` + `part`, `OnTabAgain`, `LocalShell`, `LocalOnline` |
| `screen/` | un fichier par écran ; `Screens.kt` relie `Route` → écran |
| `Ui2Root.kt` | interrupteur, branchement au vrai lecteur et au réseau |

## Pièces
- **Boutons** : `PrimaryButton` (plein, un seul par écran, tiers bas), `SecondaryButton` (pâle), `QuietButton` (discret), `InkIconButton` (`label` obligatoire), `InkChip`, `ActionRow(List<ActionUi>)`, `AmberDot`.
- **Vidéo** : `VideoUi` (tout est prêt à dessiner), `VideoCard` (grande), `VideoRow` (liste), `VideoThumb`, `ScholarLine`, `durationText`.
- **Arabe** : `ArabicText` (toujours à droite), `NameBlock` (nom calligraphié), `sameOrder(texte)` pour un titre français dans l'interface arabe.
- **Le jour** : `WeekLine(List<DayUi>)`, `DayPath(List<StepUi>)` (3 pas, ou 2).
- **Matières** : `SubjectBar`, à donner à `ScreenFrame(fixed = …)` ; `subjectIcon(id)`.
- **États** : `EmptyState`, `OfflineState`, `OfflineLine` (posée seule par `ScreenFrame`), `ErrorState`, `LoadingState`, `SectionTitle`.
- **Feuille** : `InkSheet(title, onClosed, footer) { close -> … }`, composée seulement quand elle est ouverte. **Message** : `LocalMessages.current.show("Gardé.", "Annuler") { … }`.
- **Mini-lecteur** : `MiniPlayer`, déjà posé par `Shell`.

## Ajouter ou remplir un écran
1. L'écran existe déjà vide dans `screen/XScreen.kt` : remplace `stillEmpty()`. Nouveau : une ligne `@Serializable` dans `Route` (identifiants seulement) + une ligne dans `Screens.kt`.
2. `ScreenFrame(titre) { part("clé") { … } }`. Liste : `items(liste, key = { it.id }, contentType = { "video" })`. Premier écran d'un onglet : `tab = Tab.X` (2e appui = retour en haut, déjà fait ; Explorer y ajoute `OnTabAgain` pour vider les filtres).
3. Un `ViewModel` par écran (`viewModel { … }` : il vit tant que la page est dans la pile) → un seul `StateFlow<XUiState>` immuable (I10), lu par `collectAsStateWithLifecycle`. Aucune lecture de base ou de réseau dans un composable (I8).
4. Sépare `XScreen()` (branche le ViewModel) de `XContent(state, actions)` (dessine) : l'essai donne un faux état.
5. Aller ailleurs : `LocalShell.current.open(Route.Scholar(id))`, `.openPlayer()`, `.back()`. Le lecteur n'est pas une `Route`.

## Règles
- Couleurs, tailles, espaces : seulement ceux de `design/`. `amber` = aujourd'hui ou choisi, jamais du texte (`amberText`). `start`/`end`, jamais gauche/droite.
- Texte visible : `strings_ui2.xml` en 3 langues. Pour éviter les conflits entre agents : `strings_ui2_<écran>.xml`.
- Cible ≥ 48 dp avec un nom ; à 200 % les rangées passent en colonne (`Durus.textSize.isHuge`) ; rien n'est coupé sans « … ».
- Hors ligne, rien ne se vide : `needsNetwork = true` sur la vidéo, bouton éteint (`enabled = false`).
- `res/font` : polices OFL (licences dans `assets/licences`), graisses fixes tirées des fichiers variables de Google Fonts.

## Essais
Hérite de `Ui2Test` : `show(langue, largeur, hauteur, fontScale, dark, reduced) { … }`, `checkTouchTargets()`, `checkNoCutText()`, `back()`, `killAndReturn()`. Captures : `captureScreenRoboImage`, dans `app/build/outputs/roborazzi` (écrites à chaque passage, sans comparaison automatique) ; compare-les à la maquette.
`gradle :app:testReleaseUnitTest --tests 'com.durus.app.ui2.*' -PghRepo=…`

**Sur un téléphone virtuel** (T-030) : `tests/phone/nouvelle.py`, tâche `nouvelle` de `essai-telephone.yml`, rapport dans `nouvelle/` de la branche `test-report` (commence par `LISEZ-MOI.txt`). Il allume l'interface par le vrai geste (7 appuis sur la version), rien n'est ajouté à l'app. Sans catalogue publié, il dépose 36 vraies leçons de `echantillon.csv` et une leçon « téléchargée » silencieuse. Un écran change ? Change l'étape qui le parcourt, puis `python3 tests/phone/test_nouvelle.py` (20 s, sans téléphone). « Non vérifié » n'est jamais « bon ».

## Écrans réels (T-025) : Aujourd'hui, Lecteur, Bienvenue, Mon fil, Réglages

- `ui2/data/Learner` est la porte entre ces écrans et les données ; `ChoiceStore` garde les choix (un texte JSON « ui2_choices » dans SettingsStore).
- Rappel : `work/Reminder.kt`. `Ui2Root` le règle d'après ce qui est écrit ; il s'arrête seul dans l'ancienne interface.
- Copie : `ui2/data/Copies.kt`, sur le même `UserExport` ; `ChoiceStore.merge` complète les choix sans effacer ceux du téléphone.
- Défaut de DataStore 1.2.1 (vu dans son code) : un écran qui commence à lire pendant une écriture garde l'ancienne valeur. Corrigé dans `SettingsStore` (toute écriture relance la lecture) ; écris toujours par lui, jamais directement dans DataStore.
- Mise à jour : `ui2/data/AppUpdates` (point ambre sur Réglages, bouton Installer) au-dessus de `Updater`, inchangé pour l'installation. `UpdateSearch` réessaie après 5, 20, 60 s, puis seulement au retour du réseau, 8 fois au plus ; les deux interfaces l'utilisent.

## Une chose, un seul chemin (T-013)
- Garder, Prévoir, retirer, lire : toujours par `Learner` (`Study` et ses `PersonHands` y passent). Le plan s'écrit par `LibraryRepository.changePlan` : `user.db`, et l'ancien favori `wl:` en même temps, pour l'ancienne interface.
- Lecteur : `playerFlow` (état) et `playerActions` (gestes) ; « Garder ce passage » et un mot touché dans les sous-titres ouvrent `AddCardSheet`. `DrawPlace` retient la carte du tirage ; `Study.backToDraw` y ramène.
- **Titre d'une leçon** : une seule règle, `TitleBook.of` (`ui2/data/LessonTitles.kt`) : français du catalogue, sinon traduction automatique, sinon l'original ; arabe = l'original. Une carte porte `VideoUi.names` et se refait par `translated(titres)` quand la traduction arrive. Notification et écran verrouillé : `AppTitles.shown` (l'ancienne interface garde l'original). Le lecteur et les données gardent toujours le titre original : ne mets jamais un titre traduit dans un `QueueItem`.
- Base de données depuis un `launch(UNDISPATCHED)` : change vraiment de fil (`withContext(Dispatchers.Default)`), sinon Room refuse et l'écriture est perdue.
- Essais : `Whole` = tout branché comme dans l'appli, sauf le film. `SharedTest` (une chose, un seul endroit), `EndToEndTest` (la soirée entière). Un nom d'essai reste en ASCII.

## Explorer et ses pages (T-026)
- Données : `ui2/data/Study` (`LocalStudy`, branché sur l'appli par `AppStudy`) ; catalogue publié (`PublishedLessons`) ou, tant qu'il n'y en a pas, chaînes de l'ancienne interface (`OldLessons`). Tirages, visites et « ✕ » : `MarksStore` (DataStore, clés `ui2_*`), écrits aussitôt.
- **Preuves des savants : ÉTEINTES** (accord du propriétaire attendu). Une seule ligne à changer : `Proofs.source` dans `ui2/data/ScholarProofs.kt`. Un essai vérifie qu'elles sont éteintes ; il faudra le changer avec.
- `AfterLesson` (« À partir de cette leçon ») est réutilisable sous le lecteur, avec `Study.after`.

## Garder un mot ou une phrase depuis le lecteur
`AddCardSheet(videoId, positionMs, onClosed, word = null)` (`ui2/screen/AddCardSheet.kt`). Mettre la leçon en pause, composer la feuille, l'enlever à `onClosed`. Elle lit elle-même le texte de la leçon et écrit dans `user.db`.
Le son des cartes passe par `ClipSource` (`ui2/cards/ClipSource.kt`) : une source de plus = une classe de plus dans la liste de `CardKit`. Rien n'est conservé tant que D-029 est ouverte.

## Courts, Coran, Compilations, Partage (T-028)
- **Compilations** : `data/Compilations.kt`. Le catalogue publié gagne dès qu'il contient des compilations ; sinon la ressource embarquée `assets/compilations.json`, derrière `CompilationSource`. Un extrait s'appelle `ExtractId` (compilation + rang) : le lecteur n'accepte une vidéo hors liste blanche que sous ce nom. `QueueKind.Extracts` = bout à bout, sans compte à rebours.
- **Courts** : `ShortsSource` (`LocalShorts`, vrai = `RealShorts`). `ShortPacks.SIZE` = 6 ; le lecteur ne reçoit que le paquet et ne passe jamais seul au suivant.
- **« Rester »** (T-052) : le fil mêle 2 extraits de compilations et 1 court (`ShortPacks.extracts`, `mix`). Un extrait dont `Study.wholeLesson` répond offre « Rester » (`Hands.stay`, au moment entendu) ; sinon ni « Rester » ni « Garder ». À la fin d’un tel extrait, et là seulement, 3 secondes puis le suivant seul ; un doigt l’arrête ; jamais avec TalkBack ni sans animations. « Retour » n’apparaît que s’il y a où revenir.
- **Recherche par phrase** : `Study.answer`. Écrire « Compris » seulement pour `Understood.understood` ; « Dans les titres » pour `inTitles` (un nom ambigu, un mot sans sujet : personne ne prétend l'avoir compris) ; toujours montrer `notFound` (mots non pris en compte) et dire quand `cut` est vrai (texte trop long : seul le début, 400 lettres ou 40 mots, est lu). Un savant n'est reconnu que par un nom assez complet ou une forme de `ScholarNames.USUAL`. **« Lequel ? »** : si `Understood.maybe` n'est pas vide (« cheikh fawzan »), montrer ces savants (5 au plus, un seul parfois : « C'est lui ? »), au-dessus des résultats, même quand `sections` est vide ; aucun n'est choisi à sa place, et ignorer la question laisse les titres. Au toucher, mettre dans le champ `asked.choosing(savant, langue)` et relancer `answer`. `maybeTyped` = les mots dont on parle. Un nom du passé (« boukhari », « Abou Bakr ») ne propose personne. Les formules (« صلى الله عليه وسلم », « qu'Allah l'agrée ») sont enlevées sans être dites « non prises en compte » (`Formulas`).
- **Coran** : `QuranSource` (`LocalQuran`, vrai = `RealQuran`) ; mêmes récitateurs et même recherche que l'ancienne interface (`data/repo/Recitations`). `Surahs.find` trouve un nom de sourate écrit de toutes les façons, ou son numéro. Aucun texte coranique dans l'appli : « Lire cette sourate » ouvre quran.com.
- **Partage** : `Share.kt` (`rememberSharing()`). Toujours un lien YouTube, au bon moment ; jamais la progression de la personne. Le titre envoyé est celui de l'écran.
- **Titres** : un court suit la règle de `TitleBook` comme toute leçon ; les mots d'un extrait sont à nous, jamais traduits ni demandés.
- **Serveur** : `catalog/sources/compilations-app.json` doit rester identique à `assets/compilations.json` (un essai le vérifie).

## Sans regarder (T-037)
- Le dessin : `SANS-REGARDER.md`. Toutes les règles (phases, clics, reculer, pauses, garde du sommeil) sont dans `EyesFree` (`:core`), les durées dans `EyesFreeTiming` ; `EyesFreeRun` exécute, `PhoneSounds` fait entendre, `EyesFreeScreen` dessine. Une règle change dans `EyesFree` et son test, nulle part ailleurs.
- C'est la séance de `CardsModel`. `review_log.origin` (user.db v3) : `tap`, `silence`, vide = les boutons de la carte.
- Premier plan : `CardsScreen` le dit à `CardsModel.inFront` ; sans lui rien ne démarre. Les limites d'attente (3 s pour une voix, 1,5 s pour un son) sont dans `EyesFreeRun`, pas dans les voix.
- Reculer efface la note et remet la carte. La ligne du jour (`journal`) ne s'efface jamais : une réponse par silence ne l'écrit qu'une fois la personne revenue.
- Par-dessus le verrou : seulement dans `EyesFreeWindow`, pendant ce mode.

## Sentiers (T-051)
- Cinq onglets : Aujourd'hui, Sentiers, Shorts, Mots, Explorer. « Mon fil » n'a plus d'onglet : bouton sur Aujourd'hui.
- `assets/paths.json` : photo (28/12) de playlists d'une chaîne officielle de la liste blanche (ids, titres de la chaîne, durées). Rien d'autre ; la personne n'y ajoute rien. Ordre = celui du numéro écrit par la chaîne dans le titre quand la playlist le mélange (prière, fondements, arabe).
- Progression = `progress.done` de chaque vidéo (`data/Paths.kt`). La liste donnée au lecteur commence par `book:` : la suivante s'enchaîne.
- L'onglet Shorts est `Route.Shorts()` avec les onglets (`ShellState.atShortsTab`) ; ouvert depuis une page, il reste plein écran.
