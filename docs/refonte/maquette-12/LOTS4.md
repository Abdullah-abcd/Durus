# Maquette 16 : consignes

Ses mots exacts (hors dépôt, à lire pour ton lot) : /mnt/project-files/durus/avis/3012-1827-maquette-15.txt
(dictée : mots parfois mal reconnus ; l'écran regardé est entre crochets). Règles communes : LOTS.md, LOTS2.md, LOTS3.md.
Cap : « mille fois meilleur ». Ce qu'il adore : l'écran d'écoute avec sous-titres (bloom, calme, océan qu'on croirait vrai).
C'est ce niveau partout. Jamais l'air d'un prototype, jamais plus chargé.

## Partage (4 agents en même temps dans le même dossier)
Code neuf dans TES fichiers. Dans un fichier partagé (app.js, app.css, choix.js, index.html) : Edit petits et ciblés,
relis juste avant, jamais de réécriture entière. Tuiles neuves : `v: 16` (seules « Nouveau » ; v:15 passe sous « Avant »).
Aucun commit, rien publier. Pas d'essai.js complet : captures à 320 et 360 de TES écrans, regardées, zéro erreur,
puis `node essai-ecran.js`. Réponds en 150 mots : fait, pas fait, pas vérifié.

## A « nature » (nouveaux fichiers fonds.js / fonds.css)
Fonds vivants presque réels, apaisants, avec bloom et reflets : remplacent nuages plats, dunes, thé, dattes, livres.
Garde l'idée de l'océan et de la parallaxe, en mieux (reflet de lune qui se déforme, brume, profondeur). Plusieurs scènes
(mer, pluie et goutte sur feuille, cascade, aurore, étoiles qui tracent des cercles, dunes avec sable au vent, volcan,
phare...) ; mouvement visible sans le chercher, jamais une boucle qu'on reconnaît. Aucun être vivant animal ou humain.
Un fond différent par vidéo (variantes à graine). Léger (ne doit pas ramer : mesure les images/s), respecte
« réduire les animations ». Fonds discrets animés aussi dans Aujourd'hui, Sentier, Coran, Famille.
Sons d'ambiance à essayer (eau, vent, mer, nuit) fabriqués en WebAudio, coupables en un toucher, jamais par-dessus la voix.
Fournis à B une API simple et documente-la en tête de fonds.js.

## B « écoute et comprendre » (lot-e, écran lecteur)
Les trois façons deviennent des CASES à cocher, combinables, gardées jusqu'à décochage ; le cœur : « Tes mots » + résumé
pendant qu'il respire. Encore mieux comprendre en avance. « Il redit » : français d'abord, puis l'arabe seul.
La phrase ne clignote jamais. Le français ne disparaît pas sur un toucher par erreur et on ne rate pas de phrase.
Toucher un mot = l'ajouter à sa liste (corriger : secondaire, crayon discret). Remettre « reculer de 15 s » (le cœur
ailleurs). Onde de voix autour du savant douce et souple comme un liquide, pas une boucle rigide. Bouton pause (et
lecture en cours) : icône claire, jamais un faisceau de barres. Texte plus grand au choix. Horizontal gardé.
Marque de transcription par leçon (« Texte officiel » / « Automatique » / « Mélangé ») et marque discrète sous les
mots automatiques.

## C « prière » (lot-d guide, alertes de prière, lot-f)
Dessins refaits, beaux : homme en qamis blanc, bonnet blanc, barbe, AUCUNE tête visible ni trait (lis son passage
exact : silhouette sans visage). Vêtement jamais couleur peau. Mains et pieds propres, chaque posture comprise d'un coup,
le mouvement montré en plusieurs images animées. Ne montrer aucune posture qu'aucune source ne soutient.
Chaque étape : une courte vidéo d'un savant dans la page (lecture sur place). Aucune vidéo inventée, aucun choix
religieux à toi : emplacement « vidéo à choisir, avec sa source », avec la source déjà citée sous le texte.
Alertes : dans la liste des prières, toucher une prière : avant / à l'heure / après (une glissière, ex. -30 à +30 min),
son : rien, son doux, adhan. Plus les 7 boutons. Corrige : on touche Maghreb et il montre Icha.

## D « Coran, menus, micro » (le reste)
Coran à LIRE, avec ou sans récitation : vraie page de lecture, lecture/pause/reculer qui ne gênent pas, suivi surligné
en option, rester sur sa page quand la sourate finit sauf « suivre ». Texte arabe UNIQUEMENT copié d'un fichier
téléchargé de Tanzil (tanzil.net, garder leur mention) ; jamais de mémoire ; si impossible, emplacement vide et le dire.
Numéro + nom français + nom arabe ; « Juz ʿAmma » écrit ; les 114 visibles d'un écran. Récitateurs : 3 favoris puis la
liste, place pour le visage (pas de photo réelle), récitation et pays derrière un petit « ? » (avec source, sinon « à vérifier »).
Menu « Aujourd'hui » reconnu comme menu (A majuscule, fond sous le mot). Icônes d'appli vraiment différentes (fond et
couleur). Couleurs : regarder = jaune, partager = bleu, comprendre = vert. « Au bon moment » incompris : le rendre
évident en une ligne ou le fondre dans Aujourd'hui (après la prière, jamais avant ni pendant). Cartes : arabe un peu plus
grand que le français. Parler arabe : comme avec un ami, c'est lui qui lance le sujet et pose des questions simples dont
les mots aident à répondre, choix parmi les 3 dernières vidéos, niveau qui monte.
Micro : un seul petit bouton rond + plein écran, comme la page « Maquettes à juger » ; garde l'envoi qui prévient
(micro.js, essai-micro.js).
