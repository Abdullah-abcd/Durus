# Demandes 9 : le Coran sans savoir lire, et les retours sur « Durus essai » (29/12, T-066)

## Coran (nouvelle interface) : choix faits
- Entrée : bouton « Coran » sur « Aujourd'hui » (la navigation n'est pas encore décidée, rien d'autre n'a bougé).
- Page : « Continuer l'écoute » (un appui), visages des récitateurs, grille des 114 numéros (un appui joue, avec le dernier récitateur).
- Fin d'une sourate : la suivante, dans l'ordre du Mushaf, même récitateur, écran éteint compris ; arrêt après la 114
  (ou après 8 introuvables de suite, ou si la recherche ne répond pas). Sans Internet : seulement les téléchargées.
- Sans choix fait, la page s'ouvre sur le récitateur qui a le plus de sourates (mesure du 29/12 : Mâhir Al-Mou'ayqilî, 114/114) ;
  les autres sont rangés de même. Une sourate jamais trouvée chez lui est grisée ; on la touche quand même : cherchée chez lui,
  sinon jouée par celui qui a tout, et un message le dit (le visage choisi devient alors le sien).
- La suite automatique saute, sans les chercher, les sourates que ce récitateur n'a pas. Le lecteur affiche « 18 · Al-Kahf ».
- Aucun texte du Coran, aucune traduction, aucun avis : les noms de `Surahs.kt` et les récitations des chaînes autorisées.

## Coran de l'ancienne interface (celle de la famille)
La nouvelle reste cachée (pas de catalogue publié) : les mêmes règles sont donc dans l'ancienne page (`ui/quran/QuranScreen.kt`),
partagées avec la nouvelle (`data/repo/QuranRules.kt`), avec son apparence actuelle (ses maquettes ne sont pas décidées).
- En haut « Continuer l'écoute », puis les visages en une rangée, puis les 114 grands numéros : un appui joue, avec le dernier
  récitateur, sinon celui qui a le plus de sourates. La suivante s'enchaîne. Un visage ouvre sa page, comme avant.
- Sourate non connue chez lui : pâlie ; repli comme sur la nouvelle page. Le téléchargé passe d'abord.
- Sans Internet ou introuvable : un message écrit dans la page.
- Comme avant : une sourate trouvée par la recherche reste choisie, puis on touche une voix. « Coran et récitations »
  a sa ligne sous les visages, au-dessus des numéros.

## Reconnaître la sourate entière (`data/islamic/SurahPick.kt`, le seul filtre) : limites
Sont lus le titre, le nom de la chaîne et la durée, pas le son. Refusés : extraits, versets, parties, leçons, répétitions, plusieurs
sourates, autre lecture que Hafs, autre voix nommée, vidéo trop courte ou trop longue, récitateur ni dans le titre ni dans la chaîne.
Restent possibles : une vidéo incomplète ou d'une autre voix dont rien ne le dit. Un titre en lettres latines n'est pas reconnu.
Recherche avec le nom arabe du récitateur. Mesure : 783 sur 2052 trouvées, contre 229.
Disponibilité : `app/src/main/assets/quran_dispo.tsv`, refait par `scripts/dispo_sourates.py <mesure.tsv>`. Ce n'est qu'un indice : deux
sourates (Ad-Dawsarî 48, Al-Ghâmidî 86) y sont comptées alors que le filtre resserré les refuse (plusieurs sourates dans la vidéo).

Une sourate introuvable ou une lecture refusée envoie seule un signalement (un par cas et par jour, 5 au plus ; son oui du 29/12).

## Ses retours
- Leçon 3 proposée après 80 % de la 2 : la règle actuelle est 90 % ou la fin (`ProgressRule.kt`) ; ouvrir ne compte pas. Son premier essai
  était une version plus ancienne où « Aujourd'hui » ignorait les sentiers (corrigé par T-064). Son cas exact n'a pas été reproduit.
- Cartes jamais proposées : sans aucune carte, la fin d'une leçon ne proposait rien. Elle propose maintenant de garder un passage, et le
  compte à rebours s'arrête (seulement tant qu'aucune carte n'existe). Les cartes faites toutes seules (`EXPERIENCE-2.md`) n'existent pas : à décider.
- Shorts : pas moyen d'avancer. On touche ou glisse la barre du bas.
- Vidéos de 1 h 30 : l'image dit « 15 min sur 1 h 33 » ; les sentiers disent que 15 minutes suffisent. Pas de découpage en chapitres.

## Questions pour lui
- Écouter le Coran compte-t-il comme la leçon du jour (aujourd'hui : oui, hors sentier) ?
- Photos des récitateurs sur la page Coran : d'accord ?

## Compilations sur « Aujourd'hui » (T-067)
En bas de l'écran, après tout le reste : « Après ta journée », deux compilations au plus (sujet du sentier ou de la personne d'abord, sinon une autre chaque jour), puis « Toutes les compilations » ; caché sans Internet, et la journée ne change pas.
Pas au début d'un chapitre : les compilations n'ont qu'un sujet, aucun lien avec un chapitre ni avec une leçon des sentiers.
