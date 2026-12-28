# Durus : ce que l'utilisateur voit

## Règle
Clean, minimaliste, soigné, **compris en 2 secondes**, même fatigué et la première fois.
Icônes ou images plutôt que du texte. Jamais l'air d'un prototype. Un appui vaut mieux que deux.

## Couleurs (source : `ui/theme/Theme.kt`)
- Or, la couleur de l'app. Elle sert à ce qui compte, pas à décorer. Thèmes noir et or, blanc et or ; par défaut, comme le téléphone.
- Fonds chauds, sans bleu. Prendre les couleurs du thème, pas de nouvelle couleur écrite dans un écran.
- L'étoile dorée à 8 branches veut dire « chaîne officielle », rien d'autre à côté d'un nom de chaîne.

## Identité
- Icône choisie par le propriétaire : livre ouvert dans une étoile à huit branches, or sur vert.
- Mot « Durus » avec le U en livre ouvert. Garder la porte dorée avec le visage du savant : elle ouvre sa biographie.
- Rien de haram dans une image, une icône ou un son.

## Chaque écran
- Trois langues : textes dans `values`, `values-fr`, `values-ar`. L'arabe va de droite à gauche.
- Tient en clair, sombre, petit écran, grand texte et paysage. Boutons d'au moins 48 dp ; l'essai signale ceux sous 40 dp.
- Prévoir : chargement, vide, erreur, sans internet. Jamais une roue sans fin : un message, « Réessayer », et reprise seule.
- Chaque bouton sans texte a un nom pour les lecteurs d'écran.
- Pas de saut ni de retard : listes paresseuses, travail lourd hors de l'écran (`docs/ARCHITECTURE.md`).

## Avant de changer le dessin
Reprendre un design éprouvé et les composants de `ui/components/`. Un changement visible se montre au propriétaire avant d'être publié.

## À confirmer
- La refonte en cours sur une autre branche peut changer ces règles : à confirmer avec le propriétaire quand elle sera validée.
- Taille minimale des boutons (48 dp est la recommandation d'Android) : à confirmer comme règle du projet.
- Relecture des textes arabes de l'interface par quelqu'un qui parle arabe : à confirmer.
