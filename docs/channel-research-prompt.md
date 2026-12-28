# Prompt: find all scholars' channels (run in Claude Code, needs a YouTube Data API key)

> Archive : ce sujet appartient au projet Savants. Depuis Durus, ne pas lancer ces textes : demander par le QG, et reprendre leurs résultats.

OBJECTIF
Construire la liste blanche la plus complète possible de chaînes YouTube de savants salafis (Arabie Saoudite + savants salafis internationaux connus, ex. Égypte, Yémen, Koweït, Jordanie, etc.), pour une app de type YouTube. Échelle visée : plusieurs milliers de chaînes. Tu ne t'arrêtes PAS à 50, 100 ou 1000. Tu continues par lots jusqu'à épuisement réel des pistes.

RÈGLES D'INCLUSION
1. Chaîne OFFICIELLE d'un savant ou de son institution : acceptée, quelle que soit sa date de création.
2. Chaîne NON officielle (étudiants, traducteurs, archives) : acceptée SEULEMENT si créée avant le 30/11/2022.
3. Contenu : majoritairement des cours, sermons ou fatwas de savants de la liste. Les traductions et sous-titres (anglais, français, autres) sont un plus.
4. Exclure : chaînes avec musique, chaînes surtout centrées sur des prédicateurs hors liste, chaînes de polémique sans contenu de savants, contenus générés ou modifiés par IA.
5. Ne JAMAIS inventer. Toute donnée non vérifiée = "non vérifié".

PHASE 0 : LISTE DES SAVANTS
- Construis d'abord une liste de savants (200+ si possible), avec pour chacun : nom en arabe, translittérations anglaises et françaises courantes, pays, site officiel, chaîne officielle si connue.
- Montre-moi cette liste pour validation avant la phase 1.

PHASE 1 : DÉCOUVERTE (boule de neige)
- Graines : chaînes officielles + chaînes connues de sous-titrage.
- Étends via : recherches par nom de savant x variantes x langues, chaînes mises en avant par les chaînes valides, playlists, chaînes citées dans les descriptions, sites officiels.
- Maintiens une file "à explorer" et un ensemble "déjà vus" (dédoublonnage par channel_id).

PHASE 2 : FILTRES, DU MOINS CHER AU PLUS CHER
a. Métadonnées (date de création, nombre de vidéos, pays) : quasi gratuit.
b. Titres et descriptions des 50 dernières vidéos : part des vidéos qui mentionnent un savant de la liste.
c. Classification par IA (description + échantillon de titres) : catégorie, savants présents, langues, présence de musique probable.
d. Cas douteux -> fichier "à_valider_humain.csv".

PHASE 3 : DÉDOUBLONNAGE DES COURS
Repère les cours repostés sur plusieurs chaînes (titre + durée + date). Marque la chaîne d'origine ou la meilleure version (officielle > sous-titrée > meilleure qualité).

OPTIMISATION ET ROBUSTESSE
- Quota YouTube Data API : évite search.list (100 unités). Préfère channels.list et playlistItems.list (1 unité). Planifie sur plusieurs jours si besoin. Mets toutes les réponses en cache.
- Lots de 100 à 500 chaînes. Sauvegarde après CHAQUE lot (état de la file, chaînes vues, résultats). Doit pouvoir reprendre après une coupure.
- Parallélise ce qui peut l'être, dans la limite des quotas.
- Critère d'arrêt : 3 lots consécutifs avec moins de 1 % de nouvelles chaînes valides ET file d'exploration vide.
- Journal de progression : lots faits, chaînes trouvées, taux de validation.

FORMAT DE SORTIE
Écris directement `data/whitelist.json` au format de l'app Durus :
{"version": 1, "channels": [{"url": "", "name": "", "official": true/false, "scholars": [""], "created_at": "AAAA-MM-JJ", "subtitle_languages": [""]}]}
Ajoute en plus un fichier détaillé (official_evidence, languages, active, video_count, duplicate_of, confidence, verification_sources), whitelist.csv, à_valider_humain.csv et un rapport de synthèse.
