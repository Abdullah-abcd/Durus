# Faits : le son des cartes sans Internet (T-022, 24/12/2026)

Mesures faites depuis un serveur. Rien n'a été téléchargé de YouTube. « Non confirmé » = pas vérifié, ne pas promettre.

## En bref
- **MP3 officiel identique à la vidéo : 2 vidéos sur 60 (3,3 %).** Avec les « probables » : 4 sur 60. Trop peu pour être la solution principale.
- **Découper dans le téléphone est faisable** (bibliothèques officielles Android), environ 130 Ko par carte. Pas encore codé ni testé sur téléphone.
- **Mais les conditions de YouTube l'interdisent**, même en famille (§5).
- La reconnaissance vocale gratuite marche, avec 17 à 28 % de mots différents du texte officiel : une aide, pas un texte à afficher tel quel.

## 1. Sites officiels des 15 savants qui ont le plus de vidéos
Rang = total des vidéos des chaînes où le savant figure (`whitelist.json`). Une chaîne partagée compte pour chacun : ce n'est pas le nombre de vidéos du savant.

| # | Savant (vidéos) | Site | MP3 | Conditions écrites | Texte du cours |
|---|---|---|---|---|---|
| 1 | Ibn 'Outhaymîn (110 772) | [binothaimeen.net](https://binothaimeen.net/) officiel | oui | « جميع الحقوق محفوظة » (tous droits réservés, fondation) | oui, sans horaires |
| 2 | Al-Fawzân (73 724) | alfawzan.af.org.sa, cité par [af.org.sa](https://af.org.sa) | non vérifiable : certificat du site expiré | non lu | non confirmé |
| 3 | Ibn Bâz (58 021) | [binbaz.org.sa](https://binbaz.org.sa/) officiel | oui | **« والنقل متاح لكل مسلم بشرط ذكر المصدر »** : reprise permise à tout musulman, en citant la source | oui, sans horaires |
| 4-6 | Al-Mou'ayqilî (36 111), Al-Jouhanî (25 885), Ad-Dawsarî (25 283) | aucun site trouvé | - | - | - |
| 7 | Al-Louhaydân (25 027) | aucun site trouvé qui réponde | - | - | - |
| 8 | Balîla (23 383) | aucun site trouvé | - | - | - |
| 9 | Al-Albânî (21 857) | alalbany.org : « الموقع متوقف مؤقتًا » (arrêté) | [alathar.net](https://alathar.net/home/esound/index.php), **non officiel** | aucune lue | oui sur alathar, sans horaires |
| 10 | As-Soudays (21 080) | aucun site trouvé | - | - | - |
| 11 | Al-'Abbâd (20 765) | [al-abbaad.com](https://al-abbaad.com/) officiel | oui | « جميع الحقوق محفوظة » | non vu |
| 12-13 | Ach-Chamsân (19 978), At-Turkî (19 835) | aucun site trouvé | - | - | - |
| 14 | Az-Zâmil (19 204) | [al-zamil.net](https://al-zamil.net) à son nom, caractère officiel non confirmé | oui (rangés sur archive.org) | « جميع الحقوق محفوظة » | non vu |
| 15 | Ibn Houmayd (18 221) | [ibnhomaid.af.org.sa](https://www.ibnhomaid.af.org.sa/), cité par af.org.sa | oui | « جميع الحقوق محفوظة لموقع الشيخ » | non vu |

Donc 5 sites servent bien des MP3 (dont Az-Zâmil, non confirmé officiel), un 6e (Al-Fawzân) n'a pas pu être lu.
Les rangs 4-6, 8, 10, 12 et 13 sont surtout des récitateurs ; « aucun site trouvé » ne prouve pas qu'il n'existe pas.

Hors des 15, utiles : [shkhudheir.com](https://shkhudheir.com/) (MP3 + texte + PDF/DOC ; aucune condition lue ; le site annonce 56 477 pages transcrites et 3 606 h),
[saleh.af.org.sa](https://saleh.af.org.sa/ar/mohadrat) (MP3), [al-badr.net](https://al-badr.net/) (MP3, « حق النشر © »),
[alshathri.net](https://alshathri.net/) (MP3, « الحقوق محفوظة لكل مسلم »).

- **Aucune transcription avec horaires trouvée**, sur aucun site : il faut caler le texte sur le son (§4).
- **rslan.com** (Raslân) refuse ClaudeBot et anthropic-ai dans `robots.txt` : page d'accueil lue avant ce contrôle, puis arrêt. À écarter.
- `a-alqasim.com` répond 403 : passé. Anciens domaines repris par des sites de jeux : `alfawzan.net`, `alfuzan.islamlight.net` : **ne jamais les mettre dans l'app**.

## 2. Même enregistrement en MP3 ? (60 vidéos)
Tirage : `random.seed(22)`, 60 parmi les 207 lignes `cours` de `echantillon.csv`. Dedans : 17 vidéos de 60 s ou moins, et quelques récitations mal classées.
Trouvé = même titre et même numéro, durée à 1 % près. Probable = même titre, durée à 3-6 % près. Contrôle par titre et durée, **pas à l'oreille**.

| Résultat | Nombre | Détail |
|---|---|---|
| **Trouvé, site officiel** | **2** (3,3 % ; intervalle à 95 % : 0,9 à 11,4 %) | `-hJaNe-uMYs` 5 793 s / 5 788 s ; `3GTESHC2Z-A` 3 412 s / 3 433 s |
| Probable, site officiel | 2 | `DtrwFJAD_Fk` 166 s / 161 s ; `WxTXR-dV-Qk` 160 s / 152 s |
| Trouvé, site **non officiel** | 1 | `vFBy2Nr8IZc` 243 s / 244 s (alathar.net) |
| Non trouvé | 55 | dont au moins 16 **non vérifiables** (site en panne, refusé, en travaux ou lecteur illisible) |

- Raison principale : beaucoup de vidéos sont de courts extraits recoupés par des chaînes tierces. Le cours entier peut exister, mais rien ne dit à quelle minute.
- Les écarts de 5 à 21 s (générique, coupe) **décalent les horaires** : un instant de la vidéo n'est pas le même dans le MP3. Il faut recaler le son.

## 3. Sous-titres
- Part des vidéos avec sous-titres arabes (automatiques ou non) : **non confirmé**. YouTube refuse le serveur (FAITS-contenu §2). Sous-titres ajoutés par la chaîne : 0,3 % en moyenne (même source).
- `videos.list` → `contentDetails.caption` : vrai/faux seulement, 1 unité pour 50 vidéos, sans dire la langue.
- **[captions.list](https://developers.google.com/youtube/v3/docs/captions/list)** donne langue et type (`standard`, `ASR` = automatique, `forced`). La doc dit maintenant :
  « Unauthenticated requests (using an API key) can list servable, non-draft tracks on public videos ». Donc **clé simple** pour lister. Non essayé (pas de clé ici).
- Coût : [50 unités](https://developers.google.com/youtube/v3/determine_quota_cost) par vidéo, 10 000 par jour = **200 vidéos par jour**. Tout le catalogue (418 315) : environ 5,7 ans. Un sondage de 400 vidéos : 2 jours, à ± 5 points.
- Le **texte** (`captions.download`, 200 unités) exige OAuth et « permission to edit the video's captions » : impossible pour les chaînes des autres.

## 4. Reconnaissance de la parole
Essai : 2 passages d'environ 2 min d'Ibn Bâz (*Kitâb at-Tawhîd*, leçons [2016](https://binbaz.org.sa/audios/2016) et 2019), avec le texte officiel. 4 processeurs, sans carte graphique, `faster-whisper` int8.

| Modèle (licence) | Vitesse | Mots différents, essai 1 | Essai 2 |
|---|---|---|---|
| Whisper large-v3-turbo ([MIT](https://huggingface.co/openai/whisper-large-v3-turbo)) | 52 à 76 s pour 2 min, soit 25 à 37 min par heure de cours | **16,9 %** | **28,4 %** |
| Whisper small | 59 à 60 s pour 2 min | 35,3 % | 47,5 % |

- Ces taux comptent aussi les différences d'édition (« رضي الله عنه » absent du texte, introduction en plus) : la vraie erreur est plus basse, valeur **non confirmée**.
- Fautes graves vues : « الرياء » → « الرياح », « أعظم الذنوب » → « أغضب الذنوب ». **Jamais afficher ce texte seul comme parole du savant.** Prendre le texte officiel, et la machine seulement pour l'horaire.
- Début de phrase, comparé aux pauses du son (46 pauses de 0,4 s ou plus) : écart médian 0,3 s, 9 cas sur 10 sous 0,5 à 0,7 s, souvent **trop tard** (coupe le premier son). Fin : médian 0,05 à 0,07 s, 9 sur 10 sous 0,3 à 0,5 s.
- 36 % des bornes de phrase tombent en pleine parole. Règle : se caler sur la pause la plus proche, 0,5 s de marge avant et 0,3 s après.
- Limites : 4 min en tout, un seul savant, son propre. Vieux enregistrements, dialecte, écho : **non confirmé**.
- GitHub : dépôt public, machine `ubuntu-latest` de [4 processeurs, 16 Go](https://docs.github.com/en/actions/reference/runners/github-hosted-runners), 6 h par tâche, soit 10 à 14 h de cours par tâche.
  Dépôt **public** : ne jamais y mettre de son.

## 5. Découper dans le téléphone
**Ce que le code fait déjà**
- `work/DownloadWorker.kt` garde le son entier (`.m4a`), la vignette (`.jpg`) et les sous-titres (`.vtt`). **Pas la vidéo** : aucune image au moment précis dans ces fichiers.
- `player2/MediaSources.kt` garde 300 Mo de lecture (son et image séparés, clé `videoId/piste`), les plus anciens s'effacent. Donc utilisable seulement juste après l'écoute.
- Aucun outil de découpe n'est encore dans l'app.

**Faisabilité** (documentation et code lus ; **non testé sur téléphone**)

| Besoin | Moyen | Avis |
|---|---|---|
| Son, leçon téléchargée | Lire le `.m4a` entre deux instants (`ClippingConfiguration`), sans créer de fichier | le plus simple : 0 Ko de plus, mais perdu si la leçon est effacée |
| Son, fichier à part | `MediaExtractor` + `MediaMuxer`, ou [Media3 Transformer](https://developer.android.com/media/media3/transformer/transformations) (copie sans ré-encoder) | oui pour l'AAC, au 1/40 de seconde environ |
| Son, depuis le cache | Même chose, lu à travers le cache du lecteur | possible, plus délicat : si le lecteur a pris l'Opus, `MediaMuxer` n'écrit l'OGG que depuis Android 10 ; l'app accepte Android 8 |
| Image au bon moment | Copier l'image affichée quand on crée la carte, ou `MediaMetadataRetriever` sur un fichier vidéo | oui si la vidéo est à l'écran ; non pour une leçon téléchargée (son seul) |

**Poids mesuré** (son d'un MP3 officiel converti en AAC, pas un fichier YouTube)

| Durée | 128 kbit/s | 48 kbit/s mono (ré-encodé) |
|---|---|---|
| 3 s | 50 Ko | 21 Ko |
| 7 s | 116 Ko | 46 Ko |
| 12 s | 197 Ko | 77 Ko |

- Copie de 7 s sans ré-encoder : 114 Ko, 0,07 s sur serveur ; temps sur téléphone non confirmé. Image 640×360 : 18 Ko en WebP, 34 Ko en JPEG (ordre de grandeur, une seule image d'essai).
- **Une carte ≈ 130 Ko ; 1 000 cartes ≈ 130 Mo.**

**Ce que disent les conditions de YouTube, sans adoucir**
- [Conditions d'utilisation](https://www.youtube.com/static?template=terms&gl=FR&hl=fr) : « Vous n'êtes pas autorisé à : accéder à, reproduire, **télécharger**, […] altérer, modifier ou utiliser de toute autre façon tout ou partie du Service ou du Contenu sauf : (a) tel que permis explicitement par le Service ; (b) avec autorisation écrite préalable de YouTube et, le cas échéant, des titulaires de droits ; ou (c) conformément à la législation applicable ».
- L'usage personnel est permis pour « regarder ou écouter ». **Ce n'est pas une exception pour télécharger ou découper.** Rester en famille réduit la diffusion, pas l'interdiction.
- Contourner ce qui « empêche ou restreint la copie » et l'accès « par le biais de procédés automatisés » sont aussi interdits.
- [Règles de l'API](https://developers.google.com/youtube/terms/developer-policies), si l'app emploie une clé : interdit de « download, import, backup, **cache**, or store copies », de rendre lisible hors ligne, et de « separate, isolate, or modify the audio ».
- Cela vise donc aussi le téléchargement **déjà présent** dans l'app. Risques : blocage, compte ou clé coupés, refus du Play Store. La loi du pays (copie privée) : **non confirmé**, question de juriste.
- Hors ligne permis par YouTube : [Premium](https://support.google.com/youtube/answer/11977233), dans l'app YouTube, 29 jours au plus. Pas utilisable dans Durus.

## 6. Images officielles
- L'API donne les adresses des [vignettes](https://developers.google.com/youtube/v3/docs/thumbnails) : 120×90, 320×180, 480×360, 640×480, 1280×720 et plus. Les grandes n'existent pas toujours.
- **Image à un moment choisi : aucune voie officielle dans cette documentation.** Les planches d'aperçu du lecteur (storyboards) n'y figurent pas.
- Conseil : vignette de la leçon + phrase en arabe en grand. Suffisant pour reconnaître le cours.

## 7. Moins d'attente si le passage vient du lecteur
1. Préparer les 2 ou 3 cartes suivantes pendant qu'on répond (son seul : 7 s ≈ 115 Ko).
2. Garder le passage en mémoire : réécouter ne redemande rien au réseau.
3. Commencer 0,5 s avant la phrase, son seul d'abord, image ensuite.
4. Lecteur officiel : [`cueVideoById`](https://developers.google.com/youtube/iframe_api_reference) avec `startSeconds` et `endSeconds`. Demande Internet. Gain en secondes : **non mesuré**.

## 8. Ordre conseillé
| Ordre | Solution | Vidéos couvertes | Coût | Risque |
|---|---|---|---|---|
| 1 | MP3 officiel quand il existe, avec la source affichée | 2/60 sûres, 4/60 avec probables | recalage du son à faire | faible pour Ibn Bâz ; autres sites : « tous droits réservés », demander l'accord |
| 2 | Extrait créé dans le téléphone, jamais envoyé ailleurs | en théorie toute leçon téléchargée ou en cours de lecture ; part réelle non confirmée | environ 130 Ko par carte | **contraire aux conditions de YouTube** : décision du propriétaire |
| 3 | Lecteur officiel au bon instant | vidéos dont la lecture intégrée est permise ; part non confirmée | 0 | demande Internet, petite attente |

Sans sous-titres ni transcription, l'utilisateur marque lui-même début et fin : c'est la seule voie sûre pour toutes les leçons.
