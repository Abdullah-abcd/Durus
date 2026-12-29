# Demandes 9 : le Coran sans savoir lire, et les retours sur « Durus essai » (29/12, T-066)

## Coran (nouvelle interface) : choix faits
- Entrée : bouton « Coran » sur « Aujourd'hui » (la navigation n'est pas encore décidée, rien d'autre n'a bougé).
- Page : « Continuer l'écoute » (un appui), visages des récitateurs, grille des 114 numéros (un appui joue, avec le dernier récitateur).
- Fin d'une sourate : la suivante, dans l'ordre du Mushaf, même récitateur, écran éteint compris ; introuvable : on passe ; arrêt après la 114
  (ou après 8 introuvables de suite, ou si la recherche ne répond pas). Sans Internet : seulement les téléchargées.
- Aucun texte du Coran, aucune traduction, aucun avis : les noms de `Surahs.kt` et les récitations des chaînes autorisées.

## Reconnaître la sourate entière (`Surahs.whole`) : limites
Seul le titre est lu, pas le son. Sont refusés : extraits, plages de versets, parties numérotées, leçons, répétitions, plusieurs sourates, nom de sourate perdu dans un titre.
Restent possibles : une vidéo incomplète dont le titre ne le dit pas. Un titre en lettres latines n'est jamais reconnu (« pas trouvé »).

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
