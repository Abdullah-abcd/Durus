# Durus — réviser les cartes sans regarder l'écran (T-037) — 24/12/2026
Codé ; mis à jour après deux essais du testeur (leçon, voix, volume, sommeil ; puis leçon honnête, son d'avant, Internet lent). Sources : ses choix du 24/12 et EXPERIENCE-3 §1. Unités : dp, ms. Écran 360 × 720.
Mots fixes : **milieu** = la grande zone ; **Réussi** = la note `Je sais` ; **Raté** = la note `À revoir` ; **voix du sens** = voix du téléphone dans la langue du sens affiché sur la carte (fr ou en).

## 1. Nom et entrée
- Nom : **« Sans regarder »** · en **« Without looking »** · ar **« دون نظر »**. Ce sont ses propres mots. Icône : œil barré, 20 dp, devant le nom.
- Un seul endroit : la **zone I du devant de la carte** (bas −52 à −12, vide aujourd'hui), lien centré, 15 sp, cible 48 de haut. Nulle part ailleurs.
- C'est la même séance : même file, même compteur « 3 sur 10 », mêmes notes. On entre à la carte en cours ; `✕` ramène à cette carte, côté devant.
- Pendant la préparation, l'œil du lien devient un petit rond qui tourne. Si la page n'est plus au premier plan (Accueil, bouton d'allumage, lecteur ouvert), la préparation est annulée : rien ne démarre ni ne se note, et rien ne part seul au retour.
- Avant d'entrer, trois contrôles (aucun son n'est encore joué) :
  1. La voix du sens manque (`isLanguageAvailable` < 0) → feuille T10 + bouton T11 (ouvre l'installation des voix d'Android). On n'entre pas.
  2. Aucune carte de la file n'est « dicible » (§2.1) → feuille T12. On n'entre pas.
  3. Volume média à zéro ou au dernier cran (7 % ou moins) → petite feuille T19 + T20 ; la séance commence toute seule quand le son monte. Fermer la feuille ou quitter la page annule.

## 2. Une carte, seconde par seconde
### 2.1 Ce qu'on entend (décidé carte par carte, au moment de la jouer)
| Cas | La carte a | Question (arabe) | Réponse (voix du sens) |
|---|---|---|---|
| A | son de la phrase dans le téléphone + voix arabe | mot dit par la voix arabe · 400 de silence · son de la phrase | le sens |
| B | son de la phrase, pas de voix arabe | son de la phrase seul | le sens · 300 · la traduction de la phrase |
| C | pas de son, voix arabe | le mot voyellé · 700 · le mot encore | le sens |
| D | ni son ni voix arabe | **carte non dicible** : sautée sans bruit, sans note, laissée telle quelle dans la file | — |
- Carte « mot seul » (sans phrase écrite) avec un son : le son dit déjà le mot → on joue le son seul, puis le sens.
- Son seulement en ligne : avec Internet, on le charge pendant la carte d'avant ; pas prêt 1 500 ms après le début de la carte, ou pas d'Internet → la carte passe en C, sinon en D. Les sons de la carte d'avant, de la carte en cours et de la suivante restent prêts, même si Internet coupe ensuite : reculer d'une carte sans Internet la rejoue. Un son qui ne part pas en 1 500 ms, ou qui se bloque en route, est abandonné : cas suivant. Jamais plus de 1 500 ms d'attente muette pour un son. La voix arabe ne dit **jamais** la phrase (non voyellée, elle la dirait faux). Vitesse des voix : 1,0. **Voix en panne** : 3 000 au plus sans début de son. Voix du sens : un seul nouvel essai, puis on sort vers l'écran normal, à la même carte, non notée, avec la feuille T21. Voix arabe : pas de nouvel essai, cas suivant (B, sinon D) ; après deux pannes de suite, elle n'est plus attendue de la séance. Voix et bips sur le canal média.
### 2.2 Les temps (une horloge, un seul objet `EyesFreeTiming`)
| Phase | Durée | Clic au milieu | Fin de la phase sans clic |
|---|---|---|---|
| 0 Entrée | 300 de silence | ignoré | → 1 |
| 1 Question | durée du son (cas A : environ 1 000 + 400 + phrase) | avant 400 : ignoré ; après : coupe le son → 3 tout de suite | → 2 |
| 2 Silence | **4 000** après la fin de la question | → 3 tout de suite (ne compte pas comme Réussi) | → 3 |
| 3 Réponse | durée de la voix (environ 1 200 ; cas B environ 4 000) | avant 300 **à partir du vrai début du son** (pas de l'ordre) : ignoré ; après : **Réussi**, la voix est coupée | → 4 |
| 4 Attente | **2 000** après la fin de la réponse | **Réussi** | **Raté** |
| 5 Bip | bip + 300 de silence | ignoré | → carte suivante, phase 0 |
- Deux clics à moins de 400 l'un de l'autre : le second est ignoré, partout (milieu et bas).
- Un clic = doigt posé puis levé en moins de 500, déplacé de moins de 24. Glisser, appui long, deux doigts ou plus : rien. Le plus court pour une carte sue : clic (réponse) puis clic (Réussi) = deux appuis, comme `Voir le sens` puis `Je sais`. Un doigt posé avant la fin de la phase 4 et levé juste après compte. TalkBack allumé : phase 4 = 4 000 au lieu de 2 000.

## 3. L'écran
Fond `#000000`. Tout ce qui est dessiné : gris `#7A7A7A`, sauf indication. Écran gardé allumé (`FLAG_KEEP_SCREEN_ON`), luminosité non touchée, page visible par-dessus l'écran verrouillé (`setShowWhenLocked`). Aucune animation de déplacement.
| Zone | y | Contenu | Appui |
|---|---|---|---|
| A Barre | 0–48 | `✕` (x 0–48) · les 10 traits + « 3 sur 10 » (même composant que les cartes) · `⏸` (x 312–360). Pas de `↶`, pas de réglages. | `✕` sortir · `⏸` pause |
| (mort) | 48–56 | rien | rien |
| B Mot | 56–136 | mot arabe voyellé, 36 sp, centré (même place que sur la carte) | milieu |
| C Sens | 136–192 | vide, puis le sens en 20 sp à partir de la phase 3 (fondu 120) | milieu |
| Rond | 276–476 | cercle de 200, trait 4, centré en x 180 : dedans une icône de 64 | milieu |
| reste du milieu | 192–560 | rien | milieu |
| (mort) | 560–600 | un trait horizontal de 1 dp à y 600, `#3A3A3A` | rien |
| R Reculer | 600–720 | icône `↶` 32 centrée, toute la largeur est sensible | reculer (§4) |
- **Le milieu = tout de y 56 à y 560, sur toute la largeur.** Les zones R et milieu s'arrêtent au-dessus de la barre de navigation d'Android.
- D'un coup d'œil, l'icône du rond dit où on en est : oreille (phases 1–2) · coche vide, avec l'arc du cercle qui se vide en ambre pendant la phase 4 (phases 3–4) · rond plein sarcelle 300 ms (Réussi) · rien de plus pour un Raté · triangle « lecture » blanc `#FFFFFF` (pause). Première carte de cette séance sans regarder : `↶` en `#2A2A2A`, appui mort et muet.
- Gestes par erreur : paume ou deux doigts = rien ; glissement = rien ; un clic de trop se rattrape par R. La bande morte 560–600 sépare le pouce du bas.
- Sortir : `✕` ou le retour d'Android, sans question (rien n'est perdu) : la carte en cours n'est pas notée, on revient à elle, côté devant.
- Pause : `⏸` → tout son coupé, la voix dit T5, triangle blanc. Un clic au milieu reprend : la carte en cours **recommence à la phase 0**. En pause, R est mort. Après 120 s de pause, l'écran a le droit de s'éteindre. Boutons de volume : leur rôle normal, rien d'autre. Arabe d'interface : barre A en miroir, le reste identique.
- TalkBack : quatre éléments seulement, dans cet ordre : milieu (T13, bouton), R (T14), `⏸` (T15/T16), `✕` (T17). Le focus est posé sur le milieu à l'entrée et y revient après chaque carte : un double appui n'importe où = clic au milieu. Aucune annonce automatique (l'appli parle déjà) ; B et C sont cachés à TalkBack.

## 4. Reculer
- Un clic sur R, à n'importe quelle phase : tout son coupé → bip Recul (§5) → la **note de la carte d'avant est vraiment annulée** (son état d'avant la note est remis tel quel, le compteur recule de 1) → la carte d'avant recommence à la phase 0.
- La carte interrompue n'est pas notée : elle revient juste après.
- On peut reculer plusieurs fois de suite, une carte par clic, jusqu'à la première carte faite sans regarder ; pour cela l'état de chaque carte est gardé en mémoire avant sa note, le temps de la séance. Les cartes notées avant d'entrer ne se reculent pas ici. Une carte sautée (cas D) n'est pas un arrêt : reculer saute par-dessus.

## 5. Les sons
Sinus pur, fondu d'entrée et de sortie de 8 ms, fabriqué une fois à l'installation (PCM 44,1 kHz mono), joué par `SoundPool` sur le canal média. Volume donné par rapport à la voix (1,0). Aucune vibration, nulle part (« jamais de secousse » ; sens exact de ce mot non confirmé). Aucun message écrit après une note.
| Son | Notes | Durée | Volume |
|---|---|---|---|
| Réussi | 660 Hz 70 ms puis 880 Hz 90 ms, collés (ça monte) | 160 | 0,5 |
| Raté | 330 Hz, une seule note (grave, plate) | 200 | 0,35 |
| Recul | 440 Hz 40 ms · 40 de silence · 440 Hz 40 ms | 120 | 0,35 |

## 6. Coupures : rien n'abîme la progression
Règle unique : **une note n'existe que si la phase 3 ou 4 s'est finie normalement.** Toute coupure = pause (§3), carte en cours non notée.
| Coupure | Ce qui se passe |
|---|---|
| Appel, autre appli qui prend le son (perte du focus audio) | Pause tout de suite. On ne reprend jamais seul : un clic au milieu. Exception : simple baisse pour une notification (`CAN_DUCK`) → la carte recommence seule quand le son revient. |
| Écouteurs débranchés ou Bluetooth coupé | Pause avant qu'un son sorte du haut-parleur. |
| Bouton d'allumage, écran verrouillé | Pause. En rallumant, la page est là, par-dessus le verrou, triangle blanc. |
| Volume mis à zéro | Pause ; T19 écrit sous le mot. Un clic ne reprend que si le son est remonté. |
| Plus d'Internet | Les cartes changent de cas (§2.1). Une fois par séance, si le téléphone n'a vraiment pas Internet (un son lent se tait), seulement avant une carte qui devra vraiment attendre l'écran (cas D), la voix dit T7. Les notes sont écrites dans le téléphone. |
| Endormi, téléphone posé | **4 Ratés de suite sans aucun appui sur l'écran** → pause, la voix dit T6. Un clic dans les 20 s : la personne est là, les 4 Ratés étaient vrais (normal avec des mots nouveaux), ils restent, on continue à la carte suivante. Sans clic en 20 s : ces 4 notes sont annulées (comme 4 reculs) et on reprendra à la première des 4. **À la fin de la file, un seul Raté sans appui suffit** : T6 est dit avant de garder ces notes et de finir, mêmes 20 s. Une carte touchée ne compte pas comme absence. Le jour n'est compté que si la personne a touché l'écran au moins une fois. |
| Appli tuée | Chaque note est écrite au moment du bip ; la carte en cours n'est pas notée. À la réouverture : l'écran normal des cartes, à la bonne carte. Pas de reprise automatique du mode. |

## 7. La première fois, et la fin
- Première entrée seulement (mémorisée une fois la leçon finie), environ 20 s, voix du sens. Elle se fait **en pratiquant**, sur un exemple : la dernière carte de la séance qui peut être entendue (cas A, B ou C ; si aucune n'est prête en 3 s, la première qui s'entend ; aucune : la leçon attend une autre fois) (entendue ici, elle ne revient que bien plus tard), jamais notée. Les fois suivantes, la première carte part 300 ms après l'entrée.
  1. La question de l'exemple, puis T1 ; oreille, le rond bat (opacité 40 % ↔ 100 %, 800 ms). On attend le clic au milieu ; sans clic, T1 est redit après 6 s, puis encore une fois, puis 6 s après : pause normale (T5).
  2. Le sens, puis T1b ; coche, le rond bat. Clic → bip Réussi, rond plein. **Ne pas toucher est aussi une réponse** : 4 s après la fin de T1b → bip Raté, et on passe seul à la suite.
  3. T2 → bip Raté (pas une seconde fois s'il vient d'être entendu).
  4. T3 (environ 2,5 s) ; l'icône `↶` s'éclaire en blanc 800 ms. Puis la première carte, phase 0.
- Pendant la leçon seulement, la phrase dite est aussi écrite en blanc sous le rond (T1, T1b, T2, T3). Une pause ou une coupure pendant la leçon reprend à l'étape en cours, jamais au début.
- Rappel : trois cartes de suite reçoivent un clic avant la réponse puis rien après → T18 est dit, une fois par séance, avant la carte suivante. Les notes ne changent pas.
- Fin (fin de la file, ou du paquet de 10 selon §1.3 d'EXPERIENCE-3) : la voix dit T8, puis T9 s'il reste des cartes sautées ; 1 500 ms après, l'écran n'est plus gardé allumé et on montre : cartes sautées restantes → la première d'entre elles, en mode normal ; sinon → l'écran de fin habituel, inchangé.

## 8. Mémoire espacée
- Réussi et Raté appellent **exactement** la même fonction que `Je sais` et `À revoir`, avec en plus une origine : `TAP`, `SILENCE` (plus tard `VOICE`), gardée dans le journal des révisions.
- Un Raté par silence vaut un vrai `À revoir` : c'est la seule façon de rater ici. La garde des 4 silences (§6) protège de l'absence.
- Carte nouvelle : jouée comme les autres ; la rater est normal, elle revient vite. Délai voulu : environ 30 minutes ; **non confirmé** que `À revoir` donne déjà ce délai dans CardsModel → à lire dans le code, ne rien régler de spécial pour ce mode. Carte sautée (D) : aucun effet, elle reste due. Limite « mots nouveaux par jour » : inchangée.

## 9. Textes (les textes dits passent par la voix du sens ; en arabe seulement si la voix arabe existe et que l'interface est en arabe)
| N° | Où | fr | en | ar |
|---|---|---|---|---|
| T0 | lien, zone I | Sans regarder | Without looking | دون نظر |
| T1 | dit | Touche le milieu pour entendre la réponse. | Tap the middle to hear the answer. | المس الوسط لتسمع الجواب. |
| T1b | dit | Tu avais juste ? Touche encore. | Were you right? Tap again. | هل أصبت؟ المس مرة أخرى. |
| T2 | dit | Sinon, ne fais rien : le mot reviendra. | If not, do nothing: the word will come back. | وإلا فلا تفعل شيئًا: ستعود الكلمة. |
| T3 | dit | En bas : la carte d'avant. | At the bottom: the card before. | في الأسفل: البطاقة السابقة. |
| T5 | dit | Pause. | Paused. | توقف مؤقت. |
| T6 | dit | Tu es là ? Touche pour reprendre. | Still there? Tap to go on. | هل أنت هنا؟ المس للمتابعة. |
| T7 | dit | Pas d'Internet. Certaines cartes attendront. | No Internet. Some cards will wait. | لا يوجد إنترنت. بعض البطاقات ستنتظر. |
| T8 | dit | C'est fini. 8 sur 10. | All done. 8 out of 10. | انتهينا. ٨ من ١٠. |
| T9 | dit (pluriels) | 2 cartes t'attendent à l'écran. | 2 cards are waiting on screen. | بطاقتان تنتظرانك على الشاشة. |
| T10 | feuille | Il manque la voix française sur ce téléphone. | The English voice is missing on this phone. | الصوت الفرنسي غير موجود في هذا الهاتف. |
| T11 | bouton | Installer la voix | Install the voice | تثبيت الصوت |
| T12 | feuille | Ces cartes n'ont pas encore de son. | These cards have no sound yet. | هذه البطاقات بلا صوت بعد. |
| T13 / T17 | TalkBack | J'ai compris / Quitter | Got it / Close | فهمت / إغلاق |
| T14 | TalkBack | Carte d'avant | Previous card | البطاقة السابقة |
| T15 / T16 | TalkBack | Pause / Reprendre | Pause / Resume | إيقاف مؤقت / متابعة |
| T18 | dit | Tu avais juste ? Touche encore après la réponse. | Were you right? Tap again after the answer. | هل أصبت؟ المس مرة أخرى بعد الجواب. |
| T19 | feuille, pause | Monte le son | Turn up the volume | ارفع الصوت |
| T20 | feuille | Ça commencera tout seul. | It will start by itself. | ستبدأ الجلسة وحدها. |
| T21 | feuille | La voix ne répond plus. | The voice stopped answering. | الصوت لم يعد يجيب. |

## 10. Essais, et plus tard
Automatiques (machine à phases avec une fausse horloge, aucun son réel) :
1. Clic à chaque phase : 0 ignoré · 1 avant 400 ignoré, après → réponse · 2 → réponse sans note · 3 avant 300 ignoré, après → Réussi · 4 → Réussi · 5 ignoré.
2. Aucun clic → Raté exactement 2 000 après la fin de la réponse (4 000 avec TalkBack). Deux clics à 399 d'écart → un seul compte ; à 401 → deux.
3. Reculer : l'état de la carte d'avant est identique, octet pour octet, à celui d'avant sa note ; compteur −1 ; trois reculs de suite ; mort sur la première.
4. Cas A, B, C, D : bonne suite de sons ; D n'est jamais notée ni modifiée ; son en ligne en retard → C ou D.
5. Perte du focus, écouteurs, écran éteint, à chaque phase → pause, zéro note ; reprise à la phase 0.
6. 4 silences sans appui → pause ; clic avant 20 s → les 4 notes restent ; après → elles sont annulées ; 3 silences puis un appui → rien n'est annulé.
7. Appli tuée en phase 4 → la carte n'a pas de note ; les notes d'avant sont là. Voix du sens absente → on n'entre pas ; file entièrement D → on n'entre pas.
8. Les 8 points du testeur : `EyesFreeTest` (:core), `EyesFreeRunTest`, `EyesFreeScreenTest`, `LessonVoiceTest`, `PhoneSoundsTest`, plus vingt séances au hasard où la base, les cartes et la séance doivent dire la même chose.
9. Captures 360 × 720 de chaque icône du rond, en fr, en, ar (miroir de la barre), et à 200 %.
À la main, sur le vrai téléphone (rien de ceci ne peut être prouvé dans le bac à sable) :
10. **Vingt cartes de suite au doigt, sans regarder, sans erreur**, en marchant puis téléphone sur le genou : c'est le critère de réussite. Les deux bips reconnus tout de suite, haut-parleur et écouteurs ; un vrai appel ; écouteurs retirés ; TalkBack ; qualité de la voix arabe du Doogee sur 10 mots ; le dernier cran de volume avec des écouteurs.
Plus tard, sans le construire maintenant : répondre à la voix (« pass / fail / check ») → l'origine `VOICE` et la note à point d'entrée unique sont déjà prévues ; choix de la durée du silence → un seul champ de `EyesFreeTiming` ; cloud.

## 11. Ce que je change par rapport à ses choix, et pourquoi
1. **Le milieu n'est pas tout l'écran** : barre du haut (`✕`, `⏸`) et bas (reculer) en sont exclus, avec deux bandes mortes → il faut pouvoir sortir et faire pause sans noter.
2. **Clics ignorés** aux 400 premières ms de la question et aux 300 premières de la réponse → sinon un clic « fais-moi entendre » arrivé un rien trop tard compterait Réussi.
3. **4 silences de suite sans appui = pause, annulés si personne ne répond en 20 s** (son choix : silence = Raté) → sa propre demande que s'endormir n'abîme rien.
4. **Un troisième bip (Recul) et quelques mots dits** (pause, fin, Internet) alors qu'il demandait deux sons → sans regarder, reculer et la pause doivent s'entendre.
5. **Reculer plusieurs fois** ici, alors que `↶` des cartes n'annule qu'une note → « mort sur la première carte » le demande.
6. **Les 4 s partent de la fin de la question, les 2 s de la fin de la réponse** (il disait « environ ») → une phrase longue ne mange pas le temps de réflexion.
7. **La voix arabe ne dit que le mot**, et une carte sans rien à faire entendre est laissée pour l'écran, jamais notée.
