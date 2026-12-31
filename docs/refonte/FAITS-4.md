# Faits 4 : audio seul, hors ligne, IA de l'utilisateur, voix, sens, Coran (T-039, 24/12/2026)

Sources lues le 24/12/2026 (certaines en copie gardée de l'automne 2026). Code lu au commit `bf228b9`. **Rien essayé sur un téléphone.**
« Non confirmé » = pas vérifié. « Calcul » = fait ici. Complète FAITS-3, FAITS-audio et FAITS-contenu, sans les répéter.

| # | Demande | Réponse |
|---|---|---|
| 1 | Audio seul | **Oui**, déjà fait pour presque toutes les vidéos |
| 2 | Petit extrait seul | **Oui**, déjà construit (`KeptSounds`) |
| 3 | Tout le programme « d'un coup » | **Oui, mais** un appui, puis plusieurs nuits ; audio par défaut ; interdit par YouTube |
| 4 | Son IA, réponse qui revient seule | **Non** entre applis. **Oui, mais** avec « Continuer avec ChatGPT » (Plus/Pro, en essai) |
| 5 | Recherche à la voix | **Oui** en français, anglais, arabe ; « qualité de Claude » hors ligne : **non** |
| 6 | Court puis version longue | **Oui** pour l'enchaînement ; **non** pour deviner la version longue à coup sûr |
| 7 | Recherche par le sens hors ligne | **Oui, mais** sur les titres ; pas sur les textes de toutes les vidéos |
| 8 | Coran hors ligne | **Oui** en audio, licences à respecter ; vidéo libre par sourate : **aucune trouvée** |

## 1. Audio seul : oui
- YouTube sert le son à part ([itags 139, 140, 249, 250, 251, NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor/blob/dev/extractor/src/main/java/org/schabi/newpipe/extractor/services/youtube/ItagItem.java)). Toutes les qualités n'existent pas pour chaque vidéo.
- **Déjà dans l'appli** : bouton « écouter seulement » (`ui/player/PlayerScreen.kt:1034`) et réglage. Le lecteur coupe la piste image, qui n'est plus téléchargée (`player2/Media3Adapter.kt:63-66, 204`). C'est un changement de piste : pas de nouvelle demande à YouTube, le son n'est pas rechargé.
- Limites : si l'appli a dû prendre le vieux format « son et image collés » (mode secours, `NewPipeEngine.kt:107`), couper l'image **n'économise rien**. Au retour de l'image, court noir possible : non confirmé.
- À faire : miniature à la place de l'image et même bouton dans la nouvelle interface et le Coran.

| Par heure | Mo | Origine |
|---|---|---|
| Son 48-50 kbit/s | 22 | calcul |
| Son 128 kbit/s (m4a, le plus courant) | 58 | calcul |
| 360p | 300 à 450 | [Android Authority](https://androidauthority.com/how-much-data-does-youtube-use-964560) |
| 480p | 480 à 660 | même page |

Donc 5 à 8 fois moins que le 360p. Un cours filmé en plan fixe pèse sans doute moins en vidéo : non confirmé.

## 2. Petit extrait seul : oui, construit
- `ui2/cards/KeptSounds.kt` : garde les quelques secondes de la phrase, d'abord depuis le téléphone, sinon une demande par phrase. Jamais redemandé, effacé avec la carte. S'arrête si YouTube refuse.
- Environ 116 Ko pour 7 s. YouTube l'interdit comme tout téléchargement (FAITS-3 §A). Non essayé ici sur un vrai téléphone.

## 3. Tout le programme hors ligne : oui, mais pas « d'un coup »

| Durée | Son 48 kbit/s | Son 128 kbit/s | 360p | 480p |
|---|---|---|---|---|
| 100 h | 2,2 Go | 5,8 Go | 30-45 Go | 48-66 Go |
| 300 h | 6,5 Go | 17 Go | 90-135 Go | 144-198 Go |
| 600 h | 13 Go | 35 Go | 180-270 Go | 288-396 Go |

(Calcul avec le tableau du §1.) Aujourd'hui l'appli ne télécharge que le son, pas la vidéo.
- **Place** : le S Mini a [256 Go et une fente microSD](https://m.gsmarena.com/doogee_smini-12647.php). 600 h de son tiennent ; 600 h en 480p, non. Un téléphone de 64 Go : son léger, ou paquets de 100 h.
- **Limite de YouTube** : aucun chiffre officiel trouvé. [yt-dlp](https://github.com/yt-dlp/yt-dlp/wiki/Extractors) observe environ 300 vidéos par heure sans compte et conseille 5 à 10 s entre deux. Nombre sûr de téléchargements **en même temps : non confirmé** ; garder **un seul à la fois**, comme maintenant.
- **Durée** (calcul, leçons de 10 min, 3 demandes par leçon, 30 demandes par heure) : 10 leçons par heure, 80 par nuit de 8 h. 100 h ≈ 8 nuits, 300 h ≈ 23, 600 h ≈ 45. Leçons de 30 min : trois fois moins de nuits.
- **À corriger avant** : le téléchargement respecte la pause après un refus, mais **n'est pas compté dans les 60 demandes par heure** (`oldCatalogue`, `net/YoutubeCalls.kt:73`), et ne demande pas le Wi-Fi (`work/DownloadWorker.kt`). Un gros paquet partirait donc à pleine vitesse.
- Android peut arrêter le travail après une dizaine de minutes ; il reprend où il en était. « Fini demain matin » ne se promet donc pas. Les marques qui tuent les applis la nuit : non confirmé pour DOOGEE.
- **Règles** : les [conditions de YouTube](https://www.youtube.com/static?template=terms&gl=FR&hl=fr) interdisent le téléchargement sans permission. Un programme entier est plus visible qu'une leçon ; risque réel : refus temporaire de l'adresse Internet de la maison.
- **À la place** : un bouton « Emporter », la taille en Go, puis « environ 8 nuits, en Wi-Fi et en charge ». Les prochaines leçons d'abord : utile dès le premier soir. Son par défaut, vidéo au choix pour quelques leçons. Quand le savant a un site officiel qui permet la reprise (Ibn Bâz, FAITS-audio §1), prendre le MP3 officiel.

## 4. L'IA de l'utilisateur
**Envoyer une question à une autre appli puis recevoir la réponse seule : non.** `ACTION_SEND` ne rend rien : « Output: nothing » ([Intent.java](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/content/Intent.java)). Aucune des trois applis ne documente un retour.

| Appli | Aller | Retour seul |
|---|---|---|
| Claude | `claude://claude.ai/new?q=` écrit la question, la personne appuie sur Envoyer : documenté pour [l'ordinateur](https://support.claude.com/en/articles/14729294-open-claude-desktop-with-a-link). Sur [mobile](https://support.claude.com/en/articles/14898120-open-the-claude-mobile-app-with-a-link), seul Claude Code est documenté ; `claude.ai/new?q=` sur Android : non confirmé | Non |
| ChatGPT | `chatgpt.com/?q=` : le support [n'a confirmé aucun lien pris en charge](https://community.openai.com/t/onboarding-users-with-custom-prompts/1388102) (09/2026) | Non |
| Gemini | Aucun lien documenté ; « copier puis coller » est ce qui marche ([forum, 11/2026](https://discuss.ai.google.dev/t/opening-gemini-from-a-link-or-button-with-a-prompt-what-works-today/204335), auteur non Google). Partage de texte refusé en [2024](https://9to5google.com/2024/10/02/gemini-android-share-sheet/) ; aujourd'hui non confirmé | Non |

**Chemins qui marchent** (gestes comptés sur le papier, à essayer)

| Retour | Gestes après la réponse | Avis |
|---|---|---|
| Copier, puis revenir dans Durus et toucher « Coller » | 3 | le plus sûr. Android 10+ : Durus ne lit le presse-papiers [que s'il est à l'écran](https://developer.android.com/about/versions/10/privacy/changes) |
| Partager → Durus | 3 ou 4 | Durus reçoit déjà du texte partagé (`AndroidManifest.xml:68`) ; il faut lui apprendre à lire une liste |
| Lien `https://…` dans la réponse, qui ouvre Durus | 1 ou 2 | demande un [fichier de preuve](https://developer.android.com/training/app-links/verify-applinks) à la racine d'un site (GitHub Pages possible). L'IA peut déformer le lien ; ouverture depuis ces applis : non confirmé |
| Lien `durus://` | 1 | rendu cliquable par ces applis : non confirmé, ne pas compter dessus |

À l'aller, compter 2 gestes : « Demander à mon IA », puis Envoyer (3 s'il faut coller). L'IA ne connaît pas le catalogue : elle doit rendre **des mots à chercher**, et Durus trouve les vidéos.

**Connexion avec son compte**
- **Claude : non.** « Anthropic does not permit third-party developers to offer Claude.ai login » ([règles](https://code.claude.com/docs/en/legal-and-compliance)). Seule la clé API, payante.
- **ChatGPT : oui, mais. C'est nouveau.** « Continue with ChatGPT » permet à une appli **au code ouvert** d'utiliser l'abonnement de la personne, sans clé, sans secret, sans serveur, et la réponse revient **directement dans l'appli** ([OpenAI](https://developers.openai.com/siwc/quickstart.md), [connexion](https://developers.openai.com/siwc/token-sharing-open-source/sign-in)). Dépôt public et licence GPL-3.0 : Durus semble admissible.
  - Seulement **Plus et Pro** ([aide](https://help.openai.com/en/articles/20001542-using-your-chatgpt-plan-in-other-apps-and-sites)), compté sur l'abonnement. Pas d'offre gratuite.
  - En essai, peut changer. Retour prévu par `http://127.0.0.1` ; cette voie n'est pas décrite pour Android : **à essayer avant de promettre**. OpenAI reçoit la question ; l'appli reçoit nom, adresse e-mail et photo : ne rien en garder d'inutile.
- **Gemini par clé de l'utilisateur** : techniquement oui, clé gardée dans son téléphone. Mais les [règles](https://ai.google.dev/terms) (23/03/2026) : 18 ans et plus, offre payante obligatoire si l'appli est proposée en Europe, textes de l'offre gratuite utilisés par Google. **À écarter pour une famille.** [Limites gratuites](https://ai.google.dev/gemini-api/docs/rate-limits) : chiffres non publiés. Aucune clé dans le dépôt ni dans l'APK ([Google](https://ai.google.dev/gemini-api/docs/api-key)).

**IA dans le téléphone** : le S Mini a un Helio G99, 8 Go, Android 13. [ML Kit GenAI / Gemini Nano](https://developers.google.com/ml-kit/genai) (page du 14/12/2026) liste Google, Samsung, Xiaomi, Honor, OPPO… **pas DOOGEE : non.** Un petit modèle de texte libre y tournerait peut-être ; vitesse et justesse en arabe non confirmées, à ne jamais utiliser pour parler de religion.

**Conseil** : la recherche ne doit dépendre d'aucune IA (§7, FAITS-3 §D). Ajouter « Demander à mon IA » avec retour par « Coller », et essayer « Continuer avec ChatGPT » à part.

## 5. Recherche à la voix : oui

| Moyen | Prix, place | Langues | Limite |
|---|---|---|---|
| Fenêtre vocale d'Android ([`ACTION_RECOGNIZE_SPEECH`](https://developer.android.com/reference/android/speech/RecognizerIntent)) | sans clé ni facture | choisies par l'appli vocale du téléphone ; ar-SA, fr, en à vérifier avec `checkRecognitionSupport` | le plus simple, texte rendu à Durus ; micro géré par l'autre appli |
| [`SpeechRecognizer`](https://developer.android.com/reference/android/speech/SpeechRecognizer) dans l'écran | pareil | pareil | permission micro ; le son part « likely » vers un serveur ; hors ligne seulement si la langue est installée |
| [ML Kit parole](https://developers.google.com/ml-kit/genai/speech-recognition/android) | gratuit, bêta | mode simple (Android 12+) : fr et en, **sans arabe** ; arabe (bêta) en mode avancé | mode avancé : pas sur le S Mini |
| [Whisper](https://huggingface.co/ggerganov/whisper.cpp/tree/main) (MIT), avec whisper.cpp ou [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) (Apache 2.0) | base 60 Mo, small 190 Mo, turbo 574 Mo | toutes, hors ligne | arabe : voir plus bas |
| [Vosk](https://alphacephei.com/vosk/models) (Apache 2.0) | fr 41 Mo, en 40 Mo, arabe 318 Mo | hors ligne | fr : 19 à 27 % d'erreurs ; arabe : 16 % sur la télévision |

- **Arabe, mots faux** ([étude, 5 jeux de tests](https://arxiv.org/html/2412.13788v1)) : Whisper large 30 %, turbo 33 %, small 52 %. Ces tests contiennent beaucoup de dialectes. Donc small est **trop faible** en arabe, turbo sans doute trop lourd pour le S Mini (non confirmé).
- « **Qualité de Claude** » : hors ligne et gratuit, non. En ligne, la voix d'Android peut suffire pour 3 à 8 mots ; sa justesse en arabe et sa présence sur le S Mini : non confirmées.
- **Conseil** : fenêtre vocale d'Android, choix fr / en / ar, texte affiché et corrigeable, puis recherche tolérante aux fautes. Pas de modèle à télécharger au début.

## 6. Court puis version longue
- **Enchaîner : oui.** Liste de lecture + [`PreloadConfiguration`](https://developer.android.com/blog/posts/elevating-media-playback-introducing-preloading-with-media3-part-1) (5 s de la suite préparées) ou `DefaultPreloadManager`. L'appli trouve déjà les liens de la suite à l'avance (`PlayerController.kt:136`), sans précharger les octets. Pour cela, l'adresse de la version longue doit être trouvée pendant le court.
- **Savoir laquelle :**

| Indice | Fiabilité |
|---|---|
| « [Vidéo associée](https://support.google.com/youtube/answer/14075157) » choisie par la chaîne | la meilleure, mais facultative. **NewPipeExtractor ne la lit pas** (code du 22/12/2026, aucun champ) |
| Lien dans la description | presque jamais là : **1 court sur 282** (mesure du jour, flux RSS de 34 chaînes tirées parmi 336 ; un petit nombre peut être compté deux fois) |
| « Vidéos proposées » de YouTube | ce sont des goûts, pas l'origine : non |
| Même chaîne, mots rares communs, date proche | des candidats seulement ; justesse non mesurée |
| Même texte dans les sous-titres | très sûr si on a les deux textes, donc rarement au départ |

- **À la place** : une table court → long préparée d'avance et **relue**, livrée avec le catalogue. Sans lien sûr, enchaîner sur « le même sujet, par le même savant » et le dire ainsi, jamais « la suite ». Mieux encore : fabriquer le court **à partir** de la version longue (passage de la vidéo, début et fin fixés) : la suite est alors certaine, comme dans les compilations.

## 7. Recherche par le sens, hors ligne : oui, mais sur les titres
- Modèle : [multilingual-e5-small](https://huggingface.co/intfloat/multilingual-e5-small) (MIT) ou [MiniLM multilingue](https://huggingface.co/sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2) (Apache 2.0) : **118 Mo** chacun en version légère, plus 17 ou 9 Mo de vocabulaire. 384 nombres par texte.
- Vitesse d'une question sur le Helio G99 : non confirmé. Elle ne sert qu'une fois par recherche ; les vidéos se calculent d'avance sur GitHub Actions.

| Index (calcul) | 20 000 vidéos | 400 000 vidéos |
|---|---|---|
| 1 octet par nombre | 7,7 Mo | 154 Mo |
| 1 bit par nombre (moins précis) | 1 Mo | 19 Mo |
| Texte entier, 10 morceaux par vidéo, 1 octet | 77 Mo | 1,5 Go |

- **Le vrai frein n'est pas la place, c'est le texte** : YouTube refuse les sous-titres au serveur (FAITS-contenu §2). On n'a que les titres, et le texte des vidéos ouvertes ou des sites officiels.
- **Conseil** : d'abord la table de mots liés fr/en/ar (FAITS-3 §D : quelques Mo, immédiat). Si l'essai sur 50 phrases échoue, ajouter le modèle en **téléchargement au choix** (≈ 135 Mo + 8 Mo pour 20 000 vidéos choisies). Jamais imposé à l'installation.

## 8. Coran
**Aujourd'hui**, Durus n'utilise que YouTube : une recherche « سورة … + récitateur » dans ses chaînes, la vidéo la plus longue gagne (`data/repo/Recitations.kt`). Aucun site de Coran n'est appelé.

| Source | Contenu | Conditions écrites | Pour Durus |
|---|---|---|---|
| [mp3quran.net](https://www.mp3quran.net/eng/api) | 246 récitateurs, 174 avec les 114 sourates (compté le 24/12) ; par sourate, sans clé ; repères par verset et par mot | « listening to and **downloading** » ([à propos](https://www.mp3quran.net/eng/about)), API offerte aux développeurs. **Aucune licence trouvée** ; droits des enregistrements non confirmés | **le meilleur choix** : écrire au site pour confirmer, citer la source |
| [Quran Foundation](https://api-docs.quran.foundation/legal/developer-terms/) (quran.com) | versets, sourates | **les plus claires** (20/11/2026) : hors ligne permis sans limite de temps si la personne le demande, fichiers dans l'espace privé de l'appli, citer la fondation et le récitateur | [secret à garder sur un serveur](https://api-docs.quran.foundation/docs/quickstart/manual-authentication/) : **pas possible sans serveur** |
| [alquran.cloud](https://alquran.cloud/terms-and-conditions) | par verset et sourate | « stream, embed and **download** … for personal and educational use » ; droits aux récitateurs | bon secours, sans clé |
| [everyayah.com](https://everyayah.com/recitations_ayat.html) | un fichier par verset, archives ZIP | aucune condition trouvée | utile verset par verset ; droits non confirmés |

- **Poids** d'un Coran complet (mesuré, mp3quran) : As-Soudays 1,2 Go, Al-Mou'ayqilî 1,4 Go, Al-Housarî (enseignement) 2,8 Go. Proposer par sourate ou par partie.
- **Vidéo** : l'API de mp3quran n'a que 66 petites vidéos de thèmes, pas les sourates. Vidéo libre par récitateur et par sourate : aucune trouvée. Rester sur YouTube pour l'image.
- **Conseil** : image = YouTube en ligne ; « audio seul » et « hors ligne » = mp3quran, même récitateur. Rien demandé à YouTube, sourate exacte à coup sûr. Le nom de la lecture (Hafs…) vient de l'API : l'afficher. Faire correspondre à la main les récitateurs de Durus et ceux du site.

## À essayer sur un vrai téléphone avant de promettre
1. Voix : arabe, français, anglais sur le S Mini, avec et sans Internet.
2. `claude.ai/new?q=` et `chatgpt.com/?q=` : l'appli s'ouvre-t-elle avec la question écrite ? Un lien dans la réponse ouvre-t-il Durus ?
3. « Continuer avec ChatGPT » avec un compte Plus.
4. Une nuit de téléchargement : combien de leçons, écran éteint.
